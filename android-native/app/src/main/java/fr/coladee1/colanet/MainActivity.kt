package fr.coladee1.colanet

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import java.io.BufferedInputStream
import java.net.*
import java.util.concurrent.*
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val accents = listOf("#ff2d3f","#2f7bff","#2ee66b","#b04dff","#ff8a1e","#ff4da6","#ffd21e","#1ee6ff")
    private var accentIndex = 0
    private lateinit var statut: TextView
    private lateinit var score: TextView
    private lateinit var liste: LinearLayout
    private lateinit var cible: EditText
    private lateinit var boutons: MutableList<Button>

    private val ports = linkedMapOf(
        21 to ("FTP" to 8), 22 to ("SSH" to 0), 23 to ("Telnet" to 15),
        53 to ("DNS" to 0), 80 to ("HTTP" to 0), 139 to ("NetBIOS" to 3),
        443 to ("HTTPS" to 0), 445 to ("SMB" to 8), 554 to ("RTSP caméra" to 3),
        631 to ("Imprimante" to 0), 1883 to ("MQTT" to 3), 3306 to ("MySQL" to 8),
        3389 to ("Bureau distant" to 8), 5000 to ("NAS / UPnP" to 0),
        5900 to ("VNC" to 3), 8000 to ("Web" to 0), 8080 to ("Web alt" to 0),
        8123 to ("Home Assistant" to 0), 8443 to ("HTTPS alt" to 0),
        9100 to ("Imprimante" to 0), 32400 to ("Plex" to 0)
    )

    private fun fond(couleur: String, rayon: Float = 36f): GradientDrawable =
        GradientDrawable().apply { setColor(Color.parseColor(couleur)); cornerRadius = rayon }

    private fun bouton(texte: String, action: () -> Unit): Button {
        val b = Button(this).apply {
            text = texte; textSize = 16f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD; isAllCaps = false
            background = fond(accents[accentIndex])
            setOnClickListener { action() }
        }
        boutons.add(b); return b
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        boutons = mutableListOf()
        val racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(36, 36, 36, 36)
            setBackgroundColor(Color.parseColor("#0a0a0c"))
        }
        val entete = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        entete.addView(TextView(this).apply {
            text = "ColaNet  v1.0.1"; textSize = 28f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        entete.addView(bouton("Thème") {
            accentIndex = (accentIndex + 1) % accents.size
            boutons.forEach { it.background = fond(accents[accentIndex]) }
            statut.text = "Thème Noir Blanc, accent ${accents[accentIndex]}"
        })
        racine.addView(entete)

        cible = EditText(this).apply {
            setText(reseauLocal()); textSize = 17f; setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY); background = fond("#1f1f24", 28f)
            setPadding(30, 24, 30, 24)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 }
        }
        racine.addView(cible)

        val ligne = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
        }
        ligne.addView(bouton("Lancer l'analyse") { scanner() },
            LinearLayout.LayoutParams(0, 150, 1f).apply { rightMargin = 16 })
        ligne.addView(bouton("Test de débit") { debit() },
            LinearLayout.LayoutParams(0, 150, 1f))
        racine.addView(ligne)

        statut = TextView(this).apply {
            text = "Prêt. Ton réseau local uniquement."; textSize = 15f
            setTextColor(Color.parseColor("#c9c9d1")); setPadding(0, 24, 0, 8)
        }
        racine.addView(statut)
        score = TextView(this).apply { textSize = 16f; setTextColor(Color.WHITE) }
        racine.addView(score)

        liste = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        racine.addView(ScrollView(this).apply {
            addView(liste)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 20 }
        })
        setContentView(racine)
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
                    if (a is Inet4Address && a.isSiteLocalAddress) {
                        return a.hostAddress!!.substringBeforeLast(".") + ".0/24"
                    }
                }
            }
        } catch (e: Exception) { }
        return "192.168.1.0/24"
    }

    private fun scanner() {
        val texte = cible.text.toString().trim()
        val prefixe = texte.substringBefore("/").substringBeforeLast(".")
        if (prefixe.split(".").size != 3) { statut.text = "Réseau invalide, exemple 192.168.1.0/24"; return }
        statut.text = "Analyse de $texte…"
        score.text = ""; liste.removeAllViews()
        thread {
            val pool = Executors.newFixedThreadPool(64)
            val trouves = ConcurrentLinkedQueue<Pair<String, List<Int>>>()
            val fait = java.util.concurrent.atomic.AtomicInteger(0)
            val taches = (1..254).map { h ->
                pool.submit {
                    val ip = "$prefixe.$h"
                    val ouverts = ports.keys.filter { port ->
                        try { Socket().use { it.connect(InetSocketAddress(ip, port), 350) }; true }
                        catch (e: Exception) { false }
                    }
                    if (ouverts.isNotEmpty()) trouves.add(ip to ouverts)
                    val n = fait.incrementAndGet()
                    if (n % 32 == 0) runOnUiThread { statut.text = "Analyse… $n/254 adresses" }
                }
            }
            taches.forEach { it.get() }; pool.shutdown()
            val appareils = trouves.sortedBy { it.first.substringAfterLast(".").toInt() }
            var points = 100; val raisons = mutableListOf<String>()
            appareils.forEach { (ip, ouverts) -> ouverts.forEach { p ->
                val penalite = ports[p]!!.second; points -= penalite
                if (penalite >= 8) raisons.add("-$penalite : $ip port $p (${ports[p]!!.first})")
            } }
            points = points.coerceIn(0, 100)
            runOnUiThread {
                statut.text = "${appareils.size} appareil(s) trouvé(s)."
                score.text = "Score de sécurité : $points/100" +
                    if (raisons.isEmpty()) "\nRien à signaler, beau réseau."
                    else "\n" + raisons.take(4).joinToString("\n")
                appareils.forEach { (ip, ouverts) ->
                    liste.addView(TextView(this).apply {
                        text = "$ip\n" + ouverts.joinToString(", ") { "$it ${ports[it]!!.first}" }
                        textSize = 16f; setTextColor(Color.WHITE)
                        background = fond("#16161a", 32f); setPadding(30, 24, 30, 24)
                        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18 }
                    })
                }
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
                    while (true) { val n = flux.read(tampon); if (n < 0) break; total += n }
                }
                val duree = maxOf(0.01, (System.nanoTime() - debut) / 1e9)
                texte = "Descendant : ${"%.1f".format(total * 8 / duree / 1e6)} Mbit/s"
            } catch (e: Exception) { texte = "Test de débit impossible (connexion ?)." }
            runOnUiThread { statut.text = texte }
        }
    }
}
