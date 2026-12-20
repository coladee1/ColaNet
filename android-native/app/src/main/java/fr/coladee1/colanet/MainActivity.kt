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
    private var captureFichier = ""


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
        racine.addView(ScrollView(this).apply {
            addView(contenu)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 12 }
        })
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

    private fun afficher() {
        val changementPage = page != pagePrecedente
        val ordreNav = listOf("dashboard", "stats", "appareils", "plus")
        val indexNav = ordreNav.indexOf(page).let { if (it < 0) navIndexPrecedent else it }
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
        // Pilule active qui glisse jusqu'a l'onglet choisi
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
            "stats" to ("Statistiques" to "Suivez les performances de votre réseau."),
            "historique" to ("Historique" to "Consommation et présence, jour par jour"),
            "plus" to ("Réglages" to "Thèmes, Wi-Fi et réglages"))
        val (titrePage, sousTitre) = titres[page] ?: ("ColaNet" to "")
        if (page == "dashboard") {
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
            "bluetooth" -> pageBluetooth(); "limiteur" -> pageLimiteur(); "capture" -> pageCapture(); "internet" -> pageInternet(); "stats" -> pageStats(); "historique" -> pageHistorique(); else -> pagePlus()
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
            arrayOf("📱", "Appareils", "Qui est connecté", "appareils"))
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
                "Gérer", "1", "appareils"))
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
}
