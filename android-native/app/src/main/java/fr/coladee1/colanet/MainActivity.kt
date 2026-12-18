package fr.coladee1.colanet

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.wifi.WifiManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.BufferedInputStream
import java.net.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.*
import kotlin.concurrent.thread
import kotlin.math.*

data class Appareil(val ip: String, val nom: String, val ports: List<Int>) {
    val risque: Int get() = ports.maxOfOrNull { MainActivity.PENALITES[it] ?: 0 } ?: 0
    val niveau: String get() = when {
        risque >= 15 -> "CRITIQUE"; risque >= 8 -> "ÉLEVÉ"
        risque >= 3 -> "MOYEN"; else -> "FAIBLE"
    }
}

class CarteVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val fond = GradientDrawable().apply {
            setColor(Color.parseColor("#101014")); cornerRadius = 48f
            setStroke(2, Color.parseColor("#33ffffff"))
        }
        fond.setBounds(0, 0, width, height); fond.draw(canvas)
        val appareils = activite.appareils
        if (appareils.isEmpty()) {
            pinceau.color = Color.parseColor("#8f9ac7"); pinceau.textSize = 42f
            pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText("Lance une analyse pour voir ta carte", width / 2f, height / 2f, pinceau)
            return
        }
        val cx = width / 2f; val cy = height / 2f
        val passerelle = appareils.firstOrNull { it.ip.endsWith(".1") } ?: appareils[0]
        val autres = appareils.filter { it !== passerelle }
        val rx = max(120f, width / 2f - 110f); val ry = max(120f, height / 2f - 110f)
        val positions = autres.mapIndexed { i, _ ->
            val angle = 2 * PI * i / max(1, autres.size) - PI / 2
            val anneau = if (i % 2 == 0) 0.58 else 0.95
            (cx + rx * anneau * cos(angle)).toFloat() to (cy + ry * anneau * sin(angle)).toFloat()
        }
        val accent = Color.parseColor(activite.accent())
        pinceau.style = Paint.Style.STROKE; pinceau.strokeWidth = 3f
        pinceau.color = Color.argb(90, Color.red(accent), Color.green(accent), Color.blue(accent))
        positions.forEach { (x, y) -> canvas.drawLine(cx, cy, x, y, pinceau) }
        pinceau.style = Paint.Style.FILL
        autres.forEachIndexed { i, app ->
            val (x, y) = positions[i]
            val inconnu = app.ip !in activite.connus
            pinceau.color = Color.parseColor(when {
                inconnu -> "#ff8a1e"; app.risque >= 15 -> "#ff2d3f"
                app.risque >= 8 -> "#ff8a1e"; app.risque >= 3 -> "#ffd21e"
                else -> "#2ee66b"
            })
            canvas.drawCircle(x, y, 44f, pinceau)
            pinceau.color = Color.argb(140, 255, 255, 255)
            canvas.drawOval(x - 28f, y - 34f, x + 2f, y - 12f, pinceau)
            pinceau.color = Color.WHITE; pinceau.textSize = 30f; pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText(app.nom.ifEmpty { app.ip }, x, y + 82f, pinceau)
            pinceau.color = Color.parseColor("#c9c9d1"); pinceau.textSize = 26f
            canvas.drawText(app.ip, x, y + 116f, pinceau)
        }
        pinceau.color = accent; canvas.drawCircle(cx, cy, 64f, pinceau)
        pinceau.color = Color.argb(140, 255, 255, 255)
        canvas.drawOval(cx - 40f, cy - 50f, cx + 4f, cy - 18f, pinceau)
        pinceau.color = Color.WHITE; pinceau.textSize = 32f; pinceau.textAlign = Paint.Align.CENTER
        canvas.drawText("Passerelle", cx, cy + 108f, pinceau)
        pinceau.color = Color.parseColor("#c9c9d1"); pinceau.textSize = 27f
        canvas.drawText(passerelle.ip, cx, cy + 142f, pinceau)
    }
}

class MainActivity : Activity() {
    companion object {
        val PORTS = linkedMapOf(
            21 to "FTP", 22 to "SSH", 23 to "Telnet", 53 to "DNS", 80 to "HTTP",
            139 to "NetBIOS", 443 to "HTTPS", 445 to "SMB", 554 to "RTSP caméra",
            631 to "Imprimante", 1883 to "MQTT", 3306 to "MySQL", 3389 to "Bureau distant",
            5000 to "NAS / UPnP", 5900 to "VNC", 8000 to "Web", 8080 to "Web alt",
            8123 to "Home Assistant", 8443 to "HTTPS alt", 9100 to "Imprimante", 32400 to "Plex"
        )
        val PENALITES = mapOf(23 to 15, 21 to 8, 445 to 8, 3306 to 8, 3389 to 8,
            139 to 3, 554 to 3, 1883 to 3, 5900 to 3)
    }

    private val accents = listOf("#ff2d3f", "#2f7bff", "#2ee66b", "#b04dff",
        "#ff8a1e", "#ff4da6", "#ffd21e", "#1ee6ff")
    private val nomsThemes = listOf("Rouge", "Bleu", "Vert", "Violet", "Orange", "Rose", "Jaune", "Cyan")
    private var accentIndex = 0
    var appareils: List<Appareil> = emptyList()
    var connus: Set<String> = emptySet()
    private var scoreActuel = -1
    private var raisonsScore: List<String> = emptyList()
    private var page = "dashboard"
    private lateinit var contenu: LinearLayout
    private lateinit var nav: LinearLayout
    private lateinit var statut: TextView
    private lateinit var bandeauIp: TextView
    private var ipPublique = "résolution…"
    private var debitTexte = ""
    private var cibleTexte = ""

    fun accent() = accents[accentIndex]
    private fun prefs() = getSharedPreferences("colanet", MODE_PRIVATE)

    private fun verre(couleur: String = "#16161a", rayon: Float = 44f): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(couleur)); cornerRadius = rayon
            setStroke(2, Color.parseColor("#2effffff"))
        }

    private fun texte(t: String, taille: Float = 16f, couleur: String = "#ffffff",
                      gras: Boolean = false): TextView = TextView(this).apply {
        text = t; textSize = taille; setTextColor(Color.parseColor(couleur))
        if (gras) typeface = Typeface.DEFAULT_BOLD
    }

    private fun bouton(t: String, action: () -> Unit): Button = Button(this).apply {
        text = t; textSize = 16f; setTextColor(Color.WHITE); isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable().apply {
            setColor(Color.parseColor(accent())); cornerRadius = 999f
            setStroke(2, Color.parseColor("#55ffffff"))
        }
        setOnClickListener { action() }
    }

    private fun carte(titre: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = verre()
            setPadding(36, 30, 36, 30)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 24 }
        }
        c.addView(texte(titre, 15f, accent(), true))
        return c
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentIndex = prefs().getInt("theme", 0).coerceIn(0, accents.size - 1)
        connus = prefs().getStringSet("connus", emptySet()) ?: emptySet()
        cibleTexte = reseauLocal()
        val racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0a0a0c"))
            setPadding(32, 28, 32, 0)
        }
        val entete = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        entete.addView(texte("🥤 ColaNet", 29f, "#ffffff", true).apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        entete.addView(texte("v1.0.2", 15f, "#8f9ac7"))
        racine.addView(entete)
        bandeauIp = texte("🌍 IP publique : $ipPublique", 15f, "#c9c9d1").apply {
            background = verre("#101014", 999f); setPadding(30, 18, 30, 18)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
            setOnClickListener { resoudreIpPublique() }
        }
        racine.addView(bandeauIp)
        statut = texte("Prêt. Ton réseau local uniquement.", 15f, "#c9c9d1").apply {
            setPadding(6, 20, 6, 4)
        }
        racine.addView(statut)
        contenu = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        racine.addView(ScrollView(this).apply {
            addView(contenu)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 12 }
        })
        nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(0, 14, 0, 22)
        }
        racine.addView(nav)
        setContentView(racine)
        resoudreIpPublique()
        afficher()
    }

    private fun afficher() {
        contenu.removeAllViews(); nav.removeAllViews()
        val pages = listOf("dashboard" to "🏠 Accueil", "appareils" to "📱 Appareils",
            "carte" to "🫧 Carte", "securite" to "🛡 Sécurité", "plus" to "🎨 Plus")
        pages.forEach { (cle, libelle) ->
            nav.addView(Button(this).apply {
                text = libelle; textSize = 12f; isAllCaps = false
                setTextColor(if (cle == page) Color.WHITE else Color.parseColor("#c9c9d1"))
                background = if (cle == page) GradientDrawable().apply {
                    setColor(Color.parseColor(accent())); cornerRadius = 999f
                } else verre("#101014", 999f)
                setOnClickListener { page = cle; afficher() }
                layoutParams = LinearLayout.LayoutParams(0, 118, 1f).apply {
                    leftMargin = 5; rightMargin = 5
                }
            })
        }
        when (page) {
            "dashboard" -> pageDashboard(); "appareils" -> pageAppareils()
            "carte" -> pageCarte(); "securite" -> pageSecurite(); else -> pagePlus()
        }
    }

    private fun champCible(): EditText = EditText(this).apply {
        setText(cibleTexte); textSize = 17f; setTextColor(Color.WHITE)
        background = verre("#1f1f24", 32f); setPadding(30, 24, 30, 24)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20 }
    }

    private fun pageDashboard() {
        val c1 = carte("🔍 ANALYSE DU RÉSEAU")
        val champ = champCible(); c1.addView(champ)
        val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ligne.addView(bouton("Lancer l'analyse") {
            cibleTexte = champ.text.toString().trim(); scanner()
        }, LinearLayout.LayoutParams(0, 145, 1f).apply { rightMargin = 16 })
        ligne.addView(bouton("⚡ Débit") { debit() }, LinearLayout.LayoutParams(0, 145, 1f))
        c1.addView(ligne)
        if (debitTexte.isNotEmpty()) c1.addView(texte(debitTexte, 16f, "#c9c9d1").apply {
            setPadding(0, 20, 0, 0)
        })
        contenu.addView(c1)
        val c2 = carte("🛡 SCORE DE SÉCURITÉ")
        if (scoreActuel < 0) {
            c2.addView(texte("Lance une analyse pour voir ton score.", 17f, "#c9c9d1").apply {
                setPadding(0, 16, 0, 0)
            })
        } else {
            c2.addView(texte("$scoreActuel/100", 46f,
                when { scoreActuel >= 80 -> "#2ee66b"; scoreActuel >= 50 -> "#ffd21e"; else -> "#ff2d3f" },
                true).apply { setPadding(0, 10, 0, 0) })
            c2.addView(texte(if (raisonsScore.isEmpty()) "Rien à signaler, beau réseau 🎉"
                else raisonsScore.joinToString("\n"), 15f, "#c9c9d1").apply {
                setPadding(0, 12, 0, 0)
            })
        }
        contenu.addView(c2)
        val c3 = carte("📊 RÉSUMÉ")
        c3.addView(texte(
            "Appareils trouvés : ${appareils.size}\n" +
            "Ports ouverts : ${appareils.sumOf { it.ports.size }}\n" +
            "Appareils inconnus : ${appareils.count { it.ip !in connus }}\n" +
            "Thème : ${nomsThemes[accentIndex]} Noir Blanc",
            17f, "#ffffff").apply { setPadding(0, 16, 0, 0) })
        contenu.addView(c3)
    }

    private fun pageAppareils() {
        if (appareils.isEmpty()) {
            val c = carte("📱 APPAREILS")
            c.addView(texte("Aucun appareil pour l'instant.\nLance une analyse depuis l'accueil.",
                17f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
            c.addView(bouton("Lancer l'analyse") { scanner() }, LinearLayout.LayoutParams(-1, 145))
            contenu.addView(c); return
        }
        appareils.forEach { app ->
            val c = carte(if (app.ip in connus) "✅ CONNU" else "⚠ INCONNU")
            c.addView(texte(app.nom.ifEmpty { app.ip }, 21f, "#ffffff", true).apply {
                setPadding(0, 12, 0, 0)
            })
            c.addView(texte(app.ip, 16f, "#c9c9d1"))
            val coul = when (app.niveau) {
                "CRITIQUE" -> "#ff2d3f"; "ÉLEVÉ" -> "#ff8a1e"
                "MOYEN" -> "#ffd21e"; else -> "#2ee66b"
            }
            c.addView(texte("Risque : ${app.niveau}", 16f, coul, true).apply {
                setPadding(0, 14, 0, 0)
            })
            c.addView(texte(app.ports.joinToString("\n") { "• $it ${PORTS[it]}" },
                15f, "#c9c9d1").apply { setPadding(0, 10, 0, 0) })
            contenu.addView(c)
        }
    }

    private fun pageCarte() {
        val c = carte("🫧 CARTE RÉSEAU EN DIRECT")
        c.addView(CarteVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 1150).apply { topMargin = 20 }
        })
        c.addView(texte("🟠 inconnu · 🔴 critique · 🟡 moyen · 🟢 faible",
            14f, "#c9c9d1").apply { setPadding(0, 18, 0, 0) })
        contenu.addView(c)
    }

    private fun pageSecurite() {
        val c = carte("🛡 SÉCURITÉ DU RÉSEAU")
        if (appareils.isEmpty()) {
            c.addView(texte("Lance une analyse pour vérifier ton réseau.",
                17f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
            c.addView(bouton("Lancer l'analyse") { scanner() }, LinearLayout.LayoutParams(-1, 145))
            contenu.addView(c); return
        }
        val lignes = mutableListOf<Pair<String, String>>()
        val telnet = appareils.filter { 23 in it.ports }
        lignes.add((if (telnet.isEmpty()) "✅" else "⛔") to
            if (telnet.isEmpty()) "Aucun Telnet exposé"
            else "Telnet ouvert sur ${telnet.joinToString { it.ip }} — à fermer")
        val smb = appareils.filter { 445 in it.ports }
        lignes.add((if (smb.isEmpty()) "✅" else "⚠") to
            if (smb.isEmpty()) "Aucun partage SMB détecté"
            else "SMB ouvert sur ${smb.size} appareil(s)")
        val vnc = appareils.filter { 5900 in it.ports }
        lignes.add("ℹ" to if (vnc.isEmpty()) "Aucun bureau VNC détecté"
            else "VNC sur ${vnc.joinToString { it.ip }} — mot de passe fort conseillé")
        val inconnus = appareils.filter { it.ip !in connus }
        lignes.add((if (inconnus.isEmpty()) "✅" else "⚠") to
            if (inconnus.isEmpty()) "Tous les appareils sont connus"
            else "${inconnus.size} appareil(s) inconnu(s) : ${inconnus.joinToString { it.ip }}")
        lignes.add("ℹ" to "Score actuel : $scoreActuel/100")
        lignes.forEach { (icone, t) ->
            c.addView(texte("$icone  $t", 16f, "#ffffff").apply { setPadding(0, 18, 0, 0) })
        }
        contenu.addView(c)
        val c2 = carte("🔑 CONSEILS")
        c2.addView(texte(
            "• Change les mots de passe par défaut de ta box et tes caméras\n" +
            "• Désactive l'UPnP sur ta box si tu ne t'en sers pas\n" +
            "• Mets à jour tes appareils régulièrement\n" +
            "• Vérifie tout appareil inconnu sur ton Wi-Fi",
            16f, "#c9c9d1").apply { setPadding(0, 16, 0, 0) })
        contenu.addView(c2)
    }

    private fun pagePlus() {
        val c = carte("🎨 THÈMES NOIR BLANC")
        c.addView(texte("Thème actuel : ${nomsThemes[accentIndex]}", 17f, "#ffffff").apply {
            setPadding(0, 16, 0, 20)
        })
        var ligne: LinearLayout? = null
        nomsThemes.forEachIndexed { i, nom ->
            if (i % 4 == 0) {
                ligne = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 }
                }
                c.addView(ligne)
            }
            ligne!!.addView(Button(this).apply {
                text = "●"; textSize = 26f; setTextColor(Color.parseColor(accents[i]))
                background = verre(if (i == accentIndex) "#2c2c33" else "#101014", 999f)
                contentDescription = nom
                setOnClickListener {
                    accentIndex = i; prefs().edit().putInt("theme", i).apply()
                    statut.text = "Thème ${nomsThemes[i]} Noir Blanc 🎨"; afficher()
                }
                layoutParams = LinearLayout.LayoutParams(0, 130, 1f).apply {
                    leftMargin = 6; rightMargin = 6
                }
            })
        }
        contenu.addView(c)
        val c2 = carte("📶 WI-FI")
        c2.addView(texte(infoWifi(), 16f, "#c9c9d1").apply { setPadding(0, 16, 0, 0) })
        contenu.addView(c2)
        val c3 = carte("⏰ WAKE-ON-LAN")
        val champMac = EditText(this).apply {
            hint = "Adresse MAC, ex. AA:BB:CC:DD:EE:FF"; textSize = 16f
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = verre("#1f1f24", 32f); setPadding(30, 24, 30, 24)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20; bottomMargin = 20 }
        }
        c3.addView(champMac)
        c3.addView(bouton("Réveiller l'appareil") { wol(champMac.text.toString()) },
            LinearLayout.LayoutParams(-1, 145))
        contenu.addView(c3)
        val c4 = carte("ℹ À PROPOS")
        c4.addView(texte(
            "ColaNet Android 1.0.2 — inventaire et audit de ton réseau local.\n" +
            "Usage défensif : n'analyse que tes propres équipements, ou avec autorisation.",
            15f, "#c9c9d1").apply { setPadding(0, 16, 0, 0) })
        contenu.addView(c4)
    }

    private fun infoWifi(): String {
        return try {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION") val info = wifi.connectionInfo
            val ssid = info.ssid?.trim('"') ?: "?"
            val signal = WifiManager.calculateSignalLevel(info.rssi, 5)
            "Réseau : $ssid\nSignal : ${"▰".repeat(signal)}${"▱".repeat(5 - signal)} (${info.rssi} dBm)\n" +
            "Vitesse de liaison : ${info.linkSpeed} Mbit/s"
        } catch (e: Exception) { "Infos Wi-Fi indisponibles." }
    }

    private fun wol(mac: String) {
        val hexa = mac.replace(Regex("[^0-9a-fA-F]"), "")
        if (hexa.length != 12) { statut.text = "Adresse MAC invalide."; return }
        thread {
            val ok = try {
                val octets = hexa.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                val paquet = ByteArray(6) { 0xFF.toByte() } + ByteArray(16 * 6) { octets[it % 6] }
                DatagramSocket().use { s ->
                    s.broadcast = true
                    s.send(DatagramPacket(paquet, paquet.size,
                        InetAddress.getByName("255.255.255.255"), 9))
                }
                true
            } catch (e: Exception) { false }
            runOnUiThread { statut.text = if (ok) "Paquet de réveil envoyé ⏰" else "Échec de l'envoi." }
        }
    }

    private fun reseauLocal(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val ni = interfaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val adresses = ni.inetAddresses
                while (adresses.hasMoreElements()) {
                    val a = adresses.nextElement()
                    if (a is Inet4Address && a.isSiteLocalAddress)
                        return a.hostAddress!!.substringBeforeLast(".") + ".0/24"
                }
            }
        } catch (e: Exception) { }
        return "192.168.1.0/24"
    }

    private fun resoudreIpPublique() {
        ipPublique = "résolution…"
        if (::bandeauIp.isInitialized) bandeauIp.text = "🌍 IP publique : $ipPublique"
        thread {
            val services = listOf("https://api.ipify.org", "https://icanhazip.com",
                "https://checkip.amazonaws.com", "https://ifconfig.me/ip")
            var trouvee: String? = null
            val pool = Executors.newFixedThreadPool(services.size)
            val futurs = services.map { url ->
                pool.submit<String?> {
                    try {
                        val conn = URL(url).openConnection() as HttpURLConnection
                        conn.connectTimeout = 4000; conn.readTimeout = 4000
                        conn.inputStream.bufferedReader().readText().trim()
                            .takeIf { it.matches(Regex("[0-9.]+")) }
                    } catch (e: Exception) { null }
                }
            }
            for (f in futurs) {
                try { trouvee = f.get(5, TimeUnit.SECONDS) } catch (e: Exception) { }
                if (trouvee != null) break
            }
            pool.shutdownNow()
            runOnUiThread {
                ipPublique = trouvee ?: "indéterminée · touche pour réessayer"
                bandeauIp.text = "🌍 IP publique : $ipPublique"
            }
        }
    }

    private fun scanner() {
        val prefixe = cibleTexte.substringBefore("/").substringBeforeLast(".")
        if (prefixe.split(".").size != 3) {
            statut.text = "Réseau invalide, exemple 192.168.1.0/24"; return
        }
        statut.text = "Analyse de $cibleTexte…"
        thread {
            val pool = Executors.newFixedThreadPool(64)
            val trouves = ConcurrentLinkedQueue<Appareil>()
            val fait = java.util.concurrent.atomic.AtomicInteger(0)
            val taches = (1..254).map { h ->
                pool.submit {
                    val ip = "$prefixe.$h"
                    val ouverts = PORTS.keys.filter { port ->
                        try {
                            Socket().use { it.connect(InetSocketAddress(ip, port), 350) }
                            true
                        } catch (e: Exception) { false }
                    }
                    if (ouverts.isNotEmpty()) {
                        var nom = ""
                        try {
                            nom = InetAddress.getByName(ip).canonicalHostName
                            if (nom == ip) nom = ""
                        } catch (e: Exception) { }
                        trouves.add(Appareil(ip, nom, ouverts.sorted()))
                    }
                    val n = fait.incrementAndGet()
                    if (n % 32 == 0) runOnUiThread { statut.text = "Analyse… $n/254 adresses" }
                }
            }
            taches.forEach { it.get() }; pool.shutdown()
            val resultat = trouves.sortedBy { it.ip.substringAfterLast(".").toInt() }
            var points = 100; val raisons = mutableListOf<String>()
            resultat.forEach { app -> app.ports.forEach { p ->
                val penalite = PENALITES[p] ?: 0; points -= penalite
                if (penalite >= 8) raisons.add("-$penalite : ${app.ip} port $p (${PORTS[p]})")
            } }
            val premierScan = connus.isEmpty()
            val nouveaux = resultat.map { it.ip }.filter { it !in connus }
            runOnUiThread {
                appareils = resultat
                scoreActuel = points.coerceIn(0, 100)
                raisonsScore = raisons.take(5)
                statut.text = when {
                    nouveaux.isNotEmpty() && !premierScan ->
                        "🔔 Nouvel appareil : ${nouveaux.take(3).joinToString(", ")}"
                    else -> "${resultat.size} appareil(s) trouvé(s) · " +
                        SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())
                }
                connus = connus + resultat.map { it.ip }
                prefs().edit().putStringSet("connus", connus).apply()
                afficher()
            }
        }
    }

    private fun debit() {
        statut.text = "Test de débit en cours…"
        thread {
            var texte: String
            try {
                val debut = System.nanoTime()
                val conn = URL("https://speed.cloudflare.com/__down?bytes=10000000")
                    .openConnection() as HttpURLConnection
                conn.connectTimeout = 10000; conn.readTimeout = 30000
                var total = 0L
                BufferedInputStream(conn.inputStream).use { flux ->
                    val tampon = ByteArray(262144)
                    while (true) {
                        val n = flux.read(tampon); if (n < 0) break; total += n
                    }
                }
                val duree = max(0.01, (System.nanoTime() - debut) / 1e9)
                texte = "⚡ Descendant : ${"%.1f".format(total * 8 / duree / 1e6)} Mbit/s"
            } catch (e: Exception) { texte = "Test de débit impossible (connexion ?)." }
            runOnUiThread { debitTexte = texte; statut.text = texte; afficher() }
        }
    }
}
