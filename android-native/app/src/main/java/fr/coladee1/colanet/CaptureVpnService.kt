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
        // Onglet API : requêtes/réponses HTTP clair + connexions HTTPS (SNI)
        data class ApiEntree(
            val id: Int, val quand: Long, val type: String, // HTTP ou HTTPS
            val methode: String, val hote: String, val chemin: String,
            @Volatile var statut: String, @Volatile var requete: String,
            @Volatile var reponse: String, val json: Boolean
        )
        val apiEntrees = mutableListOf<ApiEntree>()
        @Volatile var apiCompteur = 0
        // Diagnostic proxy/VPN visible dans Capture -> API
        val journalDiag = mutableListOf<String>()
        @Volatile var routage443 = 0
        @Volatile var proxyOk = 0
        @Volatile var proxyErreurs = 0
        fun logDiag(msg: String) {
            val heure = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.FRANCE)
                .format(java.util.Date())
            synchronized(journalDiag) {
                journalDiag.add("$heure $msg")
                while (journalDiag.size > 200) journalDiag.removeAt(0)
            }
        }
        fun estTlsChiffre(e: ApiEntree) = e.type == "HTTPS" && e.methode == "TLS"
        /** Retire les entrées TLS chiffrées (doublons VPN) : les versions
         *  déchiffrées par le proxy sont gardées. */
        fun purgerTlsChiffres(hote: String? = null): Int {
            synchronized(apiEntrees) {
                val avant = apiEntrees.size
                apiEntrees.removeAll { estTlsChiffre(it) &&
                    (hote == null || it.hote.equals(hote, true)) }
                return avant - apiEntrees.size
            }
        }
        fun ajouterApi(e: ApiEntree) {
            // Proxy actif : ne jamais ajouter d'entrée TLS chiffrée,
            // la requête déchiffrée du proxy arrive à la place.
            if (estTlsChiffre(e) && MitmProxy.actif) return
            synchronized(apiEntrees) {
                // Entrée déchiffrée : fusionner, retirer le doublon TLS du même hôte
                if (!estTlsChiffre(e))
                    apiEntrees.removeAll { estTlsChiffre(it) && it.hote.equals(e.hote, true) }
                apiEntrees.add(e)
                while (apiEntrees.size > 500) apiEntrees.removeAt(0)
            }
        }
        fun reinitialiser() {
            flux.clear(); domaines.clear(); entrees.clear(); paquets = 0; octets = 0
            synchronized(paquetsPcap) { paquetsPcap.clear() }
            synchronized(apiEntrees) { apiEntrees.clear() }
            apiCompteur = 0
        }
    }

    private var tun: ParcelFileDescriptor? = null
    private var sortie: FileOutputStream? = null
    private val verrouSortie = Any()
    private val udpSockets = ConcurrentHashMap<Int, DatagramSocket>()
    private val tcpFlux = ConcurrentHashMap<String, TcpFlux>()
    private val tamponsApi = ConcurrentHashMap<String, StringBuilder>()
    private val apiEnAttente = ConcurrentHashMap<String, MutableList<Companion.ApiEntree>>()
    private val apiHttpsVus = ConcurrentHashMap.newKeySet<String>()

    private inner class TcpFlux(
        val srcIp: ByteArray, val srcPort: Int,
        val dstIp: ByteArray, val dstPort: Int
    ) {
        var seqServeur = 1000L
        var ackClient = 0L
        var socket: Socket? = null
        @Volatile var ferme = false
        val enAttente = java.io.ByteArrayOutputStream()
        @Volatile var pret = false
        @Volatile var connexionLancee = false
        @Volatile var proxyHttps = dstPort == 443 && MitmProxy.actif
        var prochainSeqClient = -1L
        val debutTls = java.io.ByteArrayOutputStream()
        @Volatile var sni: String? = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try { return demarrerService(intent) } catch (e: Throwable) {
            // Jamais de crash : erreur visible et copiable dans le journal.
            actif = false
            logDiag("❌ VPN NON démarré : " +
                e.stackTraceToString().lines().take(8).joinToString(" | "))
            try { tun?.close() } catch (i: Throwable) { }
            tun = null
            try { stopSelf() } catch (i: Throwable) { }
            return START_NOT_STICKY
        }
    }

    private fun demarrerService(intent: Intent?): Int {
        if (intent?.action == "ARRETER") {
            arreter(); return START_NOT_STICKY
        }
        if (actif && tun != null) return START_STICKY // idempotent
        // Si le processus a été relancé par Android/BlueStacks, le proxy
        // (objet mémoire) est arrêté alors que le VPN repart : on le
        // redémarre tout seul s'il était voulu. Cause du TLS chiffré 1.6.4.
        try { MitmProxy.restaurerSiVoulu(this) } catch (e: Throwable) {
            logDiag("❌ Redémarrage proxy impossible : ${e.message}")
        }
        logDiag("▶ VPN démarré · proxy " + if (MitmProxy.actif) "ACTIF 127.0.0.1:${MitmProxy.PORT}" else "ARRÊTÉ (HTTPS restera chiffré !)")
        reinitialiser()
        val builder = Builder()
            .setSession("ColaNet Capture")
            .addAddress("10.8.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("8.8.8.8")
            .setMtu(1500)
        try { builder.addDisallowedApplication(packageName) } catch (e: Exception) { }
        tun = builder.establish()
        if (tun == null) {
            logDiag("❌ VPN refusé par Android (establish = null) : réessaie, ou arrête l'autre VPN actif")
            stopSelf(); return START_NOT_STICKY
        }
        actif = true
        val entree = FileInputStream(tun!!.fileDescriptor)
        sortie = FileOutputStream(tun!!.fileDescriptor)
        thread(name = "colanet-capture") {
            val tampon = ByteArray(32767)
            while (actif) {
                val lu = try { entree.read(tampon) } catch (e: Throwable) { -1 }
                if (lu <= 0) { if (!actif) break else continue }
                val paquet = tampon.copyOf(lu)
                try { traiter(paquet) } catch (e: Throwable) {
                    // Un paquet bizarre ne doit jamais tuer l'app.
                    if (proxyErreurs < 20) logDiag("⚠️ Paquet ignoré : ${e.javaClass.simpleName} ${e.message ?: ""}")
                    proxyErreurs++
                }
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
        tcpFlux.clear(); tamponsApi.clear(); apiEnAttente.clear(); apiHttpsVus.clear()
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


    // ---------- onglet API ----------
    private fun joliJson(corps: String): Pair<String, Boolean> {
        val t = corps.trim()
        if (!t.startsWith("{") && !t.startsWith("[")) return corps to false
        return try {
            val joli = if (t.startsWith("{")) org.json.JSONObject(t).toString(2)
                       else org.json.JSONArray(t).toString(2)
            joli to true
        } catch (e: Exception) { corps to false }
    }

    private fun formaterHttp(brut: String): Pair<String, Boolean> {
        val sep = brut.indexOf("\r\n\r\n")
        if (sep < 0) return brut.take(20000) to false
        val entetes = brut.substring(0, sep)
        var corps = brut.substring(sep + 4)
        // chunked : retirer les tailles de chunks si présentes
        if (entetes.contains("Transfer-Encoding: chunked", true)) {
            val sb = StringBuilder(); var reste = corps
            while (reste.isNotEmpty()) {
                val finLigne = reste.indexOf("\r\n"); if (finLigne < 0) break
                val taille = reste.substring(0, finLigne).trim()
                    .substringBefore(";").toIntOrNull(16) ?: break
                if (taille == 0) break
                val debut = finLigne + 2
                sb.append(reste.substring(debut, minOf(reste.length, debut + taille)))
                reste = reste.substring(minOf(reste.length, debut + taille + 2))
            }
            if (sb.isNotEmpty()) corps = sb.toString()
        }
        val (joli, estJson) = joliJson(corps)
        val json = estJson || entetes.contains("application/json", true)
        return (entetes + "\n\n" + joli).take(20000) to json
    }

    /** Extrait les messages HTTP complets d'un tampon de flux. */
    private fun extraireHttp(cle: String, donnees: ByteArray, requete: Boolean,
                             dst: ByteArray, dstPort: Int) {
        val tampon = tamponsApi.getOrPut(cle + if (requete) "|req" else "|rep") { StringBuilder() }
        synchronized(tampon) {
            tampon.append(String(donnees, Charsets.ISO_8859_1))
            if (tampon.length > 262144) tampon.delete(0, tampon.length - 262144)
            while (true) {
                val texte = tampon.toString()
                val sep = texte.indexOf("\r\n\r\n")
                if (sep < 0) break
                val entetes = texte.substring(0, sep)
                val premiere = entetes.substringBefore("\r\n")
                val estHttp = if (requete)
                    listOf("GET ", "POST ", "PUT ", "PATCH ", "DELETE ", "HEAD ",
                        "OPTIONS ").any { premiere.startsWith(it) }
                else premiere.startsWith("HTTP/")
                if (!estHttp) { tampon.setLength(0); break }
                val longueur = Regex("(?im)^Content-Length:\\s*(\\d+)")
                    .find(entetes)?.groupValues?.get(1)?.toIntOrNull()
                val chunked = entetes.contains("Transfer-Encoding: chunked", true)
                val total = when {
                    longueur != null -> sep + 4 + longueur
                    chunked -> {
                        val fin = texte.indexOf("\r\n0\r\n\r\n", sep)
                        if (fin < 0) -1 else fin + 7
                    }
                    else -> sep + 4
                }
                if (total < 0 || texte.length < total) break
                val message = texte.substring(0, total)
                tampon.delete(0, total)
                if (requete) {
                    val parties = premiere.split(" ")
                    val methode = parties.getOrElse(0) { "?" }
                    val chemin = parties.getOrElse(1) { "/" }
                    val hote = entetes.lineSequence()
                        .firstOrNull { it.startsWith("Host:", true) }
                        ?.substring(5)?.trim() ?: ipTexte(dst)
                    val (formate, json) = formaterHttp(message)
                    val entree = Companion.ApiEntree(++apiCompteur,
                        System.currentTimeMillis(), "HTTP", methode, hote,
                        chemin, "…", formate, "", json)
                    ajouterApi(entree)
                    apiEnAttente.getOrPut(cle) { mutableListOf() }.add(entree)
                } else {
                    val statut = premiere.substringAfter(" ").trim()
                    val (formate, _) = formaterHttp(message)
                    val attente = apiEnAttente[cle]
                    val entree = synchronized(attente ?: Any()) {
                        attente?.firstOrNull { it.reponse.isEmpty() }
                    }
                    if (entree != null) {
                        entree.statut = statut; entree.reponse = formate
                    } else {
                        ajouterApi(Companion.ApiEntree(++apiCompteur,
                            System.currentTimeMillis(), "HTTP", "←",
                            ipTexte(dst) + ":" + dstPort, "", statut, "", formate, false))
                    }
                }
            }
        }
    }

    private fun noterHttps(cle: String, hote: String, dst: ByteArray, dstPort: Int) {
        if (MitmProxy.actif) return
        if (!apiHttpsVus.add(cle + "|" + hote)) return
        logDiag("🔒 $hote:$dstPort vu en direct SANS proxy (proxy arrêté) : contenu chiffré")
        ajouterApi(Companion.ApiEntree(++apiCompteur, System.currentTimeMillis(),
            "HTTPS", "TLS", hote, "contenu chiffré", "🔒",
            "Connexion HTTPS vers $hote:${dstPort} (${ipTexte(dst)}).\n\n" +
            "⚠️ Le proxy HTTPS ColaNet était ARRÊTÉ quand cette connexion " +
            "est passée, donc le VPN l'a laissée partir en direct, chiffrée.\n\n" +
            "Solution : bouton « 🚀 Démarrer Proxy + VPN » dans Capture → API, " +
            "puis relance le jeu. Vérifie la ligne d'état Proxy/VPN et le " +
            "journal diagnostic en bas de l'onglet API.",
            "", false))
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
    private fun demarrerRelais(cle: String, fluxTcp: TcpFlux, socket: Socket) {
        thread(name = "colanet-tcp-relais") {
            val buf = ByteArray(16384)
            try {
                val fluxEntree = socket.getInputStream()
                while (actif && !fluxTcp.ferme) {
                    val lu = fluxEntree.read(buf)
                    if (lu < 0) break
                    val charge = buf.copyOf(lu)
                    if (!fluxTcp.proxyHttps) extraireHttp(cle, charge, false, fluxTcp.dstIp, fluxTcp.dstPort)
                    val reponse = construireTcp(fluxTcp.dstIp, fluxTcp.dstPort, fluxTcp.srcIp, fluxTcp.srcPort,
                        fluxTcp.seqServeur, fluxTcp.ackClient, 0x18, charge)
                    fluxTcp.seqServeur += lu
                    journaliser("TCP", fluxTcp.dstIp, fluxTcp.dstPort, fluxTcp.srcIp, fluxTcp.srcPort, reponse)
                    ecrireTun(reponse)
                }
            } catch (e: Exception) { }
            if (!fluxTcp.ferme) {
                ecrireTun(construireTcp(fluxTcp.dstIp, fluxTcp.dstPort, fluxTcp.srcIp, fluxTcp.srcPort,
                    fluxTcp.seqServeur, fluxTcp.ackClient, 0x11, ByteArray(0)))
                fluxTcp.seqServeur += 1
            }
        }
    }

    private fun connecterProxy(cle: String, fluxTcp: TcpFlux, sni: String?) {
        thread(name = "colanet-vpn-proxy") {
            try {
                val socket = Socket()
                protect(socket)
                socket.connect(InetSocketAddress("127.0.0.1", MitmProxy.PORT), 10000)
                val hote = sni ?: ipTexte(fluxTcp.dstIp)
                val out = socket.getOutputStream()
                out.write(("CONNECT $hote:443 HTTP/1.1\r\nHost: $hote:443\r\n\r\n").toByteArray())
                out.flush()
                val inp = socket.getInputStream()
                val reponse = StringBuilder(); var prec = -1; var prec2 = -1; var prec3 = -1
                while (true) {
                    val b = inp.read(); if (b < 0) throw java.io.IOException("proxy fermé")
                    reponse.append(b.toChar())
                    if (prec3 == '\r'.code && prec2 == '\n'.code && prec == '\r'.code && b == '\n'.code) break
                    prec3 = prec2; prec2 = prec; prec = b
                    if (reponse.length > 8192) throw java.io.IOException("réponse proxy trop longue")
                }
                if (!reponse.contains(" 200")) throw java.io.IOException("proxy: $reponse")
                proxyOk++
                logDiag("✅ CONNECT $hote:443 → proxy OK (routés=$routage443, ok=$proxyOk)")
                fluxTcp.socket = socket
                synchronized(fluxTcp.enAttente) {
                    out.write(fluxTcp.enAttente.toByteArray()); out.flush()
                    fluxTcp.enAttente.reset(); fluxTcp.pret = true
                }
                demarrerRelais(cle, fluxTcp, socket)
            } catch (e: Exception) {
                proxyErreurs++
                logDiag("❌ CONNECT ${sni ?: ipTexte(fluxTcp.dstIp)}:443 échec : ${e.javaClass.simpleName} ${e.message ?: ""}")
                ecrireTun(construireTcp(fluxTcp.dstIp, fluxTcp.dstPort, fluxTcp.srcIp, fluxTcp.srcPort,
                    fluxTcp.seqServeur, fluxTcp.ackClient, 0x14, ByteArray(0)))
                tcpFlux.remove(cle)
            }
        }
    }

    private fun traiterTcp(paquet: ByteArray, ihl: Int, src: ByteArray, dst: ByteArray) {
        if (paquet.size < ihl + 20) return
        val srcPort = u16(paquet, ihl); val dstPort = u16(paquet, ihl + 2)
        val seq = u32(paquet, ihl + 4)
        val decalage = ((paquet[ihl + 12].toInt() shr 4) and 0x0f) * 4
        val drapeaux = paquet[ihl + 13].toInt() and 0xff
        val donnees = if (paquet.size > ihl + decalage)
            paquet.copyOfRange(ihl + decalage, paquet.size) else ByteArray(0)
        val sni = domaineTls(donnees)
        journaliser("TCP", src, srcPort, dst, dstPort, paquet, sni ?: domaineHttp(donnees))
        val cle = "${ipTexte(src)}:$srcPort-${ipTexte(dst)}:$dstPort"
        if (donnees.isNotEmpty()) {
            if (sni != null && !(dstPort == 443 && MitmProxy.actif)) noterHttps(cle, sni, dst, dstPort)
            else extraireHttp(cle, donnees, true, dst, dstPort)
        }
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
            val existant = tcpFlux[cle]
            if (existant != null && !existant.ferme) {
                // Retransmission SYN : renvoyer le même SYN-ACK, ne pas
                // écraser le flux (sinon double CONNECT / TLS cassé).
                ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                    existant.seqServeur - 1, existant.ackClient, 0x12, ByteArray(0)))
                return
            }
            val fluxTcp = TcpFlux(src, srcPort, dst, dstPort)
            fluxTcp.ackClient = seq + 1
            fluxTcp.prochainSeqClient = seq + 1
            tcpFlux[cle] = fluxTcp
            if (dstPort == 443) {
                if (fluxTcp.proxyHttps) { routage443++
                    logDiag("↪ 443 ${ipTexte(dst)} routé vers proxy local (n°$routage443)")
                } else logDiag("⚠️ 443 ${ipTexte(dst)} EN DIRECT : proxy arrêté")
            }
            if (fluxTcp.proxyHttps) {
                // Proxy+VPN intégré (BlueStacks sans réglage Wi-Fi) :
                // SYN-ACK immédiat, connexion au proxy local au 1er paquet
                // TLS quand le SNI est connu.
                ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                    fluxTcp.seqServeur, fluxTcp.ackClient, 0x12, ByteArray(0)))
                fluxTcp.seqServeur += 1
                return
            }
            thread(name = "colanet-tcp-connect") {
                try {
                    val socket = Socket()
                    protect(socket)
                    socket.connect(InetSocketAddress(
                        InetAddress.getByAddress(dst), dstPort), 10000)
                    fluxTcp.socket = socket
                    ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                        fluxTcp.seqServeur, fluxTcp.ackClient, 0x12, ByteArray(0)))
                    fluxTcp.seqServeur += 1
                    synchronized(fluxTcp.enAttente) {
                        if (fluxTcp.enAttente.size() > 0) {
                            socket.getOutputStream().apply {
                                write(fluxTcp.enAttente.toByteArray()); flush() }
                            fluxTcp.enAttente.reset()
                        }
                        fluxTcp.pret = true
                    }
                    demarrerRelais(cle, fluxTcp, socket)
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
            // Déduplication par numéro de séquence : une retransmission
            // renvoyée au proxy casserait le TLS.
            var charge = donnees
            if (fluxTcp.prochainSeqClient >= 0) {
                val dejaVu = (fluxTcp.prochainSeqClient - seq).toInt()
                if (dejaVu >= charge.size) {
                    ecrireTun(construireTcp(dst, dstPort, src, srcPort,
                        fluxTcp.seqServeur, fluxTcp.ackClient, 0x10, ByteArray(0)))
                    return
                }
                if (dejaVu > 0) charge = charge.copyOfRange(dejaVu, charge.size)
            }
            fluxTcp.prochainSeqClient = seq + donnees.size
            fluxTcp.ackClient = fluxTcp.prochainSeqClient
            // Proxy démarré après le SYN : basculer si rien n'est encore parti
            if (!fluxTcp.proxyHttps && dstPort == 443 && MitmProxy.actif &&
                !fluxTcp.pret && fluxTcp.socket == null && !fluxTcp.connexionLancee) {
                fluxTcp.proxyHttps = true; routage443++
                logDiag("↪ 443 ${ipTexte(dst)} basculé vers proxy (démarré après SYN)")
            }
            synchronized(fluxTcp.enAttente) {
                if (fluxTcp.pret && fluxTcp.socket != null) {
                    try { fluxTcp.socket!!.getOutputStream().apply { write(charge); flush() } }
                    catch (e: Exception) { logDiag("❌ Envoi proxy : ${e.message}") }
                } else fluxTcp.enAttente.write(charge)
            }
            if (fluxTcp.proxyHttps && !fluxTcp.connexionLancee) {
                // Attendre le SNI : le ClientHello peut être fragmenté en
                // plusieurs segments, CONNECT avec l'IP casserait le certificat.
                synchronized(fluxTcp.debutTls) {
                    if (fluxTcp.debutTls.size() < 8192) fluxTcp.debutTls.write(charge)
                }
                val sniComplet = domaineTls(fluxTcp.debutTls.toByteArray()) ?: sni
                if (sniComplet != null) fluxTcp.sni = sniComplet
                if (fluxTcp.sni != null || fluxTcp.debutTls.size() >= 4096) {
                    fluxTcp.connexionLancee = true
                    if (fluxTcp.sni == null)
                        logDiag("⚠️ SNI introuvable pour ${ipTexte(dst)}, CONNECT par IP")
                    connecterProxy(cle, fluxTcp, fluxTcp.sni)
                }
            }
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
