package fr.coladee1.colanet

import android.content.Context
import java.io.*
import java.math.BigInteger
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.*
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.*
import kotlin.concurrent.thread

/** Proxy HTTPS local (127.0.0.1) pour le propre téléphone de l'utilisateur.
 *  CA générée et gardée dans le stockage privé de ColaNet. L'utilisateur
 *  installe volontairement le certificat, règle le proxy Wi-Fi, puis peut
 *  tout arrêter et supprimer la CA depuis l'interface. */
object MitmProxy {
    const val PORT = 8888
    @Volatile var actif = false; private set
    @Volatile var statut = "Proxy HTTPS arrêté"; private set
    @Volatile var connexions = 0; private set
    @Volatile var requetes = 0; private set
    @Volatile var erreursTls = 0; private set

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("colanet_mitm", Context.MODE_PRIVATE)
    /** Redémarre le proxy s'il était voulu avant un redémarrage de processus. */
    fun restaurerSiVoulu(ctx: Context) {
        if (!actif && prefs(ctx).getBoolean("proxy_voulu", false)) {
            demarrer(ctx)
            CaptureVpnService.logDiag("♻️ Proxy redémarré automatiquement (était voulu)")
        }
    }
    fun tester(ctx: Context): String {
        if (!actif) return "❌ Proxy arrêté : démarre-le d'abord."
        return try {
            val s = Socket(); s.connect(java.net.InetSocketAddress("127.0.0.1", PORT), 5000)
            s.soTimeout = 10000
            s.getOutputStream().apply {
                write("CONNECT example.com:443 HTTP/1.1\r\nHost: example.com:443\r\n\r\n".toByteArray()); flush() }
            val inp = BufferedInputStream(s.getInputStream())
            val (ligne, _) = lireEntetes(inp)
            if (!ligne.contains(" 200")) { s.close(); return "❌ CONNECT refusé : $ligne" }
            val ca = assurerCa(ctx)
            val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null) }
            ks.setCertificateEntry("colanet", ca)
            val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            tmf.init(ks)
            val sc = SSLContext.getInstance("TLS").apply { init(null, tmf.trustManagers, SecureRandom()) }
            val ssl = sc.socketFactory.createSocket(s, "example.com", 443, true) as SSLSocket
            ssl.sslParameters = ssl.sslParameters.apply {
                serverNames = listOf(SNIHostName("example.com"))
                endpointIdentificationAlgorithm = "HTTPS"
                applicationProtocols = arrayOf("http/1.1")
            }
            ssl.startHandshake()
            ssl.outputStream.apply { write("GET / HTTP/1.1\r\nHost: example.com\r\nConnection: close\r\n\r\n".toByteArray()); flush() }
            val rep = BufferedReader(InputStreamReader(ssl.inputStream)).readLine() ?: "(vide)"
            ssl.close()
            val ok = "✅ Test proxy OK : CONNECT + TLS certificat ColaNet + réponse « $rep »"
            CaptureVpnService.logDiag(ok); ok
        } catch (e: Exception) {
            val ko = "❌ Test proxy échec : ${e.javaClass.simpleName} ${e.message ?: ""}"
            CaptureVpnService.logDiag(ko); ko
        }
    }
    private var serveur: ServerSocket? = null
    private var caKey: PrivateKey? = null
    private var caCert: X509Certificate? = null
    private val feuilles = ConcurrentHashMap<String, SSLContext>()

    private fun dossier(ctx: Context) = File(ctx.filesDir, "mitm").apply { mkdirs() }
    private fun fichierCle(ctx: Context) = File(dossier(ctx), "ca.key")
    private fun fichierCert(ctx: Context) = File(dossier(ctx), "ca.der")
    fun caExiste(ctx: Context) = fichierCle(ctx).exists() && fichierCert(ctx).exists()

    @Synchronized fun assurerCa(ctx: Context): X509Certificate {
        caCert?.let { if (caKey != null) return it }
        if (caExiste(ctx)) {
            caKey = KeyFactory.getInstance("RSA").generatePrivate(
                PKCS8EncodedKeySpec(fichierCle(ctx).readBytes()))
            caCert = CertificateFactory.getInstance("X.509")
                .generateCertificate(ByteArrayInputStream(fichierCert(ctx).readBytes())) as X509Certificate
            return caCert!!
        }
        val paire = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val der = fabriquerCertificat(
            sujet = "ColaNet CA locale", emetteur = "ColaNet CA locale",
            clePublique = paire.public, cleSignature = paire.private,
            ca = true, hote = null)
        fichierCle(ctx).writeBytes(paire.private.encoded)
        fichierCert(ctx).writeBytes(der)
        caKey = paire.private
        caCert = CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(der)) as X509Certificate
        statut = "Certificat ColaNet créé sur ce téléphone"
        return caCert!!
    }

    fun pemCa(ctx: Context): String {
        assurerCa(ctx)
        val b64 = android.util.Base64.encodeToString(
            fichierCert(ctx).readBytes(), android.util.Base64.NO_WRAP)
        return "-----BEGIN CERTIFICATE-----\n" +
            b64.chunked(64).joinToString("\n") + "\n-----END CERTIFICATE-----\n"
    }

    @Synchronized fun supprimerCa(ctx: Context) {
        arreter(ctx)
        fichierCle(ctx).delete(); fichierCert(ctx).delete()
        caKey = null; caCert = null; feuilles.clear()
        statut = "Proxy arrêté et certificat ColaNet supprimé de l'app. " +
            "Pense aussi à retirer le proxy Wi-Fi et le certificat dans les réglages Android."
    }

    @Synchronized fun demarrer(ctx: Context): Boolean {
        if (actif && serveur?.isClosed == false) return true // idempotent
        actif = false
        try { serveur?.close() } catch (e: Throwable) { }
        serveur = null
        var derniere: Throwable? = null
        for (essai in 1..5) {
            try {
                assurerCa(ctx)
                val srv = ServerSocket()
                srv.reuseAddress = true
                srv.bind(java.net.InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT), 50)
                serveur = srv; actif = true
                break
            } catch (e: Throwable) {
                derniere = e
                CaptureVpnService.logDiag("⚠️ Proxy essai $essai/5 : ${e.javaClass.simpleName} ${e.message ?: ""}")
                if (essai < 5) try { Thread.sleep(300L * essai) } catch (i: InterruptedException) { }
            }
        }
        if (!actif) {
            statut = "❌ Proxy impossible à démarrer : ${derniere?.javaClass?.simpleName} ${derniere?.message ?: ""} (voir journal diagnostic, copiable)"
            CaptureVpnService.logDiag("❌ Proxy NON démarré : " +
                (derniere?.stackTraceToString()?.lines()?.take(6)?.joinToString(" | ") ?: "?"))
            return false
        }
        prefs(ctx).edit().putBoolean("proxy_voulu", true).apply()
        statut = "Proxy HTTPS actif : 127.0.0.1:$PORT"
        CaptureVpnService.logDiag("▶ Proxy HTTPS démarré 127.0.0.1:$PORT")
        val purges = CaptureVpnService.purgerTlsChiffres()
        if (purges > 0) CaptureVpnService.logDiag("🧹 $purges entrée(s) TLS chiffrée(s) masquée(s), déchiffrées gardées")
        val srvActif = serveur!!
        thread(name = "colanet-mitm") {
            while (actif) {
                val client = try { srvActif.accept() } catch (e: Throwable) {
                    if (actif) CaptureVpnService.logDiag("⚠️ Proxy accept : ${e.javaClass.simpleName} ${e.message ?: ""}")
                    break
                }
                try {
                    thread(name = "colanet-mitm-client") {
                        try { traiter(ctx, client) } catch (e: Throwable) {
                            CaptureVpnService.logDiag("⚠️ Proxy client : ${e.javaClass.simpleName} ${e.message ?: ""}")
                            try { client.close() } catch (i: Throwable) { }
                        }
                    }
                } catch (e: Throwable) { // trop de threads, etc.
                    CaptureVpnService.logDiag("⚠️ Proxy thread refusé : ${e.javaClass.simpleName}")
                    try { client.close() } catch (i: Throwable) { }
                }
            }
        }
        return true
    }

    @Synchronized fun arreter(ctx: Context? = null) {
        actif = false
        ctx?.let { prefs(it).edit().putBoolean("proxy_voulu", false).apply() }
        CaptureVpnService.logDiag("⏹ Proxy HTTPS arrêté")
        try { serveur?.close() } catch (e: Exception) { }
        serveur = null
        if (!statut.startsWith("Proxy arrêté et")) statut = "Proxy HTTPS arrêté"
    }

    private fun contexteFeuille(ctx: Context, hote: String): SSLContext =
        feuilles.getOrPut(hote.lowercase()) {
            assurerCa(ctx)
            // Feuille EC : génération quasi instantanée (RSA 2048 par hôte
            // faisait attendre/timeout le jeu sur BlueStacks).
            val paire = KeyPairGenerator.getInstance("EC").apply {
                initialize(java.security.spec.ECGenParameterSpec("secp256r1")) }.generateKeyPair()
            val der = fabriquerCertificat(hote, "ColaNet CA locale", paire.public, caKey!!, false, hote)
            val feuille = CertificateFactory.getInstance("X.509")
                .generateCertificate(ByteArrayInputStream(der)) as X509Certificate
            val ks = KeyStore.getInstance("PKCS12").apply { load(null, null) }
            ks.setKeyEntry("feuille", paire.private, "colanet".toCharArray(),
                arrayOf(feuille, caCert!!))
            val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
            kmf.init(ks, "colanet".toCharArray())
            SSLContext.getInstance("TLS").apply { init(kmf.keyManagers, null, SecureRandom()) }
        }

    private fun lireLigne(inp: InputStream): String? {
        val out = ByteArrayOutputStream(); var precedent = -1
        while (true) {
            val b = inp.read(); if (b < 0) return if (out.size() == 0) null else out.toString("UTF-8")
            if (precedent == '\r'.code && b == '\n'.code) {
                val bytes = out.toByteArray(); return String(bytes, 0, bytes.size - 1, Charsets.UTF_8)
            }
            out.write(b); precedent = b
            if (out.size() > 65536) throw IOException("Ligne trop longue")
        }
    }

    private fun lireEntetes(inp: InputStream): Pair<String, MutableList<Pair<String, String>>> {
        val premiere = lireLigne(inp) ?: throw IOException("Connexion fermée")
        val entetes = mutableListOf<Pair<String, String>>()
        while (true) {
            val ligne = lireLigne(inp) ?: break
            if (ligne.isEmpty()) break
            val i = ligne.indexOf(':')
            if (i > 0) entetes.add(ligne.substring(0, i).trim() to ligne.substring(i + 1).trim())
        }
        return premiere to entetes
    }

    private fun entete(entetes: List<Pair<String, String>>, nom: String) =
        entetes.firstOrNull { it.first.equals(nom, true) }?.second

    private fun lireCorps(inp: InputStream, entetes: List<Pair<String, String>>,
                          methode: String = ""): ByteArray {
        if (methode.equals("HEAD", true)) return ByteArray(0)
        if (entete(entetes, "Transfer-Encoding")?.contains("chunked", true) == true) {
            val out = ByteArrayOutputStream()
            while (true) {
                val taille = (lireLigne(inp) ?: break).substringBefore(';').trim().toIntOrNull(16) ?: break
                if (taille == 0) { while (!(lireLigne(inp).isNullOrEmpty())) { }; break }
                var reste = taille; val buf = ByteArray(8192)
                while (reste > 0) {
                    val n = inp.read(buf, 0, minOf(buf.size, reste)); if (n < 0) break
                    out.write(buf, 0, n); reste -= n
                }
                lireLigne(inp)
                if (out.size() > 8_000_000) break
            }
            return out.toByteArray()
        }
        val longueur = entete(entetes, "Content-Length")?.toIntOrNull() ?: 0
        if (longueur <= 0) return ByteArray(0)
        val out = ByteArrayOutputStream(); var reste = minOf(longueur, 8_000_000)
        val buf = ByteArray(8192)
        while (reste > 0) {
            val n = inp.read(buf, 0, minOf(buf.size, reste)); if (n < 0) break
            out.write(buf, 0, n); reste -= n
        }
        // Consommer le surplus éventuel sans le garder
        var surplus = longueur - out.size()
        while (surplus > 0) { val n = inp.read(buf, 0, minOf(buf.size, surplus)); if (n < 0) break; surplus -= n }
        return out.toByteArray()
    }

    private fun joli(corps: ByteArray, entetes: List<Pair<String, String>>): Pair<String, Boolean> {
        var octets = corps
        if (entete(entetes, "Content-Encoding")?.contains("gzip", true) == true) {
            try { octets = java.util.zip.GZIPInputStream(ByteArrayInputStream(corps)).readBytes() }
            catch (e: Exception) { }
        }
        val texte = String(octets, Charsets.UTF_8)
        val t = texte.trim()
        if (t.startsWith("{") || t.startsWith("[")) {
            try {
                return (if (t.startsWith("{")) org.json.JSONObject(t).toString(2)
                        else org.json.JSONArray(t).toString(2)) to true
            } catch (e: Exception) { }
        }
        return texte.take(30000) to false
    }

    private fun traiter(ctx: Context, clientBrut: Socket) {
        var client: Socket = clientBrut
        try {
            client.soTimeout = 30000
            val inpBrut = BufferedInputStream(client.getInputStream())
            val (premiere, entetesProxy) = lireEntetes(inpBrut)
            val morceaux = premiere.split(" ")
            if (morceaux.size < 2) return
            val methode = morceaux[0].uppercase()
            var hote: String; var port: Int; var https = false
            val inp: InputStream; val out: OutputStream
            if (methode == "CONNECT") {
                https = true
                val cible = morceaux[1]
                hote = cible.substringBeforeLast(":").trim('[', ']')
                port = cible.substringAfterLast(":", "443").toIntOrNull() ?: 443
                client.getOutputStream().apply {
                    write("HTTP/1.1 200 Connection Established\r\nProxy-Agent: ColaNet\r\n\r\n".toByteArray())
                    flush()
                }
                connexions++
                CaptureVpnService.logDiag("🔌 CONNECT $hote:$port reçu par le proxy (n°$connexions)")
                val ssl = contexteFeuille(ctx, hote).socketFactory
                    .createSocket(client, hote, port, true) as SSLSocket
                ssl.useClientMode = false
                ssl.sslParameters = ssl.sslParameters.apply {
                    applicationProtocols = arrayOf("http/1.1") }
                ssl.startHandshake()
                CaptureVpnService.logDiag("🤝 TLS OK avec le jeu pour $hote (certificat accepté)")
                client = ssl; inp = BufferedInputStream(ssl.inputStream); out = ssl.outputStream
            } else {
                val url = morceaux[1]
                val uri = try { java.net.URI(url) } catch (e: Exception) { null }
                hote = uri?.host ?: entete(entetesProxy, "Host")?.substringBefore(":") ?: return
                port = if (uri != null && uri.port > 0) uri.port else 80
                inp = inpBrut; out = client.getOutputStream()
                relayer(ctx, methode, hote, port, false,
                    (uri?.rawPath?.ifEmpty { "/" } ?: "/") +
                        (uri?.rawQuery?.let { "?$it" } ?: ""),
                    entetesProxy, lireCorps(inp, entetesProxy, methode), out)
                return
            }
            // Plusieurs requêtes possibles sur la même connexion TLS
            while (actif) {
                val (ligne, entetes) = try { lireEntetes(inp) } catch (e: Exception) { break }
                val m = ligne.split(" "); if (m.size < 2) break
                val corps = lireCorps(inp, entetes, m[0])
                if (!relayer(ctx, m[0].uppercase(), hote, port, https, m[1], entetes, corps, out)) break
                if (entete(entetes, "Connection")?.contains("close", true) == true) break
            }
        } catch (e: Throwable) {
            erreursTls++
            statut = "Proxy : connexion fermée ou refusée (${e.javaClass.simpleName}). " +
                "Si le jeu refuse, c'est peut-être le certificate pinning."
            CaptureVpnService.logDiag("❌ Proxy TLS/CONNECT : ${e.javaClass.simpleName} ${e.message ?: ""} (pinning ou certificat non accepté ?)")
        } finally {
            try { client.close() } catch (e: Exception) { }
            try { clientBrut.close() } catch (e: Exception) { }
        }
    }

    private fun relayer(ctx: Context, methode: String, hote: String, port: Int,
                        https: Boolean, chemin: String,
                        entetes: List<Pair<String, String>>, corps: ByteArray,
                        sortieClient: OutputStream): Boolean {
        val entree = CaptureVpnService.Companion.ApiEntree(
            ++CaptureVpnService.apiCompteur, System.currentTimeMillis(),
            if (https) "HTTPS" else "HTTP", methode, hote, chemin,
            "⏳ en cours", "", "", false)
        CaptureVpnService.ajouterApi(entree)
        var amont: Socket? = null
        try {
            amont = if (https) {
                val f = SSLSocketFactory.getDefault() as SSLSocketFactory
                (f.createSocket(hote, port) as SSLSocket).apply {
                    sslParameters = sslParameters.apply {
                        serverNames = listOf(SNIHostName(hote))
                        endpointIdentificationAlgorithm = "HTTPS"
                        applicationProtocols = arrayOf("http/1.1")
                    }
                    startHandshake()
                }
            } else Socket(hote, port)
            amont.soTimeout = 30000
            requetes++
            CaptureVpnService.logDiag("📨 $methode https://$hote$chemin (requête n°$requetes)")
            val outAmont = amont.getOutputStream()
            val requete = StringBuilder("$methode $chemin HTTP/1.1\r\n")
            var aHote = false
            for ((nom, valeur) in entetes) {
                if (nom.equals("Proxy-Connection", true) || nom.equals("Connection", true) ||
                    nom.equals("Content-Length", true) || nom.equals("Transfer-Encoding", true)) continue
                if (nom.equals("Host", true)) aHote = true
                requete.append("$nom: $valeur\r\n")
            }
            if (!aHote) requete.append("Host: $hote\r\n")
            requete.append("Content-Length: ${corps.size}\r\nConnection: close\r\n\r\n")
            outAmont.write(requete.toString().toByteArray(Charsets.UTF_8)); outAmont.write(corps); outAmont.flush()
            val (jReq, jsonReq) = joli(corps, entetes)
            entree.requete = requete.toString() + jReq

            val inpAmont = BufferedInputStream(amont.getInputStream())
            val (ligneStatut, entetesRep) = lireEntetes(inpAmont)
            val corpsRep = lireCorps(inpAmont, entetesRep, methode)
            val reponse = StringBuilder("$ligneStatut\r\n")
            for ((nom, valeur) in entetesRep) {
                if (nom.equals("Transfer-Encoding", true) || nom.equals("Content-Length", true) ||
                    nom.equals("Connection", true)) continue
                reponse.append("$nom: $valeur\r\n")
            }
            reponse.append("Content-Length: ${corpsRep.size}\r\nConnection: close\r\n\r\n")
            sortieClient.write(reponse.toString().toByteArray(Charsets.UTF_8))
            sortieClient.write(corpsRep); sortieClient.flush()
            val (jRep, jsonRep) = joli(corpsRep, entetesRep)
            entree.statut = ligneStatut.substringAfter(" ").trim()
            entree.reponse = reponse.toString() + jRep
            // ApiEntree.json est val : on recrée l'entrée si JSON détecté
            if (jsonReq || jsonRep) {
                synchronized(CaptureVpnService.apiEntrees) {
                    val i = CaptureVpnService.apiEntrees.indexOf(entree)
                    if (i >= 0) CaptureVpnService.apiEntrees[i] = entree.copy(json = true)
                }
            }
            return false // Connection: close côté amont
        } catch (e: Exception) {
            entree.statut = "❌ ${e.javaClass.simpleName} : ${e.message ?: ""}"
            try {
                sortieClient.write(("HTTP/1.1 502 Bad Gateway\r\nContent-Length: 0\r\n" +
                    "Connection: close\r\n\r\n").toByteArray()); sortieClient.flush()
            } catch (ignored: Exception) { }
            return false
        } finally {
            try { amont?.close() } catch (e: Exception) { }
        }
    }

    // ---------- Fabrication X.509 (DER) sans dépendance externe ----------
    private fun longueurDer(n: Int): ByteArray = when {
        n < 128 -> byteArrayOf(n.toByte())
        n < 256 -> byteArrayOf(0x81.toByte(), n.toByte())
        else -> byteArrayOf(0x82.toByte(), (n shr 8).toByte(), n.toByte())
    }
    private fun tlv(tag: Int, contenu: ByteArray) =
        byteArrayOf(tag.toByte()) + longueurDer(contenu.size) + contenu
    private fun seq(vararg parties: ByteArray) = tlv(0x30, parties.fold(ByteArray(0)) { a, b -> a + b })
    private fun setOf(vararg parties: ByteArray) = tlv(0x31, parties.fold(ByteArray(0)) { a, b -> a + b })
    private fun oid(vararg nombres: Int): ByteArray {
        val out = ByteArrayOutputStream(); out.write(nombres[0] * 40 + nombres[1])
        for (n in nombres.drop(2)) {
            val pile = mutableListOf(n and 0x7f); var v = n shr 7
            while (v > 0) { pile.add(0, (v and 0x7f) or 0x80); v = v shr 7 }
            pile.forEach { out.write(it) }
        }
        return tlv(0x06, out.toByteArray())
    }
    private fun entier(v: BigInteger): ByteArray {
        var b = v.toByteArray(); if (b.isEmpty()) b = byteArrayOf(0)
        return tlv(0x02, b)
    }
    private fun chaineUtf8(s: String) = tlv(0x0c, s.toByteArray(Charsets.UTF_8))
    private fun nom(cn: String) = seq(setOf(seq(oid(2, 5, 4, 3), chaineUtf8(cn))))
    private fun tempsUtc(date: Date): ByteArray {
        val f = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC") }
        return tlv(0x17, f.format(date).toByteArray(Charsets.US_ASCII))
    }
    private fun extension(oidExt: ByteArray, critique: Boolean, valeurDer: ByteArray): ByteArray =
        if (critique) seq(oidExt, tlv(0x01, byteArrayOf(0xff.toByte())), tlv(0x04, valeurDer))
        else seq(oidExt, tlv(0x04, valeurDer))

    private fun fabriquerCertificat(sujet: String, emetteur: String, clePublique: PublicKey,
                                    cleSignature: PrivateKey, ca: Boolean, hote: String?): ByteArray {
        val maintenant = System.currentTimeMillis()
        val debut = Date(maintenant - 86400000L)
        val fin = Date(maintenant + if (ca) 10L * 365 * 86400000 else 825L * 86400000)
        val algo = seq(oid(1, 2, 840, 113549, 1, 1, 11), tlv(0x05, ByteArray(0)))
        val extensions = mutableListOf<ByteArray>()
        // BasicConstraints
        extensions.add(extension(oid(2, 5, 29, 19), true,
            if (ca) seq(tlv(0x01, byteArrayOf(0xff.toByte()))) else seq()))
        // KeyUsage : CA = certSign+cRLSign (0x06), feuille = digitalSignature+keyEncipherment (0xa0)
        extensions.add(extension(oid(2, 5, 29, 15), true,
            tlv(0x03, byteArrayOf(1, if (ca) 0x06 else 0xa0.toByte()))))
        if (!ca && hote != null) {
            // ExtendedKeyUsage serverAuth
            extensions.add(extension(oid(2, 5, 29, 37), false, seq(oid(1, 3, 6, 1, 5, 5, 7, 3, 1))))
            // SubjectAltName
            val ip = hote.split(".").map { it.toIntOrNull() }
            val san = if (ip.size == 4 && ip.all { it != null && it in 0..255 })
                tlv(0x87, ip.map { it!!.toByte() }.toByteArray())
            else tlv(0x82, hote.toByteArray(Charsets.US_ASCII))
            extensions.add(extension(oid(2, 5, 29, 17), false, seq(san)))
        }
        val tbs = seq(
            tlv(0xa0, entier(BigInteger.valueOf(2))),
            entier(BigInteger(63, SecureRandom()).abs().add(BigInteger.ONE)),
            algo, nom(emetteur),
            seq(tempsUtc(debut), tempsUtc(fin)),
            nom(sujet), clePublique.encoded,
            tlv(0xa3, seq(*extensions.toTypedArray()))
        )
        val signature = Signature.getInstance("SHA256withRSA").apply {
            initSign(cleSignature); update(tbs) }.sign()
        return seq(tbs, algo, tlv(0x03, byteArrayOf(0) + signature))
    }
}
