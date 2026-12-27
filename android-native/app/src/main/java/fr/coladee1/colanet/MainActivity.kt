package fr.coladee1.colanet

import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.media.MediaPlayer
import android.text.Editable
import android.text.TextWatcher
import java.io.File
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
import android.view.MotionEvent
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.View
import android.widget.*
import java.io.BufferedInputStream
import java.net.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.*
import kotlin.concurrent.thread
import kotlin.math.*

// Couleurs du theme : tout derive de l'accent choisi (rouge, bleu, vert...)
fun melangerCouleur(a: Int, b: Int, partB: Float): Int {
    val t = partB.coerceIn(0f, 1f)
    fun canal(x: Int, y: Int) = (x + (y - x) * t).toInt().coerceIn(0, 255)
    return Color.rgb(canal(Color.red(a), Color.red(b)),
        canal(Color.green(a), Color.green(b)), canal(Color.blue(a), Color.blue(b)))
}
fun assombrirCouleur(c: Int, part: Float) = melangerCouleur(c, Color.BLACK, part)
fun eclaircirCouleur(c: Int, part: Float) = melangerCouleur(c, Color.WHITE, part)
fun avecAlpha(c: Int, alpha: Int) = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
// Texte lisible sur l'accent : noir sur jaune/cyan/vert clair, blanc sinon
fun texteSurCouleur(c: Int): Int {
    val lum = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0
    return if (lum > 0.55) Color.BLACK else Color.WHITE
}

// Animation d'entree des graphiques : une fois, pas a chaque rafraichissement
object AnimGraphiques { val derniers = mutableMapOf<String, Long>() }
fun animerProgression(vue: View, maj: (Float) -> Unit): ValueAnimator? {
    val cle = vue.javaClass.simpleName
    val maintenant = System.currentTimeMillis()
    val dernier = AnimGraphiques.derniers[cle] ?: 0L
    AnimGraphiques.derniers[cle] = maintenant
    if (maintenant - dernier < 3000) { maj(1f); return null }
    maj(0f)
    return ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 700; interpolator = DecelerateInterpolator(1.6f)
        addUpdateListener { maj(it.animatedValue as Float) }
        start()
    }
}

data class Appareil(val ip: String, val nom: String, val ports: List<Int>) {
    val risque: Int get() = ports.maxOfOrNull { MainActivity.PENALITES[it] ?: 0 } ?: 0
    val niveau: String get() = when {
        risque >= 15 -> "CRITIQUE"; risque >= 8 -> "ÉLEVÉ"
        risque >= 3 -> "MOYEN"; else -> "FAIBLE"
    }
}


class FondVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
    }
}

class CarteVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animP = 0f
    private var animateur: ValueAnimator? = null
    override fun onAttachedToWindow() { super.onAttachedToWindow()
        animateur?.cancel(); animateur = animerProgression(this) { animP = it; invalidate() } }
    override fun onDetachedFromWindow() { animateur?.cancel(); super.onDetachedFromWindow() }
    private var bulles: List<Triple<Appareil, Float, Float>> = emptyList()
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val proche = bulles.minByOrNull { (_, x, y) ->
                (event.x - x) * (event.x - x) + (event.y - y) * (event.y - y) }
            if (proche != null) {
                val dx = event.x - proche.second; val dy = event.y - proche.third
                if (dx * dx + dy * dy <= 110f * 110f) {
                    activite.ficheAppareil(proche.first); performClick(); return true
                }
            }
        }
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val fond = GradientDrawable().apply {
            setColor(Color.parseColor("#0a0a0c")); cornerRadius = 48f
            setStroke(2, avecAlpha(Color.parseColor(activite.accent()), 170))
        }
        fond.setBounds(0, 0, width, height); fond.draw(canvas)
        val appareils = activite.appareils
        if (appareils.isEmpty()) {
            bulles = emptyList()
            pinceau.color = eclaircirCouleur(Color.parseColor(activite.accent()), 0.30f)
            pinceau.textSize = 44f; pinceau.typeface = Typeface.DEFAULT_BOLD
            pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText("🫧 Aucun appareil pour l'instant", width / 2f, height / 2f - 30f, pinceau)
            pinceau.color = Color.parseColor("#c9c9d1"); pinceau.textSize = 36f
            pinceau.typeface = Typeface.DEFAULT
            canvas.drawText("Lance une analyse, les bulles reliées apparaîtront ici",
                width / 2f, height / 2f + 36f, pinceau)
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
        bulles = autres.mapIndexed { i, app -> Triple(app, positions[i].first, positions[i].second) } +
            Triple(passerelle, cx, cy)
        pinceau.style = Paint.Style.STROKE; pinceau.strokeWidth = 4f
        pinceau.color = avecAlpha(accent, 130)
        positions.forEach { (x, y) -> canvas.drawLine(cx, cy, x, y, pinceau) }
        pinceau.style = Paint.Style.FILL
        autres.forEachIndexed { i, app ->
            val (x, y) = positions[i]
            val inconnu = app.ip !in activite.connus
            pinceau.color = Color.parseColor(when {
                inconnu -> "#ff8a1e"; app.risque >= 15 -> "#ff2d3f"
                app.risque >= 8 -> "#ff8a1e"; app.risque >= 3 -> "#ffd21e"
                else -> activite.accent()
            })
            canvas.drawCircle(x, y, 44f * (0.35f + 0.65f * animP), pinceau)
            pinceau.color = Color.argb(140, 255, 255, 255)
            canvas.drawOval(x - 28f, y - 34f, x + 2f, y - 12f, pinceau)
            pinceau.color = Color.WHITE; pinceau.textSize = 30f; pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText(app.nom.ifEmpty { app.ip }, x, y + 82f, pinceau)
            pinceau.color = Color.parseColor("#c9c9d1"); pinceau.textSize = 26f
            canvas.drawText(app.ip, x, y + 116f, pinceau)
        }
        pinceau.color = accent; canvas.drawCircle(cx, cy, 64f * (0.35f + 0.65f * animP), pinceau)
        pinceau.color = Color.argb(140, 255, 255, 255)
        canvas.drawOval(cx - 40f, cy - 50f, cx + 4f, cy - 18f, pinceau)
        pinceau.color = Color.WHITE; pinceau.textSize = 32f; pinceau.textAlign = Paint.Align.CENTER
        canvas.drawText("Box / Passerelle", cx, cy + 108f, pinceau)
        pinceau.color = Color.parseColor("#c9c9d1"); pinceau.textSize = 27f
        canvas.drawText(passerelle.ip, cx, cy + 142f, pinceau)
    }
}


class GraphiqueVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animP = 0f
    private var animateur: ValueAnimator? = null
    override fun onAttachedToWindow() { super.onAttachedToWindow()
        animateur?.cancel(); animateur = animerProgression(this) { animP = it; invalidate() } }
    override fun onDetachedFromWindow() { animateur?.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val fond = GradientDrawable().apply {
            setColor(Color.parseColor("#0a0a0c")); cornerRadius = 44f
            setStroke(2, avecAlpha(Color.parseColor(activite.accent()), 170))
        }
        fond.setBounds(0, 0, width, height); fond.draw(canvas)
        canvas.clipRect(0f, 0f, width * (0.08f + 0.92f * animP), height.toFloat())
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
        for ((index, couleur) in listOf(0 to activite.accent(), 1 to "#f2f2f5")) {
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
        val fond = GradientDrawable().apply {
            setColor(Color.BLACK); cornerRadius = 44f; setStroke(3, accent)
        }
        fond.setBounds(4, 4, width - 4, height - 4); fond.draw(canvas)
        val cx = width / 2f; val haut = height * 0.10f; val bas = height * 0.90f
        val demi = width * 0.30f
        val canette = GradientDrawable().apply {
            setColor(accent); cornerRadius = 34f; setStroke(3, Color.argb(180, 255, 255, 255))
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
        pinceau.color = avecAlpha(texteSurCouleur(accent), 215)
        val liens = listOf(0 to 1, 0 to 2, 1 to 3, 2 to 3, 1 to 4, 3 to 5, 4 to 6, 5 to 6, 3 to 6)
        liens.forEach { (a, b) -> canvas.drawLine(noeuds[a].first, noeuds[a].second, noeuds[b].first, noeuds[b].second, pinceau) }
        pinceau.style = Paint.Style.FILL; pinceau.color = texteSurCouleur(accent)
        noeuds.forEach { (x, y) -> canvas.drawCircle(x, y, 9f, pinceau) }
        pinceau.color = Color.argb(120, 255, 255, 255)
        canvas.drawOval(cx - demi * 0.75f, haut + 24f, cx - demi * 0.15f, haut + (bas - haut) * 0.45f, pinceau)
    }
}

class JaugeVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animP = 0f
    private var animateur: ValueAnimator? = null
    override fun onAttachedToWindow() { super.onAttachedToWindow()
        animateur?.cancel(); animateur = animerProgression(this) { animP = it; invalidate() } }
    override fun onDetachedFromWindow() { animateur?.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height * 0.72f
        val rayon = min(width * 0.42f, height * 0.62f)
        val rect = RectF(cx - rayon, cy - rayon, cx + rayon, cy + rayon)
        // halo couleur du theme
        val accent = Color.parseColor(activite.accent())
        pinceau.style = Paint.Style.STROKE; pinceau.strokeCap = Paint.Cap.ROUND
        pinceau.color = avecAlpha(accent, 50); pinceau.strokeWidth = 54f
        canvas.drawArc(rect, 180f, 180f, false, pinceau)
        // piste
        pinceau.color = Color.parseColor("#26262e"); pinceau.strokeWidth = 34f
        canvas.drawArc(rect, 180f, 180f, false, pinceau)
        // arc néon dégradé dans la couleur du thème
        val valeur = activite.jaugeValeurMb()
        val frac = (valeur / 1000.0).coerceIn(0.0, 1.0).toFloat() * animP
        val degrade = SweepGradient(cx, cy,
            intArrayOf(assombrirCouleur(accent, 0.35f), accent,
                eclaircirCouleur(accent, 0.35f), Color.WHITE),
            floatArrayOf(0f, 0.35f, 0.65f, 1f))
        val matrice = Matrix(); matrice.preRotate(180f, cx, cy); degrade.setLocalMatrix(matrice)
        pinceau.shader = degrade; pinceau.strokeWidth = 34f
        if (frac > 0.01f) canvas.drawArc(rect, 180f, 180f * frac, false, pinceau)
        pinceau.shader = null
        // graduations
        pinceau.color = Color.parseColor("#555560"); pinceau.strokeWidth = 3f
        for (i in 0..27) {
            val a = Math.toRadians((180 + i * 180.0 / 27).toDouble())
            val r1 = rayon + 34f; val r2 = rayon + if (i % 3 == 0) 56f else 46f
            canvas.drawLine(cx + r1 * cos(a).toFloat(), cy + r1 * sin(a).toFloat(),
                cx + r2 * cos(a).toFloat(), cy + r2 * sin(a).toFloat(), pinceau)
        }
        // point lumineux
        if (frac > 0.01f) {
            val a = Math.toRadians((180 + 180 * frac).toDouble())
            val x = cx + rayon * cos(a).toFloat(); val y = cy + rayon * sin(a).toFloat()
            pinceau.style = Paint.Style.FILL; pinceau.color = Color.argb(90, 255, 255, 255)
            canvas.drawCircle(x, y, 30f, pinceau)
            pinceau.color = Color.WHITE; canvas.drawCircle(x, y, 15f, pinceau)
        }
        pinceau.style = Paint.Style.FILL; pinceau.textAlign = Paint.Align.CENTER
        pinceau.color = Color.parseColor("#9a9aa5"); pinceau.textSize = 34f
        canvas.drawText("", cx, cy - rayon * 0.42f, pinceau)
        pinceau.color = Color.WHITE; pinceau.typeface = Typeface.DEFAULT_BOLD
        pinceau.textSize = if (valeur >= 100) 150f else 170f
        canvas.drawText(if (valeur > 0) "%.0f".format(valeur * animP) else "—", cx - 30f, cy + 60f, pinceau)
        pinceau.textSize = 44f; pinceau.typeface = Typeface.DEFAULT
        canvas.drawText("Mb/s", cx + rayon * 0.52f, cy + 60f, pinceau)
        pinceau.color = Color.parseColor("#a8a8b3"); pinceau.textSize = 32f
        canvas.drawText("Débit descendant", cx, cy + rayon * 0.38f, pinceau)
    }
}

class WifiArcsVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animP = 0f
    private var animateur: ValueAnimator? = null
    override fun onAttachedToWindow() { super.onAttachedToWindow()
        animateur?.cancel(); animateur = animerProgression(this) { animP = it; invalidate() } }
    override fun onDetachedFromWindow() { animateur?.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height * 0.78f
        val accent = Color.parseColor(activite.accent())
        // anneau halo couleur du theme
        pinceau.style = Paint.Style.STROKE; pinceau.strokeWidth = 3f
        pinceau.color = avecAlpha(accent, 80)
        canvas.drawCircle(cx, height * 0.52f, min(width, height) * 0.48f, pinceau)
        pinceau.color = avecAlpha(accent, 40)
        canvas.drawCircle(cx, height * 0.52f, min(width, height) * 0.40f, pinceau)
        val force = activite.netWifiForce.coerceIn(0, 100) / 100f
        pinceau.strokeCap = Paint.Cap.ROUND
        for (i in 0..2) {
            val rayon = (0.22f + i * 0.20f) * width
            val actif = force > i / 3f
            pinceau.strokeWidth = width * 0.075f
            pinceau.color = if (actif) avecAlpha(accent, 80) else Color.parseColor("#26262e")
            val r = RectF(cx - rayon, cy - rayon, cx + rayon, cy + rayon)
            canvas.drawArc(r, 205f, 130f * animP, false, pinceau)
            if (actif) {
                val degrade = LinearGradient(cx - rayon, cy, cx + rayon, cy,
                    accent, Color.WHITE, Shader.TileMode.CLAMP)
                pinceau.shader = degrade; pinceau.strokeWidth = width * 0.062f
                canvas.drawArc(r, 205f, 130f * animP, false, pinceau)
                pinceau.shader = null
            }
        }
        pinceau.style = Paint.Style.FILL
        pinceau.color = avecAlpha(eclaircirCouleur(accent, 0.25f), 110); canvas.drawCircle(cx, cy, width * 0.085f, pinceau)
        pinceau.color = Color.WHITE; canvas.drawCircle(cx, cy, width * 0.052f, pinceau)
    }
}

class CanauxVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animP = 0f
    private var animateur: ValueAnimator? = null
    override fun onAttachedToWindow() { super.onAttachedToWindow()
        animateur?.cancel(); animateur = animerProgression(this) { animP = it; invalidate() } }
    override fun onDetachedFromWindow() { animateur?.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val canaux = activite.netCanaux
        val base = height - 64f; val haut = 70f
        pinceau.style = Paint.Style.STROKE; pinceau.strokeWidth = 2f
        pinceau.color = Color.parseColor("#2c2c34")
        for (i in 0..3) {
            val y = haut + (base - haut) * i / 3f
            canvas.drawLine(20f, y, width - 20f, y, pinceau)
        }
        if (canaux.isEmpty()) {
            pinceau.style = Paint.Style.FILL; pinceau.color = Color.parseColor("#a8a8b3")
            pinceau.textSize = 36f; pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText("Touche Scanner pour voir les canaux", width / 2f, height / 2f, pinceau)
            return
        }
        val n = canaux.size; val pas = (width - 60f) / n; val larg = pas * 0.58f
        val maxi = max(1, canaux.maxOf { it.second })
        canaux.forEachIndexed { i, (canal, charge) ->
            val x = 30f + pas * i + (pas - larg) / 2f
            val h = (base - haut) * (0.18f + 0.82f * charge / maxi) * ((animP * 1.35f - i * 0.06f).coerceIn(0f, 1f))
            val accent = Color.parseColor(activite.accent())
            val couleur = when { charge <= maxi / 3 -> assombrirCouleur(accent, 0.55f)
                charge <= maxi * 2 / 3 -> assombrirCouleur(accent, 0.22f); else -> accent }
            val barre = GradientDrawable().apply { setColor(couleur)
                cornerRadii = floatArrayOf(26f, 26f, 26f, 26f, 0f, 0f, 0f, 0f)
            }
            barre.setBounds(x.toInt(), (base - h).toInt(), (x + larg).toInt(), base.toInt())
            barre.draw(canvas)
            pinceau.style = Paint.Style.FILL; pinceau.color = Color.parseColor("#c9c9d1")
            pinceau.textSize = 32f; pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText("$canal", x + larg / 2f, height - 16f, pinceau)
        }
    }
}

class PingVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animP = 0f
    private var animateur: ValueAnimator? = null
    override fun onAttachedToWindow() { super.onAttachedToWindow()
        animateur?.cancel(); animateur = animerProgression(this) { animP = it; invalidate() } }
    override fun onDetachedFromWindow() { animateur?.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.clipRect(0f, 0f, width * (0.08f + 0.92f * animP), height.toFloat())
        val mesures = activite.netPing.filter { it >= 0 }
        val base = height - 56f; val haut = 36f
        pinceau.style = Paint.Style.STROKE; pinceau.strokeWidth = 2f
        pinceau.color = Color.parseColor("#2c2c34")
        for (i in 0..3) {
            val y = haut + (base - haut) * i / 3f
            canvas.drawLine(24f, y, width - 24f, y, pinceau)
        }
        if (mesures.size < 2) {
            pinceau.style = Paint.Style.FILL; pinceau.color = Color.parseColor("#a8a8b3")
            pinceau.textSize = 36f; pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText("Mesure du ping en cours…", width / 2f, height / 2f, pinceau)
            return
        }
        val maxi = max(20.0, mesures.max().toDouble() * 1.25)
        val points = mesures.mapIndexed { i, v ->
            (36f + (width - 72f) * i / max(1, mesures.size - 1)) to
                (base - (base - haut) * (v / maxi).toFloat()) }
        val chemin = Path(); chemin.moveTo(points[0].first, points[0].second)
        for (i in 1 until points.size) {
            val (x0, y0) = points[i - 1]; val (x1, y1) = points[i]
            val mx = (x0 + x1) / 2f
            chemin.cubicTo(mx, y0, mx, y1, x1, y1)
        }
        val zone = Path(chemin); zone.lineTo(width - 36f, base); zone.lineTo(36f, base); zone.close()
        val accent = Color.parseColor(activite.accent())
        pinceau.style = Paint.Style.FILL; pinceau.color = avecAlpha(accent, 85)
        canvas.drawPath(zone, pinceau)
        pinceau.style = Paint.Style.STROKE; pinceau.color = accent
        pinceau.strokeWidth = 6f; pinceau.strokeCap = Paint.Cap.ROUND; pinceau.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(chemin, pinceau)
        val dernierY = base - (base - haut) * (mesures.last() / maxi).toFloat()
        pinceau.style = Paint.Style.FILL; pinceau.color = Color.argb(90, 255, 255, 255)
        canvas.drawCircle(width - 36f, dernierY, 24f, pinceau)
        pinceau.color = Color.WHITE; canvas.drawCircle(width - 36f, dernierY, 12f, pinceau)
        pinceau.color = Color.parseColor("#a8a8b3"); pinceau.textSize = 30f
        val labels = if (activite.statsPingLabels) listOf("00h", "06h", "12h", "18h", "Maintenant") else listOf("-60s", "-45s", "-30s", "-15s", "Maintenant")
        labels.forEachIndexed { i, lab ->
            pinceau.textAlign = when (i) { 0 -> Paint.Align.LEFT; 4 -> Paint.Align.RIGHT; else -> Paint.Align.CENTER }
            canvas.drawText(lab, 24f + (width - 48f) * i / 4f, height - 10f, pinceau) }
    }
}

class BarresVue(ctx: Context, val activite: MainActivity) : View(ctx) {
    private val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animP = 0f
    private var animateur: ValueAnimator? = null
    override fun onAttachedToWindow() { super.onAttachedToWindow()
        animateur?.cancel(); animateur = animerProgression(this) { animP = it; invalidate() } }
    override fun onDetachedFromWindow() { animateur?.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val valeurs = activite.netHistoriqueValeurs
        val base = height - 64f; val haut = 64f
        if (valeurs.isEmpty() || valeurs.all { it <= 0 }) {
            pinceau.color = Color.parseColor("#a8a8b3"); pinceau.textSize = 36f
            pinceau.textAlign = Paint.Align.CENTER
            canvas.drawText("Historique en cours de relevé", width / 2f, height / 2f, pinceau)
            return
        }
        val maxi = max(1.0, valeurs.max())
        val n = valeurs.size; val pas = (width - 60f) / n; val larg = pas * 0.60f
        val jours = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
        valeurs.forEachIndexed { i, v ->
            val x = 30f + pas * i + (pas - larg) / 2f
            val h = (base - haut) * (0.10f + 0.90f * (v / maxi).toFloat()) * ((animP * 1.4f - i * 0.07f).coerceIn(0f, 1f))
            val dernier = i == n - 1
            val accent = Color.parseColor(activite.accent())
            val barre = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(eclaircirCouleur(accent, 0.25f), assombrirCouleur(accent, 0.45f))).apply {
                cornerRadii = floatArrayOf(24f, 24f, 24f, 24f, 8f, 8f, 8f, 8f)
                if (dernier) setStroke(3, Color.parseColor("#ffffff"))
            }
            barre.setBounds(x.toInt(), (base - h).toInt(), (x + larg).toInt(), base.toInt())
            barre.draw(canvas)
            pinceau.color = Color.parseColor("#a8a8b3"); pinceau.textSize = 30f
            pinceau.textAlign = Paint.Align.CENTER
            val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, i - (n - 1))
            val jour = jours[(cal.get(Calendar.DAY_OF_WEEK) + 5) % 7]
            canvas.drawText(jour, x + larg / 2f, height - 14f, pinceau)
        }
    }
}


data class ScannerSiteResultat(
    val hote: String, val statut: String, val score: Int, val detailScore: List<String>,
    val temps: String, val codeHttp: Int, val urlFinale: String, val titre: String,
    val ips: List<String>, val dns: Map<String, List<String>>,
    val ports: Map<Int, Boolean>, val ssl: String, val entetes: Map<String, Boolean>,
    val serveur: String)

class UabeaPreviewVue(ctx: Context, val activite: MainActivity, val go: UObjet, val sf: USf) : View(ctx) {
    private var angleX = -0.5f; private var angleY = 0.7f; private var zoom = 1f
    private var dernierX = 0f; private var dernierY = 0f; private var derniereDistance = 0f
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { dernierX = event.x; dernierY = event.y }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount >= 2) {
                    val dx = event.getX(0) - event.getX(1); val dy = event.getY(0) - event.getY(1)
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (derniereDistance > 0) zoom = (zoom * dist / derniereDistance).coerceIn(0.3f, 4f)
                    derniereDistance = dist
                } else {
                    angleY += (event.x - dernierX) * 0.01f
                    angleX = (angleX + (event.y - dernierY) * 0.01f).coerceIn(-1.4f, 1.4f)
                    dernierX = event.x; dernierY = event.y
                }
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { derniereDistance = 0f; performClick() }
        }
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val accent = activite.accentInt()
        canvas.drawColor(Color.parseColor("#0b84c4"))
        val pinceau = Paint(Paint.ANTI_ALIAS_FLAG)
        // grille sol
        pinceau.color = Color.argb(90, 255, 255, 255); pinceau.strokeWidth = 2f
        fun projeter(x: Float, y: Float, z: Float): Pair<Float, Float> {
            val cy = kotlin.math.cos(angleY); val sy = kotlin.math.sin(angleY)
            val cx = kotlin.math.cos(angleX); val sx = kotlin.math.sin(angleX)
            val x1 = x * cy - z * sy; val z1 = x * sy + z * cy
            val y1 = y * cx - z1 * sx; val z2 = y * sx + z1 * cx
            val echelle = minOf(width, height) * 0.34f * zoom / (1f + z2 * 0.08f)
            return width / 2f + x1 * echelle to height / 2f - y1 * echelle
        }
        for (i in -4..4) {
            val a = projeter(i.toFloat(), -1f, -4f); val b = projeter(i.toFloat(), -1f, 4f)
            canvas.drawLine(a.first, a.second, b.first, b.second, pinceau)
            val c = projeter(-4f, -1f, i.toFloat()); val d = projeter(4f, -1f, i.toFloat())
            canvas.drawLine(c.first, c.second, d.first, d.second, pinceau)
        }
        // cube filaire ombré de l'objet + enfants en points
        val sommets = listOf(
            Triple(-1f, -1f, -1f), Triple(1f, -1f, -1f), Triple(1f, 1f, -1f), Triple(-1f, 1f, -1f),
            Triple(-1f, -1f, 1f), Triple(1f, -1f, 1f), Triple(1f, 1f, 1f), Triple(-1f, 1f, 1f))
        val faces = listOf(listOf(0, 1, 2, 3), listOf(4, 5, 6, 7), listOf(0, 1, 5, 4),
            listOf(2, 3, 7, 6), listOf(1, 2, 6, 5), listOf(0, 3, 7, 4))
        val projetes = sommets.map { projeter(it.first, it.second, it.third) }
        faces.forEachIndexed { i, face ->
            val chemin = Path()
            face.forEachIndexed { j, idx ->
                val p = projetes[idx]
                if (j == 0) chemin.moveTo(p.first, p.second) else chemin.lineTo(p.first, p.second)
            }
            chemin.close()
            pinceau.style = Paint.Style.FILL
            pinceau.color = avecAlpha(if (i % 2 == 0) accent else assombrirCouleur(accent, 0.35f), 190)
            canvas.drawPath(chemin, pinceau)
            pinceau.style = Paint.Style.STROKE; pinceau.color = Color.WHITE; pinceau.strokeWidth = 3f
            canvas.drawPath(chemin, pinceau)
        }
        pinceau.style = Paint.Style.FILL; pinceau.color = Color.WHITE
        pinceau.textSize = 34f; pinceau.typeface = Typeface.DEFAULT_BOLD; pinceau.textAlign = Paint.Align.CENTER
        canvas.drawText(uNomAffiche(sf, go), width / 2f, 52f, pinceau)
        pinceau.textSize = 26f; pinceau.typeface = Typeface.DEFAULT
        canvas.drawText("drag = orbit · pinch = zoom", width / 2f, height - 28f, pinceau)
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
    private lateinit var navCadre: FrameLayout
    private lateinit var navPill: View
    private var pagePrecedente: String? = null
    private var navIndexPrecedent = 0
    private var navPillX = -1f
    private lateinit var statut: TextView
    private lateinit var progressionAnalyse: ProgressBar
    private var scanEnCours = false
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
    private var pingPeriode = "1 min"
    private var statsPeriode = "7 j"
    var statsPingLabels = false
    fun jaugeValeurMb(): Double = if (netDescMb > 0) netDescMb else debitDesc * 8 / 1e6
    private var captureResultat = ""
    private var captureOnglet = "flux" // flux | api
    private var apiFiltre = "Tout" // Tout | HTTP | HTTPS | JSON
    @Volatile private var demarrageProxyVpn = false
    private var apiRecherche = ""
    // Éditeur API personnalisée
    private var apiMethode = "GET"
    private var apiUrl = ""
    private var apiHeaders = "Content-Type: application/json"
    private var apiBody = "{\n  \n}"
    private var apiReponsePerso = ""
    private var apiEnvoiEnCours = false
    // Scanner site web (comme PC)
    private var scannerCible = "example.com"
    private var scannerEnCours = false
    private var scannerProgres = 0
    private var scannerStatut = ">_ Prêt. Sites publics ou à toi / autorisés uniquement."
    private var scannerResultat: ScannerSiteResultat? = null
    private var scannerJournal = mutableListOf<String>()
    private var captureFichier = ""
    // UABEA Unity mobile
    private var uabeaModele: UModele? = null
    private var uabeaFichier = ""
    private var uabeaSelection: UObjet? = null
    private var uabeaVue = "hierarchie"
    private var uabeaRecherche = ""
    private var uabeaStatut = "Ouvre un data.unity3d, un level ou un .assets de ton jeu."
    private var uabeaEnCours = false
    private var uabeaDiagnostic = ""
    private var uabeaLimite = 200
    private var uabeaOuverts = mutableSetOf<Long>()
    // UABEA parité PC (Scene 3D / Outils)
    private var uabeaChampRecherche: EditText? = null
    private var uabeaEtiquettes = true
    private var uabeaSceneEntrees: List<USceneEntree>? = null
    private var uabeaSceneCle = ""
    private var uabeaSceneChargement = false
    private var uabeaSceneCleChargement = ""
    private var uabeaSceneGeneration = 0
    private var uabeaSceneVueRef: UabeaSceneVue? = null
    private var uabeaPleinEcran = false
    private var racineVue: LinearLayout? = null
    private var enteteVue: LinearLayout? = null
    private var scrollVue: ScrollView? = null
    private var uabeaSceneSelVue: TextView? = null
    private var uabeaOutilPanneau = ""
    private var uabeaResultatsRecherche: List<Triple<String, USf, UObjet>> = emptyList()
    private var uabeaSons: List<UAudioInfo> = emptyList()
    private var uabeaLecteur: MediaPlayer? = null
    private var uabeaSonEnCours = ""
    private var uabeaTextures: List<UTextureInfo> = emptyList()
    private var uabeaTextureBitmaps = mutableMapOf<String, Bitmap>()
    private var uabeaTexturesEssayees = mutableSetOf<String>()
    private var uabeaTexturesChargement = false
    private var uabeaPendingTexte: String? = null
    private var uabeaPendingOctets: ByteArray? = null
    private var uabeaPendingParent: UObjet? = null
    private var uabeaPendingAudio: UAudioInfo? = null
    private var uabeaPendingTexture: UTextureInfo? = null
    private var uabeaPreviewGeo: UGeo? = null
    private var uabeaPreviewCle = ""
    private var uabeaPreviewPrete = false
    private var uabeaPreviewChargement = false
    // MetadataStringEditor mobile
    private var metaDoc: MetaDoc? = null
    private var metaStatut = "Ouvre le global-metadata.dat de ton jeu."
    private var metaRecherche = ""
    private var metaSelection = -1
    private var metaLimite = 200
    private var metaEnCours = false
    private var metaPolice: MetaPolice? = null
    private val metaAnnuler = mutableListOf<Triple<Int, String, String>>()
    private val metaRefaire = mutableListOf<Triple<Int, String, String>>()
    // Décompilateur APK mobile
    private var apkNom = ""
    private var apkOctets: ByteArray? = null
    private var apkInfos: ApkInfos? = null
    private var apkStatut = "Sélectionne un APK de ton jeu."
    private var apkLog = ""
    private var apkOnglet = "main"
    private var apkEnCours = false
    private var apkAnnuler = false
    private var apkFinal: ByteArray? = null
    private var apkFinalNom = ""
    private var apkDiagnosticPatch = ""
    private var apkZipalignApres = true
    private var apkSignerApres = true
    private var apkDossierDecompile: File? = null


    fun accent() = accents[accentIndex]
    fun accentInt() = Color.parseColor(accent())
    fun accentSombre() = assombrirCouleur(accentInt(), 0.30f)
    fun accentClair() = eclaircirCouleur(accentInt(), 0.30f)
    fun texteSurAccent() = texteSurCouleur(accentInt())
    private fun hex(c: Int) = "#%06x".format(c and 0xffffff)
    fun accentClairHex() = hex(accentClair())
    // Elements permanents a recolorer immediatement quand le theme change
    private var fondVue: FondVue? = null
    private var logoEntete: LogoVue? = null
    private val boutonsEntete = mutableListOf<Button>()
    private fun prefs() = getSharedPreferences("colanet", MODE_PRIVATE)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun verre(couleur: String = "#0a0a0c", rayon: Float = 84f): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(couleur))
            cornerRadius = rayon
            setStroke(dp(1), accentInt())
        }

    private fun fondDegrade(): GradientDrawable =
        GradientDrawable().apply { setColor(Color.BLACK) }

    private fun texte(t: String, taille: Float = 16f, couleur: String = "#ffffff",
                      gras: Boolean = false): TextView = TextView(this).apply {
        text = t; textSize = if (taille < 20f) taille + 2f else taille; setTextColor(Color.parseColor(couleur))
        if (gras) typeface = Typeface.DEFAULT_BOLD
    }

    // Pression ressort : s'enfonce puis rebondit, sans bloquer le clic
    private fun pressionRessort(v: View) {
        v.setOnTouchListener { vue, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> vue.animate().scaleX(0.96f).scaleY(0.96f)
                    .setDuration(90).setInterpolator(DecelerateInterpolator()).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> vue.animate()
                    .scaleX(1f).scaleY(1f).setDuration(260)
                    .setInterpolator(OvershootInterpolator(2.2f)).start()
            }
            false
        }
    }

    private fun animerEntreePage(sens: Int) {
        // Cartes en cascade : fondu + glissement + leger ressort
        for (i in 0 until contenu.childCount) {
            val enfant = contenu.getChildAt(i)
            enfant.alpha = 0f
            enfant.translationX = sens * dp(26).toFloat()
            enfant.translationY = dp(20).toFloat()
            enfant.scaleX = 0.985f; enfant.scaleY = 0.985f
            enfant.animate().alpha(1f).translationX(0f).translationY(0f)
                .scaleX(1f).scaleY(1f)
                .setStartDelay(min(i, 8) * 45L).setDuration(430)
                .setInterpolator(OvershootInterpolator(0.9f)).start()
            // Lignes de liste dans les cartes, decalees aussi
            if (enfant is LinearLayout) {
                for (j in 0 until min(enfant.childCount, 10)) {
                    val ligne = enfant.getChildAt(j)
                    if (ligne is LinearLayout && ligne.isClickable) {
                        ligne.alpha = 0f; ligne.translationY = dp(12).toFloat()
                        ligne.animate().alpha(1f).translationY(0f)
                            .setStartDelay(min(i, 8) * 45L + j * 35L).setDuration(360)
                            .setInterpolator(DecelerateInterpolator(1.5f)).start()
                    }
                }
            }
        }
    }

    private fun appliquerPression(v: View) {
        if (v.isClickable && v !is EditText) pressionRessort(v)
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) appliquerPression(v.getChildAt(i))
    }

    private fun bouton(t: String, action: () -> Unit): Button = Button(this).apply {
        text = t; textSize = 17f; isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        val principal = listOf("Lancer", "Appliquer", "Démarrer", "Commencer", "▶").any { t.contains(it) }
        setTextColor(if (principal) texteSurAccent() else Color.WHITE)
        background = if (principal) GradientDrawable().apply {
            setColor(accentInt()); cornerRadius = 999f
        } else verre("#111114", 999f)
        elevation = 0f
        setPadding(dp(18), dp(14), dp(18), dp(14))
        if (scanEnCours && t.contains("analyse", ignoreCase = true)) {
            isEnabled = false; alpha = 0.55f
        }
        setOnClickListener { action() }
        pressionRessort(this)
    }

    private fun carte(titre: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = verre()
            setPadding(dp(20), dp(18), dp(20), dp(20))
            elevation = 0f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) }
        }
        c.addView(texte(titre, 13f, "#c9c9d1", true).apply { letterSpacing = 0.14f; setPadding(0,0,0,dp(10)) })
        return c
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentIndex = prefs().getInt("theme", 0).coerceIn(0, accents.size - 1)
        connus = prefs().getStringSet("connus", emptySet()) ?: emptySet()
        cibleTexte = reseauLocal()
        val racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(18), dp(14), dp(18), 0)
        }
        racineVue = racine
        val entete = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        logoEntete = LogoVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(64))
        }
        entete.addView(logoEntete)
        val titresEntete = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        titresEntete.addView(texte("", 34f, "#ffffff", true).apply {
            val ss = android.text.SpannableString("ColaNet")
            ss.setSpan(android.text.style.ForegroundColorSpan(Color.WHITE), 0, 4, 0)
            ss.setSpan(android.text.style.ForegroundColorSpan(accentInt()), 4, 7, 0)
            text = ss })
        titresEntete.addView(texte("Réseau • Contrôle • Simplicité", 12f, accentClairHex()))
        entete.addView(titresEntete)
        for ((icone, cible) in listOf("🔔" to "internet", "👤" to "plus")) {
            val bEntete = Button(this).apply {
                text = icone; textSize = 18f; setTextColor(Color.WHITE); isAllCaps = false
                background = verre("#111114", 999f); minWidth = 0; minimumWidth = 0
                setOnClickListener { page = cible; afficher() }
                pressionRessort(this)
                layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)).apply { leftMargin = dp(10) }
            }
            boutonsEntete.add(bEntete); entete.addView(bEntete)
        }
        enteteVue = entete
        racine.addView(entete)
        bandeauIp = texte("🌍 IP publique : $ipPublique", 12f, "#a8a8b3").apply {
            background = verre("#111114", 999f); setPadding(dp(16), dp(10), dp(16), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
            setOnClickListener { resoudreIpPublique() }
        }
        bandeauIp.visibility = View.GONE; racine.addView(bandeauIp)
        statut = texte("Prêt. Ton réseau local uniquement.", 14f, "#ffffff", true).apply {
            background = verre("#111114", 999f)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        racine.addView(statut)
        progressionAnalyse = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 254; progress = 0; visibility = View.GONE
            progressTintList = android.content.res.ColorStateList.valueOf(accentInt())
            layoutParams = LinearLayout.LayoutParams(-1, dp(10)).apply { topMargin = dp(8) }
        }
        racine.addView(progressionAnalyse)
        contenu = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scrollVue = ScrollView(this).apply {
            addView(contenu)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 12 }
        }
        racine.addView(scrollVue)
        navCadre = FrameLayout(this).apply {
            background = verre("#111114", 999f); elevation = 0f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(16); topMargin = dp(8)
            }
        }
        navPill = View(this).apply {
            background = GradientDrawable().apply { setColor(accentInt()); cornerRadius = 999f }
        }
        navCadre.addView(navPill, FrameLayout.LayoutParams(dp(80), dp(76)).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL; leftMargin = dp(6) })
        nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setPadding(dp(6), dp(6), dp(6), dp(6))
            gravity = Gravity.CENTER_VERTICAL
        }
        navCadre.addView(nav, FrameLayout.LayoutParams(-1, -2))
        racine.addView(navCadre)
        val cadre = FrameLayout(this)
        fondVue = FondVue(this, this)
        cadre.addView(fondVue, FrameLayout.LayoutParams(-1, -1))
        cadre.addView(racine, FrameLayout.LayoutParams(-1, -1))
        setContentView(cadre)
        resoudreIpPublique()
        afficher()
    }

    private fun banniere(): LinearLayout {
        val b = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = verre("#111114", 84f); setPadding(dp(18), dp(18), dp(20), dp(18)); elevation = 0f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) }
        }
        b.addView(LogoVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(76), dp(104))
        })
        val textes = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        textes.addView(texte("ColaNet", 38f, "#ffffff", true))
        textes.addView(texte("Ton réseau, en un coup d'œil.", 17f, accentClairHex(), true)
            .apply { setPadding(0, 4, 0, 8) })
        val bas = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bas.addView(texte("PC + mobile", 14f, "#c9c9d1")
            .apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        bas.addView(texte("● Réseau actif", 13f, "#2ee66b", true).apply {
            background = verre("#111114", 999f); setPadding(dp(12), dp(6), dp(12), dp(6))
        })
        textes.addView(bas)
        b.addView(textes)
        return b
    }

    private fun appliquerPleinEcran() {
        val plein = uabeaPleinEcran && page == "uabea" && uabeaVue == "scene"
        enteteVue?.visibility = if (plein) View.GONE else View.VISIBLE
        if (::statut.isInitialized) statut.visibility = if (plein) View.GONE else View.VISIBLE
        if (::navCadre.isInitialized) navCadre.visibility = if (plein) View.GONE else View.VISIBLE
        racineVue?.setPadding(if (plein) 0 else dp(18), if (plein) 0 else dp(14),
            if (plein) 0 else dp(18), 0)
        (scrollVue?.layoutParams as? LinearLayout.LayoutParams)?.topMargin = if (plein) 0 else 12
        requestedOrientation = if (plein)
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (plein)
            (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        else View.SYSTEM_UI_FLAG_VISIBLE
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (uabeaPleinEcran) {
            uabeaPleinEcran = false; afficher()
        } else super.onBackPressed()
    }

    private fun afficher() {
        appliquerPleinEcran()
        val changementPage = page != pagePrecedente
        val ordreNav = listOf("dashboard", "stats", "appareils", "plus")
        val indexNavBrut = ordreNav.indexOf(page)
        val indexNav = if (indexNavBrut < 0) navIndexPrecedent else indexNavBrut
        val sens = if (indexNav >= navIndexPrecedent) 1 else -1
        contenu.removeAllViews(); nav.removeAllViews()
        val pages = listOf(Triple("dashboard", "🏠", "Accueil"), Triple("stats", "📊", "Stats"),
            Triple("appareils", "📱", "Appareils"), Triple("plus", "⚙️", "Réglages"))
        pages.forEach { (cle, icone, libelle) ->
            val actif = cle == page
            nav.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                isClickable = true; isFocusable = true
                setPadding(0, dp(8), 0, dp(8))
                background = null
                addView(texte(icone, 24f, if (actif) hex(texteSurAccent()) else "#c9c9d1", true).apply {
                    gravity = Gravity.CENTER; maxLines = 1 })
                addView(texte(libelle, 14f, if (actif) hex(texteSurAccent()) else "#c9c9d1", true).apply {
                    gravity = Gravity.CENTER; maxLines = 1; setPadding(0, dp(2), 0, 0) })
                setOnClickListener { page = cle; afficher() }
                layoutParams = LinearLayout.LayoutParams(0, dp(76), 1f).apply {
                    leftMargin = 3; rightMargin = 3 }
            })
        }
        // Pilule active qui glisse jusqu'a l'onglet choisi ; hors onglets
        // (UABEA, Sécurité…) aucune pilule : Accueil ne doit pas paraître actif.
        navPill.visibility = if (indexNavBrut < 0) View.GONE else View.VISIBLE
        navPill.background = GradientDrawable().apply { setColor(accentInt()); cornerRadius = 999f }
        nav.post {
            val largeurItem = (nav.width - dp(12)) / 4f
            val cibleX = indexNav * largeurItem
            val lp = navPill.layoutParams as FrameLayout.LayoutParams
            lp.width = (largeurItem - dp(6)).toInt(); lp.height = dp(76)
            navPill.layoutParams = lp
            if (navPillX < 0f) { navPill.translationX = cibleX }
            else navPill.animate().translationX(cibleX).setDuration(380)
                .setInterpolator(OvershootInterpolator(1.1f)).start()
            navPillX = cibleX
        }
        val titres = mapOf(
            "dashboard" to ("Accueil" to "Ton réseau en un coup d'œil"),
            "appareils" to ("Appareils" to "Qui est connecté chez toi"),
            "carte" to ("Carte du réseau" to "Les appareils reliés ensemble, en bulles"),
            "securite" to ("Sécurité" to "Les points à vérifier"),
            "bluetooth" to ("Bluetooth" to "Appareils sans fil autour de toi"),
            "limiteur" to ("Limiteur" to "Débit en direct, comme NetLimiter"),
            "capture" to ("Capture" to "Domaines et trafic en direct"),
            "internet" to ("Internet" to "Vitesse, ping, Wi-Fi, qui consomme"),
            "scanner" to ("Scanner site web" to "En ligne, DNS, SSL, ports et sécurité d'un site"),
            "uabea" to ("UABEA Unity" to "Éditeur Unity intégré : bundles, levels, scripts"),
            "metadata" to ("MetadataStringEditor" to "Textes du jeu : global-metadata.dat, couleurs, caractères"),
            "apk" to ("Décompilateur APK" to "Comme APK Easy Tool : décompile, compile, signe"),
            "stats" to ("Statistiques" to "Suivez les performances de votre réseau."),
            "historique" to ("Historique" to "Consommation et présence, jour par jour"),
            "plus" to ("Réglages" to "Thèmes, Wi-Fi et réglages"))
        val (titrePage, sousTitre) = titres[page] ?: ("ColaNet" to "")
        val pleinScene = uabeaPleinEcran && page == "uabea" && uabeaVue == "scene"
        if (pleinScene) {
            // Scene plein écran : aucun titre, la vue prend toute la hauteur.
        } else if (page == "dashboard") {
            val ligneTitre = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL; setPadding(dp(4), dp(18), dp(4), dp(2)) }
            ligneTitre.addView(texte("Accueil", 36f, "#ffffff", true).apply {
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            ligneTitre.addView(texte(if (etaitEnLigne) "●  En ligne  ›" else "●  Hors ligne  ›",
                15f, "#ffffff", true).apply {
                background = verre("#05070c", 999f); setPadding(dp(16), dp(10), dp(16), dp(10)) })
            contenu.addView(ligneTitre)
            contenu.addView(texte("Bon retour, votre réseau est sous contrôle.", 16f, accentClairHex()).apply {
                setPadding(dp(4), dp(4), dp(4), dp(18)) })
        } else if (page == "stats") {
            val ligneTitre = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL; setPadding(dp(4), dp(18), dp(4), dp(2)) }
            ligneTitre.addView(texte("Statistiques", 34f, "#ffffff", true).apply {
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            val sel = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                background = GradientDrawable().apply { setColor(Color.parseColor("#050b18"))
                    cornerRadius = 36f; setStroke(dp(1), Color.parseColor("#22304a")) }
                setPadding(dp(3), dp(3), dp(3), dp(3)) }
            for (periode in listOf("24 h", "7 j", "30 j")) {
                sel.addView(texte(periode, 13f,
                    if (periode == statsPeriode) "#ffffff" else "#a8c4e8", true).apply {
                    gravity = Gravity.CENTER; isClickable = true
                    background = if (periode == statsPeriode) GradientDrawable().apply {
                        setColor(accentInt()); cornerRadius = 32f } else null
                    setPadding(dp(14), dp(7), dp(14), dp(7))
                    setOnClickListener { statsPeriode = periode; afficher() } }) }
            ligneTitre.addView(sel); contenu.addView(ligneTitre)
            contenu.addView(texte("Suivez les performances de votre réseau.", 15f, accentClairHex()).apply {
                setPadding(dp(4), dp(4), dp(4), dp(18)) })
        } else {
            contenu.addView(texte(titrePage, 34f, "#ffffff", true).apply {
                setPadding(dp(4), dp(18), dp(4), dp(2)) })
            contenu.addView(texte(sousTitre, 15f, accentClairHex()).apply {
                setPadding(dp(4), dp(2), dp(4), dp(18)) })
        }
        when (page) {
            "dashboard" -> pageDashboard(); "appareils" -> pageAppareils()
            "carte" -> pageCarte(); "securite" -> pageSecurite()
            "bluetooth" -> pageBluetooth(); "limiteur" -> pageLimiteur(); "capture" -> pageCapture(); "internet" -> pageInternet(); "scanner" -> pageScannerSite(); "uabea" -> pageUabea(); "metadata" -> pageMetadata(); "apk" -> pageApkEasy(); "stats" -> pageStats(); "historique" -> pageHistorique(); else -> pagePlus()
        }
        appliquerPression(contenu)
        if (changementPage) animerEntreePage(sens)
        pagePrecedente = page; navIndexPrecedent = indexNav
    }

    private fun champCible(): EditText = EditText(this).apply {
        setText(cibleTexte); textSize = 17f; setTextColor(Color.WHITE)
        background = verre("#1f1f24", 48f); setPadding(dp(18), dp(16), dp(18), dp(16))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20 }
    }

    // Grosses cartes d'accès nommées : on retrouve tout, rien de caché
    private fun accesFonctions(): LinearLayout {
        val section = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        section.addView(texte("Fonctions", 24f, "#ffffff", true).apply {
            setPadding(dp(4), dp(4), dp(4), dp(4)) })
        section.addView(texte("Touche une carte pour ouvrir la fonction.", 14f, "#a8a8b3").apply {
            setPadding(dp(4), 0, dp(4), dp(12)) })
        section.addView(carteReseauAcces())
        val fonctions = listOf(
            arrayOf("🚦", "Limiteur", "Débit et applications", "limiteur"),
            arrayOf("🎯", "Capture", "Domaines en direct", "capture"),
            arrayOf("🛡", "Sécurité", "Points à vérifier", "securite"),
            arrayOf("🔵", "Bluetooth", "Appareils autour", "bluetooth"),
            arrayOf("🌐", "Internet", "Vitesse, ping, Wi-Fi", "internet"),
            arrayOf("📱", "Appareils", "Qui est connecté", "appareils"),
            arrayOf("🌐", "Scanner site", "Ports, SSL, DNS, score", "scanner"),
            arrayOf("🧊", "UABEA Unity", "data.unity3d, levels, scripts", "uabea"),
            arrayOf("🔤", "MetadataStringEditor", "global-metadata.dat, textes du jeu", "metadata"),
            arrayOf("📦", "Décompilateur APK", "Décompile, compile, signe un APK", "apk"))
        fonctions.chunked(2).forEach { paire ->
            val ligne = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) } }
            paire.forEachIndexed { i, f ->
                val c = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; background = verre()
                    setPadding(dp(18), dp(18), dp(18), dp(18)); elevation = 0f
                    isClickable = true; isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(0, dp(150), 1f).apply {
                        if (i == 0) rightMargin = dp(6) else leftMargin = dp(6) }
                    setOnClickListener { page = f[3]; afficher() } }
                val haut = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                haut.addView(texte(f[0], 22f, "#ffffff", true).apply {
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#111114")); cornerRadius = 999f
                        setStroke(dp(1), Color.parseColor(accent())) }
                    layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)) })
                haut.addView(texte("›", 28f, accentClairHex(), true).apply {
                    gravity = Gravity.END
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
                c.addView(haut)
                c.addView(texte(f[1], 20f, "#ffffff", true).apply { setPadding(0, dp(12), 0, dp(2)) })
                c.addView(texte(f[2], 13f, "#a8a8b3"))
                ligne.addView(c) }
            section.addView(ligne) }
        return section
    }

    private fun pageHistorique() {
        contenu.addView(accesFonctions())
        majHistoriqueValeurs()
        val c = carte(""); c.removeAllViews()
        val totalHist = netHistoriqueValeurs.sum()
        enteteCarte(c, "📊 Consommation", "7 derniers jours",
            if (totalHist >= 1024) "%.1f Go".format(totalHist / 1024) else "%.0f Mo".format(totalHist))
        c.addView(BarresVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(210)).apply { topMargin = dp(8) } })
        c.addView(texte(historiqueDebitTexte(), 15f, "#c9c9d1").apply { setPadding(0, dp(12), 0, 0) })
        contenu.addView(c)
        val c2 = carte(""); c2.removeAllViews()
        enteteCarte(c2, "📱 Appareils", "${appareils.size} vu(s) · ${connus.size} connu(s)")
        if (appareils.isEmpty()) c2.addView(ligneVerre("❓", "Aucune analyse", "Lance une analyse depuis l'Accueil", "", null))
        else appareils.take(8).forEach {
            c2.addView(ligneVerre("📱", it.nom.ifEmpty { it.ip }, it.ip, "",
                if (it.ip in connus) "● Connu" else "⚠ Inconnu",
                if (it.ip in connus) "#2ee66b" else "#ff8a1e")) }
        contenu.addView(c2)
    }

    private fun badgeEtat(libelle: String, actif: Boolean): TextView =
        texte((if (actif) "● " else "● ") + libelle, 14f,
            if (actif) accentClairHex() else "#8a8a95", true).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (actif) "#0a1220" else "#17171c"))
                cornerRadius = 999f
                setStroke(dp(1), if (actif) accentInt() else Color.parseColor("#33333c")) }
            setPadding(dp(14), dp(7), dp(14), dp(7)) }

    private fun carteFonction(icone: String, nom: String, desc: String,
                              etat: String, actif: Boolean, cible: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = verre("#02040a", 64f)
            setPadding(dp(16), dp(16), dp(16), dp(16)); elevation = 0f
            isClickable = true; isFocusable = true
            setOnClickListener { page = cible; afficher() } }
        val haut = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL }
        haut.addView(texte(icone, 32f, accentClairHex(), true).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#050b18")); cornerRadius = 44f
                setStroke(dp(1), accentInt()) }
            layoutParams = LinearLayout.LayoutParams(dp(68), dp(68)) })
        val textes = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        textes.addView(texte(nom, 19f, "#ffffff", true))
        textes.addView(texte(desc, 12f, "#a8c4e8").apply { setPadding(0, dp(3), 0, 0) })
        haut.addView(textes); c.addView(haut)
        val bas = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) } }
        if (etat == "Gérer") bas.addView(texte("Gérer", 15f, "#ffffff", true).apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        else { bas.addView(badgeEtat(etat, actif))
            bas.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }) }
        bas.addView(texte("›", 24f, "#c9c9d1", true))
        c.addView(bas)
        return c
    }

    private fun grilleFonctions() {
        val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(4), dp(6), dp(4), dp(12)) }
        ligne.addView(texte("Fonctions", 24f, "#ffffff", true).apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        ligne.addView(texte("Tout voir  ›", 15f, accentClairHex(), true).apply {
            isClickable = true; setOnClickListener { page = "historique"; afficher() } })
        contenu.addView(ligne)
        val debit = if (debitDesc > 0) "Wi-Fi • Débit %.0f Mb/s".format(debitDesc * 8 / 1e6)
            else "Wi-Fi • Vitesse, ping"
        val fonctions = listOf(
            arrayOf("🚦", "Limiteur", "Gérer le débit et les quotas", "Actif", "1", "limiteur"),
            arrayOf("🎯", "Capture", "Analyser le trafic réseau",
                if (CaptureVpnService.actif) "Actif" else "Désactivé",
                if (CaptureVpnService.actif) "1" else "0", "capture"),
            arrayOf("🛡️", "Sécurité", "Pare-feu et protection",
                if (scoreActuel >= 0) "Actif" else "À analyser",
                if (scoreActuel >= 0) "1" else "0", "securite"),
            arrayOf("🔵", "Bluetooth",
                if (btAppareils.isEmpty()) "Appareils sans fil autour"
                else "${btAppareils.size} appareils connectés",
                if (btAppareils.isEmpty()) "Scanner" else "Connecté",
                if (btAppareils.isEmpty()) "0" else "1", "bluetooth"),
            arrayOf("🌐", "Internet", debit,
                if (etaitEnLigne) "Connecté" else "Hors ligne",
                if (etaitEnLigne) "1" else "0", "internet"),
            arrayOf("📱", "Appareils",
                if (appareils.isEmpty()) "Qui est sur le réseau"
                else "${appareils.size} appareils sur le réseau",
                "Gérer", "1", "appareils"),
            arrayOf("🌐", "Scanner site", "Ports, SSL, DNS et score d'un site",
                scannerResultat?.let { "${it.score}/100" } ?: "Scanner",
                if (scannerResultat != null) "1" else "0", "scanner"),
            arrayOf("🧊", "UABEA Unity", "Ouvrir data.unity3d, levels et scripts",
                if (uabeaModele != null) "Ouvert" else "Ouvrir", "1", "uabea"),
            arrayOf("🔤", "MetadataStringEditor", "Textes du jeu, couleurs, caractères spéciaux",
                if (metaDoc != null) "Ouvert" else "Ouvrir", "1", "metadata"),
            arrayOf("📦", "Décompilateur APK", "Comme APK Easy Tool, sur téléphone",
                if (apkNom.isNotEmpty()) "Ouvert" else "Ouvrir", "1", "apk"))
        fonctions.chunked(2).forEach { paire ->
            val rang = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) } }
            paire.forEachIndexed { i, f ->
                rang.addView(carteFonction(f[0], f[1], f[2], f[3], f[4] == "1", f[5]).apply {
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                        if (i == 0) rightMargin = dp(6) else leftMargin = dp(6) } }) }
            contenu.addView(rang) }
    }

    private fun frequenceWifi(): String = try {
        val wm = applicationContext.getSystemService(WIFI_SERVICE) as android.net.wifi.WifiManager
        val f = wm.connectionInfo.frequency
        when { f in 5000..5900 -> "Wi-Fi • 5 GHz"; f in 2400..2500 -> "Wi-Fi • 2,4 GHz"
            f > 0 -> "Wi-Fi • $f MHz"
            wm.connectionInfo.linkSpeed > 0 -> "Wi-Fi • ${wm.connectionInfo.linkSpeed} Mbit/s"
            else -> "Wi-Fi" }
    } catch (e: Exception) { "Wi-Fi" }

    private fun pageDashboard() {
        // Carte PING EN TEMPS RÉEL, exactement comme l'image
        if (netPing.filter { it >= 0 }.isEmpty() && !pingEnCours)
            contenu.post { mesurerPingAccueil() }
        val mesures = netPing.filter { it >= 0 }
        val cPing = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = verre("#02040a", 64f); setPadding(dp(18), dp(16), dp(18), dp(16))
            elevation = 0f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) } }
        val hautPing = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL }
        hautPing.addView(texte("〰  PING EN TEMPS RÉEL", 13f, accentClairHex(), true).apply {
            letterSpacing = 0.08f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        val selecteur = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply { setColor(Color.parseColor("#050b18"))
                cornerRadius = 36f; setStroke(dp(1), Color.parseColor("#22304a")) }
            setPadding(dp(3), dp(3), dp(3), dp(3)) }
        for (periode in listOf("1 min", "1 h", "24 h")) {
            selecteur.addView(texte(periode, 13f,
                if (periode == pingPeriode) "#ffffff" else "#a8c4e8", true).apply {
                gravity = Gravity.CENTER; isClickable = true
                background = if (periode == pingPeriode) GradientDrawable().apply {
                    setColor(accentInt()); cornerRadius = 32f } else null
                setPadding(dp(14), dp(7), dp(14), dp(7))
                setOnClickListener { pingPeriode = periode; afficher() } }) }
        hautPing.addView(selecteur); cPing.addView(hautPing)
        val ligneValeur = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, 0) }
        if (mesures.isNotEmpty()) {
            ligneValeur.addView(texte("${mesures.last()}", 48f, "#ffffff", true))
            ligneValeur.addView(texte(" ms", 20f, "#ffffff").apply { setPadding(dp(4), dp(14), dp(12), 0) })
            val ecart = mesures.last() - mesures.average().toLong()
            ligneValeur.addView(texte((if (ecart >= 0) "▲ +" else "▼ ") + "$ecart ms", 13f, "#2ee66b", true).apply {
                background = GradientDrawable().apply { setColor(Color.parseColor("#06351a"))
                    cornerRadius = 24f }
                setPadding(dp(12), dp(6), dp(12), dp(6)) })
        } else {
            ligneValeur.addView(texte("—", 48f, "#ffffff", true))
            ligneValeur.addView(texte(" ms", 20f, "#ffffff").apply { setPadding(dp(4), dp(14), dp(12), 0) })
            ligneValeur.addView(texte(if (pingEnCours) "Mesure en cours…" else "Touche Mesurer", 13f, accentClairHex(), true).apply {
                isClickable = true; setOnClickListener { mesurerPingAccueil() }
                background = verre("#050b18", 999f); setPadding(dp(12), dp(7), dp(12), dp(7)) })
        }
        cPing.addView(ligneValeur)
        cPing.addView(PingVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(170)).apply { topMargin = dp(6) } })
        val basPing = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM; setPadding(0, dp(10), 0, 0) }
        fun statPing(libelle: String, valeur: String) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(texte(libelle, 13f, "#a8c4e8"))
            addView(texte(valeur, 17f, "#ffffff", true).apply { setPadding(0, dp(2), 0, 0) }) }
        basPing.addView(statPing("Min", if (mesures.isEmpty()) "—" else "${mesures.min()} ms"))
        basPing.addView(statPing("Moy.", if (mesures.isEmpty()) "—" else "${mesures.average().toInt()} ms"))
        basPing.addView(statPing("Max", if (mesures.isEmpty()) "—" else "${mesures.max()} ms"))
        basPing.addView(texte("📶 " + frequenceWifi(), 14f, "#a8c4e8", true).apply {
            gravity = Gravity.END; layoutParams = LinearLayout.LayoutParams(0, -2, 1.4f) })
        cPing.addView(basPing)
        if (mesures.isNotEmpty()) cPing.addView(bouton("Mesurer le ping") { mesurerPingAccueil() },
            LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(14) })
        contenu.addView(cPing)

        grilleFonctions()

        // Carte menace, exactement comme l'image
        val inconnus = appareils.count { it.ip !in connus }
        val menace = scoreActuel in 0..49 || inconnus > 0 && appareils.isNotEmpty() && scoreActuel >= 0
        val cMenace = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL; background = verre("#02040a", 56f)
            setPadding(dp(16), dp(16), dp(16), dp(16)); elevation = 0f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) } }
        cMenace.addView(texte("⚡", 24f, accentClairHex(), true).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(Color.parseColor("#050b18"))
                cornerRadius = 999f; setStroke(dp(1), accentInt()) }
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)) })
        val textesMenace = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        textesMenace.addView(texte(when {
            scoreActuel < 0 -> "Aucune analyse pour l'instant"
            menace -> "Menace possible détectée"
            else -> "Aucune menace détectée" }, 17f, "#ffffff", true))
        textesMenace.addView(texte(when {
            scoreActuel < 0 -> "Lance une analyse de ton réseau"
            menace -> "Score $scoreActuel/100 • $inconnus inconnu(s) à vérifier"
            else -> "Score de sécurité $scoreActuel/100" }, 13f, "#a8c4e8").apply {
            setPadding(0, dp(3), 0, 0) })
        cMenace.addView(textesMenace)
        cMenace.addView(texte("Analyser  ›", 15f, accentClairHex(), true).apply {
            isClickable = true; setOnClickListener { scanner() } })
        contenu.addView(cMenace)

        // Accès conservés sous l'écran de référence
        contenu.addView(carteReseauAcces())
        val cAcces = carte(""); cAcces.removeAllViews()
        enteteCarte(cAcces, "🔍 Analyser mon réseau", "Chercher les appareils connectés chez toi")
        val champ = champCible(); cAcces.addView(champ)
        cAcces.addView(bouton(if (scanEnCours) "⏳ Analyse en cours…" else "Lancer l'analyse") {
            cibleTexte = champ.text.toString().trim(); scanner()
        }, LinearLayout.LayoutParams(-1, dp(56)))
        contenu.addView(cAcces)
    }

    private var pingEnCours = false
    private fun mesurerPingAccueil() {
        if (pingEnCours) return; pingEnCours = true
        thread { val r = mutableListOf<Long>()
            repeat(10) { r.add(pingMs("8.8.8.8")); Thread.sleep(300) }
            runOnUiThread { pingEnCours = false; netPing = r; if (page == "dashboard" || page == "stats") afficher() } }
    }



    private fun carteRef(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = verre("#02040a", 56f)
        setPadding(dp(18), dp(16), dp(18), dp(16)); elevation = 0f
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) } }

    private fun enteteRef(c: LinearLayout, titre: String, droite: String? = null) {
        val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL }
        ligne.addView(texte(titre, 13f, accentClairHex(), true).apply {
            letterSpacing = 0.08f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        if (droite != null) ligne.addView(texte(droite, 13f, "#a8c4e8", true))
        c.addView(ligne)
    }

    private fun pageStats() {
        statsPingLabels = true
        if (netPing.filter { it >= 0 }.isEmpty() && !pingEnCours)
            contenu.post { mesurerPingAccueil() }
        // mesure débit en direct (même boucle que Limiteur, page stats)
        boucleLimiteur?.let { handlerLimiteur.removeCallbacks(it) }
        val boucle = object : Runnable {
            override fun run() {
                if (page != "stats") { statsPingLabels = false; return }
                val rx = TrafficStats.getTotalRxBytes(); val tx = TrafficStats.getTotalTxBytes()
                val maintenant = System.currentTimeMillis()
                dernierCompteur?.let { (rx0, tx0, t0) ->
                    val dt = max(0.1, (maintenant - t0) / 1000.0)
                    debitDesc = max(0.0, (rx - rx0) / dt); debitMont = max(0.0, (tx - tx0) / dt)
                    historiqueDebit.add(debitDesc to debitMont)
                    while (historiqueDebit.size > 60) historiqueDebit.removeAt(0)
                }
                dernierCompteur = Triple(rx, tx, maintenant)
                afficher(); handlerLimiteur.postDelayed(this, 2000)
            }
        }
        boucleLimiteur = boucle; handlerLimiteur.postDelayed(boucle, 2000)

        val descMb = jaugeValeurMb()
        val montMb = if (netMontMb > 0) netMontMb else debitMont * 8 / 1e6
        val moyDesc = if (historiqueDebit.isEmpty()) descMb else historiqueDebit.map { it.first }.average() * 8 / 1e6
        val moyMont = if (historiqueDebit.isEmpty()) montMb else historiqueDebit.map { it.second }.average() * 8 / 1e6

        // DÉBIT ACTUEL + jauge, exactement comme l'image Stats
        val cDebit = carteRef()
        enteteRef(cDebit, "◔  DÉBIT ACTUEL", "📶 " + frequenceWifi())
        cDebit.addView(JaugeVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(250)) })
        if (netDescMb <= 0) cDebit.addView(bouton("▶  Lancer un test de vitesse") { testVitesse() },
            LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(4) })
        val sep = View(this).apply { setBackgroundColor(Color.parseColor("#1c2738"))
            layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(14); bottomMargin = dp(14) } }
        cDebit.addView(sep)
        val duo = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun colonneDebit(fleche: String, nom: String, valeur: Double, moy: Double) =
            LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(texte(fleche, 22f, accentClairHex(), true).apply {
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply { setColor(Color.parseColor("#050b18"))
                        cornerRadius = 999f; setStroke(dp(1), accentInt()) }
                    layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)) })
                val t = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), 0, 0, 0) }
                t.addView(texte(nom, 14f, "#ffffff"))
                t.addView(texte(if (valeur > 0) "%.0f Mb/s".format(valeur) else "— Mb/s", 20f, "#ffffff", true))
                t.addView(texte("Moy. %.0f Mb/s".format(moy), 12f, "#a8c4e8"))
                addView(t) }
        duo.addView(colonneDebit("↓", "Téléchargement", descMb, moyDesc))
        duo.addView(colonneDebit("↑", "Envoi", montMb, moyMont))
        cDebit.addView(duo)
        contenu.addView(cDebit)

        // PING (24 H)
        val mesures = netPing.filter { it >= 0 }
        val cPing = carteRef()
        val hautPing = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL }
        hautPing.addView(texte("〰  PING (24 H)", 13f, accentClairHex(), true).apply {
            letterSpacing = 0.08f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        if (mesures.isNotEmpty()) {
            val ecart = mesures.last() - mesures.average().toLong()
            hautPing.addView(texte("${mesures.last()} ms  ", 14f, "#ffffff", true))
            hautPing.addView(texte((if (ecart >= 0) "↑ +" else "↓ ") + "$ecart ms", 12f, "#2ee66b", true).apply {
                background = GradientDrawable().apply { setColor(Color.parseColor("#06351a")); cornerRadius = 24f }
                setPadding(dp(10), dp(5), dp(10), dp(5)) })
        }
        cPing.addView(hautPing)
        cPing.addView(PingVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(190)).apply { topMargin = dp(6) } })
        val basPing = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, 0) }
        fun statPing(libelle: String, valeur: String) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(texte(libelle, 13f, "#a8c4e8"))
            addView(texte(valeur, 17f, "#ffffff", true).apply { setPadding(0, dp(2), 0, 0) }) }
        basPing.addView(statPing("Min", if (mesures.isEmpty()) "—" else "${mesures.min()} ms"))
        basPing.addView(statPing("Moy.", if (mesures.isEmpty()) "—" else "${mesures.average().toInt()} ms"))
        basPing.addView(statPing("Max", if (mesures.isEmpty()) "—" else "${mesures.max()} ms"))
        basPing.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        cPing.addView(basPing)
        contenu.addView(cPing)

        // CONSOMMATION (7 JOURS)
        majHistoriqueValeurs()
        val totalMo = netHistoriqueValeurs.sum()
        val cConso = carteRef()
        val hautConso = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL }
        hautConso.addView(texte("📊  CONSOMMATION (7 JOURS)", 13f, accentClairHex(), true).apply {
            letterSpacing = 0.08f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        val totalTxt = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.END }
        totalTxt.addView(texte("Total : " + when {
            totalMo >= 1048576 -> "%.2f To".format(totalMo / 1048576).replace(".", ",")
            totalMo >= 1024 -> "%.1f Go".format(totalMo / 1024).replace(".", ",")
            else -> "%.0f Mo".format(totalMo) }, 15f, "#ffffff", true).apply { gravity = Gravity.END })
        totalTxt.addView(texte("Téléchargement + Envoi", 12f, "#a8c4e8").apply { gravity = Gravity.END })
        hautConso.addView(totalTxt); cConso.addView(hautConso)
        cConso.addView(BarresVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(220)).apply { topMargin = dp(8) } })
        val legende = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, 0) }
        legende.addView(texte("■ Téléchargement", 13f, accentClairHex()).apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        legende.addView(texte("■ Envoi", 13f, "#5a6b85"))
        cConso.addView(legende)
        contenu.addView(cConso)

        // Temps en ligne + Appareils actifs
        val upMs = android.os.SystemClock.elapsedRealtime()
        val jours = upMs / 86400000; val heures = (upMs % 86400000) / 3600000
        val pic = max(appareils.size, prefs().getInt("pic_appareils", 0))
        if (appareils.size > pic) prefs().edit().putInt("pic_appareils", appareils.size).apply()
        fun miniCarte(icone: String, titre: String, valeur: String, sous: String) =
            LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL; background = verre("#02040a", 56f)
                setPadding(dp(16), dp(16), dp(16), dp(16)); elevation = 0f
                addView(texte(icone, 22f, accentClairHex(), true).apply {
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply { setColor(Color.parseColor("#050b18"))
                        cornerRadius = 999f; setStroke(dp(1), accentInt()) }
                    layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)) })
                val t = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), 0, 0, 0) }
                t.addView(texte(titre, 14f, "#ffffff"))
                t.addView(texte(valeur, 22f, "#ffffff", true))
                t.addView(texte(sous, 12f, "#a8c4e8"))
                addView(t) }
        contenu.addView(duoCartes(
            miniCarte("🕐", "Temps en ligne",
                if (jours > 0) "$jours j $heures h" else "$heures h ${(upMs % 3600000) / 60000} min",
                "Depuis le démarrage"),
            miniCarte("🫧", "Appareils actifs", "${appareils.size}",
                if (appareils.isEmpty()) "Lance une analyse" else "Pic : $pic appareils")))
    }

    private fun pageAppareils() {
        contenu.addView(carteReseauAcces())
        val c = carteRef()
        enteteRef(c, "📱  APPAREILS", if (appareils.isEmpty()) null else "${appareils.size} sur le réseau")
        if (appareils.isEmpty()) {
            c.addView(texte("Aucun appareil pour l'instant.\nLance une analyse pour voir qui est connecté.",
                15f, "#a8c4e8").apply { setPadding(0, dp(12), 0, dp(14)) })
            c.addView(bouton(if (scanEnCours) "⏳ Analyse en cours…" else "Lancer l'analyse") { scanner() },
                LinearLayout.LayoutParams(-1, dp(54)))
        } else {
            appareils.forEach { app ->
                val connu = app.ip in connus
                val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL; background = verre("#050b18", 44f)
                    setPadding(dp(14), dp(12), dp(14), dp(12)); elevation = 0f
                    isClickable = true; isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
                    setOnClickListener { ficheAppareil(app) } }
                ligne.addView(texte("📱", 24f, accentClairHex(), true).apply {
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply { setColor(Color.parseColor("#02040a"))
                        cornerRadius = 36f; setStroke(dp(1), accentInt()) }
                    layoutParams = LinearLayout.LayoutParams(dp(56), dp(56)) })
                val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                    setPadding(dp(14), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
                val nomPerso = prefs().getString("nom_" + app.ip, "") ?: ""
                t.addView(texte(nomPerso.ifEmpty { app.nom.ifEmpty { app.ip } }, 17f, "#ffffff", true))
                t.addView(texte(app.ip + (latences[app.ip]?.let { " · $it ms" } ?: "") +
                    " · Risque ${app.niveau.lowercase()}", 13f, "#a8c4e8").apply { setPadding(0, dp(3), 0, 0) })
                ligne.addView(t)
                ligne.addView(badgeEtat(if (connu) "Connu" else "Inconnu", connu))
                ligne.addView(texte("  ›", 22f, "#c9c9d1", true))
                c.addView(ligne)
            }
            c.addView(bouton("Mesurer la latence de tous") { mesurerLatences() },
                LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(16) })
            c.addView(bouton(if (scanEnCours) "⏳ Analyse en cours…" else "Relancer l'analyse") { scanner() },
                LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })
        }
        contenu.addView(c)
    }

    fun ficheAppareil(app: Appareil) {
        val nomPerso = prefs().getString("nom_" + app.ip, "") ?: ""
        val ports = if (app.ports.isEmpty()) "Aucun port ouvert détecté"
            else app.ports.joinToString("\n") { "• $it ${PORTS[it] ?: ""}" }
        val lat = latences[app.ip]?.let { "\nLatence : $it ms" } ?: ""
        AlertDialog.Builder(this)
            .setTitle("📱 " + app.nom.ifEmpty { app.ip })
            .setMessage("IP : ${app.ip}" +
                (if (nomPerso.isNotEmpty()) "\nNom perso : $nomPerso" else "") +
                "\nÉtat : ${if (app.ip in connus) "✅ Connu" else "⚠ Inconnu"}" +
                "\nRisque : ${app.niveau}$lat\n\nPorts :\n$ports")
            .setPositiveButton("🏷 Renommer") { _, _ -> renommer(app) }
            .setNegativeButton("Fermer", null)
            .show()
    }

    // Grosse carte evidente vers la carte des appareils relies ensemble
    private fun carteReseauAcces(): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = verre("#02040a", 56f); setPadding(dp(18), dp(16), dp(18), dp(16))
            isClickable = true; isFocusable = true
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) }
            setOnClickListener { page = "carte"; afficher() }
        }
        c.addView(texte("🫧", 30f, "#ffffff", true).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111114")); cornerRadius = 999f
                setStroke(dp(1), accentInt()) }
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)) })
        val textes = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        textes.addView(texte("Carte du réseau", 23f, "#ffffff", true))
        textes.addView(texte("Les appareils reliés ensemble, en bulles — touche une bulle pour sa fiche",
            14f, "#a8a8b3").apply { setPadding(0, dp(4), 0, 0) })
        c.addView(textes)
        c.addView(texte("›", 34f, accentClairHex(), true))
        return c
    }

    private fun pageCarte() {
        val c = carte(""); c.removeAllViews()
        enteteCarte(c, "🫧 Carte du réseau",
            "Les appareils reliés ensemble autour de ta box — touche une bulle pour sa fiche",
            if (appareils.isEmpty()) null else "${appareils.size} appareil(s)")
        c.addView(CarteVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(520)).apply { topMargin = dp(14) }
        })
        c.addView(texte("● couleur du thème : connu · 🟠 inconnu · 🔴 critique · 🟡 moyen",
            14f, "#c9c9d1").apply { setPadding(0, dp(14), 0, 0) })
        if (appareils.isEmpty()) c.addView(bouton(if (scanEnCours) "⏳ Analyse en cours…" else "Lancer l'analyse") { scanner() },
            LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(14) })
        contenu.addView(c)
        if (appareils.isNotEmpty()) {
            val c2 = carte(""); c2.removeAllViews()
            enteteCarte(c2, "📱 Appareils sur la carte", "Touche un appareil pour sa fiche")
            appareils.forEach { app ->
                c2.addView(ligneVerre("📱", app.nom.ifEmpty { app.ip }, app.ip, "",
                    if (app.ip in connus) "● Connu" else "⚠ Inconnu",
                    if (app.ip in connus) accent() else "#ff8a1e").apply {
                    isClickable = true; setOnClickListener { ficheAppareil(app) } })
            }
            contenu.addView(c2)
        }
    }

    private fun pageSecurite() {
        val c = carte("🛡 SÉCURITÉ DU RÉSEAU")
        if (appareils.isEmpty()) {
            c.addView(texte("Lance une analyse pour vérifier ton réseau.",
                17f, "#c9c9d1").apply { setPadding(0, 16, 0, 20) })
            c.addView(bouton(if (scanEnCours) "⏳ Analyse en cours…" else "Lancer l'analyse") { scanner() }, LinearLayout.LayoutParams(-1, 145))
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
        ligneDebit.addView(texte("↑ Envoi\n${String.format("%.1f", debitMont * 8 / 1000000).replace(".", ",")} Mb/s", 27f, "#f2f2f5", true))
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
                            background = verre("#0a0a0c", 44f); setPadding(28, 20, 28, 20)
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
                            14f, "#a8a8b3").apply { setPadding(0, 0, 0, 8) })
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
        try {
            if (!CaptureVpnService.actif)
                startService(Intent(this, CaptureVpnService::class.java))
            statut.text = "Capture ColaNet démarrée : utilise ton téléphone, puis reviens arrêter."
        } catch (e: Throwable) {
            statut.text = "❌ VPN impossible : ${e.javaClass.simpleName} ${e.message ?: ""} (journal diagnostic copiable plus bas)"
            CaptureVpnService.logDiag("❌ startService VPN : " +
                e.stackTraceToString().lines().take(6).joinToString(" | "))
        }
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


    private fun exporterApiColanet() {
        try {
            val tableau = org.json.JSONArray()
            synchronized(CaptureVpnService.apiEntrees) {
                CaptureVpnService.apiEntrees.forEach { e ->
                    tableau.put(org.json.JSONObject()
                        .put("quand", e.quand).put("type", e.type)
                        .put("methode", e.methode).put("hote", e.hote)
                        .put("chemin", e.chemin).put("statut", e.statut)
                        .put("json", e.json).put("requete", e.requete)
                        .put("reponse", e.reponse))
                }
            }
            val fichier = java.io.File(getExternalFilesDir(null), "colanet-api.json")
            fichier.writeText(tableau.toString(2))
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this, "$packageName.fileprovider", fichier)
            val envoi = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(envoi, "Partager l'export API (.json)"))
            statut.text = "Export API : ${fichier.absolutePath} (peut contenir des jetons, ne le partage pas n'importe où)"
        } catch (e: Exception) {
            statut.text = "Export API impossible : ${e.message}"
        }
    }

    private fun detailApi(e: CaptureVpnService.Companion.ApiEntree) {
        val heure = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date(e.quand))
        val contenuDetail = "$heure · ${e.type} ${e.methode} ${e.hote}${e.chemin}\n" +
            "Statut : ${e.statut}\n\n— REQUÊTE —\n${e.requete.ifEmpty { "(aucune)" }}" +
            if (e.reponse.isNotEmpty()) "\n\n— RÉPONSE —\n${e.reponse}" else ""
        val vue = ScrollView(this)
        vue.addView(texte(contenuDetail, 13f, "#f2f2f5").apply {
            typeface = Typeface.MONOSPACE; setPadding(dp(18), dp(14), dp(18), dp(14))
            setTextIsSelectable(true)
        })
        AlertDialog.Builder(this)
            .setTitle("${e.methode} ${e.hote}")
            .setView(vue)
            .setPositiveButton("⧉ Copier") { _, _ ->
                val presse = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                presse.setPrimaryClip(ClipData.newPlainText("API ColaNet", contenuDetail))
                statut.text = "Requête/réponse copiée."
            }
            .setNeutralButton("✏️ Modifier / rejouer") { _, _ -> rejouerDepuisCapture(e) }
            .setNegativeButton("Fermer", null)
            .show()
    }

    private fun champApi(indice: String, valeur: String, lignes: Int,
                         maj: (String) -> Unit): EditText {
        val champ = EditText(this).apply {
            hint = indice; setText(valeur); setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#8f9ac7")); textSize = 15f
            typeface = Typeface.MONOSPACE
            background = verre("#111114", 40f); setPadding(dp(16), dp(12), dp(16), dp(12))
            if (lignes > 1) { minLines = lignes; gravity = Gravity.TOP }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = 10; bottomMargin = 4 }
        }
        champ.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(t: Editable?) { maj(t?.toString() ?: "") }
            override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
        })
        return champ
    }

    private fun historiqueApi(): MutableList<org.json.JSONObject> {
        val brut = getSharedPreferences("colanet", Context.MODE_PRIVATE)
            .getString("api_historique", "[]") ?: "[]"
        val liste = mutableListOf<org.json.JSONObject>()
        try {
            val tableau = org.json.JSONArray(brut)
            for (i in 0 until tableau.length()) liste.add(tableau.getJSONObject(i))
        } catch (e: Exception) { }
        return liste
    }

    private fun sauverHistoriqueApi(liste: List<org.json.JSONObject>) {
        val tableau = org.json.JSONArray()
        liste.take(30).forEach { tableau.put(it) }
        getSharedPreferences("colanet", Context.MODE_PRIVATE).edit()
            .putString("api_historique", tableau.toString()).apply()
    }

    private fun rejouerDepuisCapture(e: CaptureVpnService.Companion.ApiEntree) {
        apiMethode = if (e.methode in listOf("GET","POST","PUT","PATCH","DELETE","HEAD"))
            e.methode else "GET"
        apiUrl = e.type.lowercase() + "://" + e.hote + e.chemin
        val parties = e.requete.split("\r\n\r\n", "\n\n", limit = 2)
        val lignes = parties[0].lines().drop(1)
            .filter { it.contains(":") && !it.startsWith("Host:", true) &&
                !it.startsWith("Content-Length:", true) }
        if (lignes.isNotEmpty()) apiHeaders = lignes.joinToString("\n")
        if (parties.size > 1 && parties[1].isNotBlank()) apiBody = parties[1].trim()
        apiReponsePerso = ""
        statut.text = "Requête capturée chargée dans l'éditeur : modifie puis Envoyer."
        afficher()
    }

    private fun envoyerApiPerso() {
        val urlTexte = apiUrl.trim()
        if (urlTexte.isEmpty()) { statut.text = "Mets une URL d'abord."; return }
        if (apiEnvoiEnCours) return
        apiEnvoiEnCours = true
        apiReponsePerso = "⏳ Envoi $apiMethode $urlTexte …"
        afficher()
        val methode = apiMethode; val headers = apiHeaders; val corps = apiBody
        thread {
            var resultat: String
            var code = 0
            try {
                val connexion = URL(urlTexte).openConnection() as HttpURLConnection
                connexion.requestMethod = methode
                connexion.connectTimeout = 15000; connexion.readTimeout = 30000
                connexion.instanceFollowRedirects = true
                headers.lines().forEach { ligne ->
                    val i = ligne.indexOf(':')
                    if (i > 0) connexion.setRequestProperty(
                        ligne.substring(0, i).trim(), ligne.substring(i + 1).trim())
                }
                if (methode !in listOf("GET", "HEAD") && corps.isNotBlank()) {
                    connexion.doOutput = true
                    connexion.outputStream.use { it.write(corps.toByteArray(Charsets.UTF_8)) }
                }
                code = connexion.responseCode
                val flux = if (code in 200..399) connexion.inputStream
                    else connexion.errorStream
                var corpsReponse = flux?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() } ?: ""
                try {
                    corpsReponse = org.json.JSONObject(corpsReponse).toString(2)
                } catch (e: Exception) {
                    try { corpsReponse = org.json.JSONArray(corpsReponse).toString(2) }
                    catch (e2: Exception) { }
                }
                val entetes = connexion.headerFields.entries
                    .filter { it.key != null }
                    .joinToString("\n") { "${it.key}: ${it.value.joinToString(", ")}" }
                resultat = "HTTP $code ${connexion.responseMessage ?: ""}\n$entetes\n\n$corpsReponse"
                connexion.disconnect()
            } catch (e: Exception) {
                resultat = "❌ Erreur : ${e.message}"
            }
            runOnUiThread {
                apiEnvoiEnCours = false
                apiReponsePerso = resultat
                val histo = historiqueApi()
                histo.add(0, org.json.JSONObject()
                    .put("quand", System.currentTimeMillis())
                    .put("methode", methode).put("url", urlTexte)
                    .put("headers", headers).put("body", corps)
                    .put("code", code))
                sauverHistoriqueApi(histo)
                statut.text = if (code > 0) "API envoyée : HTTP $code" else "Envoi API en erreur."
                afficher()
            }
        }
    }

    private fun carteApiCapture(parent: LinearLayout) {
        val carteApi = carte("🔌 API EN DIRECT — REQUÊTES ET RÉPONSES")
        carteApi.addView(texte(
            "▶ Un seul bouton LANCER plus bas, puis lance ton jeu. " +
            "Android impose une seule chose pour lire le HTTPS : accepter " +
            "le certificat ColaNet une fois (le bouton l'exporte tout seul " +
            "dans Téléchargements et ouvre l'installation). Sans ça, " +
            "Android bloque le déchiffrement : tu verras les domaines, " +
            "pas le contenu. Aucun autre truc à installer.", 15f, "#c9c9d1").apply {
            setPadding(0, 8, 0, 14)
        })
        carteApi.addView(texte("✏️ ENVOYER UNE API PERSONNALISÉE", 16f, accent(), true)
            .apply { setPadding(0, 10, 0, 4) })
        val ligneMethodes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("GET", "POST", "PUT", "PATCH", "DELETE").forEach { m ->
            ligneMethodes.addView(bouton((if (apiMethode == m) "● " else "") + m) {
                apiMethode = m; afficher()
            }, LinearLayout.LayoutParams(0, 115, 1f).apply { rightMargin = 8 })
        }
        carteApi.addView(ligneMethodes)
        carteApi.addView(champApi("URL : https://api.exemple.com/…", apiUrl, 1) { apiUrl = it })
        carteApi.addView(texte("Headers (un par ligne, Nom: valeur)", 13f, "#a8a8b3")
            .apply { setPadding(0, 8, 0, 0) })
        carteApi.addView(champApi("Content-Type: application/json", apiHeaders, 3) { apiHeaders = it })
        carteApi.addView(texte("Body JSON", 13f, "#a8a8b3").apply { setPadding(0, 8, 0, 0) })
        carteApi.addView(champApi("{ \"cle\": \"valeur\" }", apiBody, 4) { apiBody = it })
        carteApi.addView(bouton(
            if (apiEnvoiEnCours) "⏳ Envoi en cours…" else "🚀 Envoyer l'API") {
            envoyerApiPerso()
        }, LinearLayout.LayoutParams(-1, 140).apply { topMargin = 14; bottomMargin = 12 })
        if (apiReponsePerso.isNotEmpty()) {
            carteApi.addView(texte("Réponse :", 14f, accent(), true))
            carteApi.addView(texte(apiReponsePerso, 13f, "#f2f2f5").apply {
                typeface = Typeface.MONOSPACE; setTextIsSelectable(true)
                background = verre("#0d0d10", 36f)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 }
            })
            carteApi.addView(bouton("⧉ Copier la réponse") {
                val presse = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                presse.setPrimaryClip(ClipData.newPlainText("Réponse API", apiReponsePerso))
                statut.text = "Réponse copiée."
            }, LinearLayout.LayoutParams(-1, 120).apply { bottomMargin = 12 })
        }
        val histo = historiqueApi()
        if (histo.isNotEmpty()) {
            carteApi.addView(texte("🕘 Historique (clic = recharger)", 14f, accent(), true)
                .apply { setPadding(0, 6, 0, 8) })
            histo.take(10).forEach { h ->
                val heure = SimpleDateFormat("HH:mm:ss", Locale.FRANCE)
                    .format(Date(h.optLong("quand")))
                val ligne = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; isClickable = true
                    background = verre("#0d0d10", 36f)
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 }
                    setOnClickListener {
                        apiMethode = h.optString("methode", "GET")
                        apiUrl = h.optString("url")
                        apiHeaders = h.optString("headers")
                        apiBody = h.optString("body")
                        apiReponsePerso = ""
                        statut.text = "Requête d'historique rechargée."
                        afficher()
                    }
                }
                ligne.addView(texte(
                    "${h.optString("methode")} ${h.optString("url")}", 14f, "#f2f2f5", true))
                ligne.addView(texte(
                    "$heure · HTTP ${h.optInt("code")}", 12f, "#a8a8b3"))
                carteApi.addView(ligne)
            }
        }
        parent.addView(carteArretProxyVpn())
        carteApi.addView(texte(
            "État : Proxy " + (if (MitmProxy.actif) "✅ ACTIF" else "❌ ARRÊTÉ") +
            " · VPN " + (if (CaptureVpnService.actif) "✅ ACTIF" else "❌ ARRÊTÉ") +
            " · Certificat " + (if (MitmProxy.caExiste(this)) "✅ créé" else "❌ absent") +
            "\n443 routés proxy : ${CaptureVpnService.routage443} · CONNECT OK : ${CaptureVpnService.proxyOk}" +
            " · erreurs : ${CaptureVpnService.proxyErreurs} · requêtes déchiffrées : ${MitmProxy.requetes}",
            15f, if (MitmProxy.actif && CaptureVpnService.actif) "#2ee66b" else "#ffb02e", true)
            .apply { setPadding(0, 8, 0, 12) })
        carteApi.addView(bouton(
            if (demarrageProxyVpn) "⏳ Démarrage Proxy + VPN en cours…"
            else "▶ LANCER") {
            if (demarrageProxyVpn) {
                statut.text = "Démarrage déjà en cours, patiente…"
            } else if (MitmProxy.actif && CaptureVpnService.actif) {
                statut.text = "Proxy + VPN déjà actifs ✅ lance ton jeu."
            } else {
                demarrageProxyVpn = true
                statut.text = "Démarrage du proxy…"
                afficher()
                // Proxy (certificat RSA, bind port) HORS thread UI :
                // sur l'UI ça gelait/crashait parfois sur BlueStacks.
                Thread {
                    var erreur: String? = null
                    try {
                        MitmProxy.assurerCa(this)
                        try { exporterCertificatVisible() } catch (e: Throwable) { }
                        if (!MitmProxy.actif && !MitmProxy.demarrer(this))
                            erreur = MitmProxy.statut
                    } catch (e: Throwable) {
                        erreur = "❌ Proxy : ${e.javaClass.simpleName} ${e.message ?: ""}"
                        CaptureVpnService.logDiag("❌ Démarrage proxy : " +
                            e.stackTraceToString().lines().take(6).joinToString(" | "))
                    }
                    runOnUiThread {
                        demarrageProxyVpn = false
                        try {
                            if (erreur != null) {
                                statut.text = erreur + " — journal diagnostic copiable plus bas."
                            } else {
                                val prepare = VpnService.prepare(this)
                                if (prepare != null) {
                                    statut.text = "Proxy prêt ✅ autorise le VPN Android…"
                                    startActivityForResult(prepare, 4245)
                                } else {
                                    demarrerCaptureColanet()
                                    statut.text = "Proxy + VPN démarrés ✅ lance ton jeu."
                                }
                            }
                        } catch (e: Throwable) {
                            statut.text = "❌ VPN : ${e.javaClass.simpleName} ${e.message ?: ""} — journal diagnostic copiable plus bas."
                            CaptureVpnService.logDiag("❌ Démarrage VPN : " +
                                e.stackTraceToString().lines().take(6).joinToString(" | "))
                        }
                        afficher()
                    }
                }.start()
            }
        }, LinearLayout.LayoutParams(-1, 145).apply { bottomMargin = 12 })
        carteApi.addView(bouton("🧪 Tester le proxy (CONNECT + TLS + requête)") {
            statut.text = "Test du proxy en cours…"
            Thread {
                val resultat = MitmProxy.tester(this)
                runOnUiThread { statut.text = resultat; afficher() }
            }.start()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 12 })
        carteApi.addView(texte(
            "▶ GUIDE MINIMAL\n" +
            "1. Clique LANCER (certificat + proxy + VPN tout seuls).\n" +
            "2. Si Android demande, accepte le VPN et le certificat ColaNet (une fois).\n" +
            "3. Lance ton jeu : requêtes/réponses ici.\n" +
            "⚠️ Limite Android : sans certificat accepté, HTTPS = domaine seulement, contenu chiffré. Pinning du jeu = bloqué aussi.\n" +
            "🥽 Quest 3 : le certificat s'installe dans les réglages Android cachés, bouton ci-dessous.\n" +
            "État : " + MitmProxy.statut, 15f, "#f2f2f5").apply { setPadding(0, 8, 0, 12) })
        carteApi.addView(bouton("🥽 Quest 3 : ouvrir réglages Android cachés (certificat)") {
            ouvrirReglagesCachesQuest()
        }, LinearLayout.LayoutParams(-1, 150).apply { bottomMargin = 12 })
        carteApi.addView(bouton("📋 Copier le guide ADB Quest 3 (si le bouton ne marche pas)") {
            val guide = "GUIDE CERTIFICAT QUEST 3 (ADB)\n" +
                "1. Mode développeur Quest activé, casque branché en USB au PC.\n" +
                "2. Sur le PC : adb shell am start -n com.android.settings/.Settings\$NetworkDashboardActivity\n" +
                "3. Dans le casque : Sécurité et confidentialité → Plus de sécurité → Chiffrement et identifiants → Installer un certificat → Certificat CA.\n" +
                "4. Choisis Téléchargements / ColaNet-Certificat-CA.crt (exporté par ColaNet).\n" +
                "5. Reviens dans ColaNet → Capture → API → LANCER, puis lance ton jeu.\n" +
                "⚠️ Apps Meta/jeux avec certificate pinning : contenu HTTPS bloqué malgré le certificat."
            try {
                val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("ColaNet Quest 3", guide))
                statut.text = "📋 Guide ADB Quest 3 copié.\n" + guide
            } catch (e: Exception) { statut.text = guide }
            afficher()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 12 })
        carteApi.addView(bouton("🔧 Avancé : réinstaller le certificat") {
            try {
                MitmProxy.assurerCa(this)
                val fichier = java.io.File(getExternalFilesDir(null), "ColaNet-Certificat-CA.crt")
                fichier.writeText(MitmProxy.pemCa(this))
                val exporte = exporterCertificatVisible()
                try {
                    val intent = android.security.KeyChain.createInstallIntent()
                    intent.putExtra(android.security.KeyChain.EXTRA_CERTIFICATE,
                        MitmProxy.pemCa(this).toByteArray())
                    intent.putExtra(android.security.KeyChain.EXTRA_NAME, "ColaNet CA locale")
                    startActivity(intent)
                } catch (e: Exception) {
                    val uri = androidx.core.content.FileProvider.getUriForFile(
                        this, "$packageName.fileprovider", fichier)
                    startActivity(Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/x-x509-ca-cert")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) })
                }
                statut.text = "✅ Certificat exporté : $exporte\nInstalle-le (certificat CA) via les réglages, puis démarre Proxy + VPN."
            } catch (e: Exception) { statut.text = "Certificat impossible : ${e.message}" }
            afficher()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 12 })
        carteApi.addView(bouton("🔧 Avancé : exporter le certificat") {
            try {
                val exporte = exporterCertificatVisible()
                statut.text = "✅ Certificat visible dans tes fichiers : $exporte\n" +
                    "Dans les réglages Android, choisis ce fichier en certificat CA."
            } catch (e: Exception) { statut.text = "Export certificat impossible : ${e.message}" }
            afficher()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 12 })
        carteApi.addView(bouton("🔧 Avancé : réglages certificat Android") {
            ouvrirReglagesCertificat()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 12 })
        carteApi.addView(bouton(
            if (MitmProxy.actif) "⏹ Arrêter le proxy HTTPS" else "2️⃣ Démarrer le proxy HTTPS 127.0.0.1:8888") {
            try {
                if (MitmProxy.actif) MitmProxy.arreter(this) else MitmProxy.demarrer(this)
                statut.text = MitmProxy.statut
            } catch (e: Exception) { statut.text = "Proxy impossible : ${e.message}" }
            afficher()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 12 })
        carteApi.addView(bouton("🗑 Tout désactiver : arrêter + supprimer le certificat") {
            MitmProxy.supprimerCa(this)
            statut.text = MitmProxy.statut
            afficher()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 16 })
        val ligneFiltres = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Tout", "HTTP", "HTTPS", "JSON").forEach { filtre ->
            ligneFiltres.addView(bouton(
                (if (apiFiltre == filtre) "● " else "") + filtre) {
                apiFiltre = filtre; afficher()
            }, LinearLayout.LayoutParams(0, 125, 1f).apply { rightMargin = 10 })
        }
        carteApi.addView(ligneFiltres)
        val champ = EditText(this).apply {
            hint = "Filtrer par domaine, chemin, méthode…"
            setText(apiRecherche); setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#8f9ac7")); textSize = 16f
            background = verre("#111114", 40f); setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = 14; bottomMargin = 10 }
        }
        carteApi.addView(champ)
        carteApi.addView(bouton("🔎 Filtrer") {
            apiRecherche = champ.text.toString().trim(); afficher()
        }, LinearLayout.LayoutParams(-1, 125).apply { bottomMargin = 14 })
        val toutes = synchronized(CaptureVpnService.apiEntrees) {
            CaptureVpnService.apiEntrees.toList()
        }.filter { e ->
            // Proxy actif : masquer les doublons TLS chiffrés du VPN,
            // ne garder que les requêtes déchiffrées par le proxy.
            !(MitmProxy.actif && CaptureVpnService.estTlsChiffre(e))
        }
        val affichees = toutes.filter { e ->
            (apiFiltre == "Tout" || e.type == apiFiltre ||
                (apiFiltre == "JSON" && e.json)) &&
            (apiRecherche.isEmpty() ||
                (e.hote + e.chemin + e.methode + e.statut)
                    .contains(apiRecherche, true))
        }.reversed()
        carteApi.addView(texte(
            "${affichees.size} appel(s) affiché(s) · ${toutes.size} capturé(s)" +
            if (toutes.size >= 500) " (500 derniers gardés)" else "",
            14f, accent(), true).apply { setPadding(0, 6, 0, 10) })
        if (affichees.isEmpty()) {
            carteApi.addView(texte(
                "Aucun appel API pour l'instant : démarre la capture, " +
                "lance ton jeu, puis reviens ici.", 15f, "#c9c9d1").apply {
                setPadding(0, 8, 0, 8) })
        }
        affichees.take(60).forEach { e ->
            val heure = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date(e.quand))
            val ligne = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; isClickable = true
                background = verre("#0d0d10", 36f)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 }
                setOnClickListener { detailApi(e) }
            }
            ligne.addView(texte(
                "${if (e.type == "HTTPS") "🔒" else "🌐"} ${e.methode} ${e.hote}",
                15f, "#f2f2f5", true))
            ligne.addView(texte(
                "$heure · ${e.chemin.take(70)} · ${e.statut}" +
                if (e.json) " · JSON" else "", 13f, "#a8a8b3"))
            carteApi.addView(ligne)
        }
        carteApi.addView(bouton("📤 Exporter les API (.json)") {
            exporterApiColanet()
        }, LinearLayout.LayoutParams(-1, 135).apply { topMargin = 8 })
        val journal = synchronized(CaptureVpnService.journalDiag) {
            CaptureVpnService.journalDiag.toList() }
        carteApi.addView(texte(
            "🩺 JOURNAL DIAGNOSTIC PROXY/VPN\n" +
            if (journal.isEmpty()) "(vide : démarre Proxy + VPN puis lance le jeu)"
            else journal.takeLast(40).joinToString("\n"),
            13f, "#c9c9d1").apply { setPadding(0, 16, 0, 10) })
        carteApi.addView(bouton("⧉ Copier le journal diagnostic") {
            val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText(
                "ColaNet diagnostic",
                "Proxy=${MitmProxy.actif} VPN=${CaptureVpnService.actif} " +
                "routés=${CaptureVpnService.routage443} ok=${CaptureVpnService.proxyOk} " +
                "erreurs=${CaptureVpnService.proxyErreurs} requêtes=${MitmProxy.requetes}\n" +
                journal.joinToString("\n")))
            statut.text = "Journal diagnostic copié."
        }, LinearLayout.LayoutParams(-1, 135).apply { topMargin = 8 })
        parent.addView(carteApi)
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
        val ligneOnglets = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 }
        }
        val nbApi = synchronized(CaptureVpnService.apiEntrees) {
            CaptureVpnService.apiEntrees.size }
        ligneOnglets.addView(bouton(
            (if (captureOnglet == "flux") "● " else "") + "🌐 Flux") {
            captureOnglet = "flux"; afficher()
        }, LinearLayout.LayoutParams(0, 135, 1f).apply { rightMargin = 12 })
        ligneOnglets.addView(bouton(
            (if (captureOnglet == "api") "● " else "") + "🔌 API ($nbApi)") {
            captureOnglet = "api"; afficher()
        }, LinearLayout.LayoutParams(0, 135, 1f))
        contenu.addView(ligneOnglets)
        if (captureOnglet == "api") {
            carteApiCapture(contenu)
            if (CaptureVpnService.actif) {
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    if (page == "capture" && captureOnglet == "api" && currentFocus !is EditText) afficher()
                }, 3000)
            }
            return
        }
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
                if (lignes.size > 1) contenuFlux.addView(texte(lignes[1], 13f, "#a8a8b3").apply { setPadding(0, 0, 0, 6) })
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
        if (requestCode in 4301..4312) { uabeaResultatFichier(requestCode, resultCode, data); return }
        if (requestCode in 4401..4405) { metaResultatFichier(requestCode, resultCode, data); return }
        if (requestCode in 4501..4503) { apkResultatFichier(requestCode, resultCode, data); return }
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

    /** Export VISIBLE du certificat CA dans Téléchargements (nom clair),
     *  pour le retrouver dans Fichiers/Récents et le choisir dans les
     *  réglages Android. Retourne l'emplacement à montrer à l'utilisateur. */
    private fun exporterCertificatVisible(): String {
        val nom = "ColaNet-Certificat-CA.crt"
        val pem = MitmProxy.pemCa(this)
        if (Build.VERSION.SDK_INT >= 29) {
            val resolver = contentResolver
            val collection = android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
            // Supprime l'ancien export du même nom (évite les (1), (2)…)
            try {
                resolver.delete(collection,
                    android.provider.MediaStore.MediaColumns.DISPLAY_NAME + "=?",
                    arrayOf(nom))
            } catch (e: Exception) { }
            val valeurs = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, nom)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE,
                    "application/x-x509-ca-cert")
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH,
                    android.os.Environment.DIRECTORY_DOWNLOADS)
                put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, valeurs)
                ?: throw Exception("Téléchargements inaccessible")
            resolver.openOutputStream(uri)?.use { it.write(pem.toByteArray()) }
                ?: throw Exception("écriture impossible dans Téléchargements")
            valeurs.clear()
            valeurs.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, valeurs, null, null)
            return "Téléchargements / $nom"
        }
        @Suppress("DEPRECATION")
        val dossier = android.os.Environment.getExternalStoragePublicDirectory(
            android.os.Environment.DIRECTORY_DOWNLOADS)
        dossier.mkdirs()
        val fichier = java.io.File(dossier, nom)
        fichier.writeText(pem)
        android.media.MediaScannerConnection.scanFile(
            this, arrayOf(fichier.absolutePath),
            arrayOf("application/x-x509-ca-cert"), null)
        return "Téléchargements / $nom"
    }

    /** Ouvre directement les réglages Android des certificats. */
    private fun ouvrirReglagesCertificat() {
        val intents = listOf(
            Intent("android.credentials.INSTALL"),
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS))
        for (i in intents) {
            try { startActivity(i); return } catch (e: Exception) { }
        }
        statut.text = "Réglages Android introuvables : Paramètres → recherche « certificat » → Installer un certificat CA → Téléchargements / ColaNet-Certificat-CA.crt"
    }

    /** Quest 3 : ouvre les réglages Android cachés (absents des menus Meta)
     *  pour installer le certificat CA. Exporte d'abord le certificat dans
     *  Téléchargements, puis essaie les écrans AOSP connus, du plus précis
     *  au plus général. Si tout échoue, affiche le guide ADB copiable. */
    private fun ouvrirReglagesCachesQuest() {
        var exporte = ""
        try { exporte = exporterCertificatVisible() } catch (e: Exception) { }
        val composants = listOf(
            "com.android.settings.Settings\$NetworkDashboardActivity",
            "com.android.settings.Settings\$SecurityDashboardActivity",
            "com.android.settings.Settings\$PrivacyDashboardActivity",
            "com.android.settings.Settings")
        for (classe in composants) {
            try {
                startActivity(Intent().apply {
                    component = android.content.ComponentName("com.android.settings", classe)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                statut.text = "🥽 Réglages Android cachés ouverts.\n" +
                    "Va dans Sécurité et confidentialité → Plus de sécurité → " +
                    "Chiffrement et identifiants → Installer un certificat → Certificat CA → " +
                    (if (exporte.isNotEmpty()) exporte else "Téléchargements / ColaNet-Certificat-CA.crt") +
                    "\nPuis reviens ici et clique LANCER."
                afficher(); return
            } catch (e: Exception) { }
        }
        // Repli : intents publics, puis guide ADB
        for (i in listOf(Intent("android.credentials.INSTALL"),
                Intent(Settings.ACTION_SECURITY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS))) {
            try {
                startActivity(i)
                statut.text = "🥽 Réglages ouverts : cherche « certificat » → Installer un certificat CA → " +
                    (if (exporte.isNotEmpty()) exporte else "Téléchargements / ColaNet-Certificat-CA.crt")
                afficher(); return
            } catch (e: Exception) { }
        }
        statut.text = "🥽 Réglages cachés inaccessibles depuis l'app sur ce Quest.\n" +
            "Guide ADB (bouton « Copier le guide ADB Quest 3 ») :\n" +
            "adb shell am start -n com.android.settings/.Settings\$NetworkDashboardActivity\n" +
            "Puis Sécurité et confidentialité → Chiffrement et identifiants → " +
            "Installer un certificat CA → Téléchargements / ColaNet-Certificat-CA.crt"
        afficher()
    }

    /** Carte visible pour tout arrêter après usage : proxy, VPN, certificat. */
    private fun carteArretProxyVpn(): LinearLayout {
        val c = carte("🛑 ARRÊTER PROXY / VPN / CERTIFICAT")
        c.addView(texte(
            "État : Proxy " + (if (MitmProxy.actif) "✅ ACTIF 127.0.0.1:8888" else "❌ arrêté") +
            " · VPN " + (if (CaptureVpnService.actif) "✅ ACTIF" else "❌ arrêté") +
            " · Certificat ColaNet " + (if (MitmProxy.caExiste(this)) "✅ présent" else "❌ absent") +
            "\nAprès ton test, arrête tout ici pour revenir à une connexion normale.",
            15f, "#f2f2f5").apply { setPadding(0, 14, 0, 14) })
        c.addView(bouton("⏹ Arrêter le proxy HTTPS") {
            MitmProxy.arreter(this); statut.text = "Proxy HTTPS arrêté."; afficher()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 12 })
        c.addView(bouton("⏹ Arrêter le VPN Capture") {
            startService(Intent(this, CaptureVpnService::class.java).setAction("ARRETER"))
            statut.text = "VPN Capture arrêté."; afficher()
        }, LinearLayout.LayoutParams(-1, 135).apply { bottomMargin = 12 })
        c.addView(bouton("🛑 TOUT ARRÊTER + supprimer le certificat ColaNet") {
            MitmProxy.supprimerCa(this)
            startService(Intent(this, CaptureVpnService::class.java).setAction("ARRETER"))
            statut.text = "Tout arrêté, certificat supprimé de l'app. " +
                "Retire aussi le certificat dans les réglages Android ci-dessous."
            afficher()
        }, LinearLayout.LayoutParams(-1, 145).apply { bottomMargin = 12 })
        c.addView(bouton("⚙️ Ouvrir les réglages Android (certificats / VPN)") {
            val intents = listOf(
                Intent("android.credentials.INSTALL").setClassName(
                    "com.android.settings", "com.android.settings.Settings"),
                Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS),
                Intent(android.provider.Settings.ACTION_VPN_SETTINGS),
                Intent(android.provider.Settings.ACTION_SETTINGS))
            var ouvert = false
            for (i in intents) {
                try { startActivity(i); ouvert = true; break } catch (e: Exception) { }
            }
            if (!ouvert) statut.text = "Réglages Android introuvables sur cet appareil."
        }, LinearLayout.LayoutParams(-1, 135))
        return c
    }

    private fun pagePlus() {
        contenu.addView(carteArretProxyVpn())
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
                text = "●\n$nom"; textSize = 15f; isAllCaps = false
                typeface = Typeface.DEFAULT_BOLD
                val couleurTheme = Color.parseColor(accents[i])
                setTextColor(if (i == accentIndex) texteSurCouleur(couleurTheme) else couleurTheme)
                background = if (i == accentIndex) GradientDrawable().apply {
                    setColor(couleurTheme); cornerRadius = 999f
                } else verre("#111114", 999f)
                contentDescription = nom
                setOnClickListener {
                    accentIndex = i; prefs().edit().putInt("theme", i).apply()
                    // Application immediate partout : fond, logo, entete, bandeau, nav, page
                    fondVue?.invalidate(); logoEntete?.invalidate()
                    boutonsEntete.forEach { it.background = verre("#111114", 999f) }
                    bandeauIp.background = verre("#111114", 999f)
                    navCadre.background = verre("#111114", 999f)
                    navPill.background = GradientDrawable().apply { setColor(accentInt()); cornerRadius = 999f }
                    progressionAnalyse.progressTintList = android.content.res.ColorStateList.valueOf(accentInt())
                    statut.text = "Thème ${nomsThemes[i]} Noir Blanc 🎨 appliqué partout"
                    afficher()
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(72), 1f).apply {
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
            background = verre("#1f1f24", 48f); setPadding(dp(18), dp(16), dp(18), dp(16))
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
        val c4 = carte("ℹ À PROPOS")
        c4.addView(texte(
            "ColaNet Android 1.6.7 — inventaire et audit de ton réseau local.\n" +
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

    private fun majAnalyse(message: String, progres: Int = -1, toast: Boolean = false) {
        statut.visibility = View.VISIBLE
        statut.text = message
        if (::progressionAnalyse.isInitialized) {
            if (progres >= 0) {
                progressionAnalyse.isIndeterminate = false
                progressionAnalyse.max = 254
                val cible = progres.coerceIn(0, 254)
                if (progressionAnalyse.visibility != View.VISIBLE) {
                    progressionAnalyse.progress = cible
                    progressionAnalyse.alpha = 0f; progressionAnalyse.translationY = dp(6).toFloat()
                    progressionAnalyse.visibility = View.VISIBLE
                    progressionAnalyse.animate().alpha(1f).translationY(0f).setDuration(300).start()
                } else {
                    ValueAnimator.ofInt(progressionAnalyse.progress, cible).apply {
                        duration = 350; interpolator = DecelerateInterpolator(1.4f)
                        addUpdateListener { progressionAnalyse.progress = it.animatedValue as Int }
                        start()
                    }
                }
            }
        }
        if (message.startsWith("✅")) {
            statut.scaleX = 0.97f; statut.scaleY = 0.97f
            statut.animate().scaleX(1f).scaleY(1f).setDuration(420)
                .setInterpolator(OvershootInterpolator(2.4f)).start()
        }
        if (toast) Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun scanner() {
        if (scanEnCours) {
            majAnalyse("⏳ Analyse déjà en cours, attends la fin…", toast = true); return
        }
        val prefixe = cibleTexte.substringBefore("/").substringBeforeLast(".")
        if (prefixe.split(".").size != 3) {
            majAnalyse("⛔ Réseau invalide, exemple 192.168.1.0/24", toast = true); return
        }
        scanEnCours = true
        majAnalyse("⏳ Analyse de $cibleTexte en cours… 0/254 adresses (0 %)", 0)
        afficher()
        thread {
          try {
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
                    if (n % 8 == 0 || n == 254) runOnUiThread {
                        majAnalyse("⏳ Analyse en cours… $n/254 adresses (${n * 100 / 254} %) · ${trouves.size} appareil(s) trouvé(s)", n)
                    }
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
                scanEnCours = false
                appareils = resultat
                scoreActuel = points.coerceIn(0, 100)
                raisonsScore = raisons.take(5)
                val messageFin = when {
                    resultat.isEmpty() ->
                        "✅ Analyse terminée : aucun appareil trouvé sur $cibleTexte"
                    nouveaux.isNotEmpty() && !premierScan ->
                        "✅ Analyse terminée : ${resultat.size} appareil(s) trouvé(s) · 🔔 Nouvel appareil : ${nouveaux.take(3).joinToString(", ")}"
                    else -> "✅ Analyse terminée : ${resultat.size} appareil(s) trouvé(s) · " +
                        SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date())
                }
                majAnalyse(messageFin, 254, toast = true)
                progressionAnalyse.postDelayed({ if (!scanEnCours) progressionAnalyse.visibility = View.GONE }, 1800)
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
          } catch (e: Exception) {
            runOnUiThread {
                scanEnCours = false
                majAnalyse("⛔ Analyse interrompue : ${e.message ?: e.javaClass.simpleName}", toast = true)
                progressionAnalyse.visibility = View.GONE
                afficher()
            }
          }
        }
    }


    // ── Internet : tout sauf mode jeu ─────────────────────────────
    private var netResultat = "Touche un bouton pour mesurer."
    var netPing = mutableListOf<Long>()
    var netDescMb = 0.0
    var netMontMb = 0.0
    var netPingMs = -1L
    var netGigueMs = 0L
    var netNote = ""
    var netWifiForce = 0
    var netCanaux: List<Pair<Int, Int>> = emptyList()
    var netVoisins: List<String> = emptyList()
    var netHistoriqueValeurs: List<Double> = emptyList()
    private var coupureSurveille = false
    private var etaitEnLigne = true

    private fun ligneNet(c: LinearLayout, t: String) {
        c.addView(texte(t, 16f, "#e8e8ee").apply { setPadding(0, 14, 0, 0) })
    }
    private fun majNet(t: String) { netResultat = t; statut.text = t.lines().first(); if (page=="internet" || page=="stats") afficher() }
    private fun pingMs(hote: String): Long {
        val d = System.nanoTime()
        return try {
            val a = InetAddress.getByName(hote)
            if (a.isReachable(2000)) (System.nanoTime()-d)/1000000 else -1
        } catch (e: Exception) { -1 }
    }

    // ── Helpers premium Internet ──────────────────────────────────
    private fun badgeNet(t: String, couleur: String? = null): TextView {
        val c = couleur ?: accent()
        return texte(t, 13f, c, true).apply {
            background = GradientDrawable().apply {
                setColor(avecAlpha(Color.parseColor(c), 46))
                cornerRadius = 999f; setStroke(2, Color.parseColor(c))
            }
            setPadding(24, 12, 24, 12); gravity = Gravity.CENTER
        }
    }

    private fun enteteCarte(c: LinearLayout, titre: String, sous: String, badge: String? = null) {
        val ligne = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        val textes = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        textes.addView(texte(titre, 21f, "#ffffff", true))
        if (sous.isNotEmpty()) textes.addView(texte(sous, 14f, "#a8a8b3").apply { setPadding(0, 4, 0, 0) })
        ligne.addView(textes)
        if (badge != null) ligne.addView(badgeNet(badge))
        c.addView(ligne)
    }

    private fun ligneVerre(icone: String, titre: String, sous: String,
                           valeur: String, badge: String?, couleurBadge: String = "#ff8a1e",
                           fraction: Float = -1f): LinearLayout {
        val l = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = verre("#0a0a0c", 44f); setPadding(28, 24, 28, 24); elevation = 0f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 16 }
        }
        l.addView(texte(icone, 22f, "#ffffff", true).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111114")); cornerRadius = 999f
                setStroke(2, Color.parseColor(accent()))
            }
            layoutParams = LinearLayout.LayoutParams(104, 104)
        })
        val milieu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(28, 0, 16, 0)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        milieu.addView(texte(titre, 18f, "#ffffff", true))
        if (sous.isNotEmpty()) milieu.addView(texte(sous, 14f, "#a8a8b3").apply { setPadding(0, 4, 0, 0) })
        if (fraction >= 0f) {
            val barreFond = FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#26262e")); cornerRadius = 999f
                }
                layoutParams = LinearLayout.LayoutParams(-1, 16).apply { topMargin = 16 }
            }
            barreFond.addView(View(this).apply {
                background = GradientDrawable().apply {
                    setColor(accentInt()); cornerRadius = 999f
                }
                layoutParams = FrameLayout.LayoutParams(
                    max(24, (fraction.coerceIn(0f, 1f) * 560).toInt()), -1)
            })
            milieu.addView(barreFond)
        }
        l.addView(milieu)
        val droite = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.END
        }
        if (valeur.isNotEmpty()) droite.addView(texte(valeur, 17f, "#ffffff", true))
        if (badge != null) droite.addView(badgeNet(badge, couleurBadge).apply {
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { topMargin = 10 }
        })
        l.addView(droite)
        return l
    }

    private fun duoCartes(gauche: LinearLayout, droite: LinearLayout): LinearLayout {
        val ligne = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) }
        }
        gauche.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 14; bottomMargin = 0 }
        droite.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 14; bottomMargin = 0 }
        ligne.addView(gauche); ligne.addView(droite)
        return ligne
    }

    private fun carteDebit(titre: String, valeur: Double, couleur: String, fleche: String): LinearLayout {
        val c = carte("")
        c.removeAllViews()
        c.addView(texte("$fleche  $titre", 16f, "#c9c9d1", true))
        c.addView(texte(if (valeur > 0) "%.0f Mb/s".format(valeur) else "— Mb/s",
            36f, couleur, true).apply { setPadding(0, 14, 0, 4) })
        c.addView(texte("en direct", 13f, "#a8a8b3"))
        return c
    }

    private fun pageInternet() {
        contenu.addView(accesFonctions())
        // pastille état + date
        val ligneEtat = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 22 }
        }
        ligneEtat.addView(badgeNet(if (etaitEnLigne) "● Internet · Connecté" else "● Internet · Coupé",
            if (etaitEnLigne) "#2ee66b" else accent()))
        ligneEtat.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        ligneEtat.addView(badgeNet("Aujourd'hui ›", "#c9c9d1"))
        contenu.addView(ligneEtat)

        // 1 qui consomme
        val c1 = carte("")
        c1.removeAllViews()
        enteteCarte(c1, "👀 Qui consomme Internet",
            "${appareils.size} appareil(s) vu(s) · top domaines de la capture", "Tout voir ›")
        if (appareils.isEmpty()) {
            c1.addView(ligneVerre("📡", "Aucun appareil vu", "Lance une analyse dans Appareils", "", null))
        } else {
            appareils.take(5).forEach { app ->
                c1.addView(ligneVerre("📱", app.nom.ifEmpty { app.ip }, app.ip,
                    "", if (app.ip in connus) "● Connu" else "⚠ Inconnu",
                    if (app.ip in connus) "#2ee66b" else "#ff8a1e"))
            }
        }
        val dom = CaptureVpnService.domaines.entries.sortedByDescending { it.value }.take(5)
        val maxiDom = max(1, dom.maxOfOrNull { it.value } ?: 1)
        if (dom.isEmpty()) {
            c1.addView(ligneVerre("🌐", "Domaines", "Démarre la Capture pour voir qui consomme", "", null))
        } else dom.forEachIndexed { i, e ->
            c1.addView(ligneVerre("${i + 1}", e.key, "${e.value} flux", "",
                if (i == 0) "👑 Top" else null, accent(), e.value.toFloat() / maxiDom))
        }
        c1.addView(bouton("Voir les applications (Limiteur)") { page = "limiteur"; afficher() },
            LinearLayout.LayoutParams(-1, 140).apply { topMargin = 24 })
        contenu.addView(c1)

        // débit direct duo
        contenu.addView(duoCartes(
            carteDebit("Téléchargement", debitDesc * 8 / 1e6, accent(), "⬇"),
            carteDebit("Envoi", debitMont * 8 / 1e6, "#f2f2f5", "⬆")))

        // graphique trafic
        val cGraph = carte("")
        cGraph.removeAllViews()
        enteteCarte(cGraph, "Débit en temps réel", "Dernières 60 secondes", "● En direct")
        cGraph.addView(GraphiqueVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 520).apply { topMargin = 20 }
        })
        cGraph.addView(texte("● Téléchargement    ● Envoi", 14f, "#c9c9d1").apply { setPadding(0, 16, 0, 0) })
        contenu.addView(cGraph)

        // 2 test vitesse jauge néon
        val c2 = carte("")
        c2.removeAllViews()
        enteteCarte(c2, "⚡ Test de vitesse", "Descendant, montant, ping, gigue et note (Cloudflare)",
            if (netNote.isNotEmpty()) netNote else null)
        c2.addView(JaugeVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 820).apply { topMargin = 10 }
        })
        val chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 22 }
        }
        for ((titre, valeur) in listOf(
                "📍 Ping" to if (netPingMs >= 0) "$netPingMs ms" else "—",
                "〰 Gigue" to "$netGigueMs ms",
                "⬆ Envoi" to if (netMontMb > 0) "%.0f Mb/s".format(netMontMb) else "—")) {
            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = verre("#0a0a0c", 44f); setPadding(16, 26, 16, 26)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 8; rightMargin = 8 }
            }
            chip.addView(texte(titre, 14f, "#a8a8b3", true))
            chip.addView(texte(valeur, 22f, "#ffffff", true).apply { setPadding(0, 8, 0, 0) })
            chips.addView(chip)
        }
        c2.addView(chips)
        c2.addView(bouton("▶  Lancer un test") { testVitesse() }, LinearLayout.LayoutParams(-1, 160))
        c2.addView(texte("Test complet · ~12 secondes", 14f, "#a8a8b3").apply {
            gravity = Gravity.CENTER; setPadding(0, 16, 0, 0)
        })
        contenu.addView(c2)

        // 3 ping en direct
        val c3 = carte("")
        c3.removeAllViews()
        val mesures = netPing.filter { it >= 0 }
        enteteCarte(c3, "● Ping en direct",
            if (mesures.isEmpty()) "Box, Google, 10 mesures"
            else "Min ${mesures.min()} ms · Moy ${mesures.average().toInt()} ms · Max ${mesures.max()} ms",
            "EN DIRECT")
        if (mesures.isNotEmpty()) c3.addView(texte("${mesures.last()} ms", 44f, "#ffffff", true)
            .apply { setPadding(0, 18, 0, 0) })
        c3.addView(PingVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 460).apply { topMargin = 16 }
        })
        c3.addView(bouton("Mesurer le ping") {
            thread {
                val box = cibleTexte.substringBefore("/").substringBeforeLast(".") + ".1"
                val r = mutableListOf<Long>()
                repeat(10) { r.add(pingMs("8.8.8.8")); Thread.sleep(300) }
                val pingBox = pingMs(box)
                runOnUiThread { netPing = r
                    majNet("Ping box ($box) : $pingBox ms\nPing Google : ${r.filter{it>=0}.average().toInt()} ms en moyenne") }
            }
        }, LinearLayout.LayoutParams(-1, 140).apply { topMargin = 20 })
        contenu.addView(c3)

        // 4 qualité Wi-Fi premium
        majWifiForce()
        val c4 = carte("")
        c4.removeAllViews()
        val ligneWifi = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        ligneWifi.addView(WifiArcsVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 520, 1f)
        })
        val colWifi = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(28, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        colWifi.addView(texte("QUALITÉ WI-FI", 14f, "#a8a8b3", true).apply { letterSpacing = 0.14f })
        colWifi.addView(texte("$netWifiForce/100", 52f, "#ffffff", true).apply { setPadding(0, 10, 0, 12) })
        colWifi.addView(badgeNet(when {
            netWifiForce >= 75 -> "✦ Excellente"; netWifiForce >= 50 -> "Bonne"
            netWifiForce > 0 -> "Faible"; else -> "Non connecté" },
            if (netWifiForce >= 50) "#2ee66b" else "#ff8a1e"))
        colWifi.addView(texte(infoWifi() + "\n" + qualiteWifi(), 15f, "#c9c9d1")
            .apply { setPadding(0, 20, 0, 0) })
        ligneWifi.addView(colWifi)
        c4.addView(ligneWifi)
        contenu.addView(c4)

        val cCanaux = carte("")
        cCanaux.removeAllViews()
        enteteCarte(cCanaux, "Canaux Wi-Fi", "Encombrement par canal (2,4 & 5 GHz)", "Scanner")
        cCanaux.addView(CanauxVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 520).apply { topMargin = 18 }
        })
        cCanaux.addView(texte("● Faible    ● Élevé", 14f, "#c9c9d1").apply { setPadding(0, 14, 0, 0) })
        if (netVoisins.isNotEmpty()) netVoisins.take(6).forEach {
            cCanaux.addView(ligneVerre("📶", it.substringBefore(" ·"), it.substringAfter(" ·", ""), "", null))
        }
        cCanaux.addView(bouton("Scanner les Wi-Fi voisins") { scanWifi() },
            LinearLayout.LayoutParams(-1, 140).apply { topMargin = 22 })
        contenu.addView(cCanaux)

        // 5 IP publique + local duo
        val cIp = carte(""); cIp.removeAllViews()
        cIp.addView(texte("🌍 IP Publique", 16f, "#c9c9d1", true))
        cIp.addView(texte(ipPublique, 24f, "#ffffff", true).apply { setPadding(0, 14, 0, 10) })
        cIp.addView(bouton("Fournisseur / ville") {
            thread {
                val t = try {
                    val conn = URL("https://ipapi.co/json/").openConnection() as HttpURLConnection
                    conn.connectTimeout = 5000; conn.readTimeout = 5000
                    val j = conn.inputStream.bufferedReader().readText()
                    fun champ(k: String) = Regex("\"$k\"\\s*:\\s*\"([^\"]*)\"").find(j)?.groupValues?.get(1) ?: "?"
                    "IP : ${champ("ip")}\nFournisseur : ${champ("org")}\nVille approximative : ${champ("city")}, ${champ("country_name")}"
                } catch (e: Exception) { "Infos indisponibles pour le moment." }
                runOnUiThread {
                progressionAnalyse.visibility = View.GONE
                Toast.makeText(this@MainActivity, t.lines().first(), Toast.LENGTH_LONG).show()
                majNet(t)
            }
            }
        }, LinearLayout.LayoutParams(-1, 130))
        val cLocal = carte(""); cLocal.removeAllViews()
        cLocal.addView(texte("🏠 Local", 16f, "#c9c9d1", true))
        cLocal.addView(texte(cibleTexte, 24f, "#ffffff", true).apply { setPadding(0, 14, 0, 10) })
        cLocal.addView(badgeNet(if (etaitEnLigne) "● En ligne" else "● Hors ligne",
            if (etaitEnLigne) "#2ee66b" else accent()))
        contenu.addView(duoCartes(cIp, cLocal))

        // 6 domaines
        val c6 = carte(""); c6.removeAllViews()
        enteteCarte(c6, "🏆 Sites les plus visités", "Domaines vus par la Capture", "Aujourd'hui ›")
        val doms = CaptureVpnService.domaines.entries.sortedByDescending { it.value }.take(10)
        val maxiDoms = max(1, doms.maxOfOrNull { it.value } ?: 1)
        if (doms.isEmpty()) c6.addView(ligneVerre("🌐", "Aucun domaine", "Démarre la Capture et navigue", "", null))
        else doms.forEachIndexed { i, e ->
            c6.addView(ligneVerre("${i + 1}", e.key, "${e.value} flux", "",
                if (i == 0) "👑 1" else "${i + 1}", accent(), e.value.toFloat() / maxiDoms))
        }
        contenu.addView(c6)

        // 7 coupure
        val c7 = carte(""); c7.removeAllViews()
        enteteCarte(c7, if (etaitEnLigne) "✅ Aucune panne" else "⚠ Panne détectée",
            "Surveillance coupure : ${if (coupureSurveille) "active" else "arrêtée"} (ColaNet ouvert)",
            if (coupureSurveille) "EN DIRECT" else null)
        c7.addView(bouton(if (coupureSurveille) "Arrêter la surveillance coupure" else "Surveiller les coupures") {
            coupureSurveille = !coupureSurveille; if (coupureSurveille) boucleCoupure(); afficher()
        }, LinearLayout.LayoutParams(-1, 140).apply { topMargin = 22 })
        contenu.addView(c7)

        // 8 historique barres
        majHistoriqueValeurs()
        val c8 = carte(""); c8.removeAllViews()
        val totalHist = netHistoriqueValeurs.sum()
        enteteCarte(c8, "📊 Consommation", "7 derniers jours",
            if (totalHist >= 1024) "%.1f Go".format(totalHist / 1024) else "%.0f Mo".format(totalHist))
        c8.addView(BarresVue(this, this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 560).apply { topMargin = 18 }
        })
        c8.addView(texte("Relevés quand ColaNet est ouvert.", 13f, "#a8a8b3").apply { setPadding(0, 12, 0, 0) })
        contenu.addView(c8)

        // 9 inconnus
        val c9 = carte(""); c9.removeAllViews()
        val inc = appareils.filter { it.ip !in connus }
        enteteCarte(c9, "Appareils inconnus", "${inc.size} à vérifier", "Tout voir ›")
        if (appareils.isEmpty()) c9.addView(ligneVerre("❓", "Aucune analyse", "Lance une analyse dans Appareils", "", null))
        else if (inc.isEmpty()) c9.addView(ligneVerre("✅", "Tout est connu", "Aucun appareil inconnu", "", "● OK", "#2ee66b"))
        else inc.forEach {
            c9.addView(ligneVerre("📱", it.nom.ifEmpty { it.ip }, it.ip, "", "⚠ Inconnu", "#ff8a1e"))
        }
        c9.addView(bouton("Analyser les appareils") { page = "appareils"; afficher() },
            LinearLayout.LayoutParams(-1, 140).apply { topMargin = 22 })
        contenu.addView(c9)

        // 11 vérifier site
        val c11 = carte(""); c11.removeAllViews()
        enteteCarte(c11, "🌐 Vérifier un site", "Tester l'accessibilité en un instant")
        val ligneSite = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        val champ = EditText(this).apply {
            hint = "exemple.com"; textSize = 16f; setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY); background = verre("#1f1f24", 999f)
            setPadding(34, 28, 34, 28)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 16 }
        }
        ligneSite.addView(champ)
        ligneSite.addView(bouton("Tester ➤") { verifierSite(champ.text.toString()) },
            LinearLayout.LayoutParams(280, 140))
        c11.addView(ligneSite)
        val suggestions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 18 }
        }
        for (site in listOf("google.fr", "youtube.com", "orange.fr")) {
            suggestions.addView(badgeNet(site, "#c9c9d1").apply {
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = 14 }
                setOnClickListener { champ.setText(site); verifierSite(site) }
            })
        }
        c11.addView(suggestions)
        c11.addView(bouton("🌐 Scanner complet (ports, SSL, DNS, score)") {
            if (champ.text.toString().isNotBlank()) scannerCible = champ.text.toString().trim()
            page = "scanner"; afficher()
        }, LinearLayout.LayoutParams(-1, 140).apply { topMargin = dp(14) })
        contenu.addView(c11)

        // 12 partage
        val c12 = carte(""); c12.removeAllViews()
        enteteCarte(c12, "📡 Partage de connexion", "Surveillance du total de données")
        ligneNet(c12, partageTexte())
        contenu.addView(c12)

        // résultat détaillé
        val c0 = carte(""); c0.removeAllViews()
        enteteCarte(c0, "🌐 Résultat", "Dernier test ou scan")
        ligneNet(c0, netResultat)
        contenu.addView(c0)
    }
    private fun majWifiForce() {
        netWifiForce = try {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION") val info = wifi.connectionInfo
            if (info.networkId == -1) 0 else WifiManager.calculateSignalLevel(info.rssi, 101)
        } catch (e: Exception) { 0 }
    }
    private fun majHistoriqueValeurs() {
        val prefs = prefs()
        val jour = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE).format(Date())
        val total = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()
        if (!prefs.contains("debit_$jour")) prefs.edit().putLong("debit_$jour", total).apply()
        netHistoriqueValeurs = (6 downTo 0).map { i ->
            val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, -i)
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE).format(cal.time)
            val v = prefs.getLong("debit_$d", -1)
            if (v < 0) 0.0 else v / 1048576.0
        }
    }
    private fun qualiteWifi(): String = try {
        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION") val info = wifi.connectionInfo
        val freq = info.frequency; val canal = if (freq in 2412..2484) (freq-2412)/5+1 else if (freq>=5000) (freq-5000)/5 else -1
        "Fréquence : $freq MHz · Canal : ${if(canal>0) canal else "?"}"
    } catch (e: Exception) { "" }
    private fun scanWifi() {
        try {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION") val res = wifi.scanResults ?: emptyList()
            if (res.isEmpty()) { majNet("Aucun Wi-Fi voisin visible (Android limite les scans, réessaie dans 1 min)."); return }
            val canaux = res.map { if (it.frequency in 2412..2484) (it.frequency-2412)/5+1 else if (it.frequency>=5000) (it.frequency-5000)/5 else -1 }.filter{it>0}
            netCanaux = canaux.groupingBy { it }.eachCount().entries.sortedBy { it.key }.map { it.key to it.value }
            netVoisins = res.sortedByDescending{it.level}.take(8).map { "${it.SSID.ifEmpty{"(caché)"}} · ${it.level} dBm · ${it.frequency} MHz" }
            val meilleur = listOf(1,6,11).minByOrNull { c -> canaux.count { kotlin.math.abs(it-c)<3 } } ?: 1
            majNet(res.sortedByDescending{it.level}.take(8).joinToString("\n"){ "• ${it.SSID.ifEmpty{"(caché)"}} ${it.level} dBm ${it.frequency} MHz" } +
                "\nMeilleur canal 2,4 GHz conseillé : $meilleur")
        } catch (e: Exception) { majNet("Scan Wi-Fi impossible (permission localisation ?).") }
    }
    private fun historiqueDebitTexte(): String {
        val jour = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE).format(Date())
        val total = TrafficStats.getTotalRxBytes()+TrafficStats.getTotalTxBytes()
        val prefs = prefs(); val cle = "debit_$jour"
        if (!prefs.contains(cle)) prefs.edit().putLong(cle, total).apply()
        val sb = StringBuilder("Historique (relevés quand ColaNet est ouvert) :\n")
        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR,-i)
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE).format(cal.time)
            val v = prefs.getLong("debit_$d", -1)
            sb.append("$d : ${if(v<0) "—" else "%.0f Mo".format(v/1048576.0)}\n")
        }
        return sb.toString().trim()
    }
    private fun boucleCoupure() {
        thread {
            while (coupureSurveille) {
                val enLigne = pingMs("8.8.8.8") >= 0
                if (!enLigne && etaitEnLigne) { notifier("ColaNet 🚨","Internet semble coupé"); runOnUiThread{ statut.text="🚨 Internet semble coupé" } }
                if (enLigne && !etaitEnLigne) { notifier("ColaNet ✅","Internet est revenu"); runOnUiThread{ statut.text="✅ Internet est revenu" } }
                etaitEnLigne = enLigne; Thread.sleep(15000)
            }
        }
    }
    private fun verifierSite(brut: String) {
        var site = brut.trim().removePrefix("https://").removePrefix("http://").substringBefore("/")
        if (site.isEmpty()) { majAnalyse("⛔ Écris un site ou une adresse IP, ex. google.com", toast = true); return }
        majAnalyse("⏳ Vérification de $site en cours…")
        progressionAnalyse.isIndeterminate = true; progressionAnalyse.visibility = View.VISIBLE
        thread {
            val d = System.nanoTime(); var t: String
            try {
                val conn = URL("https://$site").openConnection() as javax.net.ssl.HttpsURLConnection
                conn.connectTimeout=6000; conn.readTimeout=6000; conn.instanceFollowRedirects=true
                val code = conn.responseCode; val ms=(System.nanoTime()-d)/1000000
                val cert = try { (conn.serverCertificates.firstOrNull() as? java.security.cert.X509Certificate)?.notAfter?.toString() ?: "?" } catch(e:Exception){"?"}
                t = "✅ $site est en ligne (code $code)\nTemps de réponse : $ms ms\nCertificat valable jusqu'au : $cert"
            } catch (e: Exception) { t = "⛔ $site ne répond pas en HTTPS (${e.javaClass.simpleName})." }
            runOnUiThread { majNet(t) }
        }
    }

    // ── Scanner site web (comme PC, terminal aux couleurs du thème) ──
    private var scannerBarre: ProgressBar? = null
    private var scannerStatutVue: TextView? = null
    private var scannerJournalVue: TextView? = null

    private fun texteMono(t: String, taille: Float = 14f, couleur: String = "#ffffff",
                          gras: Boolean = false): TextView = texte(t, taille, couleur, gras).apply {
        typeface = if (gras) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
    }

    private fun carteTerminal(titre: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#050505")); cornerRadius = 56f
                setStroke(dp(1), accentInt()) }
            setPadding(dp(18), dp(16), dp(18), dp(18)); elevation = 0f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) }
        }
        if (titre.isNotEmpty()) c.addView(texteMono(titre, 13f, accentClairHex(), true).apply {
            letterSpacing = 0.12f; setPadding(0, 0, 0, dp(10)) })
        return c
    }

    private fun pageScannerSite() {
        contenu.addView(accesFonctions())
        val r = scannerResultat
        // Panneau cible terminal
        val c = carteTerminal("")
        c.addView(texteMono(">_ SCANNER  SITE  WEB", 24f, accentClairHex(), true))
        c.addView(texteMono("Analyse complète : ports, SSL, DNS — en temps réel.\nSites publics ou à toi / autorisés uniquement.",
            13f, "#c9c9d1").apply { setPadding(0, dp(6), 0, dp(14)) })
        c.addView(texteMono("◎  CIBLE À ANALYSER", 13f, "#ffffff", true).apply { setPadding(0, 0, 0, dp(8)) })
        val champ = EditText(this).apply {
            setText(scannerCible); hint = "example.com"; textSize = 17f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0a0a0c")); cornerRadius = 36f
                setStroke(dp(1), accentInt()) }
            setPadding(dp(18), dp(16), dp(18), dp(16)); setSingleLine(true)
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        c.addView(champ)
        c.addView(texteMono("☑ Ports   ☑ SSL   ☑ DNS   ☑ En-têtes sécurité", 13f, accentClairHex())
            .apply { setPadding(0, dp(12), 0, dp(4)) })
        scannerStatutVue = texteMono(scannerStatut, 14f,
            if (scannerStatut.contains("terminé")) "#2ee66b" else accentClairHex(), true)
            .apply { setPadding(0, dp(8), 0, dp(10)) }
        c.addView(scannerStatutVue)
        scannerBarre = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = scannerProgres
            visibility = if (scannerEnCours || scannerProgres > 0) View.VISIBLE else View.GONE
            progressTintList = android.content.res.ColorStateList.valueOf(accentInt())
            layoutParams = LinearLayout.LayoutParams(-1, dp(12)).apply { bottomMargin = dp(14) }
        }
        c.addView(scannerBarre)
        val btn = bouton(if (scannerEnCours) "⏳ SCAN EN COURS…" else "▶  LANCER LE SCAN") {
            scannerCible = champ.text.toString()
            lancerScanSite(scannerCible)
        }
        btn.isEnabled = !scannerEnCours; if (scannerEnCours) btn.alpha = 0.55f
        c.addView(btn, LinearLayout.LayoutParams(-1, dp(72)))
        contenu.addView(c)

        if (r != null) {
            val couleurStatut = when {
                r.statut.startsWith("En ligne") -> "#2ee66b"
                r.statut.startsWith("Partiel") -> "#ff8a1e"
                else -> "#ff2d3f" }
            // Résumé + score animé
            val cs = carteTerminal("◎  RÉSULTAT — ${r.hote.uppercase()}")
            val ligneScore = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val scoreVue = texteMono("0", 56f, accentClairHex(), true)
            ligneScore.addView(scoreVue)
            ligneScore.addView(texteMono(" / 100", 20f, "#c9c9d1", true).apply {
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            ligneScore.addView(texteMono("● ${r.statut}", 15f, couleurStatut, true))
            cs.addView(ligneScore)
            ValueAnimator.ofInt(0, r.score).apply {
                duration = 800; interpolator = DecelerateInterpolator(1.6f)
                addUpdateListener { scoreVue.text = "${it.animatedValue}" }; start() }
            cs.addView(texteMono("Temps de réponse : ${r.temps}" +
                (if (r.codeHttp > 0) "\nCode HTTP : ${r.codeHttp} · ${r.urlFinale}" else "") +
                (if (r.titre.isNotEmpty()) "\nTitre : ${r.titre}" else "") +
                (if (r.serveur.isNotEmpty()) "\nServeur : ${r.serveur}" else "") +
                "\nIP : ${if (r.ips.isEmpty()) "—" else r.ips.joinToString(", ")}",
                14f, "#e8e8ee").apply { setPadding(0, dp(10), 0, 0) })
            contenu.addView(cs)
            // Grille des ports
            val nomsPorts = mapOf(21 to "FTP", 22 to "SSH", 25 to "SMTP", 53 to "DNS",
                80 to "HTTP", 110 to "POP3", 143 to "IMAP", 443 to "HTTPS",
                993 to "IMAPS", 995 to "POP3S", 8080 to "HTTP alt.", 8443 to "HTTPS alt.")
            val cp = carteTerminal("▦  GRILLE DES PORTS  ·  ● Ouvert  ● Fermé / pas de réponse")
            r.ports.entries.chunked(3).forEach { trio ->
                val ligne = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) } }
                trio.forEachIndexed { i, (port, ouvert) ->
                    val tuile = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            setColor(if (ouvert) accentSombre() else Color.parseColor("#0a0a0c"))
                            cornerRadius = 28f
                            setStroke(dp(1), if (ouvert) accentInt() else Color.parseColor("#33333c")) }
                        setPadding(dp(6), dp(12), dp(6), dp(12))
                        layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                            if (i > 0) leftMargin = dp(8) }
                        alpha = 0f; scaleX = 0.85f; scaleY = 0.85f
                        animate().alpha(1f).scaleX(1f).scaleY(1f)
                            .setStartDelay((r.ports.keys.indexOf(port)) * 45L)
                            .setDuration(380).setInterpolator(OvershootInterpolator(1.4f)).start()
                    }
                    tuile.addView(texteMono("$port", 19f,
                        if (ouvert) accentClairHex() else "#8a8a95", true).apply { gravity = Gravity.CENTER })
                    tuile.addView(texteMono(nomsPorts[port] ?: "", 11f, "#c9c9d1").apply { gravity = Gravity.CENTER })
                    tuile.addView(texteMono(if (ouvert) "OUVERT" else "FERMÉ", 10f,
                        if (ouvert) "#2ee66b" else "#666670", true).apply { gravity = Gravity.CENTER })
                    ligne.addView(tuile)
                }
                cp.addView(ligne)
            }
            contenu.addView(cp)
            // SSL + en-têtes
            val csl = carteTerminal("🔒  SSL / TLS")
            csl.addView(texteMono(r.ssl, 14f, "#e8e8ee"))
            contenu.addView(csl)
            val ce = carteTerminal("🛡  EN-TÊTES DE SÉCURITÉ")
            if (r.entetes.isEmpty()) ce.addView(texteMono("Aucun site web : en-têtes non vérifiables.", 14f, "#c9c9d1"))
            else r.entetes.forEach { (nom, present) ->
                ce.addView(texteMono((if (present) "● PRÉSENT  " else "○ ABSENT   ") + nom, 14f,
                    if (present) "#2ee66b" else "#ff8a1e", present).apply { setPadding(0, dp(3), 0, dp(3)) })
            }
            contenu.addView(ce)
            // DNS
            val cd = carteTerminal("🌐  DNS")
            for (type in listOf("A", "AAAA", "MX", "TXT", "NS")) {
                val vals = r.dns[type].orEmpty()
                cd.addView(texteMono(type.padEnd(6) + if (vals.isEmpty()) "—" else vals.joinToString("\n       "),
                    13f, "#e8e8ee").apply { setPadding(0, dp(3), 0, dp(3)) })
            }
            contenu.addView(cd)
            // Score expliqué
            val csc = carteTerminal("★  SCORE EXPLIQUÉ : ${r.score} / 100")
            r.detailScore.forEach {
                csc.addView(texteMono(it, 14f, accentClairHex()).apply { setPadding(0, dp(3), 0, dp(3)) })
            }
            csc.addView(texteMono("Contrôles simples et défensifs : un port ouvert ou un en-tête absent n'est pas automatiquement une faille.",
                12f, "#a8a8b3").apply { setPadding(0, dp(10), 0, 0) })
            contenu.addView(csc)
        }
        // Journal terminal
        val cj = carteTerminal(">_  JOURNAL DU TERMINAL")
        scannerJournalVue = texteMono(
            if (scannerJournal.isEmpty()) ">_ En attente d'un scan…" else scannerJournal.joinToString("\n"),
            13f, accentClairHex())
        cj.addView(scannerJournalVue)
        contenu.addView(cj)
        // Historique
        val hist = prefs().getString("scanner_historique", "")?.lines()?.filter { it.isNotBlank() } ?: emptyList()
        if (hist.isNotEmpty()) {
            val ch = carteTerminal("HISTORIQUE  ·  touche pour remettre l'adresse")
            hist.forEach { ligneHist ->
                val morceaux = ligneHist.split("|")
                ch.addView(texteMono("${morceaux.getOrNull(0) ?: ""}  ·  ${morceaux.getOrNull(1) ?: ""}/100  ·  ${morceaux.getOrNull(2) ?: ""}",
                    13f, "#e8e8ee").apply {
                    setPadding(0, dp(7), 0, dp(7)); isClickable = true
                    setOnClickListener { scannerCible = morceaux[0]; afficher() } })
            }
            contenu.addView(ch)
        }
    }

    private fun majScanner(message: String, progres: Int) {
        scannerStatut = message; scannerProgres = progres
        runOnUiThread {
            statut.visibility = View.VISIBLE; statut.text = message
            scannerStatutVue?.text = message
            scannerBarre?.let { barre ->
                barre.visibility = View.VISIBLE
                ValueAnimator.ofInt(barre.progress, progres).apply {
                    duration = 350; interpolator = DecelerateInterpolator(1.5f)
                    addUpdateListener { barre.progress = it.animatedValue as Int }; start() }
            }
            scannerJournalVue?.text = scannerJournal.joinToString("\n")
        }
    }

    private fun journalScanner(ligne: String) {
        val heure = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())
        scannerJournal.add("[$heure] $ligne")
        if (scannerJournal.size > 60) scannerJournal.removeAt(0)
    }

    private fun lancerScanSite(brut: String) {
        if (scannerEnCours) {
            Toast.makeText(this, "⏳ Scan déjà en cours, attends la fin…", Toast.LENGTH_LONG).show(); return }
        var hote = brut.trim().lowercase()
            .removePrefix("https://").removePrefix("http://")
            .substringBefore("/").substringBefore("?").substringBefore("#")
            .substringBefore(":").trim().trimEnd('.')
        if (hote.isEmpty() || hote.contains(" ") || (!hote.contains(".") && hote != "localhost")) {
            scannerStatut = "⛔ Écris un site ou une adresse IP, ex. example.com"
            Toast.makeText(this, scannerStatut, Toast.LENGTH_LONG).show(); afficher(); return
        }
        scannerCible = hote; scannerEnCours = true; scannerJournal.clear()
        journalScanner("[SCAN] Cible : $hote")
        majScanner("⏳ Scan de $hote en cours… 0 %", 2)
        afficher()
        thread {
            try {
                val resultat = executerScanSite(hote)
                scannerResultat = resultat; scannerEnCours = false
                journalScanner("[SCAN] ● Scan terminé : $hote — score ${resultat.score}/100")
                val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
                val anciennes = prefs().getString("scanner_historique", "")?.lines()
                    ?.filter { it.isNotBlank() && !it.startsWith("$hote|") } ?: emptyList()
                prefs().edit().putString("scanner_historique",
                    (listOf("$hote|${resultat.score}|$date") + anciennes).take(20).joinToString("\n")).apply()
                runOnUiThread {
                    majScanner("● Scan terminé : $hote — score ${resultat.score}/100", 100)
                    Toast.makeText(this@MainActivity,
                        "✅ Scan terminé : $hote — ${resultat.score}/100", Toast.LENGTH_LONG).show()
                    afficher()
                    statut.scaleX = 0.97f; statut.scaleY = 0.97f
                    statut.animate().scaleX(1f).scaleY(1f).setDuration(450)
                        .setInterpolator(OvershootInterpolator(2f)).start()
                }
            } catch (e: Exception) {
                scannerEnCours = false
                journalScanner("[SCAN] ⛔ Scan interrompu : ${e.message ?: e.javaClass.simpleName}")
                runOnUiThread {
                    majScanner("⛔ Scan interrompu : ${e.message ?: e.javaClass.simpleName}", 0)
                    Toast.makeText(this@MainActivity, scannerStatut, Toast.LENGTH_LONG).show()
                    afficher()
                }
            }
        }
    }

    private fun executerScanSite(hote: String): ScannerSiteResultat {
        // 1) DNS A/AAAA
        majScanner("⏳ Scan de $hote… DNS (10 %)", 10)
        val debutDns = System.nanoTime()
        val adresses = try { InetAddress.getAllByName(hote).toList() } catch (e: Exception) { emptyList() }
        val msDns = (System.nanoTime() - debutDns) / 1000000
        val ips = adresses.map { it.hostAddress ?: "" }.filter { it.isNotEmpty() }.distinct()
        journalScanner("[DNS] ${if (ips.isEmpty()) "aucune adresse" else ips.joinToString(", ")} (${msDns} ms)")
        // 2) DNS MX/TXT/NS (requête UDP directe, comme PC)
        majScanner("⏳ Scan de $hote… DNS MX/TXT/NS (25 %)", 25)
        val dns = mutableMapOf<String, List<String>>()
        dns["A"] = ips.filter { !it.contains(":") }
        dns["AAAA"] = ips.filter { it.contains(":") }
        for ((type, code) in listOf("MX" to 15, "TXT" to 16, "NS" to 2)) {
            dns[type] = requeteDns(hote, code)
            journalScanner("[DNS] $type : ${dns[type]!!.size} enregistrement(s)")
        }
        // 3) 12 ports en parallèle
        majScanner("⏳ Scan de $hote… ports (45 %)", 45)
        val portsTestes = listOf(21, 22, 25, 53, 80, 110, 143, 443, 993, 995, 8080, 8443)
        val pool = Executors.newFixedThreadPool(12)
        val tempsPorts = mutableMapOf<Int, Long>()
        val futurs = portsTestes.map { port ->
            pool.submit(Callable {
                val d = System.nanoTime(); var ouvert = false
                try {
                    Socket().use { s -> s.connect(InetSocketAddress(hote, port), 1400); ouvert = true }
                } catch (e: Exception) { }
                port to (ouvert to (System.nanoTime() - d) / 1000000)
            })
        }
        val ports = linkedMapOf<Int, Boolean>()
        futurs.forEach { f ->
            val (port, res) = try { f.get(4, TimeUnit.SECONDS) } catch (e: Exception) { -1 to (false to 0L) }
            if (port > 0) { ports[port] = res.first; if (res.first) tempsPorts[port] = res.second }
        }
        pool.shutdownNow()
        val portsOuverts = ports.filterValues { it }.keys.toList()
        journalScanner("[PORTS] Ouverts : ${if (portsOuverts.isEmpty()) "aucun" else portsOuverts.joinToString(", ")}")
        // 4) HTTP/HTTPS + en-têtes
        majScanner("⏳ Scan de $hote… site web et en-têtes (65 %)", 65)
        var codeHttp = 0; var urlFinale = ""; var titre = ""; var serveur = ""
        var msHttp = -1L; var entetesBrutes: Map<String, List<String>> = emptyMap()
        for (schema in listOf("https", "http")) {
            try {
                var url = URL("$schema://$hote/")
                val debut = System.nanoTime()
                var fini = false
                repeat(6) {
                    if (fini) return@repeat
                    val conn = url.openConnection() as HttpURLConnection
                    conn.connectTimeout = 5000; conn.readTimeout = 5000
                    conn.instanceFollowRedirects = false
                    conn.setRequestProperty("User-Agent", "ColaNet/1.6.1 (audit defensif)")
                    val code = conn.responseCode
                    codeHttp = code; urlFinale = url.toString()
                    entetesBrutes = conn.headerFields.filterKeys { it != null }
                        .mapKeys { it.key!!.lowercase() }
                    serveur = conn.getHeaderField("Server") ?: ""
                    if (code in 300..399) {
                        val loc = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (loc.isNullOrEmpty()) fini = true else url = URL(url, loc)
                    } else {
                        try {
                            val flux = if (code >= 400) conn.errorStream else conn.inputStream
                            val html = flux?.bufferedReader()?.use { it.readText().take(60000) } ?: ""
                            titre = Regex("(?is)<title[^>]*>(.*?)</title>").find(html)
                                ?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")?.trim()?.take(90) ?: ""
                        } catch (e: Exception) { }
                        conn.disconnect(); fini = true
                    }
                }
                if (codeHttp > 0) msHttp = (System.nanoTime() - debut) / 1000000
            } catch (e: Exception) { codeHttp = 0 }
            if (codeHttp > 0) break
        }
        journalScanner("[WEB] ${if (codeHttp > 0) "code $codeHttp en ${msHttp} ms" else "pas de site HTTP/HTTPS"}")
        val entetesVerifiees = linkedMapOf(
            "Strict-Transport-Security (HSTS)" to entetesBrutes.containsKey("strict-transport-security"),
            "Content-Security-Policy" to entetesBrutes.containsKey("content-security-policy"),
            "X-Content-Type-Options" to entetesBrutes.containsKey("x-content-type-options"),
            "X-Frame-Options / frame-ancestors" to (entetesBrutes.containsKey("x-frame-options") ||
                (entetesBrutes["content-security-policy"]?.any { it.contains("frame-ancestors") } == true)),
            "Referrer-Policy" to entetesBrutes.containsKey("referrer-policy"),
            "Permissions-Policy" to entetesBrutes.containsKey("permissions-policy"))
        // 5) SSL
        majScanner("⏳ Scan de $hote… certificat SSL (85 %)", 85)
        var sslTexte = "○ Absent\nAucun certificat lisible (port 443)."
        var sslScore = 0
        try {
            val fabrique = javax.net.ssl.SSLSocketFactory.getDefault() as javax.net.ssl.SSLSocketFactory
            (fabrique.createSocket() as javax.net.ssl.SSLSocket).use { s ->
                s.connect(InetSocketAddress(hote, 443), 5000); s.soTimeout = 5000
                s.startHandshake()
                val cert = s.session.peerCertificates.firstOrNull() as? java.security.cert.X509Certificate
                if (cert != null) {
                    val jours = ((cert.notAfter.time - System.currentTimeMillis()) / 86400000).toInt()
                    val valide = jours >= 0
                    sslScore = if (valide) 20 else 8
                    val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
                    sslTexte = (if (valide) "● Valide" else "▲ Expiré") +
                        "\nÉmetteur : ${cert.issuerX500Principal.name.take(90)}" +
                        "\nSujet : ${cert.subjectX500Principal.name.take(90)}" +
                        "\nExpire le : ${fmt.format(cert.notAfter)} ($jours jour(s) restant(s))" +
                        "\nProtocole : ${s.session.protocol}"
                }
            }
        } catch (e: Exception) { journalScanner("[SSL] ${e.javaClass.simpleName}") }
        journalScanner("[SSL] ${sslTexte.lines().first()}")
        // 6) Statut, temps, score expliqué (mêmes composantes que PC)
        val siteRepond = codeHttp > 0
        val hoteRepond = ips.isNotEmpty() || portsOuverts.isNotEmpty() || siteRepond
        val statutSite = when {
            siteRepond -> "En ligne"
            hoteRepond -> "Partiel — DNS/hôte répond, pas de site"
            else -> "Hors ligne" }
        val temps = when {
            msHttp >= 0 -> "$msHttp ms (HTTP)"
            tempsPorts.isNotEmpty() -> {
                val (p, ms) = tempsPorts.minByOrNull { it.value }!!
                "$ms ms (TCP port $p)" }
            ips.isNotEmpty() -> "$msDns ms (DNS)"
            else -> "—" }
        val ptsDns = if (ips.isNotEmpty()) 10 else 0
        val ptsHote = if (hoteRepond) 10 else 0
        val ptsSite = when { codeHttp in 200..399 -> 25; codeHttp > 0 -> 15; else -> 0 }
        val ptsEntetes = if (siteRepond)
            (entetesVerifiees.values.count { it } * 20 / entetesVerifiees.size) else 0
        val penalites = mapOf(21 to 5, 22 to 2, 25 to 2, 110 to 3, 143 to 2, 8080 to 2)
        val ptsPorts = if (ips.isEmpty() && portsOuverts.isEmpty()) 0
            else (15 - portsOuverts.sumOf { penalites[it] ?: 0 }).coerceIn(0, 15)
        val score = ptsDns + ptsHote + ptsSite + sslScore + ptsEntetes + ptsPorts
        val detail = listOf(
            "+$ptsDns  DNS répond" + if (ips.isEmpty()) " (aucune adresse)" else "",
            "+$ptsHote  Hôte répond" + if (portsOuverts.isEmpty()) "" else " (port(s) ${portsOuverts.joinToString(", ")})",
            "+$ptsSite  Site HTTP/HTTPS" + if (siteRepond) " (code $codeHttp)" else " (pas de site)",
            "+$sslScore  Certificat SSL" + if (sslScore == 20) " valide" else "",
            "+$ptsEntetes  En-têtes de sécurité (${entetesVerifiees.values.count { it }}/${entetesVerifiees.size})",
            "+$ptsPorts  Ports (12 testés, pénalités ports risqués)",
            if (statutSite.startsWith("Partiel"))
                "ℹ Partiel : normal pour une box, un DNS ou un équipement." else "")
            .filter { it.isNotEmpty() }
        majScanner("⏳ Scan de $hote… fin (95 %)", 95)
        return ScannerSiteResultat(hote, statutSite, score, detail, temps, codeHttp,
            urlFinale, titre, ips, dns, ports, sslTexte,
            if (siteRepond) entetesVerifiees else emptyMap(), serveur)
    }

    // Requête DNS UDP directe (MX/TXT/NS) vers 8.8.8.8, parsing minimal
    private fun requeteDns(hote: String, type: Int): List<String> {
        return try {
            val id = (Math.random() * 65535).toInt()
            val requete = java.io.ByteArrayOutputStream()
            fun ecrireShort(v: Int) { requete.write(v shr 8); requete.write(v and 0xff) }
            ecrireShort(id); ecrireShort(0x0100); ecrireShort(1); ecrireShort(0); ecrireShort(0); ecrireShort(0)
            hote.split(".").forEach { partie ->
                requete.write(partie.length); requete.write(partie.toByteArray(Charsets.US_ASCII)) }
            requete.write(0); ecrireShort(type); ecrireShort(1)
            DatagramSocket().use { socket ->
                socket.soTimeout = 3500
                val donnees = requete.toByteArray()
                socket.send(DatagramPacket(donnees, donnees.size,
                    InetAddress.getByName("8.8.8.8"), 53))
                val tampon = ByteArray(4096)
                val reponse = DatagramPacket(tampon, tampon.size)
                socket.receive(reponse)
                analyserReponseDns(tampon.copyOf(reponse.length), type)
            }
        } catch (e: Exception) { emptyList() }
    }

    private fun analyserReponseDns(d: ByteArray, typeDemande: Int): List<String> {
        if (d.size < 12) return emptyList()
        fun shortA(pos: Int) = ((d[pos].toInt() and 0xff) shl 8) or (d[pos + 1].toInt() and 0xff)
        fun nomA(debut: Int): Pair<String, Int> {
            val morceaux = mutableListOf<String>(); var pos = debut; var fin = -1; var garde = 0
            while (pos < d.size && garde++ < 40) {
                val longueur = d[pos].toInt() and 0xff
                when {
                    longueur == 0 -> { if (fin < 0) fin = pos + 1; break }
                    longueur and 0xc0 == 0xc0 -> {
                        if (fin < 0) fin = pos + 2
                        pos = ((longueur and 0x3f) shl 8) or (d[pos + 1].toInt() and 0xff) }
                    else -> {
                        morceaux.add(String(d, pos + 1, longueur, Charsets.US_ASCII))
                        pos += longueur + 1 }
                }
            }
            return morceaux.joinToString(".") to (if (fin < 0) pos + 1 else fin)
        }
        val questions = shortA(4); val reponses = shortA(6)
        var pos = 12
        repeat(questions) { pos = nomA(pos).second + 4 }
        val resultats = mutableListOf<String>()
        repeat(reponses) {
            if (pos + 10 > d.size) return resultats
            pos = nomA(pos).second
            val type = shortA(pos); val rdlen = shortA(pos + 8); val rdata = pos + 10
            if (type == typeDemande && rdata + rdlen <= d.size) {
                when (type) {
                    2 -> resultats.add(nomA(rdata).first)
                    15 -> resultats.add("${shortA(rdata)} ${nomA(rdata + 2).first}")
                    16 -> {
                        var p = rdata; val sb = StringBuilder()
                        while (p < rdata + rdlen) {
                            val l = d[p].toInt() and 0xff
                            sb.append(String(d, p + 1, min(l, rdata + rdlen - p - 1), Charsets.UTF_8))
                            p += l + 1 }
                        resultats.add(sb.toString().take(160)) }
                }
            }
            pos = rdata + rdlen
        }
        return resultats.distinct().take(8)
    }

    private fun partageTexte(): String {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            @Suppress("DEPRECATION") val reseau = cm.activeNetworkInfo
            val type = reseau?.typeName ?: "?"
            val total = (TrafficStats.getTotalRxBytes()+TrafficStats.getTotalTxBytes())/1048576
            "Connexion actuelle : $type\nDonnées totales depuis démarrage : $total Mo\n" +
            "Android ne dit pas qui utilise ton partage : surveille ici le total, et les domaines dans Capture."
        } catch (e: Exception) { "Infos partage indisponibles." }
    }
    private fun testVitesse() {
        statut.text = "Test de vitesse complet…"
        thread {
            try {
                val pings = (1..5).map { pingMs("8.8.8.8") }.filter{it>=0}
                val ping = if(pings.isEmpty()) -1 else pings.average().toLong()
                val gigue = if(pings.size>1) pings.zipWithNext{a,b->kotlin.math.abs(b-a)}.average().toLong() else 0
                fun mesure(url:String, envoi:Boolean): Double {
                    val d=System.nanoTime(); var total=0L
                    val conn=URL(url).openConnection() as HttpURLConnection
                    conn.connectTimeout=10000; conn.readTimeout=30000
                    if (envoi) { conn.requestMethod="POST"; conn.doOutput=true
                        val data=ByteArray(2000000){1}; conn.outputStream.use{it.write(data)}; total=data.size.toLong()
                        try{ conn.inputStream.readBytes() }catch(e:Exception){}
                    } else BufferedInputStream(conn.inputStream).use{ f-> val buf=ByteArray(262144); while(true){val n=f.read(buf); if(n<0)break; total+=n} }
                    return total*8/max(0.01,(System.nanoTime()-d)/1e9)/1e6
                }
                val desc = mesure("https://speed.cloudflare.com/__down?bytes=10000000", false)
                val mont = mesure("https://speed.cloudflare.com/__up", true)
                val note = when { desc>=100 && ping in 0..30 -> "Excellent ⭐⭐⭐"; desc>=30 -> "Très bien ⭐⭐"; desc>=10 -> "Correct ⭐"; else -> "Lent" }
                runOnUiThread { netDescMb = desc; netMontMb = mont; netPingMs = ping; netGigueMs = gigue; netNote = note
                    majNet("⬇ Descendant : ${"%.1f".format(desc)} Mb/s\n⬆ Montant : ${"%.1f".format(mont)} Mb/s\n📍 Ping : $ping ms · Gigue : $gigue ms\nNote : $note") }
            } catch (e: Exception) { runOnUiThread { majNet("Test impossible (connexion ?).") } }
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
    // ── MetadataStringEditor mobile (comme PC 1.6.1, tactile) ──
    private fun metaChoisir(code: Int, titre: String, mime: String = "*/*") {
        val intent = if (code in 4402..4404) Intent(Intent.ACTION_CREATE_DOCUMENT)
            else Intent(Intent.ACTION_OPEN_DOCUMENT)
        intent.addCategory(Intent.CATEGORY_OPENABLE); intent.type = mime
        if (code in 4402..4404) intent.putExtra(Intent.EXTRA_TITLE, titre)
        startActivityForResult(intent, code)
    }
    private fun metaResultatFichier(code: Int, resultat: Int, data: Intent?) {
        if (resultat != RESULT_OK) return
        val uri = data?.data ?: return
        when (code) {
            4401 -> {
                metaEnCours = true; metaStatut = "⏳ Lecture du metadata…"; page = "metadata"; afficher()
                thread {
                    try {
                        val nom = uri.lastPathSegment?.substringAfterLast('/') ?: "global-metadata.dat"
                        val octets = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw MetaErreur("lecture impossible")
                        if (octets.size > 256 * 1024 * 1024) throw MetaErreur("fichier trop gros pour le téléphone")
                        val doc = metaLire(nom, octets)
                        runOnUiThread {
                            metaDoc = doc; metaSelection = -1; metaLimite = 200
                            metaAnnuler.clear(); metaRefaire.clear(); metaPolice = null
                            metaEnCours = false
                            metaStatut = "✅ $nom · metadata v${doc.version} · ${doc.strings.size} strings"
                            statut.text = metaStatut; afficher(); metaProposerPolice()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            metaEnCours = false
                            metaStatut = "⛔ Impossible d'ouvrir : ${e.message}"
                            statut.text = metaStatut; afficher()
                        }
                    }
                }
            }
            4402, 4403, 4404 -> {
                val doc = metaDoc ?: return
                metaEnCours = true; metaStatut = "⏳ Écriture…"; afficher()
                thread {
                    try {
                        val octets = when (code) {
                            4402 -> metaEcrire(doc)
                            4403 -> metaExporter(doc, csv = false)
                            else -> metaExporter(doc, csv = true)
                        }
                        contentResolver.openOutputStream(uri)?.use { it.write(octets) }
                            ?: throw MetaErreur("écriture impossible")
                        runOnUiThread {
                            metaEnCours = false
                            metaStatut = when (code) {
                                4402 -> "✅ Copie sauvegardée (${octets.size / 1024} Ko). Original non touché."
                                4403 -> "✅ Texte exporté (${doc.strings.size} strings)."
                                else -> "✅ CSV exporté (${doc.strings.size} strings)."
                            }
                            statut.text = metaStatut
                            Toast.makeText(this, metaStatut, Toast.LENGTH_LONG).show(); afficher()
                        }
                    } catch (e: Exception) {
                        runOnUiThread { metaEnCours = false; metaStatut = "⛔ Écriture impossible : ${e.message}"; afficher() }
                    }
                }
            }
            4405 -> {
                metaEnCours = true; metaStatut = "⏳ Détection de la police du jeu…"; page = "metadata"; afficher()
                thread {
                    try {
                        val nom = uri.lastPathSegment?.substringAfterLast('/') ?: "data.unity3d"
                        val octets = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw MetaErreur("lecture impossible")
                        if (octets.size > 512 * 1024 * 1024) throw MetaErreur("fichier trop gros pour le téléphone")
                        val police = metaPoliceDetecter(nom, octets)
                        runOnUiThread {
                            metaPolice = police; metaEnCours = false
                            metaStatut = if (police.codes.isEmpty())
                                "⛔ Aucune police détectée — bouton Diagnostic police pour le détail."
                            else "🎨 Police du jeu : ${police.polices.joinToString(", ")} · ${police.codes.size} caractères supportés"
                            statut.text = metaStatut; afficher()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            metaEnCours = false
                            metaStatut = "⛔ Police illisible : ${e.message}"; afficher()
                        }
                    }
                }
            }
        }
    }
    private fun metaProposerPolice() {
        AlertDialog.Builder(this)
            .setTitle("🎨 Police du jeu")
            .setMessage("Metadata chargé ✅\n\nUtiliser le data.unity3d du jeu pour détecter les caractères supportés par sa police ?\n\n● vert = supporté · ● rouge = absent")
            .setPositiveButton("Oui, choisir data.unity3d…") { _, _ -> metaChoisir(4405, "data.unity3d") }
            .setNegativeButton("Non", null)
            .show()
    }
    private fun metaIndicesFiltres(): List<Int> {
        val doc = metaDoc ?: return emptyList()
        val q = metaRecherche.trim().lowercase()
        if (q.isEmpty()) return doc.strings.indices.toList()
        return doc.strings.indices.filter {
            doc.texte(it).lowercase().contains(q) || doc.original(it).lowercase().contains(q)
        }
    }
    private fun metaAppliquerModification(index: Int, nouveau: String) {
        val doc = metaDoc ?: return
        val ancien = doc.texte(index)
        if (ancien == nouveau) return
        metaAnnuler.add(Triple(index, ancien, nouveau)); metaRefaire.clear()
        doc.strings[index] = nouveau.toByteArray(Charsets.UTF_8)
    }
    private fun metaAnnulerAction(refaire: Boolean) {
        val doc = metaDoc ?: return
        val source = if (refaire) metaRefaire else metaAnnuler
        if (source.isEmpty()) return
        val (index, ancien, nouveau) = source.removeAt(source.size - 1)
        doc.strings[index] = (if (refaire) nouveau else ancien).toByteArray(Charsets.UTF_8)
        (if (refaire) metaAnnuler else metaRefaire).add(Triple(index, ancien, nouveau))
        metaSelection = index
        metaStatut = if (refaire) "↪ Refaire : string #$index" else "↩ Annulé : string #$index"
        afficher()
    }
    private fun metaApercu(texte: String): TextView {
        val ss = android.text.SpannableStringBuilder()
        for (seg in metaSegments(texte)) {
            val debut = ss.length; ss.append(seg.texte); val fin = ss.length
            if (fin == debut) continue
            seg.couleur?.let { try {
                ss.setSpan(android.text.style.ForegroundColorSpan(Color.parseColor(it)), debut, fin, 0)
            } catch (e: Exception) { } }
            if (seg.gras) ss.setSpan(android.text.style.StyleSpan(Typeface.BOLD), debut, fin, 0)
            if (seg.italique) ss.setSpan(android.text.style.StyleSpan(Typeface.ITALIC), debut, fin, 0)
            if (seg.souligne) ss.setSpan(android.text.style.UnderlineSpan(), debut, fin, 0)
            if (seg.barre) ss.setSpan(android.text.style.StrikethroughSpan(), debut, fin, 0)
            seg.taille?.let { ss.setSpan(android.text.style.AbsoluteSizeSpan(it.coerceIn(12, 36), true), debut, fin, 0) }
        }
        return texte("", 18f, "#ffffff").apply { text = ss; maxLines = 4; ellipsize = android.text.TextUtils.TruncateAt.END }
    }
    // ── Décompilateur APK mobile (comme APK Easy Tool, natif sans Java) ──
    private fun apkDossier(nom: String) = File(File(filesDir, "apk-easy"), nom).apply { mkdirs() }
    private fun apkJournal(message: String) {
        val heure = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())
        apkLog = ("[$heure] $message\n" + apkLog).take(20000)
    }
    private fun apkChoisir(code: Int, titre: String) {
        val intent = if (code == 4502 || code == 4503) Intent(Intent.ACTION_CREATE_DOCUMENT)
            else Intent(Intent.ACTION_OPEN_DOCUMENT)
        intent.addCategory(Intent.CATEGORY_OPENABLE); intent.type = when(code){4502->"application/vnd.android.package-archive";4503->"application/zip";else->"*/*"}
        if (code == 4502 || code == 4503) intent.putExtra(Intent.EXTRA_TITLE, titre)
        startActivityForResult(intent, code)
    }
    private fun apkCleSignature(): Pair<java.security.PrivateKey, java.security.cert.X509Certificate> {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!ks.containsAlias("colanet_apk_signer")) {
            val generateur = java.security.KeyPairGenerator.getInstance(
                android.security.keystore.KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore")
            generateur.initialize(android.security.keystore.KeyGenParameterSpec.Builder(
                "colanet_apk_signer",
                android.security.keystore.KeyProperties.PURPOSE_SIGN or
                    android.security.keystore.KeyProperties.PURPOSE_VERIFY)
                .setKeySize(2048)
                .setDigests(android.security.keystore.KeyProperties.DIGEST_SHA256)
                .setSignaturePaddings(android.security.keystore.KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                .setCertificateSubject(javax.security.auth.x500.X500Principal("CN=ColaNet"))
                .setCertificateSerialNumber(java.math.BigInteger.ONE)
                .build())
            generateur.generateKeyPair()
        }
        val cle = ks.getKey("colanet_apk_signer", null) as java.security.PrivateKey
        val cert = ks.getCertificate("colanet_apk_signer") as java.security.cert.X509Certificate
        return cle to cert
    }
    private fun apkTache(titre: String, travail: () -> String) {
        if (apkEnCours) return
        apkEnCours = true; apkAnnuler = false; apkStatut = "⏳ $titre…"; apkJournal(titre)
        afficher()
        thread {
            try {
                val resultat = travail()
                runOnUiThread {
                    apkEnCours = false; apkStatut = "✅ $resultat"; apkJournal(resultat)
                    Toast.makeText(this, apkStatut, Toast.LENGTH_LONG).show(); afficher()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    apkEnCours = false; apkStatut = "⛔ $titre impossible : ${e.message ?: e.javaClass.simpleName}. Réessaie, ou copie le log."
                    apkJournal(apkStatut); afficher()
                }
            }
        }
    }
    private fun apkResultatFichier(code: Int, resultat: Int, data: Intent?) {
        if (resultat != RESULT_OK) return
        val uri = data?.data ?: return
        when (code) {
            4501 -> {
                apkEnCours = true; apkStatut = "⏳ Lecture de l'APK…"; page = "apk"; afficher()
                thread {
                    try {
                        var nom = uri.lastPathSegment?.substringAfterLast('/') ?: "app.apk"
                        try {
                            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                                null, null, null)?.use { curseur ->
                                if (curseur.moveToFirst()) curseur.getString(0)?.takeIf { it.isNotBlank() }?.let { nom = it }
                            }
                        } catch (e: Exception) { /* nom de secours ci-dessous */ }
                        val octets = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw ApkErreur("lecture impossible")
                        if (octets.size > 1024 * 1024 * 1024) throw ApkErreur("APK trop gros pour le téléphone")
                        var infos = ApkEasy.infos(nom, octets)
                        // Infos officielles Android si lisibles
                        try {
                            val tmp = File(cacheDir, "apk_infos.apk"); tmp.writeBytes(octets)
                            val pi = packageManager.getPackageArchiveInfo(tmp.path, 0)
                            if (pi != null) {
                                val app = pi.applicationInfo
                                infos = infos.copy(
                                    packageName = pi.packageName ?: infos.packageName,
                                    versionName = pi.versionName ?: infos.versionName,
                                    versionCode = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode
                                        else pi.versionCode.toLong(),
                                    minSdk = if (Build.VERSION.SDK_INT >= 24 && app != null) app.minSdkVersion else infos.minSdk,
                                    targetSdk = app?.targetSdkVersion ?: infos.targetSdk,
                                    label = app?.let { packageManager.getApplicationLabel(it).toString() } ?: infos.label)
                            }
                            tmp.delete()
                        } catch (e: Exception) { }
                        runOnUiThread {
                            apkNom = nom; apkOctets = octets; apkInfos = infos
                            apkFinal = null; apkFinalNom = ""; apkEnCours = false
                            apkStatut = "✅ $nom chargé (${octets.size / 1024 / 1024} Mo)"
                            apkJournal(apkStatut); afficher()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            apkEnCours = false; apkStatut = "⛔ Impossible d'ouvrir : ${e.message}"
                            apkJournal(apkStatut); afficher()
                        }
                    }
                }
            }
            4503 -> {
                thread {
                    try {
                        val dossier = apkDossierDecompile?.takeIf { it.isDirectory }
                            ?: apkDossier("1-Decompiled APKs").listFiles()?.filter { it.isDirectory }?.maxByOrNull { it.lastModified() }
                            ?: throw ApkErreur("décompile d'abord l'APK")
                        // Zip construit puis vérifié en local (hashes) avant
                        // copie vers le dossier choisi : data.unity3d exact.
                        val tmpZip = File(cacheDir, "decompile_export.zip")
                        val notes = ApkEasy.exporterZip(dossier, tmpZip)
                        contentResolver.openOutputStream(uri)?.use { sortie ->
                            tmpZip.inputStream().buffered().use { it.copyTo(sortie, 128 * 1024) }
                        } ?: throw ApkErreur("écriture impossible")
                        tmpZip.delete()
                        runOnUiThread { apkStatut = "✅ Décompilé exporté en zip : ${dossier.name}.zip\n$notes"; apkJournal(apkStatut); Toast.makeText(this, "Décompilé exporté en zip ✅", Toast.LENGTH_LONG).show(); afficher() }
                    } catch (e: Exception) { runOnUiThread { apkStatut = "⛔ Export impossible : ${e.message}"; afficher() } }
                }
            }
            4502 -> {
                val final = apkFinal ?: apkDossier("2-Compiled APKs").listFiles()?.filter { it.isFile && it.name.endsWith(".apk") }?.maxByOrNull { it.lastModified() }?.readBytes() ?: return
                thread {
                    try {
                        contentResolver.openOutputStream(uri)?.use { it.write(final) }
                            ?: throw ApkErreur("écriture impossible")
                        runOnUiThread {
                            apkStatut = "✅ APK signée enregistrée : $apkFinalNom"
                            apkJournal(apkStatut)
                            Toast.makeText(this, apkStatut, Toast.LENGTH_LONG).show(); afficher()
                        }
                    } catch (e: Exception) {
                        runOnUiThread { apkStatut = "⛔ Enregistrement impossible : ${e.message}"; afficher() }
                    }
                }
            }
        }
    }
    private fun apkNomBase(): String {
        fun propre(v: String) = v.substringAfterLast('/').substringAfterLast('\\')
            .removeSuffix(".apk").removeSuffix(".APK")
            .removeSuffix("-signed").removeSuffix("-aligned")
            .replace(Regex("[^A-Za-z0-9._ -]"), "_").trim(' ', '.', '_')
        val depuisFichier = propre(apkNom)
        // Certains sélecteurs Android donnent un identifiant ("6", "12345")
        // au lieu du vrai nom : utiliser alors le nom/package de l'APK.
        val candidat = if (depuisFichier.length < 3 || depuisFichier.all { it.isDigit() })
            listOf(apkInfos?.label.orEmpty(), apkInfos?.packageName.orEmpty(), depuisFichier)
                .map { propre(it) }.firstOrNull { it.length >= 3 && !it.startsWith("@") } ?: "app"
            else depuisFichier
        return candidat.take(80).ifEmpty { "app" }
    }
    /** Dossier de sortie unique, jamais un fichier existant. */
    private fun apkDossierUnique(parentNom: String, suffixe: String = ""): File {
        val parent = apkDossier(parentNom)
        if (!parent.isDirectory) throw ApkErreur("dossier de travail impossible à créer : $parentNom")
        val base = apkNomBase() + suffixe
        var candidat = File(parent, base)
        var n = 2
        while (candidat.exists()) candidat = File(parent, "$base ($n)").also { n++ }
        if (!candidat.mkdirs() && !candidat.isDirectory)
            throw ApkErreur("dossier de sortie impossible à créer : ${candidat.name}")
        return candidat
    }
    private fun pageApkEasy() {
        contenu.addView(accesFonctions())
        val c = carteTerminal("")
        c.addView(texteMono("📦 DÉCOMPILATEUR APK", 24f, accentClairHex(), true))
        c.addView(texteMono("Comme APK Easy Tool, natif sur téléphone (sans Java).\nLimite : pas de smali complet comme apktool PC.",
            13f, "#c9c9d1").apply { setPadding(0, dp(6), 0, dp(12)) })
        // Onglets Main / Options / Log
        val onglets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((cle, libelle) in listOf("main" to "Main", "options" to "Options", "log" to "Log")) {
            onglets.addView(bouton(libelle) { apkOnglet = cle; afficher() }.apply {
                if (apkOnglet == cle) {
                    background = GradientDrawable().apply { setColor(accentInt()); cornerRadius = 999f }
                    setTextColor(texteSurAccent())
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                    leftMargin = dp(3); rightMargin = dp(3) }
            })
        }
        c.addView(onglets)
        c.addView(texteMono(apkStatut, 13f,
            if (apkStatut.startsWith("⛔")) "#ff8a1e" else accentClairHex(), true)
            .apply { setPadding(0, dp(12), 0, dp(12)) })
        if (apkOnglet == "log") {
            c.addView(texteMono(apkLog.ifEmpty { "Aucun log pour l'instant." }, 12f, "#c9c9d1"))
            c.addView(bouton("⧉ Copier le log") {
                val presse = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                presse.setPrimaryClip(ClipData.newPlainText("Log ColaNet APK", apkLog))
                Toast.makeText(this, "Log copié ✅", Toast.LENGTH_SHORT).show()
            }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(10) } })
            contenu.addView(c); return
        }
        if (apkOnglet == "options") {
            c.addView(texteMono("Quick options", 16f, "#ffffff", true))
            fun option(libelle: String, actif: Boolean, basculer: () -> Unit) {
                c.addView(bouton((if (actif) "☑ " else "☐ ") + libelle) { basculer(); afficher() }
                    .apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(8) } })
            }
            option("Zipalign après compile", apkZipalignApres) { apkZipalignApres = !apkZipalignApres }
            option("Sign après compile (signature v2 native)", apkSignerApres) { apkSignerApres = !apkSignerApres }
            c.addView(texteMono("\n🥽 Patch Quest (onglet Main) : intègre le certificat ColaNet dans l'APK du jeu (networkSecurityConfig system + user + CA intégrée), recompile et signe. Pour Quest 3 sans option certificat.\n⚠ Signature différente : désinstalle l'original d'abord (données perdues). Certificate pinning = toujours bloquant.",
                13f, "#ffb02e").apply { setPadding(0, dp(14), 0, 0) })
            c.addView(texteMono("\nDossiers de travail (dans ColaNet) :\n1-Decompiled APKs · 2-Compiled APKs\n3-Extracted APKs · 4-Zipped APKs\n\nSeule l'APK signée finale est gardée, au nom normal sans -signed.\nClé de signature : générée sur le téléphone (AndroidKeyStore), jamais envoyée.",
                13f, "#c9c9d1").apply { setPadding(0, dp(14), 0, 0) })
            contenu.addView(c); return
        }
        // Main
        c.addView(bouton("📂 Select APK") { apkChoisir(4501, "app.apk") }.apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(64)) })
        apkInfos?.let { infos ->
            c.addView(texteMono(
                "APK Information\n" +
                "Nom : ${infos.label.ifEmpty { infos.nom }}\n" +
                "Package : ${infos.packageName.ifEmpty { "?" }}\n" +
                "Version : ${infos.versionName.ifEmpty { "?" }} (${infos.versionCode})\n" +
                "SDK min/target : ${infos.minSdk}/${infos.targetSdk}\n" +
                "Taille : ${infos.taille / 1024 / 1024} Mo · ${infos.entrees} fichiers · ${infos.dex} DEX · ${infos.libs} libs\n" +
                "Signé : ${if (infos.signeV2) "v2" else if (infos.signeV1) "v1" else "non"}",
                13f, "#ffffff").apply { setPadding(0, dp(14), 0, dp(6)) })
        }
        fun ligneBoutons(vararg boutons: Pair<String, () -> Unit>) {
            val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
            boutons.forEachIndexed { i, (libelle, action) ->
                ligne.addView(bouton(libelle) {
                    if (apkOctets == null && !libelle.startsWith("Compile") && !libelle.startsWith("Zip APK"))
                        { apkStatut = "Sélectionne d'abord un APK."; afficher() }
                    else action()
                }.apply {
                    isEnabled = !apkEnCours; alpha = if (apkEnCours) 0.5f else 1f
                    textSize = 15f
                    layoutParams = LinearLayout.LayoutParams(0, dp(64), 1f).apply {
                        if (i > 0) leftMargin = dp(6) }
                })
            }
            c.addView(ligne)
        }
        ligneBoutons("Decompile APK" to {
            apkTache("Décompilation") {
                val dossier = apkDossierUnique("1-Decompiled APKs")
                apkDossierDecompile = dossier
                val notes = ApkEasy.decompiler(apkOctets!!, dossier) { }
                "Décompilé dans 1-Decompiled APKs/${dossier.name}\n$notes"
            }
        }, "Compile APK" to {
            apkTache("Compilation") {
                val dossier = apkDossierDecompile?.takeIf { it.isDirectory }
                    ?: apkDossier("1-Decompiled APKs").listFiles()
                        ?.filter { it.isDirectory && it.name.startsWith(apkNomBase()) }
                        ?.maxByOrNull { it.lastModified() }
                    ?: throw ApkErreur("décompile d'abord l'APK (aucun dossier décompilé trouvé)")
                var apk = ApkEasy.rezipper(dossier)
                if (apkSignerApres) {
                    val (cle, cert) = apkCleSignature()
                    apk = ApkEasy.signerV2(apk, cle, cert)
                }
                // Seule la finale, nom normal
                val sortie = apkDossier("2-Compiled APKs")
                sortie.listFiles()?.forEach { it.delete() }
                apkFinalNom = apkNomBase() + ".apk"; apkFinal = apk
                File(sortie, apkFinalNom).writeBytes(apk)
                "APK ${if (apkSignerApres) "signée" else "compilée"} : $apkFinalNom (${apk.size / 1024 / 1024} Mo). Touche Enregistrer l'APK."
            }
        })
        ligneBoutons("Sign APK" to {
            apkTache("Signature v2") {
                var apk = ApkEasy.zipAligne(
                    // rezip aligné depuis l'APK source sans anciennes signatures
                    run {
                        val tmp = apkDossierUnique("3-Extracted APKs", "_sign")
                        ApkEasy.extraire(apkOctets!!, tmp)
                        val entrees = mutableListOf<Pair<String, ByteArray>>()
                        tmp.walkTopDown().forEach { f ->
                            if (f.isFile) {
                                val nom = f.relativeTo(tmp).path.replace(File.separatorChar, '/')
                                if (!nom.startsWith("META-INF/") || !(nom.endsWith(".SF") || nom.endsWith(".RSA") || nom.endsWith(".MF")))
                                    entrees += nom to f.readBytes()
                            }
                        }
                        entrees.sortedBy { it.first }
                    })
                val (cle, cert) = apkCleSignature()
                apk = ApkEasy.signerV2(apk, cle, cert)
                val sortie = apkDossier("2-Compiled APKs")
                sortie.listFiles()?.forEach { it.delete() }
                apkFinalNom = apkNomBase() + ".apk"; apkFinal = apk
                File(sortie, apkFinalNom).writeBytes(apk)
                "APK signée v2 : $apkFinalNom. Touche Enregistrer l'APK."
            }
        }, "Zipalign APK" to {
            apkTache("Zipalign") {
                val tmp = apkDossierUnique("3-Extracted APKs", "_align")
                ApkEasy.extraire(apkOctets!!, tmp)
                val apk = ApkEasy.rezipper(tmp)
                val sortie = apkDossier("2-Compiled APKs")
                sortie.listFiles()?.forEach { it.delete() }
                apkFinalNom = apkNomBase() + ".apk"; apkFinal = apk
                File(sortie, apkFinalNom).writeBytes(apk)
                ApkEasy.verifierAlignement(apk) + " — non signée, signe-la avant installation."
            }
        })
        ligneBoutons("Extract APK" to {
            apkTache("Extraction") {
                val dossier = apkDossierUnique("3-Extracted APKs")
                val nb = ApkEasy.extraire(apkOctets!!, dossier)
                "Extrait : $nb fichiers dans 3-Extracted APKs/${dossier.name}"
            }
        }, "Check align" to {
            apkTache("Vérification alignement") { ApkEasy.verifierAlignement(apkOctets!!) }
        })
        c.addView(bouton("🥽 Patch Quest : certificat intégré + recompile/sign") {
            if (apkOctets == null) { apkStatut = "Sélectionne d'abord l'APK du jeu."; afficher() }
            else apkTache("Patch Quest certificat") {
                val tmp = apkDossierUnique("3-Extracted APKs", "_quest")
                ApkEasy.extraire(apkOctets!!, tmp)
                val notes = ApkEasy.patcherQuestCertificat(tmp, MitmProxy.pemCa(this))
                var apk = ApkEasy.rezipper(tmp)
                val (cle, cert) = apkCleSignature()
                apk = ApkEasy.signerV2(apk, cle, cert)
                val sortie = apkDossier("2-Compiled APKs")
                sortie.listFiles()?.forEach { it.delete() }
                apkFinalNom = apkNomBase() + "_quest_patch.apk"; apkFinal = apk
                File(sortie, apkFinalNom).writeBytes(apk)
                apkDiagnosticPatch = ApkEasy.diagnostiquerPatchQuest(apk, MitmProxy.pemCa(this))
                "APK patchée Quest signée : $apkFinalNom (${apk.size / 1024 / 1024} Mo). Touche Enregistrer l'APK, installe sur Quest (désinstalle l'original d'abord), puis Capture → API → LANCER AVANT le jeu.\n⚠ Patche sur le MÊME appareil que le proxy (Quest) : sinon CA différente, rejetée.\n$notes\n\n🩺 DIAGNOSTIC PATCH (bouton copier ci-dessous) :\n$apkDiagnosticPatch"
            }
        }.apply { isEnabled = !apkEnCours; alpha = if (apkEnCours) 0.5f else 1f
            layoutParams = LinearLayout.LayoutParams(-1, dp(72)).apply { topMargin = dp(10) } })
        c.addView(bouton("🩺 Vérifier le patch Quest (APK sélectionnée)") {
            if (apkOctets == null) { apkStatut = "Sélectionne d'abord l'APK patchée."; afficher() }
            else apkTache("Diagnostic patch Quest") {
                apkDiagnosticPatch = ApkEasy.diagnostiquerPatchQuest(apkOctets!!, MitmProxy.pemCa(this))
                "Diagnostic patch Quest :\n$apkDiagnosticPatch"
            }
        }.apply { isEnabled = !apkEnCours; alpha = if (apkEnCours) 0.5f else 1f
            layoutParams = LinearLayout.LayoutParams(-1, dp(64)).apply { topMargin = dp(8) } })
        if (apkDiagnosticPatch.isNotEmpty()) {
            c.addView(texteMono("🩺 Diagnostic patch Quest :\n$apkDiagnosticPatch", 12f, "#c9c9d1")
                .apply { setPadding(0, dp(10), 0, 0) })
            c.addView(bouton("⧉ Copier le diagnostic patch") {
                val presse = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                presse.setPrimaryClip(ClipData.newPlainText("Diagnostic patch Quest ColaNet", apkDiagnosticPatch))
                Toast.makeText(this, "Diagnostic copié ✅", Toast.LENGTH_SHORT).show()
            }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(8) } })
        }
        c.addView(texteMono("🥽 Quest 3 sans option certificat : ce patch met la CA ColaNet DANS l'APK du jeu (networkSecurityConfig : system + user + certificat intégré), puis recompile + signe.\n⚠ Signature différente de l'original : désinstalle le jeu d'abord, données perdues. ⚠ Si le jeu fait du certificate pinning, le HTTPS restera bloqué même patché. Ton jeu / ton autorisation uniquement.",
            12f, "#ffb02e").apply { setPadding(0, dp(8), 0, 0) })
        val decompileDispo = apkDossierDecompile?.isDirectory == true ||
            (apkDossier("1-Decompiled APKs").listFiles()?.any { it.isDirectory } == true)
        c.addView(bouton("📦 Exporter le décompilé (.zip)") {
            if (!decompileDispo) { apkStatut = "Décompile d'abord l'APK, puis exporte le zip."; afficher() }
            else apkChoisir(4503, apkNomBase() + "_decompile.zip")
        }.apply { isEnabled = decompileDispo && !apkEnCours; alpha = if (isEnabled) 1f else 0.45f
            layoutParams = LinearLayout.LayoutParams(-1, dp(64)).apply { topMargin = dp(10) } })
        val compileDispo = apkFinal != null ||
            (apkDossier("2-Compiled APKs").listFiles()?.any { it.isFile && it.name.endsWith(".apk") } == true)
        c.addView(bouton("💾 Enregistrer l'APK compilée/signée") {
            if (!compileDispo) { apkStatut = "Compile ou signe d'abord l'APK, puis enregistre-la."; afficher() }
            else apkChoisir(4502, apkFinalNom.ifEmpty { apkNomBase() + ".apk" })
        }.apply { isEnabled = compileDispo && !apkEnCours; alpha = if (isEnabled) 1f else 0.45f
            layoutParams = LinearLayout.LayoutParams(-1, dp(64)).apply { topMargin = dp(8) } })
        c.addView(texteMono("Le décompilé et l'APK compilée sont dans ColaNet : exporte-les avec les boutons ci-dessus pour les voir dans tes dossiers (Téléchargements, Documents…).", 12f, "#a8a8b3").apply { setPadding(0, dp(10), 0, 0) })
        if (apkEnCours) {
            c.addView(bouton("✖ Cancel") {
                apkAnnuler = true; apkStatut = "Annulation demandée (fin de l'étape en cours)…"; afficher()
            }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(8) } })
        }
        c.addView(texteMono("\nFramework : non nécessaire en natif (pas d'apktool).\nDécompile = extraction + manifest décodé + classes/méthodes/chaînes DEX.\nPour smali complet : Décompilateur APK du PC.",
            12f, "#a8a8b3").apply { setPadding(0, dp(12), 0, 0) })
        contenu.addView(c)
    }

    private fun pageMetadata() {
        contenu.addView(accesFonctions())
        val doc = metaDoc
        val c = carteTerminal("")
        c.addView(texteMono("🔤 METADATASTRINGEDITOR", 24f, accentClairHex(), true))
        c.addView(texteMono("global-metadata.dat · Load · Save as copie · texte · CSV\nFichiers de ton jeu uniquement. Original jamais écrasé.",
            13f, "#c9c9d1").apply { setPadding(0, dp(6), 0, dp(12)) })
        c.addView(texteMono(metaStatut, 13f, if (metaStatut.startsWith("⛔")) "#ff8a1e" else accentClairHex(), true)
            .apply { setPadding(0, 0, 0, dp(12)) })
        val ligne1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ligne1.addView(bouton("📂 Load") { metaChoisir(4401, "global-metadata.dat") }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(64), 1f).apply { rightMargin = dp(6) } })
        ligne1.addView(bouton("💾 Save as copie") {
            if (doc == null) { metaStatut = "Ouvre d'abord un global-metadata.dat."; afficher() }
            else metaChoisir(4402, doc.nom.substringBeforeLast('.') + "_modifie.dat", "application/octet-stream")
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(64), 1.3f).apply { leftMargin = dp(6) } })
        c.addView(ligne1)
        val ligne2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        ligne2.addView(bouton("TXT") {
            if (doc == null) { metaStatut = "Ouvre d'abord un global-metadata.dat."; afficher() }
            else metaChoisir(4403, "metadata_strings.txt", "text/plain")
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { rightMargin = dp(6) } })
        ligne2.addView(bouton("CSV") {
            if (doc == null) { metaStatut = "Ouvre d'abord un global-metadata.dat."; afficher() }
            else metaChoisir(4404, "metadata_strings.csv", "text/csv")
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(6); rightMargin = dp(6) } })
        ligne2.addView(bouton("✖ Close") {
            metaDoc = null; metaSelection = -1; metaPolice = null
            metaAnnuler.clear(); metaRefaire.clear()
            metaStatut = "Fichier fermé."; afficher()
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(6) } })
        c.addView(ligne2)
        val ligne3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        ligne3.addView(bouton("↩ Annuler") { metaAnnulerAction(false) }.apply {
            isEnabled = metaAnnuler.isNotEmpty(); alpha = if (isEnabled) 1f else 0.45f
            layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { rightMargin = dp(6) } })
        ligne3.addView(bouton("↪ Refaire") { metaAnnulerAction(true) }.apply {
            isEnabled = metaRefaire.isNotEmpty(); alpha = if (isEnabled) 1f else 0.45f
            layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(6); rightMargin = dp(6) } })
        ligne3.addView(bouton("🎨 Police du jeu") { metaChoisir(4405, "data.unity3d") }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(56), 1.4f).apply { leftMargin = dp(6) } })
        c.addView(ligne3)
        if (metaPolice != null) {
            c.addView(bouton("🩺 Diagnostic police (copier)") {
                val diag = metaPolice!!.diagnostic +
                    if (metaPolice!!.avertissements.isEmpty()) ""
                    else "\n" + metaPolice!!.avertissements.joinToString("\n") { "⚠ $it" }
                val presse = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                presse.setPrimaryClip(ClipData.newPlainText("Diagnostic police ColaNet", diag))
                Toast.makeText(this, "Diagnostic police copié ✅", Toast.LENGTH_LONG).show()
            }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(8) } })
        }
        if (doc == null) {
            c.addView(texteMono("Touche Load et choisis le global-metadata.dat de ton jeu.", 14f, "#c9c9d1")
                .apply { setPadding(0, dp(16), 0, 0) })
            contenu.addView(c); return
        }
        c.addView(texteMono("📦 ${doc.nom} · v${doc.version} · ${doc.strings.size} strings · ${doc.nbModifiees} modifiée(s)",
            13f, "#ffffff", true).apply { setPadding(0, dp(14), 0, dp(8)) })
        // Recherche + propositions quand on écrit
        val champ = EditText(this).apply {
            setText(metaRecherche); hint = "Recherche… (ex : Play)"
            textSize = 17f; setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#8a8a94"))
            background = verre("#1f1f24", 48f); setPadding(dp(18), dp(14), dp(18), dp(14))
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        c.addView(champ)
        val suggestions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c.addView(suggestions)
        fun remplirSuggestions() {
            suggestions.removeAllViews()
            val q = champ.text.toString().trim()
            if (q.isEmpty()) return
            val trouves = doc.strings.indices.filter {
                doc.texte(it).lowercase().contains(q.lowercase()) ||
                doc.original(it).lowercase().contains(q.lowercase())
            }.take(10)
            for (i in trouves) {
                suggestions.addView(texte("🔍 ${doc.texte(i).take(60)}", 15f, "#ffffff").apply {
                    background = verre("#111114", 36f); setPadding(dp(14), dp(12), dp(14), dp(12))
                    isClickable = true
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
                    setOnClickListener {
                        metaRecherche = q; metaSelection = i; metaLimite = 200; afficher()
                    }
                })
            }
        }
        champ.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, cc: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, cc: Int) {}
            override fun afterTextChanged(s: Editable?) { remplirSuggestions() }
        })
        val ligneRecherche = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        ligneRecherche.addView(bouton("🔍 Search") {
            metaRecherche = champ.text.toString(); metaLimite = 200; afficher()
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { rightMargin = dp(6) } })
        ligneRecherche.addView(bouton("Search next") {
            val indices = metaIndicesFiltres()
            if (indices.isEmpty()) { metaStatut = "Aucune string trouvée."; afficher() }
            else {
                val pos = indices.indexOf(metaSelection)
                metaSelection = indices[(pos + 1) % indices.size]
                metaStatut = "String #${metaSelection} (${indices.indexOf(metaSelection) + 1}/${indices.size})"
                afficher()
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(6) } })
        c.addView(ligneRecherche)
        contenu.addView(c)
        // Liste Original / New / Modified
        val indices = metaIndicesFiltres()
        val liste = carte("")
        liste.addView(texte("Original string → New string · * = modifiée · ${indices.size} résultat(s)",
            13f, "#c9c9d1", true).apply { setPadding(0, 0, 0, dp(10)) })
        if (indices.isEmpty()) liste.addView(texte("Aucune string.", 16f, "#ffffff"))
        for (i in indices.take(metaLimite)) {
            val actif = i == metaSelection
            val ligne = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = GradientDrawable().apply {
                    setColor(if (actif) accentSombre() else Color.parseColor("#0a0a0c")); cornerRadius = 36f
                    setStroke(dp(1), if (actif) accentInt() else Color.parseColor("#26262e")) }
                setPadding(dp(14), dp(12), dp(14), dp(12)); isClickable = true
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
                setOnClickListener { metaSelection = i; metaEditDialog(i) }
            }
            ligne.addView(texte("#$i  ${doc.original(i).take(90)}", 15f, "#ffffff", true))
            if (doc.modifie(i))
                ligne.addView(texte("→ ${doc.texte(i).take(90)}  *", 15f, accentClairHex(), true)
                    .apply { setPadding(0, dp(4), 0, 0) })
            liste.addView(ligne)
        }
        if (indices.size > metaLimite)
            liste.addView(bouton("Afficher plus (${indices.size - metaLimite} restantes)") {
                metaLimite += 200; afficher()
            }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(60)) })
        contenu.addView(liste)
    }
    private fun metaBoutonCompact(libelle: String, action: () -> Unit): Button =
        bouton(libelle, action).apply {
            textSize = 15f; setPadding(dp(6), dp(8), dp(6), dp(8))
            minWidth = 0; minimumWidth = 0; maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
    private fun metaEditDialog(index: Int) {
        val doc = metaDoc ?: return
        val racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(8))
            setBackgroundColor(Color.BLACK)
        }
        racine.addView(texte("Original : ${doc.original(index)}", 14f, "#a8a8b3")
            .apply { setPadding(0, 0, 0, dp(10)) })
        val champ = EditText(this).apply {
            setText(doc.texte(index)); textSize = 18f; setTextColor(Color.WHITE)
            background = verre("#1f1f24", 36f); setPadding(dp(16), dp(14), dp(16), dp(14))
            minLines = 2; maxLines = 4; gravity = Gravity.TOP
        }
        racine.addView(champ)
        // Historique local EditForm (couleur/gras/emoji/taille/texte)
        val histoAnnuler = mutableListOf<String>(); val histoRefaire = mutableListOf<String>()
        var dernierTexte = champ.text.toString(); var ignoreChangement = false
        val apercuBoite = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, 0) }
        fun majApercu() {
            apercuBoite.removeAllViews()
            apercuBoite.addView(texte("Aperçu Unity", 12f, "#a8a8b3", true))
            apercuBoite.addView(metaApercu(champ.text.toString()))
        }
        fun pousserHisto() {
            if (champ.text.toString() != dernierTexte) {
                histoAnnuler.add(dernierTexte); histoRefaire.clear()
                dernierTexte = champ.text.toString()
            }
        }
        fun appliquerTexte(nouveau: String) {
            pousserHisto()
            ignoreChangement = true
            champ.setText(nouveau); champ.setSelection(nouveau.length)
            ignoreChangement = false
            dernierTexte = nouveau; majApercu()
        }
        champ.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, cc: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, cc: Int) {}
            override fun afterTextChanged(s: Editable?) { if (!ignoreChangement) majApercu() }
        })
        fun selection(): Pair<Int, Int> {
            val d = champ.selectionStart.coerceAtLeast(0); val f = champ.selectionEnd.coerceAtLeast(d)
            return d to f
        }
        racine.addView(metaBoutonCompact("🎨 Couleur Unity") { metaCouleurDialog(champ, ::appliquerTexte) }.apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) } })
        val barre1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        for ((libelle, balise) in listOf("B" to "b", "I" to "i", "U" to "u", "S" to "s")) {
            barre1.addView(metaBoutonCompact(libelle) {
                val (d, f) = selection()
                appliquerTexte(metaBalise(champ.text.toString(), d, f, balise))
            }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(54), 1f).apply {
                if (libelle != "S") rightMargin = dp(6) } })
        }
        racine.addView(barre1)
        // Taille : barre genre volume + numéro double-tap éditable
        val ligneTaille = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        ligneTaille.addView(texte("Taille", 16f, "#ffffff", true))
        val slider = SeekBar(this).apply {
            max = 112; progress = 16 // 8..120, départ 24
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10); rightMargin = dp(10) }
        }
        val numero = texte("24", 20f, "#ffffff", true).apply {
            gravity = Gravity.CENTER; background = verre("#111114", 24f)
            setPadding(dp(14), dp(10), dp(14), dp(10)); isClickable = true
            layoutParams = LinearLayout.LayoutParams(dp(84), -2)
        }
        var tailleEnCours = false
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progres: Int, deUtilisateur: Boolean) {
                if (!deUtilisateur) return
                val taille = progres + 8; numero.text = taille.toString()
                if (!tailleEnCours) { pousserHisto(); tailleEnCours = true }
                val (d, f) = selection()
                ignoreChangement = true
                val nouveau = metaTaille(champ.text.toString(), d, f, taille)
                champ.setText(nouveau); champ.setSelection(nouveau.length)
                ignoreChangement = false; dernierTexte = nouveau; majApercu()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) { tailleEnCours = false }
        })
        numero.setOnClickListener {
            val saisie = EditText(this).apply {
                setText(numero.text); inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setSelection(text.length)
            }
            AlertDialog.Builder(this).setTitle("Taille Unity (1 à 300)")
                .setView(saisie)
                .setPositiveButton("Valider") { _, _ ->
                    val taille = saisie.text.toString().toIntOrNull()?.coerceIn(1, 300)
                    if (taille != null) {
                        numero.text = taille.toString()
                        slider.progress = (taille - 8).coerceIn(0, 112)
                        val (d, f) = selection()
                        appliquerTexte(metaTaille(champ.text.toString(), d, f, taille))
                    }
                }
                .setNegativeButton("Annuler", null).show()
        }
        ligneTaille.addView(slider); ligneTaille.addView(numero)
        racine.addView(ligneTaille)
        racine.addView(texte("Touche le numéro pour écrire la taille voulue.", 12f, "#a8a8b3"))
        val barre2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        barre2.addView(metaBoutonCompact("😀 Emoji / caractères") { metaCaracteresDialog(champ, ::appliquerTexte) }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(54), 1.8f).apply { rightMargin = dp(6) } })
        barre2.addView(metaBoutonCompact("↩") {
            pousserHisto()
            if (histoAnnuler.isNotEmpty()) {
                histoRefaire.add(champ.text.toString())
                val t = histoAnnuler.removeAt(histoAnnuler.size - 1)
                ignoreChangement = true; champ.setText(t); champ.setSelection(t.length)
                ignoreChangement = false; dernierTexte = t; majApercu()
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(54), 0.6f).apply { rightMargin = dp(6) } })
        barre2.addView(metaBoutonCompact("↪") {
            if (histoRefaire.isNotEmpty()) {
                histoAnnuler.add(champ.text.toString())
                val t = histoRefaire.removeAt(histoRefaire.size - 1)
                ignoreChangement = true; champ.setText(t); champ.setSelection(t.length)
                ignoreChangement = false; dernierTexte = t; majApercu()
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(54), 0.6f) })
        racine.addView(barre2)
        val apercuScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(150))
            addView(apercuBoite)
        }
        racine.addView(apercuScroll); majApercu()
        val scroll = ScrollView(this).apply { addView(racine) }
        AlertDialog.Builder(this)
            .setTitle("Edit Form — string #$index")
            .setView(scroll)
            .setPositiveButton("Save") { _, _ ->
                metaAppliquerModification(index, champ.text.toString())
                metaSelection = index
                metaStatut = "✅ String #$index modifiée (${doc.nbModifiees} au total) — Save as copie pour écrire."
                afficher()
            }
            .setNeutralButton("Restore") { _, _ ->
                metaAppliquerModification(index, doc.original(index))
                metaStatut = "↩ String #$index restaurée."; afficher()
            }
            .setNegativeButton("Discard", null)
            .show()
    }
    private fun metaCouleurDialog(champ: EditText, appliquer: (String) -> Unit) {
        val racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(8))
            setBackgroundColor(Color.BLACK)
        }
        fun appliquerCouleur(couleur: String) {
            val d = champ.selectionStart.coerceAtLeast(0)
            val f = champ.selectionEnd.coerceAtLeast(d)
            appliquer(metaBalise(champ.text.toString(), d, f, "color=$couleur"))
        }
        META_COULEURS.chunked(4).forEach { rangee ->
            val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) } }
            for ((nom, hexa) in rangee) {
                ligne.addView(texte("● $nom", 15f, hexa, true).apply {
                    gravity = Gravity.CENTER; isClickable = true
                    background = verre("#111114", 36f); setPadding(dp(8), dp(14), dp(8), dp(14))
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) }
                    setOnClickListener { appliquerCouleur(nom) }
                })
            }
            racine.addView(ligne)
        }
        val hexSaisie = EditText(this).apply {
            hint = "#RRGGBB"; textSize = 17f; setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#8a8a94"))
            background = verre("#1f1f24", 36f); setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        racine.addView(hexSaisie)
        racine.addView(bouton("Appliquer le hex") {
            val v = hexSaisie.text.toString().trim()
            if (v.matches(Regex("#[0-9A-Fa-f]{6}"))) appliquerCouleur(v.uppercase())
            else Toast.makeText(this, "Hex invalide : #RRGGBB", Toast.LENGTH_SHORT).show()
        }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(8) } })
        racine.addView(bouton("Retirer les balises couleur") {
            appliquer(metaRetirerCouleurs(champ.text.toString()))
        }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(8) } })
        AlertDialog.Builder(this).setTitle("🎨 Couleur Unity")
            .setView(ScrollView(this).apply { addView(racine) })
            .setNegativeButton("Fermer", null).show()
    }
    private fun metaCaracteresDialog(champ: EditText, appliquer: (String) -> Unit) {
        val racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(8))
            setBackgroundColor(Color.BLACK)
        }
        val police = metaPolice
        racine.addView(texte(
            if (police != null && police.codes.isNotEmpty())
                "● vert = supporté par la police du jeu · ● rouge = absent"
            else "Caractères Unity/TextMeshPro. Le glyphe dépend de la police du jeu : charge data.unity3d (🎨 Police du jeu) pour vert/rouge.",
            13f, "#c9c9d1").apply { setPadding(0, 0, 0, dp(10)) })
        var categorie = "Toutes"; var supportesSeulement = false
        val recherche = EditText(this).apply {
            hint = "Recherche : U, coeur, fleche, U+2605…"
            textSize = 16f; setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#8a8a94"))
            background = verre("#1f1f24", 36f); setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        racine.addView(recherche)
        val categories = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        val rangeeCat = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        categories.addView(rangeeCat); racine.addView(categories)
        val grille = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        racine.addView(grille)
        fun remplir() {
            rangeeCat.removeAllViews()
            for (cat in listOf("Toutes") + META_CARACTERES.map { it.first }) {
                rangeeCat.addView(texte(cat, 14f,
                    if (cat == categorie) hex(texteSurAccent()) else "#ffffff", true).apply {
                    background = GradientDrawable().apply {
                        setColor(if (cat == categorie) accentInt() else Color.parseColor("#111114"))
                        cornerRadius = 999f; setStroke(dp(1), accentInt()) }
                    setPadding(dp(14), dp(10), dp(14), dp(10)); isClickable = true
                    layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8) }
                    setOnClickListener { categorie = cat; remplir() }
                })
            }
            grille.removeAllViews()
            var entrees = metaCaracteresChercher(recherche.text.toString(), categorie)
            if (supportesSeulement && police != null)
                entrees = entrees.filter { it.texte.length == 1 && it.texte[0].code in police.codes }
            grille.addView(texte("${entrees.size} caractère(s)" +
                if (entrees.size > 300) " · 300 affichés, précise la recherche" else "",
                12f, "#a8a8b3").apply { setPadding(0, 0, 0, dp(8)) })
            entrees.take(300).chunked(6).forEach { rangee ->
                val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) } }
                for (e in rangee) {
                    val supporte = police?.let {
                        e.texte.length == 1 && e.texte[0].code in it.codes
                    }
                    ligne.addView(texte(e.texte, if (e.texte.length > 2) 13f else 22f,
                        when (supporte) { true -> "#2ee66b"; false -> "#ff2d3f"; null -> "#ffffff" }, true).apply {
                        gravity = Gravity.CENTER; isClickable = true
                        background = verre("#111114", 24f); setPadding(dp(4), dp(14), dp(4), dp(14))
                        layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) }
                        setOnClickListener {
                            val d = champ.selectionStart.coerceAtLeast(0)
                            val f = champ.selectionEnd.coerceAtLeast(d)
                            val t = champ.text.toString()
                            appliquer(t.substring(0, d) + e.texte + t.substring(f))
                        }
                    })
                }
                grille.addView(ligne)
            }
        }
        recherche.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, cc: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, cc: Int) {}
            override fun afterTextChanged(s: Editable?) { remplir() }
        })
        if (police != null && police.codes.isNotEmpty()) {
            lateinit var boutonSupportes: Button
            boutonSupportes = bouton("Supportés seulement : non") {
                supportesSeulement = !supportesSeulement
                boutonSupportes.text = "Supportés seulement : ${if (supportesSeulement) "oui" else "non"}"
                remplir()
            }
            racine.addView(boutonSupportes.apply {
                layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(4) } })
        }
        remplir()
        AlertDialog.Builder(this).setTitle("😀 Emoji / caractères spéciaux")
            .setView(ScrollView(this).apply { addView(racine) })
            .setNegativeButton("Fermer", null).show()
    }

    // ── UABEA Unity mobile (comme PC, noir pur + thème) ──
    private fun uabeaSf(): USf? = uabeaModele?.fichiers?.get(uabeaFichier)
    private fun uabeaOuvrirChoix() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
        }
        startActivityForResult(intent, 4301)
    }
    private fun uabeaResultatFichier(code: Int, resultat: Int, data: Intent?) {
        if (resultat != RESULT_OK) return
        val uri = data?.data ?: return
        when (code) {
            4301 -> {
                uabeaEnCours = true; uabeaDiagnostic = ""; uabeaStatut = "⏳ Lecture du fichier Unity…"; page = "uabea"; afficher()
                thread {
                    val debut = System.currentTimeMillis(); var nom = "data.unity3d"; var taille = 0L
                    try {
                        nom = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "data.unity3d"
                        UChargement.demarrer(120) { msg -> runOnUiThread { uabeaStatut = msg; statut.text = msg } }
                        val sortie = java.io.ByteArrayOutputStream()
                        contentResolver.openInputStream(uri)?.use { entree ->
                            val tampon = ByteArray(1024 * 1024)
                            while (true) {
                                UChargement.verifier()
                                val n = entree.read(tampon); if (n < 0) break
                                taille += n
                                if (taille > 400L * 1024 * 1024) throw UabeaErreur("fichier trop gros pour le téléphone (${taille / 1048576} Mo, max 400 Mo)")
                                sortie.write(tampon, 0, n)
                                UChargement.dire("⏳ Lecture de $nom : ${taille / 1048576} Mo…")
                            }
                        } ?: throw UabeaErreur("lecture impossible (accès refusé par Android ?)")
                        if (taille == 0L) throw UabeaErreur("fichier vide")
                        val modele = uOuvrir(nom, sortie.toByteArray())
                        runOnUiThread {
                            uabeaModele = modele
                            uabeaFichier = modele.fichiers.keys.firstOrNull { it.lowercase().startsWith("level") }
                                ?: modele.fichiers.keys.firstOrNull() ?: ""
                            uabeaSelection = null; uabeaOuverts.clear(); uabeaLimite = 200
                            val sf = uabeaSf()
                            val erreurPremier = modele.erreurs.values.firstOrNull()
                            uabeaStatut = when {
                                sf != null -> "✅ $nom ouvert · ${modele.nomsFichiers().size} fichier(s) interne(s) · ${sf.objets.size} assets dans $uabeaFichier"
                                erreurPremier != null -> "⛔ $nom indexé mais level illisible : $erreurPremier"
                                else -> "✅ $nom indexé · ${modele.nomsFichiers().size} fichier(s) interne(s) · touche un level"
                            }
                            if (erreurPremier != null) uabeaDiagnostic = "UABEA $nom (${taille / 1048576} Mo)\n" +
                                modele.erreurs.entries.joinToString("\n") { "${it.key} : ${it.value}" }
                            uabeaEnCours = false; statut.text = uabeaStatut; afficher()
                        }
                    } catch (e: OutOfMemoryError) {
                        runOnUiThread { uabeaEnCours = false
                            uabeaDiagnostic = "UABEA $nom (${taille / 1048576} Mo)\nMémoire insuffisante après ${(System.currentTimeMillis() - debut) / 1000} s"
                            uabeaStatut = "⛔ Mémoire insuffisante pour ouvrir $nom (${taille / 1048576} Mo). Ferme les autres apps ou essaie un level seul."
                            statut.text = uabeaStatut; afficher() }
                    } catch (e: Exception) {
                        runOnUiThread { uabeaEnCours = false
                            uabeaDiagnostic = "UABEA $nom (${taille / 1048576} Mo)\n${e.javaClass.simpleName} : ${e.message}\nAprès ${(System.currentTimeMillis() - debut) / 1000} s"
                            uabeaStatut = "⛔ Impossible d'ouvrir $nom : ${e.message}"
                            statut.text = uabeaStatut; afficher() }
                    } finally { UChargement.terminer() }
                }
            }
            4302 -> {
                val modele = uabeaModele ?: return
                uabeaEnCours = true; uabeaStatut = "⏳ Sauvegarde de la copie…"; afficher()
                thread {
                    try {
                        val octets = modele.sauver()
                        contentResolver.openOutputStream(uri)?.use { it.write(octets) }
                            ?: throw UabeaErreur("écriture impossible")
                        runOnUiThread {
                            uabeaEnCours = false; modele.modifie = false
                            uabeaStatut = "✅ Copie sauvegardée (${octets.size / 1024} Ko). Original non touché."
                            statut.text = uabeaStatut; Toast.makeText(this, uabeaStatut, Toast.LENGTH_LONG).show(); afficher()
                        }
                    } catch (e: Exception) {
                        runOnUiThread { uabeaEnCours = false; uabeaStatut = "⛔ Sauvegarde impossible : ${e.message}"; afficher() }
                    }
                }
            }
            4303 -> {
                val sf = uabeaSf() ?: return; val sel = uabeaSelection ?: return
                thread {
                    try {
                        val octets = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw UabeaErreur("lecture impossible")
                        runOnUiThread {
                            sel.payload = octets; sel.modifie = true; sel.champs = null
                            uabeaModele?.modifie = true
                            uabeaStatut = "✅ Asset importé (${octets.size} octets) — Sauvegarder copie pour écrire."
                            afficher()
                        }
                    } catch (e: Exception) { runOnUiThread { uabeaStatut = "⛔ Import impossible : ${e.message}"; afficher() } }
                }
            }
            4304 -> {
                val sel = uabeaSelection ?: return
                thread {
                    try {
                        contentResolver.openOutputStream(uri)?.use { it.write(sel.payload) }
                            ?: throw UabeaErreur("écriture impossible")
                        runOnUiThread { uabeaStatut = "✅ Asset exporté (${sel.payload.size} octets)."; afficher() }
                    } catch (e: Exception) { runOnUiThread { uabeaStatut = "⛔ Export impossible : ${e.message}"; afficher() } }
                }
            }
            4305 -> { // Export OBJ
                val texteObj = uabeaPendingTexte ?: return
                uabeaTache("Écriture de l'OBJ…") {
                    val octets = texteObj.toByteArray(Charsets.UTF_8)
                    contentResolver.openOutputStream(uri)?.use { it.write(octets) }
                        ?: throw UabeaErreur("écriture impossible")
                    "📦 OBJ exporté (${octets.size / 1024} Ko)."
                }
            }
            4306 -> { // Import OBJ
                val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
                val parent = uabeaPendingParent
                uabeaTache("Import de l'OBJ…", modifieApres = true) {
                    val octets = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw UabeaErreur("lecture impossible")
                    uImporterObj(modele, sf, String(octets, Charsets.UTF_8), parent) +
                        " — Sauvegarder copie pour écrire."
                }
            }
            4307 -> { // Export JSON en lot
                val octets = uabeaPendingOctets ?: return
                uabeaTache("Écriture du JSON en lot…") {
                    contentResolver.openOutputStream(uri)?.use { it.write(octets) }
                        ?: throw UabeaErreur("écriture impossible")
                    "🗂 JSON en lot exporté (${octets.size / 1024} Ko)."
                }
            }
            4308 -> { // Import JSON en lot
                val modele = uabeaModele ?: return
                uabeaTache("Import du JSON en lot…", modifieApres = true) {
                    val octets = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw UabeaErreur("lecture impossible")
                    uJsonLotImporter(modele, octets) + " — Sauvegarder copie pour écrire."
                }
            }
            4309 -> { // Export son
                val modele = uabeaModele ?: return; val info = uabeaPendingAudio ?: return
                uabeaTache("Export du son ${info.nom}…") {
                    val octets = uAudioOctets(modele, info)
                        ?: throw UabeaErreur("son introuvable dans le fichier")
                    contentResolver.openOutputStream(uri)?.use { it.write(octets) }
                        ?: throw UabeaErreur("écriture impossible")
                    "🔊 Son exporté : ${info.nom} (${octets.size / 1024} Ko)."
                }
            }
            4310 -> { // Remplacer texture par PNG / image
                val modele = uabeaModele ?: return; val info = uabeaPendingTexture ?: return
                uabeaTache("Remplacement de la texture ${info.nom}…", modifieApres = true) {
                    val bmp = contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it) }
                        ?: throw UabeaErreur("image illisible")
                    val redim = if (bmp.width == info.largeur && bmp.height == info.hauteur) bmp
                        else Bitmap.createScaledBitmap(bmp, info.largeur, info.hauteur, true)
                    val pixels = IntArray(info.largeur * info.hauteur)
                    redim.getPixels(pixels, 0, info.largeur, 0, 0, info.largeur, info.hauteur)
                    val msg = uRemplacerTexturePng(modele, info, pixels, info.largeur, info.hauteur)
                    uabeaTextureBitmaps.remove(uabeaCleTexture(info))
                    uabeaTexturesEssayees.remove(uabeaCleTexture(info))
                    msg + " — Sauvegarder copie pour écrire."
                }
            }
            4311 -> { // Export texture PNG
                val modele = uabeaModele ?: return; val info = uabeaPendingTexture ?: return
                uabeaTache("Export PNG de ${info.nom}…") {
                    val pixels = uTexturePixels(modele, info)
                        ?: throw UabeaErreur("texture non décodable (format ${info.format})")
                    val bmp = uabeaBitmapDepuisPixels(pixels, info.largeur, info.hauteur)
                        ?: throw UabeaErreur("texture non décodable (format ${info.format})")
                    contentResolver.openOutputStream(uri)?.use {
                        if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, it))
                            throw UabeaErreur("écriture PNG impossible") }
                        ?: throw UabeaErreur("écriture impossible")
                    "🖼 PNG exporté : ${info.nom} (${info.largeur}×${info.hauteur})."
                }
            }
            4312 -> { // Export code .cs
                val code = uabeaPendingTexte ?: return
                uabeaTache("Écriture du fichier .cs…") {
                    val octets = code.toByteArray(Charsets.UTF_8)
                    contentResolver.openOutputStream(uri)?.use { it.write(octets) }
                        ?: throw UabeaErreur("écriture impossible")
                    "💻 Code exporté (${octets.size} octets)."
                }
            }
        }
    }
    private fun uabeaBouton(t: String, principal: Boolean = false, action: () -> Unit): Button =
        bouton(if (principal && !t.contains("▶")) "▶ $t" else t, action)
    private fun uabeaLigne(icone: String, titre: String, sous: String, actif: Boolean, action: () -> Unit): LinearLayout {
        val l = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(if (actif) accentSombre() else Color.parseColor("#0a0a0c")); cornerRadius = 40f
                setStroke(dp(1), if (actif) accentInt() else Color.parseColor("#26262e")) }
            setPadding(dp(14), dp(12), dp(14), dp(12)); isClickable = true
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
            setOnClickListener { action() }
        }
        l.addView(texte(icone, 20f, accentClairHex(), true).apply {
            gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)) })
        val textes = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        textes.addView(texte(titre, 16f, "#ffffff", true))
        if (sous.isNotEmpty()) textes.addView(texte(sous, 12f, "#a8a8b3"))
        l.addView(textes)
        l.addView(texte("›", 24f, accentClairHex(), true))
        return l
    }
    private fun pageUabea() {
        if (uabeaPleinEcran && uabeaVue == "scene" && uabeaModele != null) {
            val sfPlein = uabeaSf()
            if (sfPlein != null) { uabeaVueScene(uabeaModele!!, sfPlein); return }
        }
        contenu.addView(accesFonctions())
        val modele = uabeaModele
        val c = carteTerminal("")
        c.addView(texteMono("🧊 UABEA UNITY", 24f, accentClairHex(), true))
        c.addView(texteMono("Workspace · Hierarchy · Scene 3D · Inspector · Outils\nFichiers de ton jeu uniquement. Original jamais écrasé : sauvegarde en copie.",
            13f, "#c9c9d1").apply { setPadding(0, dp(6), 0, dp(12)) })
        c.addView(texteMono(uabeaStatut, 13f, if (uabeaStatut.startsWith("⛔")) "#ff8a1e" else accentClairHex(), true)
            .apply { setPadding(0, 0, 0, dp(12)) })
        if (uabeaEnCours) c.addView(uabeaBouton("✖ Annuler la lecture") {
            UChargement.annule = true; uabeaStatut = "⏳ Annulation…"; afficher()
        }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(10) } })
        if (uabeaDiagnostic.isNotEmpty()) c.addView(uabeaBouton("⧉ Copier le diagnostic") {
            val presse = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            presse.setPrimaryClip(ClipData.newPlainText("Diagnostic UABEA ColaNet", uabeaDiagnostic))
            Toast.makeText(this, "Diagnostic copié", Toast.LENGTH_SHORT).show()
        }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(10) } })
        val ligneBtn = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ligneBtn.addView(uabeaBouton("📂 Ouvrir", true) { uabeaOuvrirChoix() }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(64), 1f).apply { rightMargin = dp(6) } })
        ligneBtn.addView(uabeaBouton("💾 Sauvegarder copie") {
            if (modele == null) { uabeaStatut = "Ouvre d'abord un fichier Unity."; afficher(); return@uabeaBouton }
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "application/octet-stream"
                putExtra(Intent.EXTRA_TITLE, modele.nomSource.substringBeforeLast('.') + "_modifie." +
                    modele.nomSource.substringAfterLast('.', "unity3d"))
            }
            startActivityForResult(intent, 4302)
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(64), 1.4f).apply { leftMargin = dp(6) } })
        c.addView(ligneBtn)
        if (modele != null) {
            c.addView(texteMono("📦 ${modele.nomSource}" + if (modele.modifie) " · ● modifié" else "",
                13f, "#ffffff", true).apply { setPadding(0, dp(12), 0, dp(4)) })
            // Workspace Explorer : fichiers internes / levels
            c.addView(texteMono("WORKSPACE EXPLORER", 12f, accentClairHex(), true).apply { setPadding(0, dp(8), 0, dp(8)) })
            val defile = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
            val rangee = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (nom in modele.nomsFichiers()) {
                val charge = modele.fichiers.containsKey(nom)
                val erreur = modele.erreurs[nom]
                val libelle = when {
                    erreur != null -> "■ $nom"
                    modele.estRessource(nom) -> "▫ $nom"
                    charge -> nom
                    else -> "⏳ $nom"
                }
                rangee.addView(texte(libelle, 13f, if (nom == uabeaFichier) hex(texteSurAccent()) else "#ffffff", true).apply {
                    background = GradientDrawable().apply {
                        setColor(if (nom == uabeaFichier) accentInt() else Color.parseColor("#111114")); cornerRadius = 999f
                        setStroke(dp(1), accentInt()) }
                    setPadding(dp(14), dp(10), dp(14), dp(10)); isClickable = true
                    layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8) }
                    setOnClickListener {
                        if (modele.estRessource(nom)) { uabeaStatut = "$nom : ressource (.resS), pas un level."; afficher(); return@setOnClickListener }
                        if (erreur != null) { uabeaStatut = "■ $nom illisible : $erreur"; afficher(); return@setOnClickListener }
                        uabeaEnCours = true; uabeaStatut = "⏳ Chargement de $nom…"; afficher()
                        thread {
                            UChargement.demarrer(120) { msg -> runOnUiThread { uabeaStatut = msg; statut.text = msg } }
                            val sf = try { modele.charger(nom).also { if (it != null) modele.annoterScripts() } }
                                finally { UChargement.terminer() }
                            runOnUiThread {
                                uabeaEnCours = false
                                if (sf != null) { uabeaFichier = nom; uabeaSelection = null; uabeaLimite = 200
                                    uabeaStatut = "✅ $nom · ${sf.objets.size} assets · Unity ${sf.unityVersion}" }
                                else uabeaStatut = "■ $nom illisible : ${modele.erreurs[nom]}"
                                afficher()
                            }
                        }
                    }
                })
            }
            defile.addView(rangee); c.addView(defile)
            val ligne2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) } }
            ligne2.addView(uabeaBouton("Load all") {
                uabeaEnCours = true; uabeaStatut = "⏳ Chargement de tous les levels…"; afficher()
                thread { UChargement.demarrer(300) { msg -> runOnUiThread { uabeaStatut = msg; statut.text = msg } }
                    try { modele.chargerTout() } catch (e: Exception) { modele.erreurs["Load all"] = e.message ?: "annulé" }
                    finally { UChargement.terminer() }
                    runOnUiThread { uabeaEnCours = false
                    uabeaStatut = "✅ ${modele.fichiers.size} fichier(s) chargé(s)"; afficher() } }
            }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { rightMargin = dp(6) } })
            ligne2.addView(uabeaBouton("🧊 Créer un objet") { uabeaDialogueCreer() }
                .apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1.2f).apply { leftMargin = dp(6) } })
            c.addView(ligne2)
        }
        contenu.addView(c)
        if (modele == null) {
            val aide = carteTerminal("")
            aide.addView(texteMono("Comment ça marche", 18f, "#ffffff", true))
            aide.addView(texteMono("1. 📂 Ouvrir → choisis data.unity3d (ou level0 / .assets)\n2. Touche un level en haut\n3. Hierarchy : touche un objet → Inspector\n4. Modifie, crée un Cube, ajoute un script\n5. 💾 Sauvegarder copie",
                14f, "#c9c9d1").apply { setPadding(0, dp(10), 0, 0) })
            contenu.addView(aide)
            return
        }
        val sf = uabeaSf()
        if (sf == null) {
            contenu.addView(carteTerminal("").apply {
                addView(texteMono("Touche un level dans le Workspace pour l'ouvrir.", 14f, "#c9c9d1")) })
            return
        }
        // Recherche + vues
        val cRecherche = carteTerminal("")
        val champ = EditText(this).apply {
            setText(uabeaRecherche); hint = "Rechercher un objet, un script, un PathID…"
            textSize = 16f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); setSingleLine(true)
            background = GradientDrawable().apply { setColor(Color.parseColor("#0a0a0c")); cornerRadius = 36f; setStroke(dp(1), accentInt()) }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        uabeaChampRecherche = champ
        cRecherche.addView(champ)
        val defileVues = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        val vues = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((cle, libelle) in listOf("hierarchie" to "🌳 Hierarchy", "assets" to "📋 Assets",
                "scene" to "🎮 Scene 3D", "inspector" to "🔍 Inspector",
                "preview" to "👁 Previewer", "outils" to "🧰 Outils")) {
            vues.addView(texte(libelle, 13f, if (uabeaVue == cle) hex(texteSurAccent()) else "#ffffff", true).apply {
                gravity = Gravity.CENTER; isClickable = true; setSingleLine(true)
                background = GradientDrawable().apply {
                    setColor(if (uabeaVue == cle) accentInt() else Color.parseColor("#111114")); cornerRadius = 999f
                    setStroke(dp(1), accentInt()) }
                setPadding(dp(16), dp(12), dp(16), dp(12))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8) }
                setOnClickListener {
                    uabeaRecherche = champ.text.toString(); uabeaVue = cle; uabeaLimite = 200
                    if (cle != "scene") uabeaPleinEcran = false
                    if (cle == "scene") { uabeaSceneEntrees = null; uabeaSceneCle = "" }
                    afficher()
                }
            })
        }
        defileVues.addView(vues)
        cRecherche.addView(defileVues)
        cRecherche.addView(uabeaBouton("🔍 Rechercher") {
            uabeaRecherche = champ.text.toString(); uabeaLimite = 200; afficher()
        }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(10) } })
        contenu.addView(cRecherche)
        when (uabeaVue) {
            "assets" -> uabeaVueAssets(modele, sf)
            "scene" -> uabeaVueScene(modele, sf)
            "inspector" -> uabeaVueInspector(modele, sf)
            "preview" -> uabeaVuePreview(modele, sf)
            "outils" -> uabeaVueOutils(modele, sf)
            else -> uabeaVueHierarchie(modele, sf)
        }
    }
    private fun uabeaCorrespond(sf: USf, o: UObjet): Boolean {
        val q = uabeaRecherche.trim().lowercase(); if (q.isEmpty()) return true
        return uNomAffiche(sf, o).lowercase().contains(q) || o.typeNom.lowercase().contains(q) ||
            o.pathId.toString() == q || o.scriptNom.lowercase().contains(q)
    }
    private fun uabeaSelectionner(o: UObjet, vue: String = "inspector") {
        uabeaSelection = o; uabeaVue = vue
        val sf = uabeaSf(); val modele = uabeaModele
        if (sf != null && modele != null) thread {
            uDecoderObjet(sf, o, complet = true)
            if (o.classId == 1) for (comp in uComposants(sf, o)) uDecoderObjet(sf, comp, complet = true)
            modele.annoterScripts()
            runOnUiThread { afficher() }
        }
        afficher()
    }
    private fun uabeaVueHierarchie(modele: UModele, sf: USf) {
        val c = carteTerminal("")
        val racines = uRacines(sf)
        c.addView(texteMono("🌳 HIERARCHY · $uabeaFichier", 18f, "#ffffff", true))
        c.addView(texteMono("${racines.size} racine(s) · ${sf.objets.count { it.classId == 1 }} GameObject(s) · touche ▸ pour déplier, l'objet pour l'Inspector",
            12f, "#a8a8b3").apply { setPadding(0, dp(6), 0, dp(12)) })
        var affichees = 0
        fun ajouter(go: UObjet, profondeur: Int) {
            if (affichees >= uabeaLimite) return
            if (!uabeaCorrespond(sf, go) && uabeaRecherche.isNotBlank()) {
                for (e in uEnfants(sf, go)) ajouter(e, profondeur + 1); return
            }
            affichees++
            val enfants = uEnfants(sf, go)
            val ouvert = go.pathId in uabeaOuverts || uabeaRecherche.isNotBlank()
            val fleche = if (enfants.isEmpty()) "·" else if (ouvert) "▾" else "▸"
            val composants = uComposants(sf, go)
            val scripts = composants.filter { it.classId == 114 }
                .joinToString(" ") { "📜${it.scriptNom.ifEmpty { "MonoBehaviour" }}" }
            c.addView(uabeaLigne(fleche, "  ".repeat(minOf(profondeur, 6)) + uNomAffiche(sf, go),
                "GameObject · PathID ${go.pathId} · ${composants.size} composant(s)" +
                    if (scripts.isNotEmpty()) " · $scripts" else "",
                uabeaSelection?.pathId == go.pathId) {
                if (enfants.isNotEmpty() && !ouvert) { uabeaOuverts.add(go.pathId); uabeaSelection = go; afficher() }
                else uabeaSelectionner(go)
            })
            if (ouvert) for (e in enfants) ajouter(e, profondeur + 1)
        }
        for (r in racines) ajouter(r, 0)
        if (affichees == 0) c.addView(texteMono("Aucun GameObject trouvé.", 14f, "#c9c9d1"))
        if (affichees >= uabeaLimite) c.addView(uabeaBouton("▼ Afficher plus") { uabeaLimite += 200; afficher() }
            .apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)) })
        contenu.addView(c)
    }
    private fun uabeaVueAssets(modele: UModele, sf: USf) {
        val c = carteTerminal("")
        val filtres = sf.objets.filter { uabeaCorrespond(sf, it) }
        c.addView(texteMono("📋 ASSETS · $uabeaFichier", 18f, "#ffffff", true))
        c.addView(texteMono("${filtres.size} / ${sf.objets.size} assets · Name / Type / Path ID / Size",
            12f, "#a8a8b3").apply { setPadding(0, dp(6), 0, dp(12)) })
        for (o in filtres.take(uabeaLimite)) {
            val icone = when (o.classId) { 1 -> "🧊"; 114 -> "📜"; 115 -> "📜"; 28, 213 -> "🖼️"; 83 -> "🔊"; 43 -> "🎮"; else -> "▫" }
            c.addView(uabeaLigne(icone, uNomAffiche(sf, o),
                "${o.typeNom} · PathID ${o.pathId} · ${o.taillePayload} octets" + if (o.modifie) " · ● modifié" else "",
                uabeaSelection?.pathId == o.pathId) { uabeaSelectionner(o) })
        }
        if (filtres.size > uabeaLimite) c.addView(uabeaBouton("▼ Afficher plus (${filtres.size - uabeaLimite} restants)") {
            uabeaLimite += 200; afficher() }.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(56)) })
        contenu.addView(c)
    }
    private fun uabeaChampsTexte(sf: USf, o: UObjet): String {
        val champs = uDecoderObjet(sf, o, complet = true)
        val sb = StringBuilder()
        val titre = when (o.classId) {
            1 -> "GameObject Base"; 4, 224 -> "Transform Base"
            114 -> "MonoBehaviour Base (${o.scriptNom.ifEmpty { "script" }})"
            else -> "${o.typeNom} Base"
        }
        sb.append("▾ $titre\n")
        if (o.classId == 114 && o.scriptAssembly.isNotEmpty()) sb.append("  ${o.scriptAssembly}\n")
        for ((k, v) in champs) sb.append("  $k = ${uFormaterValeur(v)}\n")
        sb.append("  Source : ${o.sourceChamps}")
        return sb.toString()
    }
    private fun uabeaVueInspector(modele: UModele, sf: USf) {
        val sel = uabeaSelection
        val c = carteTerminal("")
        c.addView(texteMono("🔍 INSPECTOR", 18f, "#ffffff", true))
        if (sel == null) {
            c.addView(texteMono("Touche un objet dans Hierarchy ou Assets.", 14f, "#c9c9d1").apply { setPadding(0, dp(10), 0, 0) })
            contenu.addView(c); return
        }
        val go = if (sel.classId == 1) sel else uComposants(sf, sel).firstOrNull()
            ?: sf.objets.firstOrNull { g -> g.classId == 1 && uComposants(sf, g).any { it.pathId == sel.pathId } }
        c.addView(texteMono(uNomAffiche(sf, sel), 20f, accentClairHex(), true).apply { setPadding(0, dp(8), 0, dp(2)) })
        c.addView(texteMono("${sel.typeNom} · PathID ${sel.pathId} · ${sel.taillePayload} octets · $uabeaFichier",
            12f, "#a8a8b3").apply { setPadding(0, 0, 0, dp(12)) })
        // Actions objets / scripts, toujours visibles
        if (go != null) {
            val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            ligne.addView(uabeaBouton("📜 Ajouter script", true) { uabeaDialogueAjouterScript(go) }
                .apply { layoutParams = LinearLayout.LayoutParams(0, dp(60), 1f).apply { rightMargin = dp(6) } })
            ligne.addView(uabeaBouton("🧊 Créer objet") { uabeaDialogueCreer(go) }
                .apply { layoutParams = LinearLayout.LayoutParams(0, dp(60), 1f).apply { leftMargin = dp(6) } })
            c.addView(ligne)
            val ligne2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
            ligne2.addView(uabeaBouton("🗑 Retirer script") { uabeaDialogueRetirerScript(go) }
                .apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { rightMargin = dp(6) } })
            ligne2.addView(uabeaBouton("🗑 Supprimer l'objet") {
                AlertDialog.Builder(this).setTitle("Supprimer ${uNomAffiche(sf, go)} ?")
                    .setMessage("L'objet, ses enfants et ses composants seront supprimés de la copie.")
                    .setPositiveButton("Supprimer") { _, _ ->
                        uabeaStatut = uSupprimerObjet(modele, sf, go); uabeaSelection = null; uabeaVue = "hierarchie"; afficher() }
                    .setNegativeButton("Annuler", null).show()
            }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(6) } })
            c.addView(ligne2)
        }
        val ligne3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8); bottomMargin = dp(12) } }
        ligne3.addView(uabeaBouton("⬇ Export brut") {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "application/octet-stream"
                putExtra(Intent.EXTRA_TITLE, uNomAffiche(sf, sel).replace(Regex("[^A-Za-z0-9_.-]"), "_") + ".bin") }
            startActivityForResult(intent, 4304)
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { rightMargin = dp(6) } })
        ligne3.addView(uabeaBouton("⬆ Import brut") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }
            startActivityForResult(intent, 4303)
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(6) } })
        c.addView(ligne3)
        // Parité PC : Scene / OBJ / matériaux / code / symétrie / TextMeshPro
        val extras = mutableListOf<Button>()
        extras.add(uabeaBouton("🎮 Scene 3D") {
            uabeaSceneEntrees = null; uabeaSceneCle = ""; uabeaVue = "scene"; afficher() })
        extras.add(uabeaBouton("📦 Exporter OBJ") { uabeaExporterObj() })
        extras.add(uabeaBouton("🎨 Matériaux") { uabeaDialogueMateriaux() })
        if (sel.classId == 114 || sel.classId == 115 ||
            (go != null && uComposants(sf, go).any { it.classId == 114 }))
            extras.add(uabeaBouton("💻 Code du script") { uabeaDialogueCode() })
        if (go != null) extras.add(uabeaBouton("🪞 Symétrie") { uabeaDialogueSymetrie() })
        extras.add(uabeaBouton("🔤 TextMeshPro") { uabeaDialogueTmp() })
        extras.add(uabeaBouton("🧰 Outils") { uabeaVue = "outils"; afficher() })
        uabeaAjouterRangees(c, extras)
        // Composants du GameObject
        if (go != null) {
            c.addView(texteMono("COMPOSANTS", 12f, accentClairHex(), true).apply { setPadding(0, dp(4), 0, dp(8)) })
            for (comp in uComposants(sf, go)) {
                c.addView(uabeaLigne(if (comp.classId == 114) "📜" else "🧩",
                    if (comp.classId == 114) comp.scriptNom.ifEmpty { "MonoBehaviour" } else comp.typeNom,
                    "PathID ${comp.pathId}", sel.pathId == comp.pathId) { uabeaSelectionner(comp) })
            }
            c.addView(uabeaLigne("🧊", uNomAffiche(sf, go), "GameObject · PathID ${go.pathId}", sel.pathId == go.pathId) {
                uabeaSelectionner(go) })
        }
        // Champs dépliables façon capture + édition au toucher
        val objetsAffiches = if (go != null && sel.classId == 1)
            listOf(go) + uComposants(sf, go) else listOf(sel)
        for (o in objetsAffiches) {
            c.addView(texteMono(uabeaChampsTexte(sf, o), 13f, "#ffffff")
                .apply { setPadding(0, dp(14), 0, dp(6)) })
            val champs = uDecoderObjet(sf, o, complet = true)
            val editables = o.spans.keys.filter { cle ->
                val type = o.spans[cle]?.type ?: ""
                type in listOf("string", "bool", "float", "double", "SInt32", "UInt32", "SInt64", "UInt64",
                    "SInt16", "UInt16", "UInt8", "int", "unsigned int") &&
                    !cle.startsWith("m_Component") && !cle.startsWith("m_Children")
            }.take(60)
            for (cle in editables) {
                val valeur = champs[cle] ?: cle.substringBefore('.').let { champs[it] }
                c.addView(uabeaLigne("✏️", cle, uFormaterValeur(
                    if (cle.contains('.')) (champs[cle.substringBefore('.')] as? Map<*, *>)?.get(cle.substringAfter('.')) else valeur),
                    false) { uabeaDialogueEditer(sf, o, cle) })
            }
        }
        c.addView(texteMono("HEXADÉCIMAL", 12f, accentClairHex(), true).apply { setPadding(0, dp(16), 0, dp(8)) })
        c.addView(texteMono(uHex(sel.payload), 11f, "#c9c9d1"))
        contenu.addView(c)
    }
    private fun uabeaDialogueEditer(sf: USf, o: UObjet, cle: String) {
        val champs = uDecoderObjet(sf, o, complet = true)
        val actuel = if (cle.contains('.'))
            (champs[cle.substringBefore('.')] as? Map<*, *>)?.get(cle.substringAfter('.')) else champs[cle]
        val champ = EditText(this).apply {
            setText(when (actuel) { is String -> actuel; is Boolean -> actuel.toString(); null -> ""; else -> actuel.toString() })
            textSize = 17f; setTextColor(Color.WHITE)
        }
        AlertDialog.Builder(this).setTitle("✏️ $cle")
            .setMessage("${uNomAffiche(sf, o)} · ${o.spans[cle]?.type}")
            .setView(champ)
            .setPositiveButton("OK") { _, _ ->
                try {
                    uabeaStatut = uAppliquerValeur(sf, o, cle, champ.text.toString()) + " — Sauvegarder copie pour écrire."
                    uabeaModele?.modifie = true
                } catch (e: Exception) { uabeaStatut = "⛔ ${e.message}" }
                afficher()
            }
            .setNegativeButton("Cancel", null).show()
    }
    private fun uabeaDialogueCreer(parent: UObjet? = null) {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        val genres = arrayOf("Cube", "Sphere", "Capsule", "Cylinder", "Plane", "Quad", "Empty", "Light", "Camera", "Text")
        AlertDialog.Builder(this).setTitle("🧊 Créer un objet" + if (parent != null) " dans ${uNomAffiche(sf, parent)}" else "")
            .setItems(genres) { _, i ->
                try {
                    val go = uCreerObjetUnity(modele, sf, genres[i], parent)
                    uabeaStatut = "✅ ${genres[i]} créé : ${uNomAffiche(sf, go)} — Sauvegarder copie pour écrire."
                    uabeaSelectionner(go)
                } catch (e: Exception) { uabeaStatut = "⛔ ${e.message}"; afficher() }
            }
            .setNegativeButton("Annuler", null).show()
    }
    private fun uabeaDialogueAjouterScript(go: UObjet) {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        uabeaEnCours = true; uabeaStatut = "⏳ Recherche des scripts…"; afficher()
        thread {
            modele.chargerScripts(); modele.annoterScripts()
            val scripts = mutableListOf<Pair<USf, UObjet>>()
            for ((_, autre) in modele.fichiers) for (o in autre.objets) if (o.classId == 115) scripts.add(autre to o)
            scripts.sortBy { uNomAffiche(it.first, it.second).lowercase() }
            runOnUiThread {
                uabeaEnCours = false
                if (scripts.isEmpty()) {
                    uabeaStatut = "⛔ Aucun MonoScript trouvé. Charge tous les levels (Load all) puis réessaie."
                    afficher(); return@runOnUiThread
                }
                val noms = scripts.map { "${uNomAffiche(it.first, it.second)} · ${it.first.nom}" }.toTypedArray()
                AlertDialog.Builder(this).setTitle("📜 Ajouter un script à ${uNomAffiche(sf, go)}")
                    .setItems(noms) { _, i ->
                        try {
                            uabeaStatut = uAjouterScript(modele, sf, go, scripts[i].second, scripts[i].first) +
                                " — Sauvegarder copie pour écrire."
                            modele.annoterScripts(); uabeaSelectionner(go)
                        } catch (e: Exception) { uabeaStatut = "⛔ ${e.message}"; afficher() }
                    }
                    .setNegativeButton("Annuler", null).show()
                afficher()
            }
        }
    }
    private fun uabeaDialogueRetirerScript(go: UObjet) {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        val scripts = uComposants(sf, go).filter { it.classId == 114 }
        if (scripts.isEmpty()) { uabeaStatut = "Aucun script sur ${uNomAffiche(sf, go)}."; afficher(); return }
        val noms = scripts.map { it.scriptNom.ifEmpty { "MonoBehaviour #${it.pathId}" } }.toTypedArray()
        AlertDialog.Builder(this).setTitle("🗑 Retirer un script de ${uNomAffiche(sf, go)}")
            .setItems(noms) { _, i ->
                uabeaStatut = uRetirerScript(modele, sf, go, scripts[i]) + " — Sauvegarder copie pour écrire."
                uabeaSelectionner(go)
            }
            .setNegativeButton("Annuler", null).show()
    }
    private fun uabeaVuePreview(modele: UModele, sf: USf) {
        val c = carteTerminal("")
        c.addView(texteMono("🎮 PREVIEWER", 18f, "#ffffff", true))
        val sel = uabeaSelection
        if (sel == null) {
            c.addView(texteMono("Touche un objet dans Hierarchy pour voir son modèle.", 14f, "#c9c9d1")
                .apply { setPadding(0, dp(10), 0, 0) })
            contenu.addView(c); return
        }
        val go = if (sel.classId == 1) sel else
            sf.objets.firstOrNull { g -> g.classId == 1 && uComposants(sf, g).any { it.pathId == sel.pathId } } ?: sel
        c.addView(texteMono(uNomAffiche(sf, go), 18f, accentClairHex(), true).apply { setPadding(0, dp(8), 0, dp(4)) })
        val comps = if (go.classId == 1) uComposants(sf, go) else emptyList()
        val meshFilter = comps.firstOrNull { it.classId == 33 }
        var meshNom = ""
        if (meshFilter != null) {
            uDecoderObjet(sf, meshFilter, complet = true)
            val meshMap = meshFilter.champs?.values?.firstOrNull { it is Map<*, *> } as? Map<*, *>
            val meshPath = (meshMap?.get("\$pptr") as? Number)?.toLong()
            val mesh = meshPath?.let { sf.parPath(it) }
            if (mesh != null) meshNom = uNomAffiche(sf, mesh)
        }
        val tr = if (go.classId == 1) uTransformDe(sf, go) else null
        var position = "0, 0, 0"; var echelle = "1, 1, 1"
        if (tr != null) {
            uDecoderObjet(sf, tr, complet = false)
            val pos = tr.champs?.get("m_LocalPosition") as? Map<*, *>
            val ech = tr.champs?.get("m_LocalScale") as? Map<*, *>
            if (pos != null) position = "${pos["x"]}, ${pos["y"]}, ${pos["z"]}"
            if (ech != null) echelle = "${ech["x"]}, ${ech["y"]}, ${ech["z"]}"
        }
        val clePreview = "$uabeaFichier|${go.pathId}|${go.classId}"
        if (uabeaPreviewCle != clePreview) {
            uabeaPreviewCle = clePreview; uabeaPreviewGeo = null; uabeaPreviewPrete = false
        }
        var infoMesh = ""
        if (!uabeaPreviewPrete) {
            val cadre = FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0a0a0c")); cornerRadius = 40f
                    setStroke(dp(1), accentInt()) }
                layoutParams = LinearLayout.LayoutParams(-1, dp(320)).apply {
                    topMargin = dp(10); bottomMargin = dp(10) } }
            cadre.addView(texteMono("⏳ Décodage du vrai modèle…", 15f, accentClairHex(), true).apply {
                gravity = Gravity.CENTER; layoutParams = FrameLayout.LayoutParams(-1, -1) })
            c.addView(cadre)
            infoMesh = "⏳ Recherche du vrai mesh de l'objet…\n"
            if (!uabeaPreviewChargement) {
                uabeaPreviewChargement = true
                thread {
                    val geo = try { uGeoObjet(modele, sf, go) } catch (e: Exception) { null }
                    runOnUiThread {
                        uabeaPreviewChargement = false
                        if (uabeaPreviewCle == clePreview) {
                            uabeaPreviewGeo = geo; uabeaPreviewPrete = true
                        }
                        if (page == "uabea" && uabeaVue == "preview") afficher()
                    }
                }
            }
        } else if (uabeaPreviewGeo != null) {
            val geo = uabeaPreviewGeo!!
            val identite = floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
            c.addView(UabeaSceneVue(this,
                listOf(USceneEntree(go, geo, identite, uNomAffiche(sf, go), true)),
                go.pathId, false) { }.apply {
                layoutParams = LinearLayout.LayoutParams(-1, dp(360)).apply {
                    topMargin = dp(10); bottomMargin = dp(10) } })
            infoMesh = "✅ Vrai modèle 3D : ${geo.nom} · ${geo.tris.size / 3} triangle(s)\n"
        } else {
            c.addView(UabeaPreviewVue(this, this, go, sf).apply {
                layoutParams = LinearLayout.LayoutParams(-1, dp(320)).apply { topMargin = dp(10); bottomMargin = dp(10) } })
            infoMesh = "Pas de vrai mesh décodable pour cet objet : repère 3D (cube) affiché à la place.\n"
        }
        c.addView(texteMono("Glisse pour orbiter · pince pour zoomer\n" + infoMesh +
            (if (meshNom.isNotEmpty()) "Mesh : $meshNom\n" else "") +
            "Position : $position\nÉchelle : $echelle\nEnfants : ${if (go.classId == 1) uEnfants(sf, go).size else 0}",
            13f, "#c9c9d1"))
        val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) } }
        ligne.addView(uabeaBouton("🧊 Add Cube") {
            try { val cube = uCreerObjetUnity(modele, sf, "Cube", go)
                uabeaStatut = "✅ Cube ajouté dans ${uNomAffiche(sf, go)}"; uabeaSelectionner(cube, "preview")
            } catch (e: Exception) { uabeaStatut = "⛔ ${e.message}"; afficher() }
        }.apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { rightMargin = dp(6) } })
        ligne.addView(uabeaBouton("🔍 Inspector") { uabeaVue = "inspector"; afficher() }
            .apply { layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f).apply { leftMargin = dp(6) } })
        c.addView(ligne)
        contenu.addView(c)
    }

    // ── UABEA parité PC : Scene 3D, Outils, sons, textures, OBJ/JSON… ──
    override fun onDestroy() {
        uabeaArreterSon(false)
        super.onDestroy()
    }

    private fun uabeaMajStatut(msg: String, toast: Boolean = false) {
        uabeaStatut = msg
        try { statut.text = msg } catch (e: Exception) { }
        if (toast) Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
    private fun uabeaInvaliderCaches() {
        uabeaSceneEntrees = null; uabeaSceneCle = ""
        uabeaPreviewGeo = null; uabeaPreviewCle = ""; uabeaPreviewPrete = false
    }
    private fun uabeaLireRecherche() {
        uabeaChampRecherche?.let { uabeaRecherche = it.text.toString() }
    }
    private fun uabeaGoDe(sf: USf, sel: UObjet?): UObjet? {
        if (sel == null) return null
        if (sel.classId == 1) return sel
        return sf.objets.firstOrNull { g -> g.classId == 1 &&
            uComposants(sf, g).any { it.pathId == sel.pathId } }
    }
    private fun uabeaRangee(vararg boutons: Button): LinearLayout {
        val ligne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        for ((i, b) in boutons.withIndex()) {
            b.textSize = 15f; b.setSingleLine(false)
            b.setPadding(dp(8), dp(10), dp(8), dp(10))
            b.layoutParams = LinearLayout.LayoutParams(0, dp(60), 1f).apply {
                if (i > 0) leftMargin = dp(4); if (i < boutons.size - 1) rightMargin = dp(4) }
            ligne.addView(b)
        }
        return ligne
    }
    private fun uabeaAjouterRangees(c: LinearLayout, boutons: List<Button>) {
        for (groupe in boutons.chunked(2)) c.addView(uabeaRangee(*groupe.toTypedArray()))
    }
    // Tâche longue UABEA : ⏳ visible, puis ✅/⛔ + toast, jamais de crash UI.
    private fun uabeaTache(enCours: String, modifieApres: Boolean = false, tache: () -> String) {
        uabeaEnCours = true; uabeaMajStatut("⏳ $enCours"); afficher()
        thread {
            try {
                val msg = tache()
                runOnUiThread {
                    uabeaEnCours = false
                    if (modifieApres) { uabeaModele?.modifie = true; uabeaInvaliderCaches() }
                    uabeaMajStatut(if (msg.startsWith("✅") || msg.startsWith("⛔")) msg else "✅ $msg", true)
                    afficher()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    uabeaEnCours = false
                    uabeaMajStatut("⛔ ${e.message ?: e.javaClass.simpleName}", true); afficher()
                }
            }
        }
    }
    private fun uabeaNomFichierSur(nom: String, defaut: String): String =
        nom.replace(Regex("[^A-Za-z0-9_.-]"), "_").trim('_', '.').ifEmpty { defaut }

    // ── 🎮 Scene 3D ──
    private fun uabeaVueScene(modele: UModele, sf: USf) {
        val c = carteTerminal("")
        c.addView(texteMono("🎮 SCENE 3D · $uabeaFichier", 18f, "#ffffff", true))
        val cle = "${System.identityHashCode(modele)}|$uabeaFichier|${sf.objets.size}"
        val entrees = if (uabeaSceneCle == cle) uabeaSceneEntrees else null
        if (entrees == null) {
            c.addView(texteMono("⏳ Décodage des vrais modèles de la scène…", 14f, accentClairHex(), true)
                .apply { setPadding(0, dp(8), 0, dp(10)) })
            val cadre = FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0a0a0c")); cornerRadius = 40f
                    setStroke(dp(1), accentInt()) }
                layoutParams = LinearLayout.LayoutParams(-1, dp(520)) }
            cadre.addView(texteMono("⏳ Chargement de la Scene 3D…", 16f, accentClairHex(), true).apply {
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(-1, -1) })
            c.addView(cadre)
            if (!uabeaSceneChargement || uabeaSceneCleChargement != cle) {
                uabeaSceneChargement = true; uabeaSceneCleChargement = cle
                val generation = ++uabeaSceneGeneration
                thread {
                    try {
                        val resultat = uSceneEntrees(modele, sf)
                        runOnUiThread {
                            if (generation == uabeaSceneGeneration) {
                                uabeaSceneChargement = false
                                uabeaSceneEntrees = resultat; uabeaSceneCle = cle
                                val nbMesh = resultat.count { it.geo != null }
                                uabeaMajStatut("✅ Scene 3D : ${resultat.size} objet(s) · $nbMesh mesh")
                                if (page == "uabea" && uabeaVue == "scene") afficher()
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            if (generation == uabeaSceneGeneration) {
                                uabeaSceneChargement = false
                                uabeaSceneEntrees = emptyList(); uabeaSceneCle = cle
                                uabeaMajStatut("⛔ Scene 3D impossible : ${e.message}", true)
                                if (page == "uabea" && uabeaVue == "scene") afficher()
                            }
                        }
                    }
                }
            }
        } else {
            val dessines = entrees.filter { it.geo != null && it.raison.isEmpty() }
            val nbMesh = dessines.size
            val nbTris = dessines.sumOf { trisEntree(it.geo!!, it.sousDebut, it.sousNombre) }
            val nbInactifs = dessines.count { !it.actif }
            val nbNonDessines = entrees.count { it.raison.isNotEmpty() && it.raison != "sans mesh" }
            c.addView(texteMono("${entrees.size} objet(s) · $nbMesh mesh dessiné(s) · $nbTris triangle(s)" +
                (if (nbInactifs > 0) " · $nbInactifs inactif(s) en gris (comme PC)" else "") +
                (if (nbNonDessines > 0) " · $nbNonDessines non dessiné(s), voir diagnostic" else ""),
                13f, "#a8a8b3").apply { setPadding(0, dp(6), 0, dp(10)) })
            if (entrees.isEmpty()) {
                c.addView(texteMono("Aucun objet 3D dans $uabeaFichier. Essaie un autre level du Workspace.",
                    14f, "#c9c9d1"))
            } else {
                val goSel = uabeaGoDe(sf, uabeaSelection)
                val vue = UabeaSceneVue(this, entrees, goSel?.pathId ?: 0L, uabeaEtiquettes) { go ->
                    uabeaSelection = go
                    val nom = entrees.firstOrNull { it.go.pathId == go.pathId }?.nom
                        ?: "Objet #${go.pathId}"
                    uabeaMajStatut("🎮 Sélectionné : $nom · PathID ${go.pathId} — touche 🔍 Inspector pour l'éditer")
                    uabeaSceneSelVue?.text = "🎮 Sélection : $nom · PathID ${go.pathId}"
                    thread {
                        try {
                            uDecoderObjet(sf, go, complet = true)
                            for (comp in uComposants(sf, go)) uDecoderObjet(sf, comp, complet = true)
                            modele.annoterScripts()
                        } catch (e: Exception) { }
                    }
                }
                uabeaSceneVueRef = vue
                val hauteurScene = if (uabeaPleinEcran)
                    max(dp(320), resources.displayMetrics.heightPixels - dp(150))
                else dp(520)
                c.addView(vue.apply {
                    layoutParams = LinearLayout.LayoutParams(-1, hauteurScene).apply { bottomMargin = dp(6) } })
            }
        }
        val sel = uabeaSelection
        val selVue = texteMono(
            if (sel != null) "🎮 Sélection : PathID ${sel.pathId} · ${sel.typeNom}"
            else "🎮 Aucune sélection : touche un objet dans la scène.",
            13f, accentClairHex(), true).apply { setPadding(0, dp(8), 0, dp(2)) }
        uabeaSceneSelVue = selVue
        c.addView(selVue)
        c.addView(texteMono("Glisser = orbite · pincer = zoom · toucher un objet = le sélectionner",
            13f, "#c9c9d1").apply { setPadding(0, dp(4), 0, dp(4)) })
        lateinit var btnEtiq: Button
        btnEtiq = uabeaBouton(if (uabeaEtiquettes) "🏷 Étiquettes : oui" else "🏷 Étiquettes : non") {
            uabeaEtiquettes = !uabeaEtiquettes
            uabeaSceneVueRef?.let { it.etiquettes = uabeaEtiquettes; it.invalidate() }
            btnEtiq.text = if (uabeaEtiquettes) "🏷 Étiquettes : oui" else "🏷 Étiquettes : non"
            uabeaMajStatut(if (uabeaEtiquettes) "🏷 Étiquettes affichées" else "🏷 Étiquettes masquées")
        }
        c.addView(uabeaRangee(btnEtiq,
            uabeaBouton("◎ Recentrer") { uabeaSceneVueRef?.recentrer() },
            uabeaBouton(if (uabeaPleinEcran) "✕ Quitter plein écran" else "⛶ Plein écran paysage") {
                uabeaPleinEcran = !uabeaPleinEcran; afficher()
            }))
        c.addView(uabeaRangee(
            uabeaBouton("🔍 Inspector") { uabeaVue = "inspector"; afficher() },
            uabeaBouton("⧉ Diagnostic Scene") {
                val entreesDiag = uabeaSceneEntrees
                if (entreesDiag == null) uabeaMajStatut("⏳ Scene pas encore chargée", true)
                else {
                    val texte = uSceneDiagnostic(sf, entreesDiag)
                    val presse = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    presse.setPrimaryClip(ClipData.newPlainText("diagnostic scene", texte))
                    uabeaMajStatut("✅ Diagnostic Scene copié — colle-le dans le chat", true)
                }
            }))
        c.addView(uabeaRangee(
            uabeaBouton("🪞 Symétrie X") { uabeaSymetrie(0) },
            uabeaBouton("🪞 Symétrie Y") { uabeaSymetrie(1) },
            uabeaBouton("🪞 Symétrie Z") { uabeaSymetrie(2) }))
        contenu.addView(c)
    }
    private fun uabeaSymetrie(axe: Int) {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        val go = uabeaGoDe(sf, uabeaSelection)
        if (go == null) {
            uabeaMajStatut("⛔ Symétrie : sélectionne d'abord un objet (Hierarchy ou Scene 3D).", true)
            afficher(); return
        }
        val nomAxe = listOf("X", "Y", "Z").getOrElse(axe) { "X" }
        uabeaTache("Symétrie $nomAxe de ${uNomAffiche(sf, go)}…", modifieApres = true) {
            uSymetrie(modele, sf, go, axe) + " — Sauvegarder copie pour écrire."
        }
    }
    private fun uabeaDialogueSymetrie() {
        AlertDialog.Builder(this).setTitle("🪞 Symétrie de la sélection")
            .setItems(arrayOf("🪞 Axe X (gauche / droite)", "🪞 Axe Y (haut / bas)", "🪞 Axe Z (avant / arrière)")) { _, i ->
                uabeaSymetrie(i)
            }
            .setNegativeButton("Annuler", null).show()
    }

    // ── 🧰 Outils ──
    private fun uabeaVueOutils(modele: UModele, sf: USf) {
        val c = carteTerminal("")
        c.addView(texteMono("🧰 OUTILS UABEA", 18f, "#ffffff", true))
        c.addView(texteMono("Mêmes outils que sur PC : recherche globale, OBJ, JSON en lot, sons, textures, composants, matériaux, code, TextMeshPro, symétrie.",
            13f, "#c9c9d1").apply { setPadding(0, dp(6), 0, dp(6)) })
        val boutons = listOf(
            uabeaBouton("🔎 Recherche globale") { uabeaRechercheGlobale() },
            uabeaBouton("📦 Exporter OBJ") { uabeaExporterObj() },
            uabeaBouton("📦 Importer OBJ") { uabeaImporterObjChoix() },
            uabeaBouton("🗂 Exporter JSON (lot)") { uabeaExporterJsonLot() },
            uabeaBouton("🗂 Importer JSON (lot)") { uabeaImporterJsonLotChoix() },
            uabeaBouton("🔊 Sons") { uabeaChargerSons() },
            uabeaBouton("🖼 Galerie textures") { uabeaChargerTextures() },
            uabeaBouton("📜 Copier un composant") { uabeaCopierComposantChoix() },
            uabeaBouton("🎨 Couleurs matériaux") { uabeaDialogueMateriaux() },
            uabeaBouton("💻 Code du script") { uabeaDialogueCode() },
            uabeaBouton("🔤 Créer TextMeshPro") { uabeaDialogueTmp() },
            uabeaBouton("🪞 Symétrie") { uabeaDialogueSymetrie() },
            uabeaBouton("🎮 Scene 3D") {
                uabeaSceneEntrees = null; uabeaSceneCle = ""; uabeaVue = "scene"; afficher() },
            uabeaBouton("👁 Previewer") { uabeaVue = "preview"; afficher() })
        uabeaAjouterRangees(c, boutons)
        contenu.addView(c)
        when (uabeaOutilPanneau) {
            "recherche" -> uabeaPanneauRecherche()
            "sons" -> uabeaPanneauSons()
            "textures" -> uabeaPanneauTextures()
        }
    }
    private fun uabeaRechercheGlobale() {
        val modele = uabeaModele ?: return
        uabeaLireRecherche()
        val q = uabeaRecherche.trim()
        if (q.isEmpty()) {
            uabeaMajStatut("⛔ Recherche globale : écris d'abord un mot dans le champ de recherche en haut.", true)
            afficher(); return
        }
        uabeaTache("Recherche globale de « $q » dans tous les fichiers…") {
            modele.chargerTout(); modele.annoterScripts()
            val resultats = uRechercheGlobale(modele, q)
            uabeaResultatsRecherche = resultats
            uabeaOutilPanneau = "recherche"
            "🔎 ${resultats.size} résultat(s) pour « $q » — touche un résultat pour aller à l'objet."
        }
    }
    private fun uabeaPanneauRecherche() {
        val c = carteTerminal("")
        val resultats = uabeaResultatsRecherche
        c.addView(texteMono("🔎 RÉSULTATS · ${resultats.size}", 18f, "#ffffff", true))
        c.addView(texteMono("Fichier · nom · type — touche un résultat pour l'ouvrir dans l'Inspector.",
            12f, "#a8a8b3").apply { setPadding(0, dp(6), 0, dp(12)) })
        if (resultats.isEmpty()) c.addView(texteMono("Aucun résultat. Essaie un autre mot, ou Load all puis réessaie.",
            14f, "#c9c9d1"))
        for ((fichier, sfRes, obj) in resultats.take(200)) {
            val icone = when (obj.classId) { 1 -> "🧊"; 114, 115 -> "📜"; 28, 213 -> "🖼️"; 83 -> "🔊"; 43 -> "🎮"; else -> "▫" }
            c.addView(uabeaLigne(icone, uNomAffiche(sfRes, obj),
                "$fichier · ${obj.typeNom} · PathID ${obj.pathId}",
                uabeaSelection?.pathId == obj.pathId && uabeaFichier == fichier) {
                uabeaFichier = fichier
                uabeaMajStatut("🔎 ${uNomAffiche(sfRes, obj)} · $fichier")
                uabeaSelectionner(obj, "inspector")
            })
        }
        if (resultats.size > 200) c.addView(texteMono("… et ${resultats.size - 200} autre(s) : précise ta recherche.",
            13f, "#a8a8b3"))
        contenu.addView(c)
    }
    private fun uabeaExporterObj() {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        val cible = uabeaSelection ?: sf.objets.firstOrNull { it.classId == 1 }
        if (cible == null) {
            uabeaMajStatut("⛔ Export OBJ : aucun objet dans $uabeaFichier.", true); afficher(); return
        }
        uabeaEnCours = true; uabeaMajStatut("⏳ Préparation de l'OBJ…"); afficher()
        thread {
            try {
                val texteObj = uExporterObj(modele, sf, cible)
                val titre = uabeaNomFichierSur(uNomAffiche(sf, cible), "objet") + ".obj"
                runOnUiThread {
                    uabeaEnCours = false; uabeaPendingTexte = texteObj
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE); type = "text/plain"
                        putExtra(Intent.EXTRA_TITLE, titre) }
                    startActivityForResult(intent, 4305)
                    afficher()
                }
            } catch (e: Exception) {
                runOnUiThread { uabeaEnCours = false
                    uabeaMajStatut("⛔ Export OBJ impossible : ${e.message}", true); afficher() }
            }
        }
    }
    private fun uabeaImporterObjChoix() {
        val sf = uabeaSf() ?: return
        uabeaPendingParent = uabeaGoDe(sf, uabeaSelection)
        uabeaMajStatut(if (uabeaPendingParent != null)
            "📦 Import OBJ : le modèle ira dans ${uNomAffiche(sf, uabeaPendingParent!!)}"
            else "📦 Import OBJ : le modèle ira à la racine de la scène")
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }
        startActivityForResult(intent, 4306)
    }
    private fun uabeaExporterJsonLot() {
        val modele = uabeaModele ?: return
        uabeaEnCours = true; uabeaMajStatut("⏳ Préparation du JSON en lot…"); afficher()
        thread {
            try {
                modele.chargerTout()
                val octets = uJsonLotExporter(modele)
                runOnUiThread {
                    uabeaEnCours = false; uabeaPendingOctets = octets
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE); type = "application/zip"
                        putExtra(Intent.EXTRA_TITLE,
                            uabeaNomFichierSur(modele.nomSource.substringBeforeLast('.'), "colanet") + "_json.zip") }
                    startActivityForResult(intent, 4307)
                    afficher()
                }
            } catch (e: Exception) {
                runOnUiThread { uabeaEnCours = false
                    uabeaMajStatut("⛔ Export JSON impossible : ${e.message}", true); afficher() }
            }
        }
    }
    private fun uabeaImporterJsonLotChoix() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }
        startActivityForResult(intent, 4308)
    }

    // ── 🔊 Sons ──
    private fun uabeaChargerSons() {
        val modele = uabeaModele ?: return
        uabeaTache("Recherche des sons (AudioClip)…") {
            modele.chargerTout()
            val sons = uAudios(modele)
            uabeaSons = sons; uabeaOutilPanneau = "sons"
            "🔊 ${sons.size} son(s) trouvé(s) — ▶ pour écouter, ⬇ pour exporter."
        }
    }
    private fun uabeaArreterSon(majStatut: Boolean = true) {
        try { uabeaLecteur?.stop() } catch (e: Exception) { }
        try { uabeaLecteur?.release() } catch (e: Exception) { }
        uabeaLecteur = null
        if (majStatut && uabeaSonEnCours.isNotEmpty()) uabeaMajStatut("⏹ Lecture arrêtée : $uabeaSonEnCours")
        uabeaSonEnCours = ""
    }
    private fun uabeaJouerSon(info: UAudioInfo) {
        val modele = uabeaModele ?: return
        uabeaMajStatut("⏳ Préparation de ${info.nom}…"); afficher()
        thread {
            try {
                val octets = uAudioOctets(modele, info)
                    ?: throw UabeaErreur("son introuvable dans le fichier (ressource externe ?)")
                val ext = info.ext.replace(Regex("[^A-Za-z0-9]"), "").ifEmpty { "bin" }
                val fichierTemp = java.io.File(cacheDir, "colanet_son.$ext")
                fichierTemp.writeBytes(octets)
                runOnUiThread {
                    try {
                        uabeaArreterSon(false)
                        val lecteur = android.media.MediaPlayer()
                        lecteur.setDataSource(fichierTemp.absolutePath)
                        lecteur.setOnCompletionListener {
                            uabeaMajStatut("✅ Lecture terminée : ${info.nom}", true)
                            uabeaArreterSon(false); afficher() }
                        lecteur.setOnErrorListener { _, _, _ ->
                            uabeaMajStatut("⛔ Format ${info.ext} non lisible par le téléphone : exporte le son avec ⬇.", true)
                            uabeaArreterSon(false); afficher(); true }
                        lecteur.prepare(); lecteur.start()
                        uabeaLecteur = lecteur; uabeaSonEnCours = info.nom
                        uabeaMajStatut("▶ Lecture : ${info.nom} (${info.ext}, ${info.taille / 1024} Ko)")
                        afficher()
                    } catch (e: Exception) {
                        uabeaMajStatut("⛔ Lecture impossible (${info.ext}) : exporte le son avec ⬇.", true)
                        afficher()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { uabeaMajStatut("⛔ Son illisible : ${e.message}", true); afficher() }
            }
        }
    }
    private fun uabeaExporterSon(info: UAudioInfo) {
        uabeaPendingAudio = info
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE,
                uabeaNomFichierSur(info.nom, "son") + "." +
                    info.ext.replace(Regex("[^A-Za-z0-9]"), "").ifEmpty { "bin" }) }
        startActivityForResult(intent, 4309)
    }
    private fun uabeaPanneauSons() {
        val c = carteTerminal("")
        c.addView(texteMono("🔊 SONS · ${uabeaSons.size}", 18f, "#ffffff", true))
        if (uabeaSonEnCours.isNotEmpty()) {
            c.addView(texteMono("▶ En cours : $uabeaSonEnCours", 14f, accentClairHex(), true)
                .apply { setPadding(0, dp(8), 0, dp(4)) })
            c.addView(uabeaRangee(uabeaBouton("⏹ Arrêter") { uabeaArreterSon(); afficher() }))
        }
        c.addView(texteMono("Touche un son pour l'écouter · ⬇ pour l'exporter en fichier.",
            12f, "#a8a8b3").apply { setPadding(0, dp(6), 0, dp(12)) })
        if (uabeaSons.isEmpty()) c.addView(texteMono("Aucun AudioClip trouvé dans ce fichier Unity.",
            14f, "#c9c9d1"))
        for (info in uabeaSons.take(200)) {
            val rangee = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL }
            val ligne = uabeaLigne("▶", info.nom,
                "${info.fichier} · ${info.ext} · ${info.taille / 1024} Ko",
                uabeaSonEnCours == info.nom) { uabeaJouerSon(info) }
            ligne.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                bottomMargin = dp(8); rightMargin = dp(6) }
            rangee.addView(ligne)
            rangee.addView(uabeaBouton("⬇") { uabeaExporterSon(info) }.apply {
                textSize = 18f; layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply {
                    bottomMargin = dp(8) } })
            c.addView(rangee)
        }
        if (uabeaSons.size > 200) c.addView(texteMono("… et ${uabeaSons.size - 200} autre(s) son(s).",
            13f, "#a8a8b3"))
        contenu.addView(c)
    }

    // ── 🖼 Galerie textures ──
    private fun uabeaChargerTextures() {
        val modele = uabeaModele ?: return
        uabeaTache("Recherche des textures…") {
            modele.chargerTout()
            val textures = uTextures(modele)
            uabeaTextures = textures; uabeaOutilPanneau = "textures"
            uabeaTextureBitmaps.clear(); uabeaTexturesEssayees.clear()
            "🖼 ${textures.size} texture(s) — touche une vignette pour l'agrandir, exporter ou remplacer."
        }
    }
    private fun uabeaCleTexture(info: UTextureInfo) = "${info.fichier}|${info.tex.pathId}"
    private fun uabeaBitmapDepuisPixels(pixels: IntArray, l: Int, h: Int, maxi: Int = 0): Bitmap? {
        if (l <= 0 || h <= 0 || pixels.size < l * h) return null
        var bmp = Bitmap.createBitmap(pixels, l, h, Bitmap.Config.ARGB_8888)
        if (maxi > 0 && (l > maxi || h > maxi)) {
            val echelle = maxi.toFloat() / maxOf(l, h)
            bmp = Bitmap.createScaledBitmap(bmp,
                maxOf(1, (l * echelle).toInt()), maxOf(1, (h * echelle).toInt()), true)
        }
        return bmp
    }
    private fun uabeaPanneauTextures() {
        val modele = uabeaModele
        val c = carteTerminal("")
        c.addView(texteMono("🖼 TEXTURES · ${uabeaTextures.size}", 18f, "#ffffff", true))
        c.addView(texteMono("Touche une texture : plein écran, Exporter PNG, Remplacer par un PNG.",
            12f, "#a8a8b3").apply { setPadding(0, dp(6), 0, dp(12)) })
        if (uabeaTextures.isEmpty()) c.addView(texteMono("Aucune Texture2D trouvée dans ce fichier Unity.",
            14f, "#c9c9d1"))
        val affichees = uabeaTextures.take(90)
        for (groupe in affichees.chunked(3)) {
            val rangee = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) } }
            for (info in groupe) {
                val cellule = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; isClickable = true
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#0a0a0c")); cornerRadius = 36f
                        setStroke(dp(1), Color.parseColor("#26262e")) }
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                        leftMargin = dp(4); rightMargin = dp(4) }
                    setOnClickListener { uabeaDialogueTexture(info) }
                }
                val bmp = uabeaTextureBitmaps[uabeaCleTexture(info)]
                if (bmp != null) {
                    cellule.addView(ImageView(this).apply {
                        setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_CENTER
                        setBackgroundColor(Color.parseColor("#111114"))
                        layoutParams = LinearLayout.LayoutParams(-1, dp(92)) })
                } else {
                    cellule.addView(texteMono("⏳", 22f, accentClairHex(), true).apply {
                        gravity = Gravity.CENTER
                        setBackgroundColor(Color.parseColor("#111114"))
                        layoutParams = LinearLayout.LayoutParams(-1, dp(92)) })
                }
                cellule.addView(texte(info.nom, 12f, "#ffffff", true).apply {
                    maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(0, dp(6), 0, 0) })
                cellule.addView(texte("${info.largeur}×${info.hauteur} · fmt ${info.format}",
                    11f, "#a8a8b3"))
                rangee.addView(cellule)
            }
            repeat(3 - groupe.size) {
                rangee.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
            }
            c.addView(rangee)
        }
        if (uabeaTextures.size > 90) c.addView(texteMono(
            "… ${uabeaTextures.size - 90} texture(s) de plus non affichées (galerie limitée à 90 vignettes).",
            13f, "#a8a8b3"))
        contenu.addView(c)
        // Vignettes en arrière-plan, une seule fois par texture
        if (modele != null && !uabeaTexturesChargement) {
            val aCharger = affichees.filter { uabeaCleTexture(it) !in uabeaTexturesEssayees }
            if (aCharger.isNotEmpty()) {
                uabeaTexturesChargement = true
                thread {
                    for (info in aCharger) {
                        uabeaTexturesEssayees.add(uabeaCleTexture(info))
                        try {
                            val pixels = uTexturePixels(modele, info)
                            val bmp = pixels?.let {
                                uabeaBitmapDepuisPixels(it, info.largeur, info.hauteur, 192) }
                            if (bmp != null) uabeaTextureBitmaps[uabeaCleTexture(info)] = bmp
                        } catch (e: Exception) { }
                    }
                    runOnUiThread {
                        uabeaTexturesChargement = false
                        if (page == "uabea" && uabeaVue == "outils" && uabeaOutilPanneau == "textures")
                            afficher()
                    }
                }
            }
        }
    }
    private fun uabeaDialogueTexture(info: UTextureInfo) {
        val modele = uabeaModele ?: return
        uabeaMajStatut("⏳ Décodage de ${info.nom}…"); afficher()
        thread {
            try {
                val pixels = uTexturePixels(modele, info)
                val bmp = pixels?.let { uabeaBitmapDepuisPixels(it, info.largeur, info.hauteur, 1024) }
                runOnUiThread {
                    uabeaMajStatut(if (bmp != null) "🖼 ${info.nom} · ${info.largeur}×${info.hauteur}"
                        else "⛔ Texture ${info.nom} non décodable (format ${info.format}).")
                    val vue = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setBackgroundColor(Color.BLACK)
                        setPadding(dp(18), dp(14), dp(18), dp(14)) }
                    if (bmp != null) vue.addView(ImageView(this).apply {
                        setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_CENTER
                        setBackgroundColor(Color.parseColor("#111114"))
                        layoutParams = LinearLayout.LayoutParams(-1, dp(420)) })
                    else vue.addView(texteMono("⛔ Aperçu impossible pour ce format de texture.\nTu peux quand même essayer Remplacer par un PNG.",
                        14f, "#c9c9d1"))
                    vue.addView(texteMono("${info.fichier} · ${info.largeur}×${info.hauteur} · format Unity ${info.format} · PathID ${info.tex.pathId}",
                        12f, "#a8a8b3").apply { setPadding(0, dp(10), 0, dp(4)) })
                    var dialogue: AlertDialog? = null
                    vue.addView(uabeaRangee(
                        uabeaBouton("⬇ Exporter PNG") {
                            dialogue?.dismiss(); uabeaPendingTexture = info
                            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE); type = "image/png"
                                putExtra(Intent.EXTRA_TITLE,
                                    uabeaNomFichierSur(info.nom, "texture") + ".png") }
                            startActivityForResult(intent, 4311)
                        },
                        uabeaBouton("🖼 Remplacer par PNG") {
                            dialogue?.dismiss(); uabeaPendingTexture = info
                            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE); type = "image/*" }
                            startActivityForResult(intent, 4310)
                        }))
                    vue.addView(uabeaRangee(uabeaBouton("Fermer") { dialogue?.dismiss() }))
                    dialogue = AlertDialog.Builder(this)
                        .setTitle("🖼 ${info.nom}")
                        .setView(ScrollView(this).apply { addView(vue) })
                        .show()
                    afficher()
                }
            } catch (e: Exception) {
                runOnUiThread { uabeaMajStatut("⛔ Texture illisible : ${e.message}", true); afficher() }
            }
        }
    }

    // ── Choix recherchable borné (copier composant, etc.) ──
    private fun uabeaDialogueChoixRecherchable(titre: String,
                                               choix: List<Pair<String, () -> Unit>>) {
        val vue = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK)
            setPadding(dp(16), dp(12), dp(16), dp(12)) }
        val champ = EditText(this).apply {
            hint = "Rechercher…"; textSize = 16f
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); setSingleLine(true)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0a0a0c")); cornerRadius = 36f
                setStroke(dp(1), accentInt()) }
            setPadding(dp(16), dp(12), dp(16), dp(12)) }
        vue.addView(champ)
        val liste = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val defile = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(420)); addView(liste) }
        vue.addView(defile)
        var dialogue: AlertDialog? = null
        fun remplir() {
            liste.removeAllViews()
            val q = champ.text.toString().trim().lowercase()
            val filtres = choix.filter { q.isEmpty() || it.first.lowercase().contains(q) }
            for ((libelle, action) in filtres.take(100)) {
                liste.addView(uabeaLigne("▫", libelle, "", false) {
                    dialogue?.dismiss(); action() })
            }
            if (filtres.isEmpty()) liste.addView(texteMono("Aucun résultat pour « $q ».",
                14f, "#c9c9d1").apply { setPadding(0, dp(12), 0, 0) })
            if (filtres.size > 100) liste.addView(texteMono(
                "… ${filtres.size - 100} de plus : précise ta recherche.", 13f, "#a8a8b3"))
        }
        champ.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { remplir() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c2: Int) { }
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c2: Int) { }
        })
        remplir()
        dialogue = AlertDialog.Builder(this).setTitle(titre).setView(vue)
            .setNegativeButton("Annuler", null).show()
    }
    private fun uabeaCopierComposantChoix() {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        val sel = uabeaSelection
        if (sel == null) {
            uabeaMajStatut("⛔ Copier un composant : sélectionne d'abord un objet ou un composant.", true)
            afficher(); return
        }
        fun choisirCible(source: UObjet) {
            val cibles = sf.objets.filter { it.classId == 1 }
                .sortedBy { uNomAffiche(sf, it).lowercase() }
            if (cibles.isEmpty()) {
                uabeaMajStatut("⛔ Aucun GameObject cible dans $uabeaFichier.", true); afficher(); return
            }
            uabeaDialogueChoixRecherchable("📜 Copier vers quel objet ?",
                cibles.map { go ->
                    "${uNomAffiche(sf, go)} · PathID ${go.pathId}" to {
                        uabeaTache("Copie du composant vers ${uNomAffiche(sf, go)}…",
                            modifieApres = true) {
                            uCopierComposant(modele, sf, source, go) +
                                " — Sauvegarder copie pour écrire."
                        }
                    }
                })
        }
        if (sel.classId != 1) { choisirCible(sel); return }
        val composants = uComposants(sf, sel).filter { it.classId != 4 && it.classId != 224 }
        if (composants.isEmpty()) {
            uabeaMajStatut("⛔ ${uNomAffiche(sf, sel)} n'a aucun composant copiable (hors Transform).", true)
            afficher(); return
        }
        uabeaDialogueChoixRecherchable("📜 Quel composant copier ?",
            composants.map { comp ->
                val nom = if (comp.classId == 114) comp.scriptNom.ifEmpty { "MonoBehaviour" }
                    else comp.typeNom
                "$nom · PathID ${comp.pathId}" to { choisirCible(comp) }
            })
    }

    // ── 🎨 Couleurs matériaux + palette ──
    private val uabeaPalette = listOf(
        "🔴 Rouge" to "#ff2d3f", "🔵 Bleu" to "#2f7bff", "🟢 Vert" to "#2ee66b",
        "🟡 Jaune" to "#ffd21e", "🟠 Orange" to "#ff8a1e", "🩷 Rose" to "#ff4da6",
        "🟣 Violet" to "#b04dff", "🩵 Cyan" to "#1ee6ff", "⚪ Blanc" to "#ffffff",
        "⚫ Noir" to "#000000", "🩶 Gris" to "#888888", "🟤 Marron" to "#8a5a2b")
    private fun uabeaDialogueCouleur(titre: String, actuel: Int?, onChoisi: (Int) -> Unit) {
        val noms = (uabeaPalette.map { "${it.first}  ${it.second}" } +
            "✏️ Hexadécimal… (#RRGGBB)").toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(titre + if (actuel != null) " · actuelle ${hex(actuel)}" else "")
            .setItems(noms) { _, i ->
                if (i < uabeaPalette.size) {
                    onChoisi(Color.parseColor(uabeaPalette[i].second) or (0xFF shl 24))
                } else {
                    val champ = EditText(this).apply {
                        setText(if (actuel != null) hex(actuel) else "#ff2d3f")
                        hint = "#RRGGBB"; textSize = 18f; setTextColor(Color.WHITE)
                        setSingleLine(true) }
                    AlertDialog.Builder(this).setTitle("🎨 Couleur hexadécimale")
                        .setView(champ)
                        .setPositiveButton("OK") { _, _ ->
                            try {
                                val brut = champ.text.toString().trim().removePrefix("#")
                                val valeur = brut.toLong(16)
                                val argb = when (brut.length) {
                                    6 -> (0xFF000000L or valeur).toInt()
                                    8 -> valeur.toInt()
                                    else -> throw UabeaErreur("format #RRGGBB attendu")
                                }
                                onChoisi(argb)
                            } catch (e: Exception) {
                                uabeaMajStatut("⛔ Couleur invalide : écris par exemple #ff2d3f", true)
                                afficher()
                            }
                        }
                        .setNegativeButton("Annuler", null).show()
                }
            }
            .setNegativeButton("Annuler", null).show()
    }
    private fun uabeaDialogueMateriaux() {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        val go = uabeaGoDe(sf, uabeaSelection)
        if (go == null) {
            uabeaMajStatut("⛔ Matériaux : sélectionne d'abord un objet (Hierarchy ou Scene 3D).", true)
            afficher(); return
        }
        uabeaEnCours = true; uabeaMajStatut("⏳ Recherche des matériaux de ${uNomAffiche(sf, go)}…")
        afficher()
        thread {
            try {
                val materiaux = uMateriauxObjet(modele, sf, go)
                runOnUiThread {
                    uabeaEnCours = false
                    if (materiaux.isEmpty()) {
                        uabeaMajStatut("⛔ Aucun matériau trouvé sur ${uNomAffiche(sf, go)}.", true)
                        afficher(); return@runOnUiThread
                    }
                    uabeaMajStatut("🎨 ${materiaux.size} matériau(x) sur ${uNomAffiche(sf, go)} — touche-en un pour changer sa couleur.")
                    val vue = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK)
                        setPadding(dp(16), dp(12), dp(16), dp(12)) }
                    var dialogue: AlertDialog? = null
                    for ((sfMat, mat) in materiaux) {
                        val couleur = try { uCouleurMateriau(sfMat, mat) } catch (e: Exception) { null }
                        val rangee = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                            isClickable = true
                            background = GradientDrawable().apply {
                                setColor(Color.parseColor("#0a0a0c")); cornerRadius = 36f
                                setStroke(dp(1), Color.parseColor("#26262e")) }
                            setPadding(dp(14), dp(12), dp(14), dp(12))
                            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                                bottomMargin = dp(8) }
                            setOnClickListener {
                                dialogue?.dismiss()
                                uabeaDialogueCouleur("🎨 ${uNomAffiche(sfMat, mat)}", couleur) { argb ->
                                    uabeaTache("Couleur ${hex(argb)} sur ${uNomAffiche(sfMat, mat)}…",
                                        modifieApres = true) {
                                        uReglerCouleurMateriau(sfMat, mat, argb) +
                                            " — Sauvegarder copie pour écrire."
                                    }
                                }
                            } }
                        rangee.addView(View(this).apply {
                            background = GradientDrawable().apply {
                                setColor(couleur ?: Color.parseColor("#33333c"))
                                cornerRadius = 999f; setStroke(dp(2), Color.WHITE) }
                            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                                rightMargin = dp(14) } })
                        val textes = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
                        textes.addView(texte(uNomAffiche(sfMat, mat), 16f, "#ffffff", true))
                        textes.addView(texte(
                            if (couleur != null) "Couleur actuelle ${hex(couleur)} · ${sfMat.nom}"
                            else "Couleur inconnue · ${sfMat.nom}", 12f, "#a8a8b3"))
                        rangee.addView(textes)
                        rangee.addView(texte("›", 24f, accentClairHex(), true))
                        vue.addView(rangee)
                    }
                    dialogue = AlertDialog.Builder(this)
                        .setTitle("🎨 Matériaux de ${uNomAffiche(sf, go)}")
                        .setView(ScrollView(this).apply { addView(vue) })
                        .setNegativeButton("Fermer", null).show()
                    afficher()
                }
            } catch (e: Exception) {
                runOnUiThread { uabeaEnCours = false
                    uabeaMajStatut("⛔ Matériaux illisibles : ${e.message}", true); afficher() }
            }
        }
    }

    // ── 💻 Code du script ──
    private fun uabeaDialogueCode() {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        val sel = uabeaSelection
        val cible: UObjet? = when {
            sel == null -> null
            sel.classId == 114 || sel.classId == 115 -> sel
            sel.classId == 1 -> uComposants(sf, sel).firstOrNull { it.classId == 114 }
            else -> null
        }
        if (cible == null) {
            uabeaMajStatut("⛔ Code du script : sélectionne un script (📜) dans Hierarchy, Assets ou Inspector.", true)
            afficher(); return
        }
        uabeaEnCours = true; uabeaMajStatut("⏳ Lecture du code du script…"); afficher()
        thread {
            try {
                modele.chargerScripts(); modele.annoterScripts()
                val code = uCodeScript(modele, sf, cible)
                val nomScript = cible.scriptNom.ifEmpty { uNomAffiche(sf, cible) }
                runOnUiThread {
                    uabeaEnCours = false
                    uabeaMajStatut("💻 Code de $nomScript (${code.length} caractères)")
                    val vue = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK)
                        setPadding(dp(16), dp(12), dp(16), dp(12)) }
                    val defile = ScrollView(this).apply {
                        layoutParams = LinearLayout.LayoutParams(-1, dp(440))
                        addView(texteMono(code.ifEmpty { "(code vide ou non retrouvé dans ce fichier)" },
                            12f, "#ffffff")) }
                    vue.addView(defile)
                    var dialogue: AlertDialog? = null
                    vue.addView(uabeaRangee(
                        uabeaBouton("📋 Copier") {
                            val presse = getSystemService(Context.CLIPBOARD_SERVICE)
                                as android.content.ClipboardManager
                            presse.setPrimaryClip(android.content.ClipData.newPlainText("script", code))
                            uabeaMajStatut("✅ Code de $nomScript copié.", true)
                        },
                        uabeaBouton("⬇ Exporter .cs") {
                            dialogue?.dismiss(); uabeaPendingTexte = code
                            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE); type = "text/plain"
                                putExtra(Intent.EXTRA_TITLE,
                                    uabeaNomFichierSur(nomScript, "Script") + ".cs") }
                            startActivityForResult(intent, 4312)
                        }))
                    vue.addView(uabeaRangee(uabeaBouton("Fermer") { dialogue?.dismiss() }))
                    dialogue = AlertDialog.Builder(this).setTitle("💻 $nomScript")
                        .setView(vue).show()
                    afficher()
                }
            } catch (e: Exception) {
                runOnUiThread { uabeaEnCours = false
                    uabeaMajStatut("⛔ Code illisible : ${e.message}", true); afficher() }
            }
        }
    }

    // ── 🔤 TextMeshPro ──
    private fun uabeaDialogueTmp() {
        val modele = uabeaModele ?: return; val sf = uabeaSf() ?: return
        val parent = uabeaGoDe(sf, uabeaSelection)
        var couleurChoisie = Color.parseColor("#ffffff") or (0xFF shl 24)
        val vue = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK)
            setPadding(dp(18), dp(14), dp(18), dp(14)) }
        vue.addView(texteMono(
            if (parent != null) "Parent : ${uNomAffiche(sf, parent)}"
            else "Parent : racine de la scène (sélectionne un objet pour le mettre dedans)",
            13f, "#c9c9d1").apply { setPadding(0, 0, 0, dp(10)) })
        fun champTmp(libelle: String, valeur: String): EditText {
            vue.addView(texteMono(libelle, 12f, accentClairHex(), true)
                .apply { setPadding(0, dp(8), 0, dp(6)) })
            val champ = EditText(this).apply {
                setText(valeur); textSize = 17f; setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY); setSingleLine(true)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0a0a0c")); cornerRadius = 36f
                    setStroke(dp(1), accentInt()) }
                setPadding(dp(16), dp(12), dp(16), dp(12)) }
            vue.addView(champ)
            return champ
        }
        val champTexte = champTmp("TEXTE", "Texte")
        val champTaille = champTmp("TAILLE", "36")
        vue.addView(texteMono("COULEUR", 12f, accentClairHex(), true)
            .apply { setPadding(0, dp(12), 0, dp(8)) })
        val rangeeCouleurs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val pastilles = mutableListOf<View>()
        fun majPastilles() {
            for ((i, pastille) in pastilles.withIndex()) {
                val argb = Color.parseColor(uabeaPalette[i].second) or (0xFF shl 24)
                pastille.background = GradientDrawable().apply {
                    setColor(argb); cornerRadius = 999f
                    setStroke(if (argb == couleurChoisie) dp(4) else dp(1),
                        if (argb == couleurChoisie) accentInt() else Color.parseColor("#555560")) }
            }
        }
        for ((_, hexCouleur) in uabeaPalette) {
            val pastille = View(this).apply {
                isClickable = true
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
                    rightMargin = dp(8) }
                setOnClickListener {
                    couleurChoisie = Color.parseColor(hexCouleur) or (0xFF shl 24)
                    majPastilles()
                } }
            pastilles.add(pastille); rangeeCouleurs.addView(pastille)
        }
        majPastilles()
        vue.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; addView(rangeeCouleurs) })
        var dialogue: AlertDialog? = null
        vue.addView(uabeaRangee(
            uabeaBouton("🔤 Créer", true) {
                val texteTmp = champTexte.text.toString().ifBlank { "Texte" }
                val taille = champTaille.text.toString().replace(',', '.').toFloatOrNull()
                if (taille == null || taille <= 0f) {
                    uabeaMajStatut("⛔ Taille invalide : écris un nombre, par exemple 36.", true)
                    return@uabeaBouton
                }
                dialogue?.dismiss()
                uabeaEnCours = true; uabeaMajStatut("⏳ Création du TextMeshPro…"); afficher()
                thread {
                    try {
                        val nouveau = uCreerTextMeshPro(modele, sf, parent, texteTmp, taille,
                            couleurChoisie)
                        runOnUiThread {
                            uabeaEnCours = false; modele.modifie = true; uabeaInvaliderCaches()
                            uabeaMajStatut("✅ TextMeshPro « $texteTmp » créé — Sauvegarder copie pour écrire.", true)
                            uabeaSelectionner(nouveau, "inspector")
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            uabeaEnCours = false
                            uabeaMajStatut("⛔ TextMeshPro impossible : ${e.message ?: "aucun modèle TextMeshPro dans ce fichier"}", true)
                            afficher()
                        }
                    }
                }
            },
            uabeaBouton("Annuler") { dialogue?.dismiss() }))
        dialogue = AlertDialog.Builder(this).setTitle("🔤 Créer un TextMeshPro")
            .setView(ScrollView(this).apply { addView(vue) }).show()
    }

}
