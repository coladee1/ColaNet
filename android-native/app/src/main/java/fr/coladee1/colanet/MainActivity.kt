package fr.coladee1.colanet

import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Intent
import android.os.Build
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.wifi.WifiManager
import android.net.TrafficStats
import android.net.VpnService
import android.app.AppOpsManager
import android.app.usage.NetworkStatsManager
import android.net.ConnectivityManager
import android.provider.Settings
import android.os.Process
import android.os.Handler
import android.os.Looper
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
import android.view.MotionEvent
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

data class Appareil(val ip: String, val nom: String, val ports: List<Int>) {
    val risque: Int get() = ports.maxOfOrNull { MainActivity.PENALITES[it] ?: 0 } ?: 0
    val niveau: String get() = when {
        risque >= 15 -> "CRITIQUE"; risque >= 8 -> "ÉLEVÉ"
        risque >= 3 -> "MOYEN"; else -> "FAIBLE"
    }
}


class FondVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val degrade = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#17171c"), Color.parseColor("#0a0a0c"),
                Color.parseColor("#050506")))
        degrade.setBounds(0, 0, width, height); degrade.draw(canvas)
        val accent = Color.parseColor(activite.accent())
        pinceau.color = Color.argb(52, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawCircle(width * 0.12f, height * 0.10f, width * 0.42f, pinceau)
        pinceau.color = Color.argb(34, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawCircle(width * 1.02f, height * 0.92f, width * 0.40f, pinceau)
    }
}

class CarteVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    private var positionsTouch: List<Pair<Float, Float>> = emptyList()
    init { val h = Handler(Looper.getMainLooper()); val r = object : Runnable {
        override fun run() { invalidate(); h.postDelayed(this, 900) } }; h.postDelayed(r, 900) }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN) {
            val i = positionsTouch.indexOfFirst { (x, y) -> hypot(e.x - x, e.y - y) < 80f }
            val autres = activite.appareils.filter { !it.ip.endsWith(".1") }
            if (i in autres.indices) activite.detailAppareil(autres[i])
        }
        return true
    }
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
        val pulse = 1f + 0.12f * sin(System.currentTimeMillis() / 450.0).toFloat()
        val positions = autres.mapIndexed { i, _ ->
            val angle = 2 * PI * i / max(1, autres.size) - PI / 2
            val anneau = if (i % 2 == 0) 0.58 else 0.95
            (cx + rx * anneau * cos(angle)).toFloat() to (cy + ry * anneau * sin(angle)).toFloat()
        }
        positionsTouch = positions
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
            canvas.drawCircle(x, y, 44f * pulse, pinceau)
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


class GraphiqueVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val fond = GradientDrawable().apply {
            setColor(Color.parseColor("#101014")); cornerRadius = 44f
            setStroke(2, Color.parseColor("#33ffffff"))
        }
        fond.setBounds(0, 0, width, height); fond.draw(canvas)
        val histo = activite.historiqueDebit
        if (histo.size < 2) {
            pinceau.color = Color.parseColor("#8f9ac7"); pinceau.textSize = 38f
            pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText("Mesure du débit…", width / 2f, height / 2f, pinceau)
            return
        }
        val maxi = max(10240.0, histo.maxOf { max(it.first, it.second) } * 1.15)
        pinceau.style = Paint.Style.STROKE; pinceau.strokeWidth = 2f
        pinceau.color = Color.parseColor("#33333d")
        for (i in 0..4) {
            val y = height - 30f - (height - 70f) * i / 4f
            canvas.drawLine(90f, y, width - 30f, y, pinceau)
            pinceau.style = Paint.Style.FILL
            pinceau.color = Color.parseColor("#8f9ac7"); pinceau.textSize = 26f
            pinceau.textAlign = Paint.Align.RIGHT
            canvas.drawText("${(maxi * i / 4 / 1024).toInt()}", 82f, y + 8f, pinceau)
            pinceau.style = Paint.Style.STROKE; pinceau.color = Color.parseColor("#33333d")
        }
        for ((index, couleur) in listOf(0 to activite.accent(), 1 to "#2ee66b")) {
            val chemin = Path()
            histo.forEachIndexed { i, valeurs ->
                val v = if (index == 0) valeurs.first else valeurs.second
                val x = 90f + (width - 120f) * i / max(1, histo.size - 1)
                val y = height - 30f - (height - 70f) * (v / maxi).toFloat()
                if (i == 0) chemin.moveTo(x, y) else chemin.lineTo(x, y)
            }
            val zone = Path(chemin)
            zone.lineTo(width - 30f, height - 30f); zone.lineTo(90f, height - 30f); zone.close()
            val c = Color.parseColor(couleur)
            pinceau.style = Paint.Style.FILL
            pinceau.color = Color.argb(95, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawPath(zone, pinceau)
            pinceau.style = Paint.Style.STROKE
            pinceau.color = c; pinceau.strokeWidth = 5f
            pinceau.strokeCap = Paint.Cap.ROUND; pinceau.strokeJoin = Paint.Join.ROUND
            canvas.drawPath(chemin, pinceau)
        }
    }
}

class LogoVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val accent = Color.parseColor(activite.accent())
        val fond = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#3a0a12"), Color.parseColor("#14060a"))).apply {
            cornerRadius = 44f; setStroke(3, accent)
        }
        fond.setBounds(4, 4, width - 4, height - 4); fond.draw(canvas)
        val cx = width / 2f; val haut = height * 0.10f; val bas = height * 0.90f
        val demi = width * 0.30f
        val canette = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(accent, Color.parseColor("#7a0f1d"), accent)).apply {
            cornerRadius = 34f; setStroke(3, Color.argb(180, 255, 255, 255))
        }
        canette.setBounds((cx - demi).toInt(), haut.toInt(), (cx + demi).toInt(), bas.toInt())
        canette.draw(canvas)
        val noeuds = listOf(
            cx to haut + 18f, cx - demi * 0.55f to haut + (bas - haut) * 0.30f,
            cx + demi * 0.55f to haut + (bas - haut) * 0.34f,
            cx to haut + (bas - haut) * 0.52f,
            cx - demi * 0.5f to haut + (bas - haut) * 0.72f,
            cx + demi * 0.5f to haut + (bas - haut) * 0.78f,
            cx to bas - 20f)
        pinceau.style = Paint.Style.STROKE; pinceau.strokeWidth = 3.5f
        pinceau.color = Color.argb(210, 255, 255, 255)
        val liens = listOf(0 to 1, 0 to 2, 1 to 3, 2 to 3, 1 to 4, 3 to 5, 4 to 6, 5 to 6, 3 to 6)
        liens.forEach { (a, b) -> canvas.drawLine(noeuds[a].first, noeuds[a].second, noeuds[b].first, noeuds[b].second, pinceau) }
        pinceau.style = Paint.Style.FILL; pinceau.color = Color.WHITE
        noeuds.forEach { (x, y) -> canvas.drawCircle(x, y, 9f, pinceau) }
        pinceau.color = Color.argb(120, 255, 255, 255)
        canvas.drawOval(cx - demi * 0.75f, haut + 24f, cx - demi * 0.15f, haut + (bas - haut) * 0.45f, pinceau)
    }
}


class JaugeVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height * 0.58f; val r = min(width, height) * 0.40f
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        p.style = Paint.Style.STROKE; p.strokeWidth = 34f; p.strokeCap = Paint.Cap.ROUND
        p.color = Color.parseColor("#26262e"); canvas.drawArc(rect, 150f, 240f, false, p)
        val mbps = activite.debitMbps()
        val frac = (mbps / 200.0).coerceIn(0.0, 1.0).toFloat()
        p.color = Color.parseColor(activite.accent())
        canvas.drawArc(rect, 150f, 240f * frac, false, p)
        p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER
        p.color = Color.WHITE; p.textSize = 92f; p.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(String.format("%.1f", mbps).replace(".", ","), cx, cy + 10f, p)
        p.textSize = 36f; p.color = Color.parseColor("#c9c9d1")
        canvas.drawText("Mb/s descendant", cx, cy + 66f, p)
    }
}

class BarresVue(ctx: Context, val valeurs: List<Pair<String, Long>>) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (valeurs.isEmpty()) return
        val maxi = max(1L, valeurs.maxOf { it.second }).toFloat()
        val larg = width / valeurs.size.toFloat()
        valeurs.forEachIndexed { i, (jour, v) ->
            val h = (height - 90f) * v / maxi
            val x = i * larg + larg * 0.22f
            val fond = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.parseColor("#7a0f1d"), Color.parseColor("#ff2d3f"))).apply { cornerRadius = 22f }
            fond.setBounds(x.toInt(), (height - 60f - h).toInt(), (x + larg * 0.56f).toInt(), height - 60)
            fond.draw(canvas)
            p.color = Color.parseColor("#c9c9d1"); p.textSize = 27f; p.textAlign = Paint.Align.CENTER
            canvas.drawText(jour, x + larg * 0.28f, height - 18f, p)
            p.color = Color.WHITE; p.textSize = 25f
            canvas.drawText("${v / 1048576} Mo", x + larg * 0.28f, height - 74f - h, p)
        }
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
    private var btAppareils: List<Triple<String, String, Int>> = emptyList()
    private var btStatut = "Touche Scanner pour chercher les appareils Bluetooth."
    private var surveillance = false
    private var latences: Map<String, Long> = emptyMap()

    val historiqueDebit = mutableListOf<Pair<Double, Double>>()
    private var dernierCompteur: Triple<Long, Long, Long>? = null
    private var debitDesc = 0.0
    private var debitMont = 0.0
    private val handlerLimiteur = Handler(Looper.getMainLooper())
    private var boucleLimiteur: Runnable? = null
    private var captureResultat = ""
    private var captureFichier = ""


    fun accent() = accents[accentIndex]
    fun debitMbps() = debitDesc * 8 / 1000000
    fun detailAppareil(app: Appareil) {
        AlertDialog.Builder(this).setTitle(app.nom.ifEmpty { app.ip })
            .setMessage("IP : ${app.ip}\nRisque : ${app.niveau}\nPorts : " +
                app.ports.joinToString(", ") { "$it ${PORTS[it]}" })
            .setPositiveButton("OK", null).show()
    }
    private var derniereAlerteEnvoi = 0L
    private fun prefs() = getSharedPreferences("colanet", MODE_PRIVATE)

    private fun verre(couleur: String = "#16161a", rayon: Float = 64f): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#232329"), Color.parseColor(couleur),
                Color.parseColor("#0d0d10"))).apply {
            cornerRadius = rayon
            setStroke(2, Color.argb(150, Color.red(Color.parseColor(accent())), Color.green(Color.parseColor(accent())), Color.blue(Color.parseColor(accent()))))
        }

    private fun fondDegrade(): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#17171c"), Color.parseColor("#0a0a0c"),
                Color.parseColor("#050506")))

    private fun texte(t: String, taille: Float = 16f, couleur: String = "#ffffff",
                      gras: Boolean = false): TextView = TextView(this).apply {
        text = t; textSize = taille; setTextColor(Color.parseColor(couleur))
        if (gras) typeface = Typeface.DEFAULT_BOLD
    }

    private fun bouton(t: String, action: () -> Unit): Button = Button(this).apply {
        text = t; textSize = 16f; setTextColor(Color.WHITE); isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor(accent()), Color.parseColor("#7a0f1d"))).apply {
            cornerRadius = 999f
            setStroke(2, Color.parseColor("#66ffffff"))
        }
        elevation = 10f
        setOnClickListener { action() }
    }

    private fun carte(titre: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = verre()
            setPadding(42, 36, 42, 38)
            elevation = 8f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 28 }
        }
        c.addView(texte(titre, 15f, accent(), true).apply { letterSpacing = 0.12f })
        return c
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentIndex = prefs().getInt("theme", 0).coerceIn(0, accents.size - 1)
        if (prefs().getBoolean("nuit_auto", false)) {
            val heure = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (heure >= 22 || heure < 7) accentIndex = 0
        }
        connus = prefs().getStringSet("connus", emptySet()) ?: emptySet()
        cibleTexte = reseauLocal()
        val racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(32, 28, 32, 0)
        }
        val entete = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        entete.addView(texte("🥤 ColaNet", 32f, "#ffffff", true).apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        entete.addView(texte("1.2.0", 14f, "#ffffff", true).apply {
            background = verre("#1f1f24", 999f); setPadding(26, 12, 26, 12)
        })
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
            orientation = LinearLayout.HORIZONTAL; setPadding(10, 12, 10, 12)
            gravity = Gravity.CENTER_VERTICAL
            background = verre("#101014", 999f)
            elevation = 18f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = 26; topMargin = 10
            }
        }
        racine.addView(nav)
        val cadre = FrameLayout(this)
        cadre.addView(FondVue(this, this), FrameLayout.LayoutParams(-1, -1))
        cadre.addView(racine, FrameLayout.LayoutParams(-1, -1))
        setContentView(cadre)
        resoudreIpPublique()
        afficher()
    }

    private fun banniere(): LinearLayout {
        val b = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = verre("#1a0a0e", 64f); setPadding(30, 26, 34, 26); elevation = 14f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 26 }
        }
        b.addView(LogoVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(170, 230)
        })
        val textes = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(34, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        textes.addView(texte("ColaNet", 40f, "#ffffff", true))
        textes.addView(texte("Ton réseau, en un coup d'œil.", 17f, accent(), true)
            .apply { setPadding(0, 4, 0, 8) })
        val bas = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bas.addView(texte("PC + mobile", 14f, "#c9c9d1")
            .apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        bas.addView(texte("● Réseau actif", 13f, "#2ee66b", true).apply {
            background = verre("#101014", 999f); setPadding(22, 10, 22, 10)
        })
        textes.addView(bas)
        b.addView(textes)
        return b
    }

    private fun afficher() {
        contenu.removeAllViews(); nav.removeAllViews()
        val pages = listOf("dashboard" to "Acc.", "appareils" to "App.",
            "carte" to "Carte", "securite" to "Sécu", "bluetooth" to "BT",
            "limiteur" to "Limit.", "capture" to "Capt.", "plus" to "Plus")
        pages.forEach { (cle, libelle) ->
            nav.addView(Button(this).apply {
                text = libelle; textSize = 12f; isAllCaps = false
                setPadding(0, 0, 0, 0); minWidth = 0; minimumWidth = 0
                minHeight = 0; minimumHeight = 0; maxLines = 1
                gravity = Gravity.CENTER
                setTextColor(if (cle == page) Color.WHITE else Color.parseColor("#c9c9d1"))
                background = if (cle == page) GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.parseColor(accent()), Color.parseColor("#7a0f1d"))).apply {
                    cornerRadius = 999f; setStroke(2, Color.parseColor("#66ffffff"))
                } else GradientDrawable().apply {
                    setColor(Color.TRANSPARENT); cornerRadius = 999f
                }
                setOnClickListener { page = cle; afficher() }
                layoutParams = LinearLayout.LayoutParams(0, 138, 1f).apply {
                    leftMargin = 3; rightMargin = 3
                }
            })
        }
        val titres = mapOf(
            "dashboard" to ("Accueil" to "Ton réseau en un coup d'œil"),
            "appareils" to ("Appareils" to "Qui est connecté chez toi"),
            "carte" to ("Carte" to "Ton réseau en bulles de verre"),
            "securite" to ("Sécurité" to "Les points à vérifier"),
            "bluetooth" to ("Bluetooth" to "Appareils sans fil autour de toi"),
            "limiteur" to ("Limiteur" to "Débit en direct, comme NetLimiter"),
            "capture" to ("Capture" to "Domaines et trafic en direct"),
            "plus" to ("Plus" to "Thèmes, Wi-Fi et réglages"))
        val (titrePage, sousTitre) = titres[page] ?: ("ColaNet" to "")
        contenu.addView(banniere())
        contenu.addView(texte(titrePage, 40f, "#ffffff", true).apply {
            setPadding(6, 10, 6, 2)
        })
        contenu.addView(texte(sousTitre, 16f, "#8e8e99").apply {
            setPadding(6, 0, 6, 28)
        })
        when (page) {
            "dashboard" -> pageDashboard(); "appareils" -> pageAppareils()
            "carte" -> pageCarte(); "securite" -> pageSecurite()
            "bluetooth" -> pageBluetooth(); "limiteur" -> pageLimiteur(); "capture" -> pageCapture(); else -> pagePlus()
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
        val cSurv = carte("🔔 SURVEILLANCE")
        cSurv.addView(texte(if (surveillance) "Active : je rescane toutes les 2 minutes et je te préviens si un nouvel appareil apparaît."
            else "Inactive. Active-la pour être prévenu quand un nouvel appareil se connecte.",
            16f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
        cSurv.addView(bouton(if (surveillance) "Arrêter la surveillance" else "Activer la surveillance") {
            surveillance = !surveillance
            if (surveillance) boucleSurveillance()
            afficher()
        }, LinearLayout.LayoutParams(-1, 145))
        contenu.addView(cSurv)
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
        val cPing = carte("🏓 LATENCE")
        cPing.addView(bouton("Mesurer la latence de tous") { mesurerLatences() },
            LinearLayout.LayoutParams(-1, 145).apply { topMargin = 20 })
        contenu.addView(cPing)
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
            latences[app.ip]?.let { ms ->
                c.addView(texte("🏓 Latence : $ms ms", 15f, "#2ee66b").apply {
                    setPadding(0, 12, 0, 0)
                })
            }
            val nomPerso = prefs().getString("nom_" + app.ip, "") ?: ""
            if (nomPerso.isNotEmpty()) c.addView(texte("🏷 $nomPerso", 16f, accent(), true).apply {
                setPadding(0, 12, 0, 0)
            })
            c.addView(bouton("🏷 Renommer") { renommer(app) },
                LinearLayout.LayoutParams(-1, 125).apply { topMargin = 20 })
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
        val c3 = carte("⚠ VULNÉRABILITÉS PAR APPAREIL")
        val risques = appareils.filter { it.risque > 0 }
        if (risques.isEmpty()) c3.addView(texte("Aucun port risqué détecté 🎉", 16f, "#2ee66b").apply {
            setPadding(0, 16, 0, 0)
        })
        risques.forEach { app ->
            c3.addView(texte("${app.nom.ifEmpty { app.ip }} (${app.ip}) — ${app.niveau}",
                16f, "#ffffff", true).apply { setPadding(0, 20, 0, 0) })
            app.ports.filter { (PENALITES[it] ?: 0) > 0 }.forEach { port ->
                c3.addView(texte("• Port $port ${PORTS[port]} : " + when (port) {
                    23 -> "Telnet en clair, ferme-le"
                    21 -> "FTP en clair, préfère SFTP"
                    445 -> "SMB, vérifie les partages"
                    3306 -> "MySQL exposé au réseau local"
                    3389 -> "Bureau distant, mot de passe fort"
                    5900 -> "VNC, mot de passe fort"
                    else -> "à vérifier"
                }, 15f, "#c9c9d1").apply { setPadding(0, 8, 0, 0) })
            }
        }
        contenu.addView(c3)
        val c4 = carte("📄 RAPPORT")
        c4.addView(bouton("Partager le rapport d'audit") { partagerRapport() },
            LinearLayout.LayoutParams(-1, 145).apply { topMargin = 20 })
        contenu.addView(c4)
    }

    private fun pageBluetooth() {
        val c = carte("ᛒ BLUETOOTH")
        c.addView(texte(btStatut, 16f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
        c.addView(bouton("Scanner le Bluetooth") { scannerBluetooth() },
            LinearLayout.LayoutParams(-1, 145))
        contenu.addView(c)
        btAppareils.forEach { (nom, adresse, rssi) ->
            val note = noteBluetooth(nom, adresse)
            val cc = carte(if (note >= 80) "✅ SÉCURITÉ $note/100" else "⚠ SÉCURITÉ $note/100")
            cc.addView(texte(nom, 20f, "#ffffff", true).apply { setPadding(0, 12, 0, 0) })
            cc.addView(texte("$adresse" + if (rssi != 0) " · signal $rssi dBm" else " · appairé",
                15f, "#c9c9d1"))
            cc.addView(texte(secuBluetooth(nom), 15f, "#c9c9d1").apply { setPadding(0, 12, 0, 0) })
            contenu.addView(cc)
        }
    }

    private fun secuBluetooth(nom: String): String {
        val n = nom.lowercase()
        return when {
            listOf("keyboard", "clavier", "mouse", "souris", "badkb").any { it in n } ->
                "⚠ Saisie (clavier/souris) : vérifie que c'est bien le tien"
            listOf("watch", "band", "montre", "bracelet").any { it in n } -> "✅ Montre / bracelet"
            listOf("buds", "headphone", "speaker", "audio", "sound", "airpods").any { it in n } -> "✅ Audio"
            listOf("phone", "iphone", "galaxy", "pixel").any { it in n } -> "✅ Téléphone"
            else -> "ℹ Appareil Bluetooth détecté"
        }
    }

    private fun noteBluetooth(nom: String, adresse: String): Int {
        var note = 100
        val n = nom.lowercase()
        if (listOf("keyboard", "clavier", "mouse", "souris", "badkb").any { it in n }) note -= 30
        if (nom.length < 4) note -= 15
        if (btAppareils.count { it.first == nom } > 1) note -= 25
        return note.coerceIn(0, 100)
    }

    private fun scannerBluetooth() {
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(android.Manifest.permission.BLUETOOTH_SCAN) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.BLUETOOTH_SCAN,
                android.Manifest.permission.BLUETOOTH_CONNECT), 42)
            btStatut = "Autorise le Bluetooth puis retouche Scanner."
            afficher(); return
        }
        if (Build.VERSION.SDK_INT < 31 &&
            checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 43)
            btStatut = "Autorise la localisation (exigée par Android pour le Bluetooth) puis retouche Scanner."
            afficher(); return
        }
        try {
            val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adaptateur: BluetoothAdapter? = manager.adapter
            if (adaptateur == null || !adaptateur.isEnabled) {
                btStatut = "Bluetooth éteint ou absent sur ce téléphone."; afficher(); return
            }
            val trouves = linkedMapOf<String, Triple<String, String, Int>>()
            try {
                adaptateur.bondedDevices?.forEach { d ->
                    trouves[d.address] = Triple(d.name ?: "Sans nom", d.address, 0)
                }
            } catch (e: SecurityException) { }
            btStatut = "Scan Bluetooth en cours (8 secondes)…"
            btAppareils = trouves.values.toList(); afficher()
            val scanner = adaptateur.bluetoothLeScanner
            if (scanner == null) {
                btStatut = "${btAppareils.size} appareil(s) appairé(s)."; afficher(); return
            }
            val rappel = object : ScanCallback() {
                override fun onScanResult(type: Int, resultat: ScanResult) {
                    try {
                        val d = resultat.device
                        val nom = d.name ?: resultat.scanRecord?.deviceName ?: "Sans nom"
                        trouves[d.address] = Triple(nom, d.address, resultat.rssi)
                    } catch (e: SecurityException) { }
                }
            }
            scanner.startScan(rappel)
            thread {
                Thread.sleep(8000)
                try { scanner.stopScan(rappel) } catch (e: Exception) { }
                runOnUiThread {
                    btAppareils = trouves.values.toList()
                    btStatut = "${btAppareils.size} appareil(s) Bluetooth trouvé(s)."
                    if (page == "bluetooth") afficher()
                }
            }
        } catch (e: Exception) {
            btStatut = "Bluetooth indisponible : ${e.message}"; afficher()
        }
    }

    private fun renommer(app: Appareil) {
        val champ = EditText(this).apply {
            setText(prefs().getString("nom_" + app.ip, "") ?: "")
            hint = "Nom personnalisé"
        }
        AlertDialog.Builder(this)
            .setTitle("Renommer ${app.ip}")
            .setView(champ)
            .setPositiveButton("Enregistrer") { _, _ ->
                prefs().edit().putString("nom_" + app.ip, champ.text.toString().trim()).apply()
                afficher()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun mesurerLatences() {
        statut.text = "Mesure de latence…"
        thread {
            val resultats = mutableMapOf<String, Long>()
            appareils.forEach { app ->
                val port = app.ports.firstOrNull() ?: 80
                val debut = System.nanoTime()
                try {
                    Socket().use { it.connect(InetSocketAddress(app.ip, port), 1500) }
                    resultats[app.ip] = (System.nanoTime() - debut) / 1_000_000
                } catch (e: Exception) { }
            }
            runOnUiThread {
                latences = resultats; statut.text = "Latences mesurées 🏓"; afficher()
            }
        }
    }

    private fun partagerRapport() {
        val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
        val texteRapport = buildString {
            append("🥤 Rapport ColaNet — $date\n")
            append("Score de sécurité : $scoreActuel/100\n")
            append("Appareils : ${appareils.size}\n\n")
            appareils.forEach { app ->
                append("${app.nom.ifEmpty { app.ip }} (${app.ip}) — ${app.niveau}\n")
                append("Ports : " + app.ports.joinToString(", ") { "$it ${PORTS[it]}" } + "\n\n")
            }
            if (raisonsScore.isNotEmpty()) append("Points d'attention :\n" + raisonsScore.joinToString("\n"))
        }
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Rapport ColaNet")
            putExtra(Intent.EXTRA_TEXT, texteRapport)
        }, "Partager le rapport"))
    }

    private fun boucleSurveillance() {
        thread {
            while (surveillance) {
                Thread.sleep(120000)
                if (surveillance) scanner()
            }
        }
    }

    private fun notifier(titre: String, message: String) {
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(NotificationChannel(
                    "colanet", "ColaNet", NotificationManager.IMPORTANCE_DEFAULT))
            }
            val notif = android.app.Notification.Builder(this,
                if (Build.VERSION.SDK_INT >= 26) "colanet" else "")
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(titre).setContentText(message)
                .setAutoCancel(true).build()
            manager.notify(1, notif)
        } catch (e: Exception) { }
    }


    private fun pageLimiteur() {
        val c = carte("DÉBIT ACTUEL · ● Temps réel")
        val ligneDebit = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(0, 18, 0, 6)
        }
        ligneDebit.addView(texte("↓ Téléchargement\n${String.format("%.1f", debitDesc * 8 / 1000000).replace(".", ",")} Mb/s", 27f, accent(), true)
            .apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        ligneDebit.addView(texte("↑ Envoi\n${String.format("%.1f", debitMont * 8 / 1000000).replace(".", ",")} Mb/s", 27f, "#2ee66b", true))
        c.addView(ligneDebit)
        val totalRx = TrafficStats.getTotalRxBytes()
        val totalTx = TrafficStats.getTotalTxBytes()
        c.addView(texte("Total depuis le démarrage du téléphone : " +
            "⬇ ${totalRx / 1048576} Mo · ⬆ ${totalTx / 1048576} Mo",
            15f, "#c9c9d1").apply { setPadding(0, 0, 0, 16) })
        c.addView(GraphiqueVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 520)
        })
        contenu.addView(c)
        val cApps = carte("APPLICATIONS · Tout voir")
        val accesUsage = try {
            val ops = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) { false }
        if (!accesUsage) {
            cApps.addView(texte("Pour voir les données de chaque application " +
                "(Chrome, Discord…), Android demande une autorisation spéciale. " +
                "Touche le bouton, choisis ColaNet et autorise l'accès à l'usage.",
                16f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
            cApps.addView(bouton("Autoriser l'accès à l'usage") {
                try { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                catch (e: Exception) { statut.text = "Ouvre Réglages > Accès à l'usage > ColaNet" }
            }, LinearLayout.LayoutParams(-1, 145))
        } else {
            try {
                val stats = getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
                val debut = System.currentTimeMillis() - 30L * 24 * 3600 * 1000
                val fin = System.currentTimeMillis()
                val pm = packageManager
                val apps = pm.getInstalledApplications(0).mapNotNull { info ->
                    var rx = 0L; var tx = 0L
                    for (type in listOf(ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE)) {
                        try {
                            val details = stats.queryDetailsForUid(type, null, debut, fin, info.uid)
                            val bucket = android.app.usage.NetworkStats.Bucket()
                            while (details.hasNextBucket()) {
                                details.getNextBucket(bucket)
                                rx += bucket.rxBytes; tx += bucket.txBytes
                            }
                            details.close()
                        } catch (e: Exception) { }
                    }
                    if (rx <= 0 && tx <= 0) null
                    else Triple(pm.getApplicationLabel(info).toString(), rx, tx)
                }.sortedByDescending { it.second + it.third }.take(25)
                if (apps.isEmpty()) {
                    cApps.addView(texte("Aucune donnée d'application sur les 30 derniers jours.",
                        16f, "#c9c9d1").apply { setPadding(0, 16, 0, 0) })
                } else {
                    apps.forEach { (nom, rx, tx) ->
                        val ligne = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                            background = verre("#141418", 44f); setPadding(28, 20, 28, 20)
                            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 }
                        }
                        ligne.addView(texte(nom, 18f, "#ffffff", true)
                            .apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
                        val total = rx + tx
                        val valeur = if (total >= 1073741824)
                            String.format("%.1f Go", total / 1073741824.0).replace(".", ",")
                        else "${total / 1048576} Mo"
                        ligne.addView(texte("● Actif\n$valeur", 15f, "#2ee66b", true).apply { background = verre("#0d1a12", 36f); setPadding(22, 12, 22, 12) })
                        cApps.addView(ligne)
                        cApps.addView(texte("↓ ${rx / 1048576} Mo · ↑ ${tx / 1048576} Mo",
                            14f, "#8e8e99").apply { setPadding(0, 0, 0, 8) })
                    }
                }
            } catch (e: Exception) {
                cApps.addView(texte("Détail par application indisponible : ${e.message}",
                    16f, "#c9c9d1").apply { setPadding(0, 16, 0, 0) })
            }
        }
        cApps.addView(texte("Sur téléphone, Android interdit de limiter ou bloquer " +
            "une autre application : le Limiteur mobile montre le débit et les données, " +
            "la limitation se fait sur PC.", 14f, "#8f9ac7").apply {
            setPadding(0, 20, 0, 0)
        })
        contenu.addView(cApps)
        // boucle de mesure 1 s tant que la page est affichée
        boucleLimiteur?.let { handlerLimiteur.removeCallbacks(it) }
        val boucle = object : Runnable {
            override fun run() {
                if (page != "limiteur") return
                val rx = TrafficStats.getTotalRxBytes()
                val tx = TrafficStats.getTotalTxBytes()
                val maintenant = System.currentTimeMillis()
                dernierCompteur?.let { (rx0, tx0, t0) ->
                    val dt = max(0.1, (maintenant - t0) / 1000.0)
                    debitDesc = max(0.0, (rx - rx0) / dt)
                    debitMont = max(0.0, (tx - tx0) / dt)
                    if (debitMont > 5_000_000 && System.currentTimeMillis() - derniereAlerteEnvoi > 60000) {
                        derniereAlerteEnvoi = System.currentTimeMillis()
                        notifier("ColaNet ⚠", "Gros envoi en cours : " +
                            String.format("%.1f", debitMont * 8 / 1000000) + " Mb/s montant")
                    }
                    historiqueDebit.add(debitDesc to debitMont)
                    while (historiqueDebit.size > 60) historiqueDebit.removeAt(0)
                }
                dernierCompteur = Triple(rx, tx, maintenant)
                afficher()
                handlerLimiteur.postDelayed(this, 1000)
            }
        }
        boucleLimiteur = boucle
        handlerLimiteur.postDelayed(boucle, 1000)
    }



    private fun intentPcapdroid(action: String): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            setClassName("com.emanuelef.remote_capture",
                "com.emanuelef.remote_capture.activities.CaptureCtrl")
            putExtra("action", action)
        }

    private fun demarrerCapturePcapdroid() {
        try {
            val intent = intentPcapdroid("start").apply {
                putExtra("pcap_dump_mode", "pcap_file")
                putExtra("pcap_name", "colanet.pcap")
            }
            startActivityForResult(intent, 4243)
            statut.text = "Capture demandée à PCAPdroid (autorise-la si demandé)…"
        } catch (e: Exception) {
            statut.text = "PCAPdroid introuvable : installe d'abord son APK."
        }
    }

    private fun arreterCapturePcapdroid() {
        try {
            startActivityForResult(intentPcapdroid("stop"), 4244)
            statut.text = "Arrêt de la capture demandé. Importe ensuite Download/PCAPdroid/colanet.pcap ci-dessous."
        } catch (e: Exception) {
            statut.text = "PCAPdroid introuvable."
        }
    }


    private fun demarrerCaptureColanet() {
        startService(Intent(this, CaptureVpnService::class.java))
        statut.text = "Capture ColaNet démarrée : utilise ton téléphone, puis reviens arrêter."
        afficher()
    }

    private fun resumeCaptureColanet(): String {
        val sb = StringBuilder()
        sb.append("${CaptureVpnService.paquets} paquets · ${CaptureVpnService.octets / 1024} Ko\n\nDomaines vus :\n")
        CaptureVpnService.domaines.entries.sortedByDescending { it.value }.take(40).forEach {
            sb.append("🌐 ${it.key} (${it.value})\n")
        }
        sb.append("\nPrincipaux flux :\n")
        CaptureVpnService.flux.entries.sortedByDescending { it.value }.take(40).forEach {
            sb.append("• ${it.key}  (${it.value} paquets)\n")
        }
        if (CaptureVpnService.flux.isEmpty())
            sb.append("Aucun flux pour l'instant : démarre la capture et bouge sur Internet.")
        return sb.toString()
    }

    private fun exporterPcapColanet() {
        try {
            val dossier = getExternalFilesDir(null)
            val fichier = java.io.File(dossier, "colanet-capture.pcap")
            val sortie = java.io.FileOutputStream(fichier)
            fun ecrire32(v: Long) {
                for (i in 0..3) sortie.write(((v shr (8 * i)) and 0xff).toInt())
            }
            fun ecrire16(v: Int) {
                sortie.write(v and 0xff); sortie.write((v shr 8) and 0xff)
            }
            ecrire32(0xa1b2c3d4); ecrire16(2); ecrire16(4)
            ecrire32(0); ecrire32(0); ecrire32(65535); ecrire32(101)
            synchronized(CaptureVpnService.paquetsPcap) {
                CaptureVpnService.paquetsPcap.forEach { (quand, paquet) ->
                    ecrire32(quand / 1000); ecrire32((quand % 1000) * 1000)
                    ecrire32(paquet.size.toLong()); ecrire32(paquet.size.toLong())
                    sortie.write(paquet)
                }
            }
            sortie.close()
            statut.text = "PCAP exporté : ${fichier.absolutePath} (ouvre-le dans Wireshark)"
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this, "$packageName.fileprovider", fichier)
            val envoi = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(envoi, "Partager la capture .pcap"))
        } catch (e: Exception) {
            statut.text = "Export PCAP impossible : ${e.message}"
        }
    }

    private fun pageCapture() {
        val c = carte("🦈 CAPTURE WIRESHARK (PCAPDROID)")
        c.addView(texte("Capture intégrée à ColaNet, sans PCAPdroid : un VPN local " +
            "(aucun serveur distant) voit le trafic du téléphone et le relaie pour " +
            "que Internet continue de marcher. Ton trafic uniquement.", 15f, "#c9c9d1").apply {
            setPadding(0, 16, 0, 16)
        })
        if (CaptureVpnService.actif) {
            c.addView(texte("● Capture en cours : ${CaptureVpnService.paquets} paquets · " +
                "${CaptureVpnService.octets / 1024} Ko", 17f, "#2ee66b", true).apply {
                setPadding(0, 0, 0, 16)
            })
        }
        c.addView(bouton("▶ Démarrer la capture ColaNet") {
            val prepare = VpnService.prepare(this)
            if (prepare != null) startActivityForResult(prepare, 4245)
            else demarrerCaptureColanet()
        }, LinearLayout.LayoutParams(-1, 145).apply { bottomMargin = 16 })
        c.addView(bouton("⏹ Arrêter et voir les flux") {
            startService(Intent(this, CaptureVpnService::class.java).setAction("ARRETER"))
            captureResultat = resumeCaptureColanet()
            afficher()
        }, LinearLayout.LayoutParams(-1, 145).apply { bottomMargin = 16 })
        c.addView(bouton("📄 Exporter en .pcap (Wireshark)") {
            exporterPcapColanet()
        }, LinearLayout.LayoutParams(-1, 145).apply { bottomMargin = 16 })
        c.addView(bouton("Ouvrir PCAPdroid") {
            val intent = packageManager.getLaunchIntentForPackage("com.emanuelef.remote_capture")
            if (intent != null) startActivity(intent)
            else {
                statut.text = "PCAPdroid n'est pas installée : installe l'APK que tu m'as envoyée."
                try {
                    startActivity(Intent(Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://github.com/emanuele-f/PCAPdroid/releases")))
                } catch (e: Exception) { }
            }
        }, LinearLayout.LayoutParams(-1, 145).apply { bottomMargin = 16 })
        c.addView(texte("2. Dans PCAPdroid : ▶ démarrer la capture, utilise ton téléphone, " +
            "puis arrête et exporte en fichier .pcap.", 15f, "#c9c9d1").apply {
            setPadding(0, 0, 0, 16)
        })
        c.addView(bouton("3. Importer le .pcap dans ColaNet") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "*/*"; addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(intent, 4242)
        }, LinearLayout.LayoutParams(-1, 145))
        contenu.addView(c)
        val carteFlux = carte("🌐 EN DIRECT — DOMAINES ET CONNEXIONS")
        val contenuFlux = carteFlux
        if (CaptureVpnService.domaines.isNotEmpty()) {
            contenuFlux.addView(texte("Domaines vus :", 16f, accent(), true).apply { setPadding(0, 8, 0, 8) })
            CaptureVpnService.domaines.entries.sortedByDescending { it.value }.take(30).forEach {
                contenuFlux.addView(texte("🌐 ${it.key}  (${it.value})", 15f, "#f2f2f5").apply { setPadding(0, 6, 0, 6) })
            }
        }
        if (CaptureVpnService.entrees.isEmpty()) {
            contenuFlux.addView(texte("Démarre la capture puis ouvre une application ou un site : " +
                "les domaines et connexions apparaîtront ici en direct, comme PCAPdroid.", 15f, "#c9c9d1").apply { setPadding(0, 8, 0, 8) })
        } else {
            contenuFlux.addView(texte("Connexions :", 16f, accent(), true).apply { setPadding(0, 14, 0, 8) })
            CaptureVpnService.entrees.values.sorted().take(60).forEach { entree ->
                val lignes = entree.split("\n")
                contenuFlux.addView(texte(lignes[0], 16f, "#f2f2f5", true).apply { setPadding(0, 10, 0, 2) })
                if (lignes.size > 1) contenuFlux.addView(texte(lignes[1], 13f, "#8e8e99").apply { setPadding(0, 0, 0, 6) })
            }
        }
        c.addView(carteFlux, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18 })
        if (CaptureVpnService.actif) {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (page == "capture") afficher()
            }, 2000)
        }
        if (captureResultat.isNotEmpty()) {
            val c2 = carte("📋 RÉSULTAT DE LA CAPTURE")
            if (captureFichier.isNotEmpty()) c2.addView(texte(captureFichier, 14f, "#8f9ac7").apply {
                setPadding(0, 14, 0, 0)
            })
            c2.addView(texte(captureResultat, 15f, "#ffffff").apply { setPadding(0, 14, 0, 0) })
            c2.addView(bouton("Partager le résumé") {
                val envoi = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Capture ColaNet")
                    putExtra(Intent.EXTRA_TEXT, captureResultat)
                }
                startActivity(Intent.createChooser(envoi, "Partager"))
            }, LinearLayout.LayoutParams(-1, 145).apply { topMargin = 18 })
            contenu.addView(c2)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 4245) {
            if (resultCode == RESULT_OK) demarrerCaptureColanet()
            else statut.text = "Capture refusée : Android demande ton autorisation VPN."
            return
        }
        if (requestCode != 4242 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        captureFichier = uri.lastPathSegment ?: "capture.pcap"
        captureResultat = "Lecture de la capture…"
        page = "capture"; afficher()
        thread {
            val resultat = try {
                val flux = contentResolver.openInputStream(uri)
                val octets = flux?.readBytes() ?: ByteArray(0)
                flux?.close()
                analyserPcap(octets)
            } catch (e: Exception) {
                "Impossible de lire ce fichier : ${e.message}"
            }
            runOnUiThread { captureResultat = resultat; afficher() }
        }
    }

    private fun analyserPcap(octets: ByteArray): String {
        if (octets.size < 24) return "Fichier trop petit, ce n'est pas un .pcap."
        fun u32(offset: Int, inverse: Boolean): Long {
            var v = 0L
            for (i in 0..3) {
                val b = octets[offset + if (inverse) 3 - i else i].toLong() and 0xff
                v = (v shl 8) or b
            }
            return v
        }
        val magic = u32(0, false)
        val inverse = magic == 0xd4c3b2a1L
        if (magic != 0xa1b2c3d4L && !inverse && magic != 0xa1b23c4dL)
            return "Format non reconnu (pcapng ? exporte en .pcap classique dans PCAPdroid)."
        var pos = 24
        var paquets = 0
        var totalOctets = 0L
        val protocoles = mutableMapOf<String, Int>()
        val flux = mutableMapOf<String, Int>()
        while (pos + 16 <= octets.size && paquets < 200000) {
            val longueur = u32(pos + 8, inverse).toInt()
            pos += 16
            if (longueur < 0 || pos + longueur > octets.size) break
            paquets++; totalOctets += longueur
            // Ethernet (14) puis IPv4
            if (longueur > 34) {
                val typeEth = ((octets[pos + 12].toInt() and 0xff) shl 8) or
                    (octets[pos + 13].toInt() and 0xff)
                if (typeEth == 0x0800) {
                    val ip = pos + 14
                    val ihl = (octets[ip].toInt() and 0x0f) * 4
                    val proto = octets[ip + 9].toInt() and 0xff
                    fun adresse(o: Int) = (0..3).joinToString(".") {
                        (octets[ip + o + it].toInt() and 0xff).toString()
                    }
                    val src = adresse(12); val dst = adresse(16)
                    val nomProto = when (proto) {
                        6 -> "TCP"; 17 -> "UDP"; 1 -> "ICMP"; else -> "IP/$proto"
                    }
                    protocoles[nomProto] = (protocoles[nomProto] ?: 0) + 1
                    var portDst = ""
                    if ((proto == 6 || proto == 17) && longueur > 14 + ihl + 4) {
                        val p = ip + ihl + 2
                        portDst = ":" + (((octets[p].toInt() and 0xff) shl 8) or
                            (octets[p + 1].toInt() and 0xff))
                    }
                    val cle = "$nomProto $src → $dst$portDst"
                    flux[cle] = (flux[cle] ?: 0) + 1
                } else {
                    protocoles["Autre"] = (protocoles["Autre"] ?: 0) + 1
                }
            }
            pos += longueur
        }
        val sb = StringBuilder()
        sb.append("$paquets paquets · ${totalOctets / 1024} Ko\n\nProtocoles :\n")
        protocoles.entries.sortedByDescending { it.value }.forEach {
            sb.append("• ${it.key} : ${it.value}\n")
        }
        sb.append("\nPrincipaux flux :\n")
        flux.entries.sortedByDescending { it.value }.take(30).forEach {
            sb.append("• ${it.key}  (${it.value} paquets)\n")
        }
        return sb.toString()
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
        val cHist = carte("🕘 HISTORIQUE DE PRÉSENCE")
        val historique = prefs().getString("historique", "") ?: ""
        cHist.addView(texte(if (historique.isEmpty()) "Aucun historique pour l'instant. Lance une analyse."
            else historique, 15f, "#c9c9d1").apply { setPadding(0, 16, 0, 0) })
        contenu.addView(cHist)

        // ── 12 idées mobile ──────────────────────────────────────────────
        val cWidget = carte("🧩 WIDGET ÉCRAN D'ACCUEIL")
        cWidget.addView(texte("Ajoute le widget ColaNet sur ton écran d'accueil : débit et appareils en ligne, sans ouvrir l'app. Appui long sur l'écran d'accueil → Widgets → ColaNet.", 15f, "#c9c9d1").apply { setPadding(0, 16, 0, 0) })
        contenu.addView(cWidget)

        val cNuit = carte("🌙 MODE NUIT AUTOMATIQUE · 🔔 NOTIFICATIONS")
        val nuit = prefs().getBoolean("nuit_auto", false)
        cNuit.addView(texte("Mode nuit auto : ${if (nuit) "activé (rouge de 22h à 7h)" else "désactivé"}\nNotifications : nouvel appareil + gros envoi (> 5 Mo/s).", 15f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
        cNuit.addView(bouton(if (nuit) "Désactiver le mode nuit auto" else "Activer le mode nuit auto") {
            prefs().edit().putBoolean("nuit_auto", !nuit).apply(); afficher()
        }, LinearLayout.LayoutParams(-1, 145))
        contenu.addView(cNuit)

        val cDebit = carte("⚡ TEST DE DÉBIT · JAUGE NÉON")
        cDebit.addView(JaugeVue(this, this).apply { layoutParams = LinearLayout.LayoutParams(-1, 560) })
        val histoDebit = prefs().getString("histo_debit", "") ?: ""
        cDebit.addView(texte(if (debitTexte.isEmpty()) "Touche Lancer pour mesurer." else debitTexte, 16f, "#ffffff", true).apply { setPadding(0, 8, 0, 8) })
        if (histoDebit.isNotEmpty()) cDebit.addView(texte("Historique :\n$histoDebit", 14f, "#c9c9d1").apply { setPadding(0, 0, 0, 16) })
        cDebit.addView(bouton("Lancer le test de débit") { debit() }, LinearLayout.LayoutParams(-1, 145))
        contenu.addView(cDebit)

        val cQr = carte("📷 QR CODE WI-FI")
        val champSsid = EditText(this).apply {
            hint = "Nom du Wi-Fi (SSID)"; setText(infoWifi().substringAfter("Réseau : ").substringBefore("\n"))
            textSize = 16f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = verre("#1f1f24", 32f); setPadding(30, 24, 30, 24)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20; bottomMargin = 16 }
        }
        val champMdp = EditText(this).apply {
            hint = "Mot de passe Wi-Fi"; textSize = 16f; setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY); background = verre("#1f1f24", 32f); setPadding(30, 24, 30, 24)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 }
        }
        val imgQr = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(560, 560).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = 16 }
            setBackgroundColor(Color.WHITE); setPadding(24, 24, 24, 24)
        }
        cQr.addView(champSsid); cQr.addView(champMdp); cQr.addView(imgQr)
        cQr.addView(bouton("Générer le QR à partager") {
            val contenuQr = "WIFI:T:WPA;S:${champSsid.text};P:${champMdp.text};;"
            try {
                val matrice = QRCodeWriter().encode(contenuQr, BarcodeFormat.QR_CODE, 512, 512)
                val bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
                for (x in 0 until 512) for (y in 0 until 512)
                    bmp.setPixel(x, y, if (matrice[x, y]) Color.BLACK else Color.WHITE)
                imgQr.setImageBitmap(bmp); statut.text = "QR Wi-Fi prêt : fais-le scanner 📷"
            } catch (e: Exception) { statut.text = "QR impossible : ${e.message}" }
        }, LinearLayout.LayoutParams(-1, 145))
        cQr.addView(bouton("Scanner un QR Wi-Fi") {
            try {
                startActivity(Intent("com.google.zxing.client.android.SCAN").apply {
                    putExtra("SCAN_MODE", "QR_CODE_MODE")
                })
            } catch (e: Exception) {
                statut.text = "Aucune app de scan QR trouvée : installe un lecteur QR, ou utilise l'appareil photo."
            }
        }, LinearLayout.LayoutParams(-1, 145).apply { topMargin = 14 })
        contenu.addView(cQr)

        val cProfils = carte("🏠 PROFILS")
        val profil = prefs().getString("profil", "Maison") ?: "Maison"
        cProfils.addView(texte("Profil actif : $profil", 17f, "#ffffff", true).apply { setPadding(0, 16, 0, 20) })
        val ligneProfils = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("🏠 Maison", "💼 Travail", "✈ Voyage").forEach { nom ->
            ligneProfils.addView(Button(this).apply {
                text = nom; textSize = 14f; isAllCaps = false; setTextColor(Color.WHITE)
                background = verre(if (nom.contains(profil)) "#3a0a12" else "#101014", 999f)
                setOnClickListener {
                    val court = nom.substringAfter(" ")
                    prefs().edit().putString("profil", court).apply()
                    surveillance = court != "Voyage"
                    statut.text = "Profil $court activé" +
                        if (court == "Voyage") " · surveillance coupée" else " · surveillance active"
                    afficher()
                }
                layoutParams = LinearLayout.LayoutParams(0, 135, 1f).apply { leftMargin = 5; rightMargin = 5 }
            })
        }
        cProfils.addView(ligneProfils)
        contenu.addView(cProfils)

        val cPanique = carte("🚨 BOUTON PANIQUE")
        cPanique.addView(texte("Coupe la capture, vide l'historique et les connus, en une touche.", 15f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
        cPanique.addView(bouton("🚨 Tout couper et vider") {
            try { stopService(Intent(this, CaptureVpnService::class.java)) } catch (e: Exception) { }
            surveillance = false; connus = emptySet(); appareils = emptyList()
            prefs().edit().remove("historique").remove("connus").remove("histo_debit").apply()
            statut.text = "Panique : capture coupée, historique vidé 🚨"; afficher()
        }, LinearLayout.LayoutParams(-1, 145))
        contenu.addView(cPanique)

        val cJours = carte("📊 HISTORIQUE PAR JOUR")
        enregistrerJour()
        cJours.addView(BarresVue(this, historiqueJours()).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 460)
        })
        cJours.addView(texte("Données du téléphone depuis le démarrage, relevées chaque jour dans ColaNet.", 13f, "#8e8e99").apply { setPadding(0, 10, 0, 0) })
        contenu.addView(cJours)

        val cPdf = carte("📄 RAPPORT PDF MOBILE")
        cPdf.addView(texte("Le rapport ColaNet en PDF, partageable comme sur PC.", 15f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
        cPdf.addView(bouton("📄 Créer et partager le PDF") { exporterPdfMobile() },
            LinearLayout.LayoutParams(-1, 145))
        contenu.addView(cPdf)

        val cPc = carte("🖥 COMMANDE DU PC")
        val champIpPc = EditText(this).apply {
            hint = "IP du PC, ex. 192.168.1.42"; setText(prefs().getString("ip_pc", ""))
            textSize = 16f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = verre("#1f1f24", 32f); setPadding(30, 24, 30, 24)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20; bottomMargin = 16 }
        }
        val resultatPc = texte("ColaNet PC n'expose pas encore de serveur : je teste si ton PC répond sur le réseau, sans inventer ses chiffres.", 14f, "#c9c9d1")
        cPc.addView(champIpPc); cPc.addView(resultatPc)
        cPc.addView(bouton("Voir le Limiteur du PC") {
            val ip = champIpPc.text.toString().trim()
            prefs().edit().putString("ip_pc", ip).apply()
            resultatPc.text = "Recherche du PC $ip…"
            thread {
                var reponse = ""
                try {
                    val conn = URL("http://$ip:8765/limiteur").openConnection() as HttpURLConnection
                    conn.connectTimeout = 2500; conn.readTimeout = 2500
                    reponse = conn.inputStream.bufferedReader().readText().take(600)
                } catch (e: Exception) { }
                val joignable = try {
                    Socket().use { it.connect(InetSocketAddress(ip, 3389), 1200) }; true
                } catch (e: Exception) { try {
                    Socket().use { it.connect(InetSocketAddress(ip, 5900), 1200) }; true
                } catch (e2: Exception) { false } }
                runOnUiThread {
                    resultatPc.text = when {
                        reponse.isNotEmpty() -> "Limiteur du PC :\n$reponse"
                        joignable -> "PC joignable ($ip) ✅ mais ColaNet PC ne sert pas encore son Limiteur sur le réseau (port 8765 fermé). Ouvre le Limiteur sur le PC pour l'instant."
                        else -> "PC injoignable à $ip : vérifie qu'il est allumé et sur le même Wi-Fi."
                    }
                }
            }
        }, LinearLayout.LayoutParams(-1, 145).apply { topMargin = 16 })
        contenu.addView(cPc)

        val c4 = carte("ℹ À PROPOS")
        c4.addView(texte(
            "ColaNet Android 1.2.0 — inventaire et audit de ton réseau local.\n" +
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
                if (nouveaux.isNotEmpty() && !premierScan)
                    notifier("ColaNet 🔔", "Nouvel appareil : " + nouveaux.joinToString(", "))
                connus = connus + resultat.map { it.ip }
                val heure = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(Date())
                val anciennes = (prefs().getString("historique", "") ?: "")
                    .lines().filter { it.isNotBlank() }.take(30)
                val nouvellesLignes = resultat.map {
                    "$heure · ${it.nom.ifEmpty { it.ip }} (${it.ip})"
                }
                prefs().edit().putStringSet("connus", connus)
                    .putString("historique", (nouvellesLignes + anciennes).joinToString("\n"))
                    .apply()
                afficher()
            }
        }
    }


    private fun enregistrerJour() {
        val jour = SimpleDateFormat("EEE", Locale.FRANCE).format(Date())
        val total = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()
        val cle = "jour_" + SimpleDateFormat("yyyyMMdd", Locale.FRANCE).format(Date())
        prefs().edit().putLong(cle, total).putString(cle + "_nom", jour).apply()
    }

    private fun historiqueJours(): List<Pair<String, Long>> {
        val cal = Calendar.getInstance(); val liste = mutableListOf<Pair<String, Long>>()
        for (i in 6 downTo 0) {
            val c = cal.clone() as Calendar; c.add(Calendar.DAY_OF_YEAR, -i)
            val cle = "jour_" + SimpleDateFormat("yyyyMMdd", Locale.FRANCE).format(c.time)
            val nom = SimpleDateFormat("EEE", Locale.FRANCE).format(c.time)
            liste.add(nom to prefs().getLong(cle, 0L))
        }
        return liste
    }

    private fun exporterPdfMobile() {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo); val canvas = page.canvas
            val fond = Paint().apply { color = Color.parseColor("#0a0a0c") }
            canvas.drawRect(0f, 0f, 595f, 842f, fond)
            val accentP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(accent()) }
            canvas.drawRect(0f, 0f, 595f, 110f, accentP)
            val blanc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE; textSize = 34f; typeface = Typeface.DEFAULT_BOLD }
            canvas.drawText("ColaNet — Rapport mobile", 42f, 68f, blanc)
            val texteP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 19f }
            val gris = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#c9c9d1"); textSize = 16f }
            var y = 165f
            val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
            canvas.drawText("Date : $date", 42f, y, gris); y += 42f
            canvas.drawText("Score de sécurité : $scoreActuel/100", 42f, y, texteP); y += 36f
            canvas.drawText("Appareils : ${appareils.size} · Profil : ${prefs().getString("profil", "Maison")}", 42f, y, texteP); y += 36f
            canvas.drawText("Débit : " + String.format("%.1f", debitMbps()) + " Mb/s descendant", 42f, y, texteP); y += 54f
            canvas.drawText("Applications / appareils", 42f, y, blanc.apply { textSize = 24f }); y += 40f
            appareils.take(18).forEach { app ->
                canvas.drawText("• ${app.nom.ifEmpty { app.ip }} (${app.ip}) — ${app.niveau}", 42f, y, texteP); y += 30f
                canvas.drawText("   Ports : " + app.ports.joinToString(", "), 42f, y, gris); y += 36f
            }
            if (appareils.isEmpty()) { canvas.drawText("Lance une analyse pour remplir ce rapport.", 42f, y, gris); y += 36f }
            canvas.drawText("Généré par ColaNet mobile — audit défensif, données locales.", 42f, 800f, gris)
            doc.finishPage(page)
            val fichier = java.io.File(getExternalFilesDir(null), "ColaNet_Rapport.pdf")
            java.io.FileOutputStream(fichier).use { doc.writeTo(it) }
            doc.close()
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", fichier)
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, "Partager le rapport PDF"))
            statut.text = "PDF créé : ${fichier.name} 📄"
        } catch (e: Exception) { statut.text = "PDF impossible : ${e.message}" }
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
            runOnUiThread {
                debitTexte = texte; statut.text = texte
                val heure = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(Date())
                val anciennes = (prefs().getString("histo_debit", "") ?: "").lines()
                    .filter { it.isNotBlank() }.take(7)
                prefs().edit().putString("histo_debit",
                    (listOf("$heure · $texte") + anciennes).joinToString("\n")).apply()
                afficher()
            }
        }
    }
}
