package fr.coladee1.colanet

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/**
 * Capture du trafic du téléphone sans PCAPdroid : VPN local (aucun serveur
 * distant), lecture des paquets IP, relais UDP et TCP vers Internet pour que
 * la connexion continue de fonctionner, journal des flux consultable dans
 * ColaNet et export .pcap.
 */
class CaptureVpnService : VpnService() {

    companion object {
        @Volatile var actif = false
        val flux = ConcurrentHashMap<String, Int>()
        val domaines = ConcurrentHashMap<String, Int>()
        val entrees = ConcurrentHashMap<String, String>()
        @Volatile var paquets = 0
        @Volatile var octets = 0L
        val paquetsPcap = mutableListOf<Pair<Long, ByteArray>>()
        fun reinitialiser() {
            flux.clear(); domaines.clear(); entrees.clear(); paquets = 0; octets = 0
            synchronized(paquetsPcap) { paquetsPcap.clear() }
        }
    }

    private var tun: ParcelFileDescriptor? = null
    private var sortie: FileOutputStream? = null
    private val verrouSortie = Any()
    private val udpSockets = ConcurrentHashMap<Int, DatagramSocket>()
    private val tcpFlux = ConcurrentHashMap<String, TcpFlux>()

    private inner class TcpFlux(
        val srcIp: ByteArray, val srcPort: Int,
        val dstIp: ByteArray, val dstPort: Int
    ) {
        var seqServeur = 1000L
        var ackClient = 0L
        var socket: Socket? = null
        @Volatile var ferme = false
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "ARRETER") {
            arreter(); return START_NOT_STICKY
        }
        if (actif) return START_STICKY
        reinitialiser()
        val builder = Builder()
            .setSession("ColaNet Capture")
            .addAddress("10.8.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("8.8.8.8")
            .setMtu(1500)
        try { builder.addDisallowedApplication(packageName) } catch (e: Exception) { }
        tun = builder.establish()
        if (tun == null) { stopSelf(); return START_NOT_STICKY }
        actif = true
        val entree = FileInputStream(tun!!.fileDescriptor)
        sortie = FileOutputStream(tun!!.fileDescriptor)
        thread(name = "colanet-capture") {
            val tampon = ByteArray(32767)
            while (actif) {
                val lu = try { entree.read(tampon) } catch (e: Exception) { -1 }
                if (lu <= 0) { if (!actif) break else continue }
                val paquet = tampon.copyOf(lu)
                traiter(paquet)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() { arreter(); super.onDestroy() }
    override fun onRevoke() { arreter(); super.onRevoke() }

    private fun arreter() {
        actif = false
        udpSockets.values.forEach { try { it.close() } catch (e: Exception) { } }
        udpSockets.clear()
        tcpFlux.values.forEach {
            it.ferme = true
            try { it.socket?.close() } catch (e: Exception) { }
        }
        tcpFlux.clear()
        try { tun?.close() } catch (e: Exception) { }
        tun = null
        stopSelf()
    }

    private fun ipTexte(octetsIp: ByteArray) =
        octetsIp.joinToString(".") { (it.toInt() and 0xff).toString() }

    private fun journaliser(proto: String, src: ByteArray, srcPort: Int,
                            dst: ByteArray, dstPort: Int, paquet: ByteArray,
                            domaine: String? = null) {
        paquets++; octets += paquet.size
        val cle = "$proto ${ipTexte(src)}:$srcPort → ${ipTexte(dst)}:$dstPort"
        flux[cle] = (flux[cle] ?: 0) + 1
        if (!domaine.isNullOrBlank()) {
            domaines[domaine] = (domaines[domaine] ?: 0) + 1
            entrees["$proto|${ipTexte(dst)}:$dstPort"] =
                "$domaine\n$proto · ${ipTexte(dst)}:$dstPort · ${servicePort(dstPort)}"
        } else if (!entrees.containsKey("$proto|${ipTexte(dst)}:$dstPort")) {
            entrees["$proto|${ipTexte(dst)}:$dstPort"] =
                "${ipTexte(dst)}\n$proto · port $dstPort · ${servicePort(dstPort)}"
        }
        synchronized(paquetsPcap) {
            if (paquetsPcap.size < 20000)
                paquetsPcap.add(System.currentTimeMillis() to paquet.copyOf())
        }
    }


    private fun servicePort(port: Int): String = when (port) {
        53 -> "DNS"; 80 -> "HTTP"; 443 -> "HTTPS"; 853 -> "DNS chiffré"
        5228, 5229, 5230 -> "Notifications Google"; 3478 -> "Appel vocal/vidéo"
        19302 -> "Appel vocal/vidéo"; 993 -> "Mail IMAP"; 587 -> "Mail SMTP"
        25 -> "Mail SMTP"; 123 -> "Heure NTP"; 5353 -> "mDNS local"
        1900 -> "UPnP local"; 67, 68 -> "DHCP"; else -> "port $port"
    }

    private fun domaineDns(donnees: ByteArray): String? {
        if (donnees.size < 13) return null
        val qd = u16(donnees, 4); if (qd == 0) return null
        var i = 12; val parties = mutableListOf<String>()
        while (i < donnees.size) {
            val n = donnees[i].toInt() and 0xff; i++
            if (n == 0) break
            if (n > 63 || i + n > donnees.size) return null
            parties.add(String(donnees, i, n, Charsets.UTF_8)); i += n
        }
        return if (parties.size >= 2) parties.joinToString(".") else null
    }

    private fun domaineTls(donnees: ByteArray): String? {
        try {
            if (donnees.size < 50 || donnees[0].toInt() != 22) return null
            var i = 5
            if (donnees[i].toInt() != 1) return null
            i += 4 + 2 + 32
            val session = donnees[i].toInt() and 0xff; i += 1 + session
            val suites = u16(donnees, i); i += 2 + suites
            val compression = donnees[i].toInt() and 0xff; i += 1 + compression
            val extensionsTotal = u16(donnees, i); i += 2
            val fin = minOf(donnees.size, i + extensionsTotal)
            while (i + 4 <= fin) {
                val type = u16(donnees, i); val longueur = u16(donnees, i + 2); i += 4
                if (type == 0 && i + 5 <= fin) {
                    var j = i + 2
                    val typeNom = donnees[j].toInt() and 0xff; j++
                    val longueurNom = u16(donnees, j); j += 2
                    if (typeNom == 0 && j + longueurNom <= donnees.size)
                        return String(donnees, j, longueurNom, Charsets.UTF_8)
                }
                i += longueur
            }
        } catch (e: Exception) { }
        return null
    }

    private fun domaineHttp(donnees: ByteArray): String? {
        try {
            val texte = String(donnees, Charsets.UTF_8)
            if (!texte.startsWith("GET ") && !texte.startsWith("POST ") &&
                !texte.startsWith("PUT ") && !texte.startsWith("HEAD ")) return null
            for (ligne in texte.split("\r\n")) {
                if (ligne.startsWith("Host:", true))
                    return ligne.substring(5).trim().substringBefore(":")
            }
        } catch (e: Exception) { }
        return null
    }

    private fun traiter(paquet: ByteArray) {
        if (paquet.size < 20) return
        val version = (paquet[0].toInt() shr 4) and 0x0f
        if (version != 4) return // IPv6 non relayé dans cette version
        val ihl = (paquet[0].toInt() and 0x0f) * 4
        if (paquet.size < ihl) return
        val proto = paquet[9].toInt() and 0xff
        val src = paquet.copyOfRange(12, 16)
        val dst = paquet.copyOfRange(16, 20)
        when (proto) {
            17 -> traiterUdp(paquet, ihl, src, dst)
            6 -> traiterTcp(paquet, ihl, src, dst)
            else -> {
                journaliser("IP/$proto", src, 0, dst, 0, paquet)
            }
        }
    }

    // ---------- UDP ----------
    private fun traiterUdp(paquet: ByteArray, ihl: Int, src: ByteArray, dst: ByteArray) {
        if (paquet.size < ihl + 8) return
        val srcPort = u16(paquet, ihl); val dstPort = u16(paquet, ihl + 2)
        val longueur = u16(paquet, ihl + 4)
        val donnees = paquet.copyOfRange(ihl + 8, minOf(paquet.size, ihl + longueur))
        journaliser("UDP", src, srcPort, dst, dstPort, paquet, if (dstPort == 53) domaineDns(donnees) else null)
        val socket = udpSockets.getOrPut(srcPort) {
            DatagramSocket().also { s ->
                protect(s)
                thread(name = "colanet-udp-$srcPort") {
                    val buf = ByteArray(32767)
                    while (actif && !s.isClosed) {
                        val reponse = DatagramPacket(buf, buf.size)
                        try { s.receive(reponse) } catch (e: Exception) { break }
                        val charge = buf.copyOf(reponse.length)
                        val reponseIp = construireUdp(
                            reponse.address.address, reponse.port, src, srcPort, charge)
                        journaliser("UDP", reponse.address.address, reponse.port,
                            src, srcPort, reponseIp)
                        ecrireTun(reponseIp)
                    }
                }
            }
        }
        try {
            socket.send(DatagramPacket(donnees, donnees.size,
                InetAddress.getByAddress(dst), dstPort))
        } catch (e: Exception) { }
    }

    // ---------- TCP ----------
    private fun traiterTcp(paquet: ByteArray, ihl: Int, src: ByteArray, dst: ByteArray) {
        if (paquet.size < ihl + 20) return
        val srcPort = u16(paquet, ihl); val dstPort = u16(paquet, ihl + 2)
        val seq = u32(paquet, ihl + 4)
        val decalage = ((paquet[ihl + 12].toInt() shr 4) and 0x0f) * 4
        val drapeaux = paquet[ihl + 13].toInt() and 0xff
        val donnees = if (paquet.size > ihl + decalage)
            paquet.copyOfRange(ihl + decalage, paquet.size) else ByteArray(0)
        journaliser("TCP", src, srcPort, dst, dstPort, paquet, domaineTls(donnees) ?: domaineHttp(donnees))
        val cle = "${ipTexte(src)}:$srcPort-${ipTexte(dst)}:$dstPort"
        val syn = drapeaux and 0x02 != 0
        val fin = drapeaux and 0x01 != 0
        val rst = drapeaux and 0x04 != 0
        if (rst) {
            tcpFlux.remove(cle)?.let {
                it.ferme = true
                try { it.socket?.close() } catch (e: Exception) { }
            }
            return
        }
        if (syn) {
            val fluxTcp = TcpFlux(src, srcPort, dst, dstPort)
            fluxTcp.ackClient = seq + 1
            tcpFlux[cle] = fluxTcp
            thread(name = "colanet-tcp-connect") {
                try {
                    val socket = Socket()
                    protect(socket)
                    socket.connect(InetSocketAddress(
                        InetAddress.getByAddress(dst), dstPort), 10000)
                    fluxTcp.socket = socket
                    // SYN-ACK
                    ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                        fluxTcp.seqServeur, fluxTcp.ackClient, 0x12, ByteArray(0)))
                    fluxTcp.seqServeur += 1
                    // relais serveur -> téléphone
                    thread(name = "colanet-tcp-relais") {
                        val buf = ByteArray(16384)
                        try {
                            val fluxEntree = socket.getInputStream()
                            while (actif && !fluxTcp.ferme) {
                                val lu = fluxEntree.read(buf)
                                if (lu < 0) break
                                val charge = buf.copyOf(lu)
                                val reponse = construireTcp(dst, dstPort, src, srcPort,
                                    fluxTcp.seqServeur, fluxTcp.ackClient, 0x18, charge)
                                fluxTcp.seqServeur += lu
                                journaliser("TCP", dst, dstPort, src, srcPort, reponse)
                                ecrireTun(reponse)
                            }
                        } catch (e: Exception) { }
                        if (!fluxTcp.ferme) {
                            ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                                fluxTcp.seqServeur, fluxTcp.ackClient, 0x11, ByteArray(0)))
                            fluxTcp.seqServeur += 1
                        }
                    }
                } catch (e: Exception) {
                    ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                        0, seq + 1, 0x14, ByteArray(0)))
                    tcpFlux.remove(cle)
                }
            }
            return
        }
        val fluxTcp = tcpFlux[cle] ?: return
        if (donnees.isNotEmpty()) {
            fluxTcp.ackClient = seq + donnees.size
            try {
                fluxTcp.socket?.getOutputStream()?.apply {
                    write(donnees); flush()
                }
            } catch (e: Exception) { }
            ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                fluxTcp.seqServeur, fluxTcp.ackClient, 0x10, ByteArray(0)))
        }
        if (fin) {
            fluxTcp.ackClient = seq + donnees.size + 1
            ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                fluxTcp.seqServeur, fluxTcp.ackClient, 0x11, ByteArray(0)))
            fluxTcp.seqServeur += 1
            fluxTcp.ferme = true
            try { fluxTcp.socket?.close() } catch (e: Exception) { }
            tcpFlux.remove(cle)
        }
    }

    // ---------- construction de paquets ----------
    private fun u16(b: ByteArray, o: Int) =
        ((b[o].toInt() and 0xff) shl 8) or (b[o + 1].toInt() and 0xff)

    private fun u32(b: ByteArray, o: Int): Long {
        var v = 0L
        for (i in 0..3) v = (v shl 8) or (b[o + i].toLong() and 0xff)
        return v
    }

    private fun checksum(donnees: ByteArray, debut: Int = 0, longueur: Int = donnees.size - debut): Int {
        var somme = 0L
        var i = debut
        while (i + 1 < debut + longueur) {
            somme += ((donnees[i].toInt() and 0xff) shl 8) or (donnees[i + 1].toInt() and 0xff)
            i += 2
        }
        if (i < debut + longueur) somme += (donnees[i].toInt() and 0xff) shl 8
        while (somme shr 16 != 0L) somme = (somme and 0xffff) + (somme shr 16)
        return (somme.inv() and 0xffff).toInt()
    }

    private fun enteteIp(proto: Int, src: ByteArray, dst: ByteArray, charge: Int): ByteArray {
        val b = ByteBuffer.allocate(20)
        b.put(0x45.toByte()); b.put(0)
        b.putShort((20 + charge).toShort())
        b.putShort(0); b.putShort(0x4000.toShort())
        b.put(64); b.put(proto.toByte()); b.putShort(0)
        b.put(src); b.put(dst)
        val tableau = b.array()
        val somme = checksum(tableau)
        tableau[10] = (somme shr 8).toByte(); tableau[11] = somme.toByte()
        return tableau
    }

    private fun pseudoEntete(proto: Int, src: ByteArray, dst: ByteArray, longueur: Int): ByteArray {
        val b = ByteBuffer.allocate(12)
        b.put(src); b.put(dst); b.put(0); b.put(proto.toByte())
        b.putShort(longueur.toShort())
        return b.array()
    }

    private fun construireUdp(src: ByteArray, srcPort: Int, dst: ByteArray,
                              dstPort: Int, donnees: ByteArray): ByteArray {
        val segment = ByteBuffer.allocate(8 + donnees.size)
        segment.putShort(srcPort.toShort()); segment.putShort(dstPort.toShort())
        segment.putShort((8 + donnees.size).toShort()); segment.putShort(0)
        segment.put(donnees)
        val seg = segment.array()
        val somme = checksum(pseudoEntete(17, src, dst, seg.size) + seg)
        seg[6] = (somme shr 8).toByte(); seg[7] = somme.toByte()
        return enteteIp(17, src, dst, seg.size) + seg
    }

    private fun construireTcp(src: ByteArray, srcPort: Int, dst: ByteArray,
                              dstPort: Int, seq: Long, ack: Long,
                              drapeaux: Int, donnees: ByteArray): ByteArray {
        val segment = ByteBuffer.allocate(20 + donnees.size)
        segment.putShort(srcPort.toShort()); segment.putShort(dstPort.toShort())
        segment.putInt(seq.toInt()); segment.putInt(ack.toInt())
        segment.put((5 shl 4).toByte()); segment.put(drapeaux.toByte())
        segment.putShort(65535.toShort()); segment.putShort(0); segment.putShort(0)
        segment.put(donnees)
        val seg = segment.array()
        val somme = checksum(pseudoEntete(6, src, dst, seg.size) + seg)
        seg[16] = (somme shr 8).toByte(); seg[17] = somme.toByte()
        return enteteIp(6, src, dst, seg.size) + seg
    }

    private fun ecrireTun(paquet: ByteArray) {
        synchronized(verrouSortie) {
            try { sortie?.write(paquet) } catch (e: Exception) { }
        }
    }
}
