package fr.coladee1.colanet

// Parité UABEA mobile / PC (ColaNet 1.4.2 : Scene mobile corrigée —
// cadrage percentile, clip frustum, budget objets entiers, étiquettes limitées) : Scene 3D réelle, recherche
// globale, OBJ, JSON en lot, sons, textures, matériaux, scripts,
// symétrie et TextMeshPro. Aucune dépendance nouvelle, minSdk 21.
// Rendu Scene : gris neutre 0.82, aucune texture plaquée, aucune
// couleur de matériau, aucun sélecteur de qualité (choix de cola).

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class UGeo(val positions: FloatArray, val normals: FloatArray?, val uvs: FloatArray?, val tris: IntArray, val nom: String)
data class USceneEntree(val go: UObjet, val geo: UGeo?, val matrice: FloatArray, val nom: String, val actif: Boolean,
                        val rejetee: Boolean = false)

// ───────────────────────── helpers généraux ─────────────────────────

private fun upCleFichier(nom: String): String {
    var t = nom.replace('\\', '/').trim().lowercase().substringAfterLast('/')
    for (ext in listOf(".assets", ".unity3d", ".bundle", ".assetbundle"))
        if (t.endsWith(ext)) { t = t.dropLast(ext.length); break }
    return t
}

private fun upEstBuiltin(chemin: String): Boolean =
    upCleFichier(chemin) in listOf("unity default resources", "unity_default_resources")

private val UP_BUILTIN = mapOf(10202L to "Cube", 10206L to "Cylinder", 10207L to "Sphere",
    10208L to "Capsule", 10209L to "Plane", 10210L to "Quad")

private fun upChargerConteneurs(modele: UModele) {
    for (nom in modele.nomsFichiers()) {
        val cle = upCleFichier(nom)
        if (!modele.estRessource(nom) && (cle.startsWith("sharedassets") ||
                cle in listOf("resources", "globalgamemanagers", "unity_builtin_extra")))
            modele.charger(nom)
    }
}

/** Fichiers candidats pour un PPtr external, chargés au passage. */
private fun upCandidatsExternal(modele: UModele, sf: USf, fileId: Int, classe: Int?): List<USf> {
    if (fileId == 0) return listOf(sf)
    val chemin = sf.externals.getOrNull(fileId - 1)?.chemin ?: ""
    val segments = chemin.replace('\\', '/').split('/').filter { it.isNotEmpty() }
    val cles = segments.map { upCleFichier(it) }.filter { it.isNotEmpty() }.toMutableSet()
    Regex("(sharedassets\\d+|resources|unity_builtin_extra|globalgamemanagers|level\\d+)")
        .findAll(chemin.lowercase()).forEach { cles.add(upCleFichier(it.value)) }
    val trouves = mutableListOf<USf>()
    for (nom in modele.nomsFichiers()) {
        if (modele.estRessource(nom)) continue
        val exact = segments.isNotEmpty() && nom.equals(segments.last(), true)
        if (exact || upCleFichier(nom) in cles) modele.charger(nom)?.let { trouves.add(it) }
    }
    if (trouves.isEmpty() && classe == 43) {
        upChargerConteneurs(modele)
        for ((nom, autre) in modele.fichiers) {
            val cle = upCleFichier(nom)
            if (cle.startsWith("sharedassets") || cle in listOf("resources", "globalgamemanagers", "unity_builtin_extra"))
                trouves.add(autre)
        }
    }
    return trouves
}

/** Résout un PPtr vers (fichier, objet) de la classe demandée, ou null. */
private fun upResoudre(modele: UModele, sf: USf, fileId: Int, pathId: Long, classe: Int): Pair<USf, UObjet>? {
    if (pathId == 0L) return null
    if (fileId == 0) {
        sf.parPath(pathId)?.takeIf { it.classId == classe }?.let { return sf to it }
    } else {
        for (candidat in upCandidatsExternal(modele, sf, fileId, classe)) {
            candidat.parPath(pathId)?.takeIf { it.classId == classe }?.let { return candidat to it }
        }
    }
    // Repli PathID unique de la bonne classe parmi les fichiers chargés,
    // puis après chargement des conteneurs (meshes/materials y vivent).
    fun unique(): Pair<USf, UObjet>? {
        val memes = modele.fichiers.values.mapNotNull { f ->
            f.parPath(pathId)?.takeIf { it.classId == classe }?.let { f to it }
        }
        if (memes.size == 1) return memes[0]
        val conteneurs = memes.filter { upCleFichier(it.first.nom).startsWith("sharedassets") }
        return if (conteneurs.size == 1) conteneurs[0] else null
    }
    unique()?.let { return it }
    upChargerConteneurs(modele)
    return unique()
}

/** PPtr (fileId, pathId, offset) : champs décodés d'abord, puis scan payload aligné 4. */
private fun upPptrs(sf: USf, o: UObjet): List<Triple<Int, Long, Int>> {
    val sortie = mutableListOf<Triple<Int, Long, Int>>()
    val vus = mutableSetOf<Pair<Int, Long>>()
    fun ajouter(file: Int, path: Long, offset: Int) {
        if (path != 0L && vus.add(file to path)) sortie.add(Triple(file, path, offset))
    }
    fun parcourir(v: Any?, profondeur: Int) {
        if (profondeur > 6) return
        when (v) {
            is Map<*, *> -> {
                val path = (v["\$pptr"] as? Number)?.toLong()
                if (path != null) ajouter((v["file"] as? Number)?.toInt() ?: 0, path, -1)
                else for (valeur in v.values) parcourir(valeur, profondeur + 1)
            }
            is List<*> -> for (item in v.take(512)) parcourir(item, profondeur + 1)
        }
    }
    try { uDecoderObjet(sf, o, complet = false); parcourir(o.champs, 0) } catch (e: Exception) { }
    val maxFile = max(sf.externals.size, 0)
    var pos = 0
    while (pos + 12 <= o.payload.size) {
        val file = uLireI32(o.payload, pos, sf.le)
        if (file in 0..maxFile) {
            val path = uLireI64(o.payload, pos + 4, sf.le)
            if (path != 0L && abs(path) < (1L shl 62)) ajouter(file, path, pos)
        }
        pos += 4
    }
    return sortie
}

private fun upNomBrut(sf: USf, o: UObjet): String {
    if (o.classId == 1) upParserGo(sf, o)?.nom?.takeIf { it.isNotEmpty() }?.let { return it }
    try {
        uDecoderObjet(sf, o, complet = false)
        (o.champs?.get("m_Name") as? String)?.takeIf { it.isNotEmpty() }?.let { return it }
    } catch (e: Exception) { }
    return uNomObjet(o.payload, sf.le).ifEmpty { "${o.typeNom} #${o.pathId}" }
}


/** Parse GO robuste (pas 16 puis 12, nom imprimable et composants résolus exigés). */
private class UpGoParse(val composants: List<UObjet>, val nom: String, val actif: Boolean)
private fun upParserGo(sf: USf, go: UObjet): UpGoParse? {
    val payload = go.payload
    if (payload.size < 4) return null
    val compte = uLireI32(payload, 0, sf.le)
    if (compte !in 0..512) return null
    var meilleur: UpGoParse? = null
    var meilleurScore = -1
    for (pas in listOf(16, 12)) {
        val posNom = 4 + compte * pas + 4
        if (posNom + 4 > payload.size) continue
        val (nom, finNom) = uLireChaine(payload, posNom, sf.le)
        if (nom.isEmpty() || nom.any { it.code < 32 }) continue
        val composants = mutableListOf<UObjet>()
        for (i in 0 until compte) {
            val base = 4 + i * pas + if (pas == 16) 4 else 0
            val ptr = uPptr(payload, base, sf.le) ?: continue
            if (ptr.first == 0) sf.parPath(ptr.second)?.let { composants.add(it) }
        }
        var score = composants.size * 10 + nom.length
        if (composants.size == compte) score += 1000
        val actif = if (finNom + 3 <= payload.size) payload[finNom + 2].toInt() != 0 else true
        if (score > meilleurScore) { meilleurScore = score; meilleur = UpGoParse(composants, nom, actif) }
    }
    return meilleur
}
private fun upComposants(sf: USf, go: UObjet): List<UObjet> =
    upParserGo(sf, go)?.composants ?: uComposants(sf, go)
private fun upTransformDe(sf: USf, go: UObjet): UObjet? =
    upComposants(sf, go).firstOrNull { it.classId == 4 || it.classId == 224 }
private fun upEnfants(sf: USf, go: UObjet): List<UObjet> {
    val tr = upTransformDe(sf, go) ?: return emptyList()
    if (tr.payload.size < 56) return uEnfants(sf, go)
    val compte = uLireI32(tr.payload, 52, sf.le)
    if (compte !in 0..100000 || 56 + compte * 12 > tr.payload.size) return uEnfants(sf, go)
    val sortie = mutableListOf<UObjet>()
    for (i in 0 until compte) {
        val ptr = uPptr(tr.payload, 56 + i * 12, sf.le) ?: continue
        if (ptr.first != 0) continue
        val trEnfant = sf.parPath(ptr.second) ?: continue
        val goPtr = uPptr(trEnfant.payload, 0, sf.le) ?: continue
        if (goPtr.first == 0) sf.parPath(goPtr.second)?.takeIf { it.classId == 1 }?.let { sortie.add(it) }
    }
    return sortie
}
private fun upActifGo(sf: USf, go: UObjet): Boolean = upParserGo(sf, go)?.actif ?: true

/** Slice .resS désignée par un StreamingInfo du payload, ou null. */
private class UpStream(val data: ByteArray, val noeudIndex: Int, val offset: Long, val infoPos: Int)
private fun upStreamSlice(modele: UModele, payload: ByteArray, le: Boolean): UpStream? {
    val bundle = modele.bundle ?: return null
    // m_StreamData décodé si présent : chemin cherché dans le payload ci-dessous.
    val bas = String(payload, Charsets.ISO_8859_1).lowercase()
    var meilleur: UpStream? = null
    var meilleurScore = -1
    for ((index, noeud) in bundle.noeuds.withIndex()) {
        val nomRes = noeud.nom.replace('\\', '/').substringAfterLast('/')
        val nomBas = nomRes.lowercase()
        if (!nomBas.endsWith(".ress") && !nomBas.endsWith(".resource")) continue
        var depart = 0
        while (true) {
            val posNom = bas.indexOf(nomBas, depart)
            if (posNom < 0) break
            depart = posNom + 1
            for (debutChaine in max(0, posNom - 512)..posNom) {
                if (debutChaine + 4 > payload.size) continue
                val longueur = uLireI32(payload, debutChaine, le)
                val debutTexte = debutChaine + 4
                if (longueur < nomRes.length || longueur > 1024 || debutTexte > posNom ||
                    debutTexte + longueur < posNom + nomRes.length ||
                    debutTexte + longueur > payload.size) continue
                var imprimable = true
                for (i in debutTexte until debutTexte + longueur) {
                    val b = payload[i].toInt() and 0xff
                    if (b < 32 || b > 126) { imprimable = false; break }
                }
                if (!imprimable) continue
                for (tailleOffset in listOf(8, 4)) {
                    val debutInfo = debutChaine - 4 - tailleOffset
                    if (debutInfo < 0) continue
                    val offset = if (tailleOffset == 8) uLireI64(payload, debutInfo, le)
                        else uLireI32(payload, debutInfo, le).toLong() and 0xffffffffL
                    val taille = uLireI32(payload, debutInfo + tailleOffset, le).toLong() and 0xffffffffL
                    if (taille <= 0 || taille > 512L * 1024 * 1024 || offset < 0 || offset > 512L * 1024 * 1024) continue
                    val data = try { bundle.noeudData(index) } catch (e: Exception) { continue }
                    if (offset + taille > data.size) continue
                    val score = longueur + if (tailleOffset == 8) 1000 else 0
                    if (score > meilleurScore) {
                        meilleurScore = score
                        meilleur = UpStream(
                            data.copyOfRange(offset.toInt(), (offset + taille).toInt()),
                            index, offset, debutInfo)
                    }
                }
            }
        }
    }
    return meilleur
}

// ───────────────────────── Mesh réel (port du PC) ─────────────────────────

private data class UpCanal(val stream: Int, val offset: Int, val format: Int, val dimension: Int)
private data class UpSous(val firstByte: Long, val indexCount: Int, val topology: Int, val baseVertex: Int)

private val UP_TAILLE_FORMAT = intArrayOf(4, 2, 1, 1, 2, 2, 1, 1, 2, 2, 4, 4)

private fun upFormatReel(format: Int, sf: USf): Int {
    val majeur = sf.unityVersion.substringBefore('.').toIntOrNull() ?: 2019
    if (majeur >= 2019 || majeur >= 6000) return format
    if (majeur >= 2017) return when (format) {
        0 -> 0; 1 -> 1; 2 -> 2; 3 -> 2; 4 -> 3; 5 -> 4; 6 -> 5; 7 -> 6
        8 -> 7; 9 -> 8; 10 -> 9; 11 -> 10; 12 -> 11; else -> format
    }
    return when (format) { 0 -> 0; 1 -> 1; 2 -> 2; 3 -> 6; 4 -> 10; else -> format }
}

private fun upHalf(bits: Int): Float {
    val signe = if (bits and 0x8000 != 0) -1f else 1f
    val exposant = (bits shr 10) and 0x1f
    val fraction = bits and 0x3ff
    return when {
        exposant == 0 -> signe * (fraction / 1024f) * 2f.pow(-14)
        exposant == 31 -> if (fraction == 0) signe * Float.POSITIVE_INFINITY else Float.NaN
        else -> signe * (1f + fraction / 1024f) * 2f.pow(exposant - 15)
    }
}

private fun upValeurCanal(data: ByteArray, pos: Int, format: Int, le: Boolean): Float {
    val ordre = if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN
    val bb = ByteBuffer.wrap(data, pos, UP_TAILLE_FORMAT[format]).order(ordre)
    return when (format) {
        0 -> bb.float
        1 -> upHalf(bb.short.toInt() and 0xffff)
        2 -> (bb.get().toInt() and 0xff) / 255f
        3 -> max(-1f, bb.get().toInt() / 127f)
        4 -> (bb.short.toInt() and 0xffff) / 65535f
        5 -> max(-1f, bb.short.toInt() / 32767f)
        6 -> (bb.get().toInt() and 0xff).toFloat()
        7 -> bb.get().toInt().toFloat()
        8 -> (bb.short.toInt() and 0xffff).toFloat()
        9 -> bb.short.toInt().toFloat()
        10 -> (bb.int.toLong() and 0xffffffffL).toFloat()
        else -> bb.int.toFloat()
    }
}

/** (besoin octets, stride par stream) — streams alignés 16. */
private fun upBesoinVertex(compte: Int, canaux: List<UpCanal>): Pair<Long, Map<Int, Int>> {
    val streams = mutableMapOf<Int, Int>()
    for (c in canaux) {
        if (c.dimension == 0) continue
        val fin = c.offset + c.dimension * UP_TAILLE_FORMAT[c.format]
        streams[c.stream] = max(streams[c.stream] ?: 0, fin)
    }
    var curseur = 0L; var besoin = 0L
    for (stream in streams.keys.sorted()) {
        val stride = streams[stream]!!
        if (compte > 0) besoin = max(besoin, curseur + compte.toLong() * stride)
        curseur += compte.toLong() * stride
        curseur = (curseur + 15) / 16 * 16
    }
    return besoin to streams
}

private fun upLireSommets(data: ByteArray, compte: Int, canauxBruts: List<UpCanal>, sf: USf):
        Triple<FloatArray, FloatArray?, FloatArray?> {
    val canaux = canauxBruts.map { it.copy(format = upFormatReel(it.format, sf)) }
    val parSemantique = mutableMapOf<Int, UpCanal>()
    for ((i, c) in canaux.withIndex()) {
        if (c.dimension == 0) continue
        if (c.dimension > 4 || c.format !in 0..11) throw UabeaErreur("mesh : canal $i invalide")
        parSemantique[i] = c
    }
    val canalPos = parSemantique[0] ?: throw UabeaErreur("mesh : canal position absent")
    if (canalPos.dimension < 3) throw UabeaErreur("mesh : positions non 3D")
    val (besoin, streams) = upBesoinVertex(compte, canaux)
    if (besoin > data.size) throw UabeaErreur("mesh : vertex buffer trop petit (${data.size} < $besoin)")
    val debuts = mutableMapOf<Int, Long>()
    var curseur = 0L
    for (stream in streams.keys.sorted()) {
        debuts[stream] = curseur
        curseur += compte.toLong() * streams[stream]!!
        curseur = (curseur + 15) / 16 * 16
    }
    fun lire(semantique: Int, composantes: Int): FloatArray? {
        val canal = parSemantique[semantique] ?: return null
        if (canal.dimension < composantes) return null
        val stride = streams[canal.stream] ?: return null
        val debut = debuts[canal.stream] ?: return null
        val taille = UP_TAILLE_FORMAT[canal.format]
        val sortie = FloatArray(compte * composantes)
        for (i in 0 until compte) {
            val base = (debut + i.toLong() * stride + canal.offset).toInt()
            for (j in 0 until composantes)
                sortie[i * composantes + j] = upValeurCanal(data, base + j * taille, canal.format, sf.le)
        }
        return sortie
    }
    val positions = lire(0, 3) ?: throw UabeaErreur("mesh : positions illisibles")
    var maxAbs = 0f
    for (v in positions) {
        if (!v.isFinite()) throw UabeaErreur("mesh : positions non finies")
        if (abs(v) > maxAbs) maxAbs = abs(v)
    }
    if (maxAbs > 1e7f) throw UabeaErreur("mesh : positions démesurées")
    if (maxAbs == 0f) throw UabeaErreur("mesh : sommets tous à zéro")
    var normales = lire(1, 3)
    if (normales != null) {
        var ok = true; var nonNulle = false
        for (v in normales) { if (!v.isFinite()) { ok = false; break }; if (abs(v) > 1e-6f) nonNulle = true }
        if (!ok || !nonNulle) normales = null
    }
    var uvs = lire(4, 2)
    if (uvs == null) {
        for (semantique in parSemantique.keys.sorted()) {
            val c = parSemantique[semantique]!!
            if (semantique >= 1 && c.dimension == 2 && c.format in 0..5) { uvs = lire(semantique, 2); break }
        }
    }
    if (uvs != null && uvs.any { !it.isFinite() }) uvs = null
    return Triple(positions, normales, uvs)
}

private fun upTriangles(indices: IntArray, sousBruts: List<UpSous>, compteSommets: Int, index32: Boolean): IntArray {
    val sous = if (sousBruts.isEmpty()) listOf(UpSous(0, indices.size, 0, 0)) else sousBruts
    val sortie = mutableListOf<Int>()
    fun ajouter(a: Int, b: Int, c: Int) {
        if (a in 0 until compteSommets && b in 0 until compteSommets && c in 0 until compteSommets &&
            a != b && b != c && a != c) { sortie.add(a); sortie.add(b); sortie.add(c) }
    }
    for (s in sous) {
        val debut = (s.firstByte / if (index32) 4 else 2).toInt()
        if (debut < 0 || debut >= indices.size) continue
        val fin = min(indices.size, debut + max(0, s.indexCount))
        when (s.topology) {
            0 -> { var i = debut; while (i + 2 < fin) { ajouter(indices[i] + s.baseVertex, indices[i + 1] + s.baseVertex, indices[i + 2] + s.baseVertex); i += 3 } }
            1 -> for (i in debut until fin - 2) {
                val a = indices[i] + s.baseVertex; val b = indices[i + 1] + s.baseVertex; val c = indices[i + 2] + s.baseVertex
                if (i % 2 == 0) ajouter(a, b, c) else ajouter(b, a, c)
            }
            2 -> { var i = debut; while (i + 3 < fin) {
                val a = indices[i] + s.baseVertex; val b = indices[i + 1] + s.baseVertex
                val c = indices[i + 2] + s.baseVertex; val d = indices[i + 3] + s.baseVertex
                ajouter(a, b, c); ajouter(a, c, d); i += 4 } }
            else -> { /* lignes/points : non rendus */ }
        }
    }
    if (sortie.isEmpty() && sousBruts.isNotEmpty()) {
        // Sous-maillages incohérents : repli tout l'index buffer en triangles.
        var i = 0
        while (i + 2 < indices.size) { ajouter(indices[i], indices[i + 1], indices[i + 2]); i += 3 }
    }
    return sortie.toIntArray()
}

private fun upGeoDepuisBuffers(sf: USf, nom: String, indexBuffer: ByteArray, vertexBuffer: ByteArray,
                               compte: Int, canaux: List<UpCanal>, index32: Boolean,
                               sous: List<UpSous>): UGeo {
    if (compte !in 1..2_000_000) throw UabeaErreur("mesh : $compte sommets (invalide)")
    val (positions, normales, uvs) = upLireSommets(vertexBuffer, compte, canaux, sf)
    val nb = if (index32) indexBuffer.size / 4 else indexBuffer.size / 2
    val indices = IntArray(nb)
    val ordre = if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN
    val bb = ByteBuffer.wrap(indexBuffer).order(ordre)
    for (i in 0 until nb) indices[i] = if (index32) bb.getInt(i * 4) else bb.getShort(i * 2).toInt() and 0xffff
    val tris = upTriangles(indices, sous, compte, index32)
    if (tris.isEmpty()) throw UabeaErreur("mesh : aucun triangle valide ($nb indices, $compte sommets)")
    return UGeo(positions, normales, uvs, tris, nom)
}

private fun upSousMaillages(sf: USf, mesh: UObjet): List<UpSous> {
    // Via champs déjà décodés (arbre) si présents.
    val champs = mesh.champs
    val liste = champs?.get("m_SubMeshes") as? List<*>
    if (liste != null && liste.isNotEmpty()) {
        val sortie = mutableListOf<UpSous>()
        for (item in liste) {
            val m = item as? Map<*, *> ?: continue
            fun lire(vararg cles: String): Long {
                for (cle in cles) (m[cle] as? Number)?.let { return it.toLong() }
                return 0L
            }
            sortie.add(UpSous(lire("firstByte", "m_FirstByte"), lire("indexCount", "m_IndexCount").toInt(),
                lire("topology", "m_Topology").toInt(), lire("baseVertex", "m_BaseVertex").toInt()))
        }
        if (sortie.isNotEmpty()) return sortie
    }
    // Heuristique : après m_Name, compte puis entrées de 48 octets.
    val payload = mesh.payload
    val (_, pos) = uLireChaine(payload, 0, sf.le)
    if (pos <= 0 || pos + 4 > payload.size) return emptyList()
    val compte = uLireI32(payload, pos, sf.le)
    if (compte !in 1..256 || pos + 4 + compte * 48 > payload.size) return emptyList()
    val sortie = mutableListOf<UpSous>()
    for (i in 0 until compte) {
        val base = pos + 4 + i * 48
        val firstByte = uLireI32(payload, base, sf.le).toLong() and 0xffffffffL
        val indexCount = uLireI32(payload, base + 4, sf.le)
        val topology = uLireI32(payload, base + 8, sf.le)
        val baseVertex = uLireI32(payload, base + 12, sf.le)
        if (indexCount < 0 || topology !in 0..5 || baseVertex < 0) return emptyList()
        sortie.add(UpSous(firstByte, indexCount, topology, baseVertex))
    }
    return sortie
}

private fun upCanauxA(sf: USf, payload: ByteArray, posCanaux: Int, nb: Int): List<UpCanal>? {
    if (posCanaux + nb * 4 > payload.size) return null
    val canaux = mutableListOf<UpCanal>()
    for (i in 0 until nb) {
        val b = posCanaux + i * 4
        val stream = payload[b].toInt() and 0xff
        val offset = payload[b + 1].toInt() and 0xff
        val format = payload[b + 2].toInt() and 0xff
        val dimension = (payload[b + 3].toInt() and 0xff) and 0xF
        if (stream > 7 || upFormatReel(format, sf) !in 0..11 || dimension > 4) return null
        canaux.add(UpCanal(stream, offset, format, dimension))
    }
    if (canaux.isEmpty() || canaux[0].dimension != 3) return null
    return canaux
}

private class UpCandidatMesh(val score: Long, val indexBuffer: ByteArray, val vertexBuffer: ByteArray,
                             val compte: Int, val canaux: List<UpCanal>, val index32: Boolean)

private fun upParserMesh(modele: UModele, sf: USf, mesh: UObjet): UGeo {
    val nom = upNomBrut(sf, mesh)
    val sous = upSousMaillages(sf, mesh)
    val totalIndicesSous = sous.sumOf { max(0, it.indexCount) }
    val baseMax = sous.maxOfOrNull { it.baseVertex } ?: 0
    val indexFormatChamp = (mesh.champs?.get("m_IndexFormat") as? Number)?.toInt()
    val payload = mesh.payload
    val stream = try { upStreamSlice(modele, payload, sf.le) } catch (e: Exception) { null }

    fun scoreIndex(indexBuffer: ByteArray, compte: Int): Pair<Long, Boolean>? {
        var meilleur: Pair<Long, Boolean>? = null
        val ordre = if (compte > 65535 || indexFormatChamp == 1) listOf(true, false) else listOf(false, true)
        for (index32 in ordre) {
            val taille = if (index32) 4 else 2
            if (indexBuffer.size < taille * 3 || indexBuffer.size % taille != 0) continue
            val nb = indexBuffer.size / taille
            val bb = ByteBuffer.wrap(indexBuffer).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
            var valides = 0
            // Échantillon borné pour les très gros buffers.
            val pas = max(1, nb / 20000)
            var testes = 0
            var i = 0
            while (i < nb) {
                val v = if (index32) bb.getInt(i * 4).toLong() and 0xffffffffL
                    else (bb.getShort(i * 2).toInt() and 0xffff).toLong()
                if (v < compte + baseMax) valides++
                testes++; i += pas
            }
            val ratio = if (testes == 0) 0.0 else valides.toDouble() / testes
            if (ratio < 0.9) continue
            var score = (ratio * 1000).toLong()
            if (totalIndicesSous > 0) {
                score += when { nb == totalIndicesSous -> 5000; nb > totalIndicesSous -> 1000; else -> -500 }
            }
            if (indexFormatChamp != null && (indexFormatChamp == 1) == index32) score += 300
            if (meilleur == null || score > meilleur.first) meilleur = score to index32
        }
        return meilleur
    }

    val candidats = mutableListOf<UpCandidatMesh>()
    // Couple adjacent index buffer + VertexData.
    var pos = 0
    while (pos + 16 <= payload.size) {
        val indexTaille = uLireI32(payload, pos, sf.le)
        if (indexTaille in 6..payload.size) {
            val debutVertex = (pos + 4 + indexTaille + 3) / 4 * 4
            if (debutVertex + 8 <= payload.size) {
                val compte = uLireI32(payload, debutVertex, sf.le)
                val nbCanaux = uLireI32(payload, debutVertex + 4, sf.le)
                if (compte in 3..2_000_000 && nbCanaux in 1..14) {
                    val canaux = upCanauxA(sf, payload, debutVertex + 8, nbCanaux)
                    if (canaux != null) {
                        val debutData = debutVertex + 8 + nbCanaux * 4
                        if (debutData + 4 <= payload.size) {
                            val dataTaille = uLireI32(payload, debutData, sf.le)
                            val (besoin, streams) = upBesoinVertex(compte,
                                canaux.map { it.copy(format = upFormatReel(it.format, sf)) })
                            val attenduAligne = streams.values.sumOf { (compte.toLong() * it + 15) / 16 * 16 }
                            var vertexBuffer: ByteArray? = null
                            if (dataTaille >= besoin && debutData + 4L + dataTaille <= payload.size + 16L) {
                                val fin = min(payload.size, debutData + 4 + dataTaille)
                                vertexBuffer = payload.copyOfRange(debutData + 4, fin)
                            } else if (stream != null && stream.data.size >= besoin) {
                                vertexBuffer = stream.data
                            } else if (dataTaille > 0 && debutData + 4 + dataTaille <= payload.size &&
                                dataTaille >= besoin * 9 / 10) {
                                vertexBuffer = payload.copyOfRange(debutData + 4, debutData + 4 + dataTaille)
                            }
                            if (vertexBuffer != null && vertexBuffer.size >= besoin && pos + 4 + indexTaille <= payload.size) {
                                val indexBuffer = payload.copyOfRange(pos + 4, pos + 4 + indexTaille)
                                val fmt = scoreIndex(indexBuffer, compte)
                                if (fmt != null) {
                                    var score = compte.toLong() + canaux.size * 1000L + fmt.first * 10
                                    if (dataTaille.toLong() == besoin || dataTaille.toLong() == attenduAligne ||
                                        abs(dataTaille - attenduAligne) <= 64) score += 10_000_000
                                    val nbIdx = indexTaille / if (fmt.second) 4 else 2
                                    if (totalIndicesSous > 0 && nbIdx == totalIndicesSous) score += 5_000_000
                                    candidats.add(UpCandidatMesh(score, indexBuffer, vertexBuffer, compte, canaux, fmt.second))
                                }
                            }
                        }
                    }
                }
            }
        }
        pos += 4
    }
    // Secours : VertexData et index buffer non adjacents.
    if (candidats.isEmpty()) {
        val vertexCandidats = mutableListOf<Triple<Int, List<UpCanal>, ByteArray>>()
        var p = 0
        while (p + 16 <= payload.size && vertexCandidats.size < 6) {
            val compte = uLireI32(payload, p, sf.le)
            val nbCanaux = uLireI32(payload, p + 4, sf.le)
            if (compte in 3..2_000_000 && nbCanaux in 1..14) {
                val canaux = upCanauxA(sf, payload, p + 8, nbCanaux)
                if (canaux != null) {
                    val debutData = p + 8 + nbCanaux * 4
                    if (debutData + 4 <= payload.size) {
                        val dataTaille = uLireI32(payload, debutData, sf.le)
                        val (besoin, _) = upBesoinVertex(compte,
                            canaux.map { it.copy(format = upFormatReel(it.format, sf)) })
                        if (dataTaille >= besoin && debutData + 4L + dataTaille <= payload.size + 16L) {
                            val fin = min(payload.size, debutData + 4 + dataTaille)
                            vertexCandidats.add(Triple(compte, canaux, payload.copyOfRange(debutData + 4, fin)))
                        } else if (stream != null && stream.data.size >= besoin) {
                            vertexCandidats.add(Triple(compte, canaux, stream.data))
                        }
                    }
                }
            }
            p += 4
        }
        for ((compte, canaux, vertexBuffer) in vertexCandidats) {
            var q = 0
            var trouve = false
            while (q + 8 <= payload.size && !trouve) {
                val indexTaille = uLireI32(payload, q, sf.le)
                if (indexTaille in 6..payload.size && q + 4 + indexTaille <= payload.size) {
                    val indexBuffer = payload.copyOfRange(q + 4, q + 4 + indexTaille)
                    val fmt = scoreIndex(indexBuffer, compte)
                    if (fmt != null) {
                        val nbIdx = indexTaille / if (fmt.second) 4 else 2
                        if (totalIndicesSous == 0 || nbIdx == totalIndicesSous) {
                            candidats.add(UpCandidatMesh(compte + fmt.first, indexBuffer, vertexBuffer, compte, canaux, fmt.second))
                            trouve = true
                        }
                    }
                }
                q += 4
            }
        }
    }
    candidats.sortByDescending { it.score }
    var derniereErreur: String? = null
    val vus = mutableSetOf<String>()
    for (c in candidats.take(10)) {
        val cle = "${c.compte}/${c.indexBuffer.size}/${c.vertexBuffer.size}/${c.index32}/" +
            c.canaux.joinToString(",") { "${it.stream}:${it.offset}:${it.format}:${it.dimension}" }
        if (!vus.add(cle)) continue
        try {
            return upGeoDepuisBuffers(sf, nom, c.indexBuffer, c.vertexBuffer, c.compte, c.canaux, c.index32, sous)
        } catch (e: Exception) { derniereErreur = e.message }
    }
    throw UabeaErreur("mesh « $nom » non décodé" +
        (derniereErreur?.let { " : $it" } ?: " : sommets/triangles introuvables (format inconnu ou mesh compressé)"))
}

// ───────────────────────── primitives builtin ─────────────────────────

private fun upPrimitive(nom: String): UGeo {
    val positions = mutableListOf<Float>(); val normales = mutableListOf<Float>()
    val uvs = mutableListOf<Float>(); val tris = mutableListOf<Int>()
    fun sommet(p: FloatArray, n: FloatArray, uv: FloatArray): Int {
        positions.addAll(p.toList()); normales.addAll(n.toList()); uvs.addAll(uv.toList())
        return positions.size / 3 - 1
    }
    fun quad(points: List<FloatArray>, normale: FloatArray) {
        val uv = listOf(floatArrayOf(0f, 0f), floatArrayOf(1f, 0f), floatArrayOf(1f, 1f), floatArrayOf(0f, 1f))
        val idx = points.mapIndexed { i, p -> sommet(p, normale, uv[i]) }
        tris.addAll(listOf(idx[0], idx[1], idx[2], idx[0], idx[2], idx[3]))
    }
    fun grille(anneaux: List<List<Int>>, inverser: Boolean = false) {
        for (i in 0 until anneaux.size - 1) for (j in 0 until anneaux[i].size - 1) {
            val a = anneaux[i][j]; val b = anneaux[i][j + 1]
            val c = anneaux[i + 1][j + 1]; val d = anneaux[i + 1][j]
            if (inverser) tris.addAll(listOf(a, d, c, a, c, b))
            else tris.addAll(listOf(a, b, c, a, c, d))
        }
    }
    when (nom) {
        "Cube" -> {
            val h = 0.5f
            quad(listOf(floatArrayOf(h, -h, h), floatArrayOf(h, -h, -h), floatArrayOf(h, h, -h), floatArrayOf(h, h, h)), floatArrayOf(1f, 0f, 0f))
            quad(listOf(floatArrayOf(-h, -h, -h), floatArrayOf(-h, -h, h), floatArrayOf(-h, h, h), floatArrayOf(-h, h, -h)), floatArrayOf(-1f, 0f, 0f))
            quad(listOf(floatArrayOf(-h, h, h), floatArrayOf(h, h, h), floatArrayOf(h, h, -h), floatArrayOf(-h, h, -h)), floatArrayOf(0f, 1f, 0f))
            quad(listOf(floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, -h), floatArrayOf(h, -h, h), floatArrayOf(-h, -h, h)), floatArrayOf(0f, -1f, 0f))
            quad(listOf(floatArrayOf(-h, -h, h), floatArrayOf(h, -h, h), floatArrayOf(h, h, h), floatArrayOf(-h, h, h)), floatArrayOf(0f, 0f, 1f))
            quad(listOf(floatArrayOf(h, -h, -h), floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, -h), floatArrayOf(h, h, -h)), floatArrayOf(0f, 0f, -1f))
        }
        "Sphere", "Capsule" -> {
            val segments = 24
            val profils = mutableListOf<Pair<Double, Float>>()
            if (nom == "Sphere") for (i in 0..16) profils.add(Math.toRadians(-90.0 + 180.0 * i / 16) to 0f)
            else {
                for (i in 0..8) profils.add(Math.toRadians(-90.0 + 90.0 * i / 8) to -0.5f)
                for (i in 0..8) profils.add(Math.toRadians(90.0 * i / 8) to 0.5f)
            }
            val anneaux = mutableListOf<List<Int>>()
            for ((phi, centreY) in profils) {
                val anneau = mutableListOf<Int>()
                for (j in 0..segments) {
                    val theta = 2.0 * Math.PI * j / segments
                    val n = floatArrayOf((cos(phi) * sin(theta)).toFloat(), sin(phi).toFloat(), (cos(phi) * cos(theta)).toFloat())
                    val p = floatArrayOf(0.5f * n[0], centreY + 0.5f * n[1], 0.5f * n[2])
                    val hauteur = if (nom == "Sphere") 1f else 2f
                    anneau.add(sommet(p, n, floatArrayOf(j.toFloat() / segments, (p[1] + hauteur / 2) / hauteur)))
                }
                anneaux.add(anneau)
            }
            grille(anneaux)
        }
        "Cylinder" -> {
            val segments = 24
            val anneaux = mutableListOf<List<Int>>()
            for (y in listOf(-1f, 1f)) {
                val anneau = mutableListOf<Int>()
                for (j in 0..segments) {
                    val theta = 2.0 * Math.PI * j / segments
                    val n = floatArrayOf(sin(theta).toFloat(), 0f, cos(theta).toFloat())
                    anneau.add(sommet(floatArrayOf(0.5f * n[0], y, 0.5f * n[2]), n,
                        floatArrayOf(j.toFloat() / segments, (y + 1f) / 2f)))
                }
                anneaux.add(anneau)
            }
            grille(anneaux)
            for ((y, normale) in listOf(1f to floatArrayOf(0f, 1f, 0f), -1f to floatArrayOf(0f, -1f, 0f))) {
                val centre = sommet(floatArrayOf(0f, y, 0f), normale, floatArrayOf(0.5f, 0.5f))
                val bord = (0 until segments).map { j ->
                    val theta = 2.0 * Math.PI * j / segments
                    val x = 0.5f * sin(theta).toFloat(); val z = 0.5f * cos(theta).toFloat()
                    sommet(floatArrayOf(x, y, z), normale, floatArrayOf(x + 0.5f, z + 0.5f))
                }
                for (j in 0 until segments) {
                    val suivant = bord[(j + 1) % segments]
                    if (y > 0) tris.addAll(listOf(centre, bord[j], suivant))
                    else tris.addAll(listOf(centre, suivant, bord[j]))
                }
            }
        }
        "Plane" -> {
            val anneaux = mutableListOf<List<Int>>()
            for (iz in 0..10) {
                val anneau = mutableListOf<Int>()
                for (ix in 0..10)
                    anneau.add(sommet(floatArrayOf(-5f + ix, 0f, -5f + iz), floatArrayOf(0f, 1f, 0f),
                        floatArrayOf(ix / 10f, iz / 10f)))
                anneaux.add(anneau)
            }
            grille(anneaux, inverser = true)
        }
        "Quad" -> {
            val points = listOf(floatArrayOf(-0.5f, -0.5f, 0f), floatArrayOf(-0.5f, 0.5f, 0f),
                floatArrayOf(0.5f, 0.5f, 0f), floatArrayOf(0.5f, -0.5f, 0f))
            val uv = listOf(floatArrayOf(0f, 0f), floatArrayOf(0f, 1f), floatArrayOf(1f, 1f), floatArrayOf(1f, 0f))
            val idx = points.mapIndexed { i, p -> sommet(p, floatArrayOf(0f, 0f, -1f), uv[i]) }
            tris.addAll(listOf(idx[0], idx[1], idx[2], idx[0], idx[2], idx[3]))
        }
        else -> throw UabeaErreur("primitive Unity inconnue : $nom")
    }
    return UGeo(positions.toFloatArray(), normales.toFloatArray(), uvs.toFloatArray(), tris.toIntArray(), nom)
}

// ───────────────────────── résolution géométrie ─────────────────────────

private val upCacheGeo = mutableMapOf<Triple<String, Long, Int>, UGeo?>()

fun uGeoMesh(modele: UModele, sf: USf, mesh: UObjet): UGeo? {
    if (mesh.classId != 43) return null
    val cle = Triple(sf.nom, mesh.pathId, mesh.payload.size)
    if (upCacheGeo.containsKey(cle)) return upCacheGeo[cle]
    val geo = try {
        if (mesh.payload.isEmpty() && UP_BUILTIN.containsKey(mesh.pathId)) upPrimitive(UP_BUILTIN[mesh.pathId]!!)
        else upParserMesh(modele, sf, mesh)
    } catch (e: Exception) { null }
    if (upCacheGeo.size > 512) upCacheGeo.clear()
    upCacheGeo[cle] = geo
    return geo
}

/** Géométrie pointée par un composant (MeshFilter/SkinnedMeshRenderer/MeshCollider). */
private fun upGeoComposant(modele: UModele, sf: USf, comp: UObjet): UGeo? {
    for ((fileId, pathId, _) in upPptrs(sf, comp)) {
        if (fileId != 0 && UP_BUILTIN.containsKey(pathId)) {
            val chemin = sf.externals.getOrNull(fileId - 1)?.chemin ?: ""
            if (upEstBuiltin(chemin)) return upPrimitive(UP_BUILTIN[pathId]!!)
        }
        val cible = upResoudre(modele, sf, fileId, pathId, 43) ?: continue
        uGeoMesh(modele, cible.first, cible.second)?.let { return it }
    }
    // Mesh introuvable mais PathID de primitive builtin : géométrie générée.
    for ((_, pathId, _) in upPptrs(sf, comp)) {
        UP_BUILTIN[pathId]?.let { return upPrimitive(it) }
    }
    return null
}

fun uGeoObjet(modele: UModele, sf: USf, go: UObjet): UGeo? {
    if (go.classId == 43) return uGeoMesh(modele, sf, go)
    if (go.classId != 1) return null
    val composants = upComposants(sf, go)
    for (classe in listOf(33, 137, 64)) {
        val comp = composants.firstOrNull { it.classId == classe } ?: continue
        upGeoComposant(modele, sf, comp)?.let { return it }
    }
    return null
}

// ───────────────────────── matrices monde ─────────────────────────

private fun upIdentite(): FloatArray =
    floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)

/** a * b, column-major. */
private fun upMultiplier(a: FloatArray, b: FloatArray): FloatArray {
    val r = FloatArray(16)
    for (col in 0..3) for (ligne in 0..3) {
        var somme = 0f
        for (k in 0..3) somme += a[k * 4 + ligne] * b[col * 4 + k]
        r[col * 4 + ligne] = somme
    }
    return r
}

private fun upMatriceLocale(sf: USf, tr: UObjet?): FloatArray {
    if (tr == null || tr.payload.size < 52) return upIdentite()
    val p = tr.payload; val le = sf.le
    var qx = uLireF32(p, 12, le); var qy = uLireF32(p, 16, le)
    var qz = uLireF32(p, 20, le); var qw = uLireF32(p, 24, le)
    val norme = sqrt(qx * qx + qy * qy + qz * qz + qw * qw)
    if (norme < 1e-8f || !norme.isFinite()) { qx = 0f; qy = 0f; qz = 0f; qw = 1f }
    else { qx /= norme; qy /= norme; qz /= norme; qw /= norme }
    val px = uLireF32(p, 28, le); val py = uLireF32(p, 32, le); val pz = uLireF32(p, 36, le)
    val sx = uLireF32(p, 40, le); val sy = uLireF32(p, 44, le); val sz = uLireF32(p, 48, le)
    val xx = qx * qx; val yy = qy * qy; val zz = qz * qz
    val xy = qx * qy; val xz = qx * qz; val yz = qy * qz
    val wx = qw * qx; val wy = qw * qy; val wz = qw * qz
    // Rotation (lignes) puis échelle par colonne, translation en colonne 3.
    return floatArrayOf(
        (1 - 2 * (yy + zz)) * sx, (2 * (xy + wz)) * sx, (2 * (xz - wy)) * sx, 0f,
        (2 * (xy - wz)) * sy, (1 - 2 * (xx + zz)) * sy, (2 * (yz + wx)) * sy, 0f,
        (2 * (xz + wy)) * sz, (2 * (yz - wx)) * sz, (1 - 2 * (xx + yy)) * sz, 0f,
        px, py, pz, 1f)
}

private fun upParentGo(sf: USf, go: UObjet, inverse: Map<Long, UObjet>): UObjet? {
    val tr = upTransformDe(sf, go)
    if (tr != null && tr.payload.size >= 56) {
        val compte = uLireI32(tr.payload, 52, sf.le)
        if (compte in 0..10000 && 56 + compte * 12 + 12 <= tr.payload.size) {
            val posPere = 56 + compte * 12
            val pere = uPptr(tr.payload, posPere, sf.le)
            if (pere != null && pere.first == 0 && pere.second != 0L) {
                val trPere = sf.parPath(pere.second)
                if (trPere != null && (trPere.classId == 4 || trPere.classId == 224)) {
                    uDecoderObjet(sf, trPere, complet = false)
                    val goMap = trPere.champs?.get("m_GameObject") as? Map<*, *>
                    val goPath = (goMap?.get("\$pptr") as? Number)?.toLong()
                    goPath?.let { sf.parPath(it)?.takeIf { g -> g.classId == 1 }?.let { g -> return g } }
                }
            }
        }
    }
    return inverse[go.pathId]
}

private fun upInverseEnfants(sf: USf): Map<Long, UObjet> {
    val inverse = mutableMapOf<Long, UObjet>()
    for (o in sf.objets) if (o.classId == 1) {
        for (enfant in upEnfants(sf, o)) if (!inverse.containsKey(enfant.pathId)) inverse[enfant.pathId] = o
    }
    return inverse
}

/** Matrice monde + actif effectif (ancêtres inclus) par PathID de GameObject. */
private fun upMatricesMonde(sf: USf): Map<Long, Pair<FloatArray, Boolean>> {
    val inverse = upInverseEnfants(sf)
    val cache = mutableMapOf<Long, Pair<FloatArray, Boolean>>()
    val enCours = mutableSetOf<Long>()
    fun resoudre(go: UObjet, profondeur: Int = 0): Pair<FloatArray, Boolean> {
        cache[go.pathId]?.let { return it }
        val locale = upMatriceLocale(sf, upTransformDe(sf, go))
        val actifPropre = upActifGo(sf, go)
        // Cycle ou hiérarchie démesurée : on garde la locale, sans cacher
        // un résultat faux qui déformerait tous les descendants.
        if (profondeur > 128 || !enCours.add(go.pathId)) return locale to actifPropre
        val parent = upParentGo(sf, go, inverse)
        val resultat = if (parent == null || parent.pathId == go.pathId) locale to actifPropre
        else {
            val (matParent, actifParent) = resoudre(parent, profondeur + 1)
            upMultiplier(matParent, locale) to (actifPropre && actifParent)
        }
        enCours.remove(go.pathId)
        cache[go.pathId] = resultat
        return resultat
    }
    for (o in sf.objets) if (o.classId == 1) resoudre(o)
    return cache
}

/** Matrice monde plausible : finie, translation et échelles bornées, non nulle. */
private fun upMatriceValide(m: FloatArray): Boolean {
    if (m.size < 16 || m.any { !it.isFinite() }) return false
    if (abs(m[12]) > 1e6f || abs(m[13]) > 1e6f || abs(m[14]) > 1e6f) return false
    for (colonne in 0..2) {
        val longueur = sqrt(m[colonne * 4] * m[colonne * 4] +
            m[colonne * 4 + 1] * m[colonne * 4 + 1] +
            m[colonne * 4 + 2] * m[colonne * 4 + 2])
        // Échelle nulle = invisible dans Unity ; démesurée = canal mal lu.
        if (longueur < 1e-9f || longueur > 1e5f) return false
    }
    return true
}

fun uSceneEntrees(modele: UModele, sf: USf): List<USceneEntree> {
    val matrices = upMatricesMonde(sf)
    val sortie = mutableListOf<USceneEntree>()
    var totalTris = 0
    for (go in sf.objets) {
        if (go.classId != 1) continue
        if (sortie.size >= 4000) break
        val (matrice, actif) = matrices[go.pathId] ?: (upIdentite() to true)
        var geo = try { uGeoObjet(modele, sf, go) } catch (e: Exception) { null }
        var rejetee = false
        if (geo != null && !upMatriceValide(matrice)) { geo = null; rejetee = true }
        if (geo != null) {
            // Positions non finies ou démesurées (canal mal lu) : objet écarté
            // seul, au lieu de triangles géants sur toute la Scene (1.4.1).
            var valide = geo.positions.isNotEmpty()
            if (valide) for (v in geo.positions) {
                if (!v.isFinite() || abs(v) > 1e7f) { valide = false; break }
            }
            if (!valide) { geo = null; rejetee = true }
        }
        if (geo != null) {
            val tris = geo.tris.size / 3
            if (totalTris + tris > 600_000) geo = null else totalTris += tris
        }
        sortie.add(USceneEntree(go, geo, matrice, upNomBrut(sf, go), actif, rejetee))
    }
    return sortie
}

// ───────────────────────── recherche globale ─────────────────────────

fun uRechercheGlobale(modele: UModele, q: String, limite: Int = 500): List<Triple<String, USf, UObjet>> {
    val requete = q.trim().lowercase()
    if (requete.isEmpty() || limite <= 0) return emptyList()
    modele.chargerTout()
    val sortie = mutableListOf<Triple<String, USf, UObjet>>()
    fun contient(texte: String?) = texte != null && texte.lowercase().contains(requete)
    fun valeurContient(v: Any?, profondeur: Int): Boolean {
        if (profondeur > 5) return false
        return when (v) {
            is String -> contient(v)
            is Number, is Boolean -> contient(v.toString())
            is Map<*, *> -> v.entries.any { (cle, valeur) ->
                contient(cle.toString()) || valeurContient(valeur, profondeur + 1) }
            is List<*> -> v.take(256).any { valeurContient(it, profondeur + 1) }
            else -> false
        }
    }
    for ((fichier, sf) in modele.fichiers) {
        for (o in sf.objets) {
            if (sortie.size >= limite) return sortie
            val nom = upNomBrut(sf, o)
            var trouve = contient(nom) || contient(o.typeNom) || contient(o.scriptNom) ||
                contient(o.scriptAssembly) || contient(o.pathId.toString()) ||
                contient(fichier) || contient(o.classId.toString()) ||
                contient(U_CLASSES[o.classId])
            if (!trouve) {
                try {
                    uDecoderObjet(sf, o, complet = false)
                    trouve = valeurContient(o.champs, 0)
                } catch (e: Exception) { }
            }
            if (!trouve && o.classId == 49) {
                // TextAsset : m_Name puis contenu texte.
                try {
                    val (_, finNom) = uLireChaine(o.payload, 0, sf.le)
                    val (contenu, _) = uLireChaine(o.payload, finNom, sf.le)
                    val texte = if (contenu.isNotEmpty()) contenu
                        else String(o.payload, Charsets.UTF_8)
                    trouve = contient(texte.take(2_000_000))
                } catch (e: Exception) { }
            }
            if (trouve) sortie.add(Triple(fichier, sf, o))
        }
    }
    return sortie
}

// ───────────────────────── OBJ export / import ─────────────────────────
// Convention : Unity (main gauche) <-> OBJ (main droite) par x -> -x
// et winding inversé, à l'export comme à l'import.

private fun upFmt(v: Float): String = "%.6g".format(Locale.US, v)

fun uExporterObj(modele: UModele, sf: USf, goOuMesh: UObjet): String {
    data class Morceau(val geo: UGeo, val matrice: FloatArray, val nom: String)
    val morceaux = mutableListOf<Morceau>()
    if (goOuMesh.classId == 43) {
        val geo = uGeoMesh(modele, sf, goOuMesh)
            ?: throw UabeaErreur("mesh « ${upNomBrut(sf, goOuMesh)} » non décodé : export OBJ impossible")
        morceaux.add(Morceau(geo, upIdentite(), geo.nom))
    } else if (goOuMesh.classId == 1) {
        val matrices = upMatricesMonde(sf)
        fun visiter(go: UObjet, profondeur: Int) {
            if (profondeur > 64) return
            val geo = try { uGeoObjet(modele, sf, go) } catch (e: Exception) { null }
            if (geo != null) morceaux.add(Morceau(geo,
                matrices[go.pathId]?.first ?: upIdentite(), upNomBrut(sf, go)))
            for (enfant in upEnfants(sf, go)) visiter(enfant, profondeur + 1)
        }
        visiter(goOuMesh, 0)
    } else throw UabeaErreur("export OBJ : sélectionne un GameObject ou un Mesh")
    if (morceaux.isEmpty()) throw UabeaErreur("aucun mesh décodé dans cet objet : export OBJ impossible")
    val sb = StringBuilder()
    sb.append("# ColaNet UABEA — export OBJ (x Unity -> -x OBJ, winding inversé)\n")
    var baseV = 1; var baseVt = 1; var baseVn = 1
    for (m in morceaux) {
        val nomSur = m.nom.replace(Regex("[\\s#]+"), "_").ifEmpty { "objet" }
        sb.append("o ").append(nomSur).append('\n')
        val mat = m.matrice
        val nbSommets = m.geo.positions.size / 3
        for (i in 0 until nbSommets) {
            val x = m.geo.positions[i * 3]; val y = m.geo.positions[i * 3 + 1]; val z = m.geo.positions[i * 3 + 2]
            val wx = mat[0] * x + mat[4] * y + mat[8] * z + mat[12]
            val wy = mat[1] * x + mat[5] * y + mat[9] * z + mat[13]
            val wz = mat[2] * x + mat[6] * y + mat[10] * z + mat[14]
            sb.append("v ").append(upFmt(-wx)).append(' ').append(upFmt(wy)).append(' ').append(upFmt(wz)).append('\n')
        }
        val aUv = m.geo.uvs != null && m.geo.uvs.size >= nbSommets * 2
        if (aUv) for (i in 0 until nbSommets)
            sb.append("vt ").append(upFmt(m.geo.uvs!![i * 2])).append(' ')
                .append(upFmt(m.geo.uvs[i * 2 + 1])).append('\n')
        val aNormales = m.geo.normals != null && m.geo.normals.size >= nbSommets * 3
        if (aNormales) for (i in 0 until nbSommets) {
            val x = m.geo.normals!![i * 3]; val y = m.geo.normals[i * 3 + 1]; val z = m.geo.normals[i * 3 + 2]
            var nx = mat[0] * x + mat[4] * y + mat[8] * z
            val ny = mat[1] * x + mat[5] * y + mat[9] * z
            val nz = mat[2] * x + mat[6] * y + mat[10] * z
            nx = -nx
            val norme = sqrt(nx * nx + ny * ny + nz * nz)
            if (norme > 1e-9f) sb.append("vn ").append(upFmt(nx / norme)).append(' ')
                .append(upFmt(ny / norme)).append(' ').append(upFmt(nz / norme)).append('\n')
            else sb.append("vn 0 1 0\n")
        }
        var t = 0
        while (t + 2 < m.geo.tris.size) {
            // Winding inversé : c, b, a.
            val indices = intArrayOf(m.geo.tris[t + 2], m.geo.tris[t + 1], m.geo.tris[t])
            sb.append('f')
            for (idx in indices) {
                sb.append(' ').append(baseV + idx)
                if (aUv || aNormales) {
                    sb.append('/')
                    if (aUv) sb.append(baseVt + idx)
                    if (aNormales) sb.append('/').append(baseVn + idx)
                }
            }
            sb.append('\n')
            t += 3
        }
        baseV += nbSommets
        if (aUv) baseVt += nbSommets
        if (aNormales) baseVn += nbSommets
    }
    return sb.toString()
}

private class UpGroupeObj(val nom: String) {
    val positions = mutableListOf<FloatArray>()
    val normales = mutableListOf<FloatArray>()
    val uvs = mutableListOf<FloatArray>()
    val tris = mutableListOf<Int>()
}

private fun upParserObj(texte: String): List<UpGroupeObj> {
    val positions = mutableListOf<FloatArray>()
    val uvsSrc = mutableListOf<FloatArray>()
    val normalesSrc = mutableListOf<FloatArray>()
    data class Coin(val v: Int, val vt: Int?, val vn: Int?)
    class GroupeBrut(var nom: String) { val faces = mutableListOf<List<Coin>>() }
    val groupes = mutableListOf<GroupeBrut>()
    var courant: GroupeBrut? = null
    fun nouvelObjet(nom: String) { courant = GroupeBrut(nom); groupes.add(courant!!) }
    fun indice(texteIdx: String, taille: Int): Int {
        val n = texteIdx.toIntOrNull() ?: throw UabeaErreur("OBJ : indice « $texteIdx » illisible")
        val i = if (n > 0) n - 1 else taille + n
        if (i !in 0 until taille) throw UabeaErreur("OBJ : indice $n hors limites")
        return i
    }
    for (ligneBrute in texte.lineSequence()) {
        val ligne = ligneBrute.trim()
        if (ligne.isEmpty() || ligne.startsWith("#")) continue
        val mots = ligne.split(Regex("\\s+"))
        when (mots[0]) {
            "o", "g" -> {
                val nom = mots.drop(1).joinToString(" ").trim()
                if (courant == null || courant!!.faces.isNotEmpty() || nom.isNotEmpty()) nouvelObjet(nom)
                else if (nom.isNotEmpty()) courant!!.nom = nom
            }
            "v" -> if (mots.size >= 4) positions.add(floatArrayOf(
                mots[1].toFloatOrNull() ?: throw UabeaErreur("OBJ : sommet illisible"),
                mots[2].toFloatOrNull() ?: throw UabeaErreur("OBJ : sommet illisible"),
                mots[3].toFloatOrNull() ?: throw UabeaErreur("OBJ : sommet illisible")))
            "vt" -> if (mots.size >= 3) uvsSrc.add(floatArrayOf(
                mots[1].toFloatOrNull() ?: 0f, mots[2].toFloatOrNull() ?: 0f))
            "vn" -> if (mots.size >= 4) normalesSrc.add(floatArrayOf(
                mots[1].toFloatOrNull() ?: 0f, mots[2].toFloatOrNull() ?: 0f,
                mots[3].toFloatOrNull() ?: 0f))
            "f" -> if (mots.size >= 4) {
                if (courant == null) nouvelObjet("")
                val coins = mots.drop(1).map { mot ->
                    val morceaux = mot.split("/")
                    Coin(indice(morceaux[0], positions.size),
                        if (morceaux.size > 1 && morceaux[1].isNotEmpty()) indice(morceaux[1], uvsSrc.size) else null,
                        if (morceaux.size > 2 && morceaux[2].isNotEmpty()) indice(morceaux[2], normalesSrc.size) else null)
                }
                for (i in 1 until coins.size - 1)
                    courant!!.faces.add(listOf(coins[0], coins[i], coins[i + 1]))
            }
        }
    }
    val sortie = mutableListOf<UpGroupeObj>()
    for (groupe in groupes) {
        if (groupe.faces.isEmpty()) continue
        val g = UpGroupeObj(groupe.nom.ifEmpty { "Objet importé" })
        val indexParCoin = mutableMapOf<String, Int>()
        val aNormales = groupe.faces.any { face -> face.any { it.vn != null } }
        for (face in groupe.faces) {
            val pts = face.map { positions[it.v] }
            val ux = pts[1][0] - pts[0][0]; val uy = pts[1][1] - pts[0][1]; val uz = pts[1][2] - pts[0][2]
            val vx = pts[2][0] - pts[0][0]; val vy = pts[2][1] - pts[0][1]; val vz = pts[2][2] - pts[0][2]
            // Normale de face en coords Unity (x inversé) : nx nié.
            var nx = -(uy * vz - uz * vy); var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
            val norme = sqrt(nx * nx + ny * ny + nz * nz)
            if (norme > 1e-12f) { nx /= norme; ny /= norme; nz /= norme }
            else { nx = 0f; ny = 1f; nz = 0f }
            val indices = face.map { coin ->
                val cle = "${coin.v}/${coin.vt}/${if (aNormales) coin.vn else "$nx,$ny,$nz"}"
                indexParCoin.getOrPut(cle) {
                    val p = positions[coin.v]
                    g.positions.add(floatArrayOf(-p[0], p[1], p[2]))
                    val n = if (aNormales && coin.vn != null) {
                        val ns = normalesSrc[coin.vn]; floatArrayOf(-ns[0], ns[1], ns[2])
                    } else floatArrayOf(nx, ny, nz)
                    val nn = sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2])
                    g.normales.add(if (nn > 1e-9f) floatArrayOf(n[0] / nn, n[1] / nn, n[2] / nn)
                        else floatArrayOf(0f, 1f, 0f))
                    g.uvs.add(if (coin.vt != null) uvsSrc[coin.vt] else floatArrayOf(0f, 0f))
                    g.positions.size - 1
                }
            }
            g.tris.addAll(listOf(indices[0], indices[2], indices[1]))
        }
        sortie.add(g)
    }
    if (sortie.isEmpty()) throw UabeaErreur("OBJ sans face lisible (f …)")
    return sortie
}

/** Structure reconnue d'un Mesh modèle pour splice import OBJ. */
private class UpStructureMesh(val finSous: Int, val debutSegment: Int, val finSegment: Int,
                              val nbCanaux: Int, val index32Modele: Boolean)

private fun upStructureMesh(sf: USf, mesh: UObjet): UpStructureMesh? {
    val payload = mesh.payload
    val (_, posNomFin) = uLireChaine(payload, 0, sf.le)
    if (posNomFin <= 0 || posNomFin + 4 > payload.size) return null
    val compteSous = uLireI32(payload, posNomFin, sf.le)
    if (compteSous !in 0..256) return null
    val finSous = posNomFin + 4 + compteSous * 48
    if (finSous > payload.size) return null
    var totalIndicesSous = 0
    for (i in 0 until compteSous) {
        val n = uLireI32(payload, posNomFin + 4 + i * 48 + 4, sf.le)
        if (n in 0..100_000_000) totalIndicesSous += n
    }
    var meilleur: UpStructureMesh? = null
    var meilleurScore = -1
    var pos = finSous
    while (pos + 16 <= payload.size) {
        val indexTaille = uLireI32(payload, pos, sf.le)
        if (indexTaille in 0..payload.size) {
            val debutVertex = (pos + 4 + indexTaille + 3) / 4 * 4
            if (debutVertex + 8 <= payload.size) {
                val compte = uLireI32(payload, debutVertex, sf.le)
                val nbCanaux = uLireI32(payload, debutVertex + 4, sf.le)
                if (compte in 0..2_000_000 && nbCanaux in 1..14 &&
                    upCanauxA(sf, payload, debutVertex + 8, nbCanaux) != null) {
                    val debutData = debutVertex + 8 + nbCanaux * 4
                    if (debutData + 4 <= payload.size) {
                        val dataTaille = uLireI32(payload, debutData, sf.le)
                        if (dataTaille in 0..payload.size && debutData + 4 + dataTaille <= payload.size + 16) {
                            val finSegment = min(payload.size, debutData + 4 + dataTaille)
                            val avant = if (pos >= 4) uLireI32(payload, pos - 4, sf.le) else -1
                            val index32 = when {
                                avant == 1 -> true
                                avant == 0 -> false
                                totalIndicesSous > 0 && indexTaille == totalIndicesSous * 4 -> true
                                else -> false
                            }
                            var score = (if (dataTaille > 0) 2 else 0) + (if (indexTaille > 0) 1 else 0)
                            if (totalIndicesSous > 0 && indexTaille == totalIndicesSous * if (index32) 4 else 2) score += 4
                            if (score > meilleurScore) {
                                meilleurScore = score
                                meilleur = UpStructureMesh(finSous, pos, finSegment, nbCanaux, index32)
                            }
                            if (score >= 7) break
                        }
                    }
                }
            }
        }
        pos += 4
    }
    return meilleur
}

private fun upPayloadMeshImport(sf: USf, modeleMesh: UObjet, structure: UpStructureMesh,
                                groupe: UpGroupeObj, index32: Boolean): ByteArray {
    val payload = modeleMesh.payload
    val nbSommets = groupe.positions.size
    // Bornes pour le sous-maillage unique.
    val mins = floatArrayOf(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE)
    val maxs = floatArrayOf(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
    for (p in groupe.positions) for (a in 0..2) {
        if (p[a] < mins[a]) mins[a] = p[a]
        if (p[a] > maxs[a]) maxs[a] = p[a]
    }
    val blocSous = ByteArrayOutputStream()
    uEcrireI32(blocSous, 1, sf.le)
    uEcrireI32(blocSous, 0, sf.le)                       // firstByte
    uEcrireI32(blocSous, groupe.tris.size, sf.le)        // indexCount
    uEcrireI32(blocSous, 0, sf.le)                       // topology triangles
    uEcrireI32(blocSous, 0, sf.le)                       // baseVertex
    uEcrireI32(blocSous, 0, sf.le)                       // firstVertex
    uEcrireI32(blocSous, nbSommets, sf.le)               // vertexCount
    val bb = ByteBuffer.allocate(24).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
    for (a in 0..2) bb.putFloat((mins[a] + maxs[a]) / 2)
    for (a in 0..2) bb.putFloat((maxs[a] - mins[a]) / 2)
    blocSous.write(bb.array())
    // Index buffer.
    val indexBuffer = ByteArrayOutputStream()
    for (idx in groupe.tris) {
        if (index32) uEcrireI32(indexBuffer, idx, sf.le)
        else {
            val b = ByteBuffer.allocate(2).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
                .putShort(idx.toShort()).array()
            indexBuffer.write(b)
        }
    }
    val indexBytes = indexBuffer.toByteArray()
    // Vertex data : position/normale/uv float, stride 32, canaux 0/1/4.
    val nbCanaux = max(structure.nbCanaux, 5)
    val canaux = Array(nbCanaux) { byteArrayOf(0, 0, 0, 0) }
    canaux[0] = byteArrayOf(0, 0, 0, 3)      // position offset 0
    canaux[1] = byteArrayOf(0, 12, 0, 3)     // normale offset 12
    canaux[4] = byteArrayOf(0, 24, 0, 2)     // uv0 offset 24
    val vertexBuffer = ByteArrayOutputStream()
    val vb = ByteBuffer.allocate(32).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
    for (i in 0 until nbSommets) {
        vb.clear()
        val p = groupe.positions[i]; val n = groupe.normales[i]; val uv = groupe.uvs[i]
        vb.putFloat(p[0]); vb.putFloat(p[1]); vb.putFloat(p[2])
        vb.putFloat(n[0]); vb.putFloat(n[1]); vb.putFloat(n[2])
        vb.putFloat(uv[0]); vb.putFloat(uv[1])
        vertexBuffer.write(vb.array())
    }
    val vertexBytes = vertexBuffer.toByteArray()
    val segment = ByteArrayOutputStream()
    uEcrireI32(segment, indexBytes.size, sf.le)
    segment.write(indexBytes)
    while (segment.size() % 4 != 0) segment.write(0)
    uEcrireI32(segment, nbSommets, sf.le)
    uEcrireI32(segment, nbCanaux, sf.le)
    for (c in canaux) segment.write(c)
    uEcrireI32(segment, vertexBytes.size, sf.le)
    segment.write(vertexBytes)
    // Splice : nom + sous-maillage, octets préservés entre les deux,
    // nouveau segment, octets préservés après le vertex data.
    val tete = uChaineUnity(groupe.nom, sf.le) + blocSous.toByteArray()
    val milieu = payload.copyOfRange(structure.finSous, structure.debutSegment)
    val queue = payload.copyOfRange(structure.finSegment, payload.size)
    val resultat = tete + milieu + segment.toByteArray() + queue
    // m_IndexFormat juste avant l'index buffer, s'il y est reconnu.
    val posIndex = tete.size + milieu.size
    if (posIndex >= 4) {
        val avant = uLireI32(resultat, posIndex - 4, sf.le)
        if (avant in 0..1) uPatchI32(resultat, posIndex - 4, if (index32) 1 else 0, sf.le)
    }
    // Streaming .resS final vidé (données désormais inline), reste préservé.
    val queueDebut = posIndex + segment.size()
    val texteQueue = String(resultat, queueDebut, resultat.size - queueDebut, Charsets.ISO_8859_1).lowercase()
    val posRess = texteQueue.lastIndexOf(".ress")
    if (posRess > 0) {
        val posAbs = queueDebut + posRess
        for (recul in 0..220) {
            val debutChaine = posAbs - recul
            if (debutChaine < 16) break
            val longueur = uLireI32(resultat, debutChaine - 4, sf.le)
            if (longueur == recul + 5) {
                for (i in max(queueDebut, debutChaine - 16) until resultat.size) resultat[i] = 0
                break
            }
        }
    }
    return resultat
}

fun uImporterObj(modele: UModele, sf: USf, texte: String, parent: UObjet?): String {
    val groupes = upParserObj(texte)
    // Modèle Mesh à structure reconnue + GO modèle MeshFilter/MeshRenderer.
    var modeleMesh: UObjet? = null
    var structure: UpStructureMesh? = null
    for (candidat in sf.objets.filter { it.classId == 43 }.sortedByDescending { it.payload.size }) {
        val s = upStructureMesh(sf, candidat) ?: continue
        modeleMesh = candidat; structure = s; break
    }
    if (modeleMesh == null || structure == null)
        throw UabeaErreur("aucun Mesh modèle à structure reconnue dans ${sf.nom} : import OBJ refusé (rien créé). Ouvre un level avec un Mesh classique.")
    val index32 = groupes.any { it.positions.size > 65535 }
    if (index32 && !structure.index32Modele)
        throw UabeaErreur("OBJ de plus de 65535 sommets : le Mesh modèle est en index 16 bits, import refusé (rien créé)")
    var modeleGo: UObjet? = null
    var modeleMf: UObjet? = null
    var modeleMr: UObjet? = null
    for (candidat in sf.objets.filter { it.classId == 1 }) {
        val comps = upComposants(sf, candidat)
        val mf = comps.firstOrNull { it.classId == 33 } ?: continue
        val mr = comps.firstOrNull { it.classId == 23 } ?: continue
        modeleGo = candidat; modeleMf = mf; modeleMr = mr; break
    }
    if (modeleGo == null || modeleMf == null || modeleMr == null)
        throw UabeaErreur("aucun GameObject modèle MeshFilter+MeshRenderer dans ${sf.nom} : import OBJ refusé (rien créé)")
    val templateGo = sf.objets.firstOrNull { it.classId == 1 }
    val templateTr = sf.objets.firstOrNull { it.classId == 4 }
    // Snapshot pour rollback.
    val objetsAvant = sf.objets.toList()
    val structureDirtyAvant = sf.structureDirty
    val modifieAvant = modele.modifie
    val parentTr = parent?.let { upTransformDe(sf, it) }
    val parentTrPayloadAvant = parentTr?.payload?.copyOf()
    val parentTrModifieAvant = parentTr?.modifie ?: false
    try {
        val noms = sf.objets.filter { it.classId == 1 }.map { upNomBrut(sf, it) }.toMutableSet()
        var totalTris = 0
        for (groupe in groupes) {
            var nom = groupe.nom
            var n = 1
            while (nom in noms) { nom = "${groupe.nom} ($n)"; n++ }
            noms.add(nom)
            val payloadMesh = upPayloadMeshImport(sf, modeleMesh, structure,
                UpGroupeObj(nom).also {
                    it.positions.addAll(groupe.positions); it.normales.addAll(groupe.normales)
                    it.uvs.addAll(groupe.uvs); it.tris.addAll(groupe.tris)
                }, groupe.positions.size > 65535)
            val mesh = UObjet(sf.nouveauPath(), modeleMesh.typeId, 43, modeleMesh.typeNom,
                payloadMesh, null, 0, 0, modeleMesh.scriptIndex)
            mesh.modifie = true
            sf.objets.add(mesh); sf.structureDirty = true
            val go = uAjouterObjet(sf, 1, ByteArray(0))
            val parentTrId = parentTr?.pathId ?: 0L
            val tr = uAjouterObjet(sf, 4, uPayloadTransform(sf, go.pathId, parentTrId, templateTr))
            val mf = uCloneComposant(sf, modeleMf, go.pathId)
            // Pointer le PPtr mesh du MeshFilter cloné sur le nouveau mesh.
            var pointe = false
            var pos = 0
            while (pos + 12 <= mf.payload.size && !pointe) {
                val file = uLireI32(mf.payload, pos, sf.le)
                val path = uLireI64(mf.payload, pos + 4, sf.le)
                if (pos >= 12 && file in 0..sf.externals.size && path != 0L &&
                    upResoudre(modele, sf, file, path, 43) != null) {
                    uPatchI32(mf.payload, pos, 0, sf.le); uPatchI64(mf.payload, pos + 4, mesh.pathId, sf.le)
                    pointe = true
                }
                pos += 4
            }
            if (!pointe && mf.payload.size >= 24) {
                uPatchI32(mf.payload, 12, 0, sf.le); uPatchI64(mf.payload, 16, mesh.pathId, sf.le)
            }
            mf.modifie = true; mf.champs = null
            val mr = uCloneComposant(sf, modeleMr, go.pathId)
            go.payload = uPayloadGo(sf, nom, listOf(tr.pathId, mf.pathId, mr.pathId), templateGo)
            go.modifie = true; go.champs = null
            uParentTransform(sf, parent, tr)
            totalTris += groupe.tris.size / 3
        }
        modele.modifie = true
        return "✅ OBJ importé : ${groupes.size} objet(s), $totalTris triangles" +
            (parent?.let { " sous ${upNomBrut(sf, it)}" } ?: " à la racine") +
            " (mesh cloné de « ${upNomBrut(sf, modeleMesh)} »). Pense à sauvegarder."
    } catch (e: Exception) {
        sf.objets.clear(); sf.objets.addAll(objetsAvant)
        sf.structureDirty = structureDirtyAvant
        modele.modifie = modifieAvant
        if (parentTr != null && parentTrPayloadAvant != null) {
            parentTr.payload = parentTrPayloadAvant
            parentTr.modifie = parentTrModifieAvant
            parentTr.champs = null
        }
        if (e is UabeaErreur) throw e
        throw UabeaErreur("import OBJ échoué, rien créé : ${e.message}")
    }
}

// ───────────────────────── JSON minimal maison ─────────────────────────

private fun upJsonEcrire(v: Any?, sb: StringBuilder, profondeur: Int = 0) {
    when (v) {
        null -> sb.append("null")
        is Boolean -> sb.append(if (v) "true" else "false")
        is Number -> {
            val d = v.toDouble()
            if (v is Float || v is Double) {
                if (d.isFinite()) sb.append(v.toString()) else sb.append("0")
            } else sb.append(v.toString())
        }
        is String -> {
            sb.append('"')
            for (c in v) when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c.code < 32) sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
            sb.append('"')
        }
        is Map<*, *> -> {
            if (profondeur > 24) { sb.append("{}"); return }
            sb.append('{')
            var premier = true
            for ((cle, valeur) in v) {
                if (!premier) sb.append(',')
                premier = false
                upJsonEcrire(cle.toString(), sb, profondeur + 1)
                sb.append(':')
                upJsonEcrire(valeur, sb, profondeur + 1)
            }
            sb.append('}')
        }
        is List<*> -> {
            if (profondeur > 24) { sb.append("[]"); return }
            sb.append('[')
            for ((i, item) in v.withIndex()) {
                if (i > 0) sb.append(',')
                upJsonEcrire(item, sb, profondeur + 1)
            }
            sb.append(']')
        }
        else -> upJsonEcrire(v.toString(), sb, profondeur + 1)
    }
}

private class UpJsonParser(val texte: String) {
    var pos = 0
    fun parser(): Any? { val v = valeur(); espaces(); return v }
    fun espaces() { while (pos < texte.length && texte[pos] in " \t\r\n") pos++ }
    fun valeur(): Any? {
        espaces()
        if (pos >= texte.length) throw UabeaErreur("JSON tronqué")
        return when (texte[pos]) {
            '{' -> {
                pos++; val m = linkedMapOf<String, Any?>(); espaces()
                if (pos < texte.length && texte[pos] == '}') { pos++; return m }
                while (true) {
                    espaces()
                    val cle = chaine()
                    espaces()
                    if (pos >= texte.length || texte[pos] != ':') throw UabeaErreur("JSON : ':' attendu à $pos")
                    pos++
                    m[cle] = valeur()
                    espaces()
                    if (pos < texte.length && texte[pos] == ',') { pos++; continue }
                    if (pos < texte.length && texte[pos] == '}') { pos++; break }
                    throw UabeaErreur("JSON : '}' attendu à $pos")
                }
                m
            }
            '[' -> {
                pos++; val liste = mutableListOf<Any?>(); espaces()
                if (pos < texte.length && texte[pos] == ']') { pos++; return liste }
                while (true) {
                    liste.add(valeur())
                    espaces()
                    if (pos < texte.length && texte[pos] == ',') { pos++; continue }
                    if (pos < texte.length && texte[pos] == ']') { pos++; break }
                    throw UabeaErreur("JSON : ']' attendu à $pos")
                }
                liste
            }
            '"' -> chaine()
            't' -> { attendre("true"); true }
            'f' -> { attendre("false"); false }
            'n' -> { attendre("null"); null }
            else -> nombre()
        }
    }
    fun attendre(mot: String) {
        if (!texte.startsWith(mot, pos)) throw UabeaErreur("JSON invalide à $pos")
        pos += mot.length
    }
    fun chaine(): String {
        if (pos >= texte.length || texte[pos] != '"') throw UabeaErreur("JSON : chaîne attendue à $pos")
        pos++
        val sb = StringBuilder()
        while (pos < texte.length) {
            val c = texte[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= texte.length) break
                    when (val e = texte[pos++]) {
                        '"' -> sb.append('"'); '\\' -> sb.append('\\'); '/' -> sb.append('/')
                        'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t')
                        'b' -> sb.append('\b'); 'f' -> sb.append('\u000C')
                        'u' -> {
                            if (pos + 4 > texte.length) throw UabeaErreur("JSON : \\u tronqué")
                            sb.append(texte.substring(pos, pos + 4).toIntOrNull(16)?.toChar()
                                ?: throw UabeaErreur("JSON : \\u invalide"))
                            pos += 4
                        }
                        else -> throw UabeaErreur("JSON : échappement \\$e invalide")
                    }
                }
                else -> sb.append(c)
            }
        }
        throw UabeaErreur("JSON : chaîne non terminée")
    }
    fun nombre(): Any {
        val debut = pos
        while (pos < texte.length && texte[pos] in "-+0123456789.eE") pos++
        val brut = texte.substring(debut, pos)
        if (brut.isEmpty()) throw UabeaErreur("JSON : valeur invalide à $debut")
        return brut.toLongOrNull() ?: brut.toDoubleOrNull()
            ?: throw UabeaErreur("JSON : nombre « $brut » invalide")
    }
}

fun uJsonLotExporter(modele: UModele): ByteArray {
    modele.chargerTout()
    val sortie = ByteArrayOutputStream()
    val zip = ZipOutputStream(sortie)
    var compte = 0
    val entrees = mutableListOf<String>()
    for ((fichier, sf) in modele.fichiers) {
        val dossier = fichier.replace(Regex("[^A-Za-z0-9._-]+"), "_")
        for (o in sf.objets) {
            val champs = try { uDecoderObjet(sf, o, complet = true) }
                catch (e: Exception) { try { uDecoderObjet(sf, o, complet = false) } catch (e2: Exception) { linkedMapOf() } }
            val asset = linkedMapOf<String, Any?>(
                "fichier" to fichier,
                "pathId" to o.pathId,
                "classId" to o.classId,
                "type" to o.typeNom,
                "nom" to upNomBrut(sf, o),
                "champs" to champs)
            val sb = StringBuilder(); upJsonEcrire(asset, sb)
            val nomEntree = "$dossier/${o.pathId}.json"
            zip.putNextEntry(ZipEntry(nomEntree))
            zip.write(sb.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            entrees.add(nomEntree); compte++
        }
    }
    val manifest = linkedMapOf<String, Any?>(
        "format" to "colanet-uabea-json-lot",
        "version" to 1,
        "fichiers" to modele.fichiers.keys.toList(),
        "assets" to compte,
        "entrees" to entrees)
    val sb = StringBuilder(); upJsonEcrire(manifest, sb)
    zip.putNextEntry(ZipEntry("manifest.json"))
    zip.write(sb.toString().toByteArray(Charsets.UTF_8))
    zip.closeEntry()
    zip.close()
    return sortie.toByteArray()
}

fun uJsonLotImporter(modele: UModele, data: ByteArray): String {
    val assets = mutableListOf<Map<*, *>>()
    fun ajouter(v: Any?) {
        when (v) {
            is Map<*, *> -> assets.add(v)
            is List<*> -> for (item in v) ajouter(item)
        }
    }
    if (data.size >= 2 && data[0] == 'P'.code.toByte() && data[1] == 'K'.code.toByte()) {
        val zip = ZipInputStream(ByteArrayInputStream(data))
        var entree = zip.nextEntry
        var lu = false
        while (entree != null) {
            if (!entree.isDirectory && entree.name.lowercase().endsWith(".json") &&
                !entree.name.endsWith("manifest.json", true)) {
                val contenu = zip.readBytes()
                ajouter(UpJsonParser(String(contenu, Charsets.UTF_8)).parser())
                lu = true
            }
            zip.closeEntry()
            entree = zip.nextEntry
        }
        zip.close()
        if (!lu) throw UabeaErreur("zip sans JSON d'asset (manifest seul ?)")
    } else {
        ajouter(UpJsonParser(String(data, Charsets.UTF_8)).parser())
    }
    if (assets.isEmpty()) throw UabeaErreur("aucun asset JSON à importer")
    var assetsModifies = 0; var champsModifies = 0; var ignores = 0
    val erreurs = mutableListOf<String>()
    val typesEditables = setOf("string", "bool", "UInt8", "SInt8", "char", "float",
        "SInt16", "UInt16", "SInt32", "UInt32", "int", "unsigned int",
        "SInt64", "UInt64", "long long", "double")
    for (asset in assets) {
        val fichier = asset["fichier"] as? String
        val pathId = (asset["pathId"] as? Number)?.toLong()
        if (fichier == null || pathId == null) { ignores++; continue }
        val sf = modele.fichiers[fichier] ?: modele.charger(fichier)
        if (sf == null) { erreurs.add("$fichier introuvable"); continue }
        val objet = sf.parPath(pathId)
        if (objet == null) { erreurs.add("$fichier #$pathId introuvable"); continue }
        val champs: Map<*, *> = (asset["champs"] as? Map<*, *>) ?: asset
        var modifieIci = false
        for ((cleBrute, valeur) in champs) {
            val cle = cleBrute as? String ?: continue
            if (cle in listOf("fichier", "pathId", "classId", "type", "nom", "champs")) continue
            if (valeur !is String && valeur !is Number && valeur !is Boolean) { ignores++; continue }
            try {
                uDecoderObjet(sf, objet, complet = true)
                val span = objet.spans[cle]
                if (span == null || span.type !in typesEditables) { ignores++; continue }
                uAppliquerValeur(sf, objet, cle, valeur.toString())
                champsModifies++; modifieIci = true
            } catch (e: Exception) {
                erreurs.add("$fichier #$pathId $cle : ${e.message}")
            }
        }
        if (modifieIci) assetsModifies++
    }
    if (champsModifies > 0) modele.modifie = true
    return "✅ JSON importé : $assetsModifies asset(s) modifié(s), $champsModifies champ(s) appliqué(s), " +
        "$ignores ignoré(s)" +
        if (erreurs.isEmpty()) ". Pense à sauvegarder."
        else ", ${erreurs.size} erreur(s) : " + erreurs.take(5).joinToString(" ; ")
}

// ───────────────────────── sons ─────────────────────────

data class UAudioInfo(val fichier: String, val sf: USf, val clip: UObjet, val nom: String, val ext: String, val taille: Int)

private fun upSignatureAudio(data: ByteArray): Pair<Int, String>? {
    fun commence(pos: Int, octets: ByteArray): Boolean {
        if (pos + octets.size > data.size) return false
        for (i in octets.indices) if (data[pos + i] != octets[i]) return false
        return true
    }
    val signatures = listOf(
        "OggS".toByteArray(Charsets.US_ASCII) to "ogg",
        "fLaC".toByteArray(Charsets.US_ASCII) to "flac",
        "ID3".toByteArray(Charsets.US_ASCII) to "mp3")
    var meilleur: Pair<Int, String>? = null
    for ((signature, ext) in signatures) {
        var pos = 0
        while (pos + signature.size <= data.size) {
            if (commence(pos, signature)) {
                if (meilleur == null || pos < meilleur.first) meilleur = pos to ext
                break
            }
            pos++
        }
    }
    // RIFF....WAVE
    var pos = 0
    while (pos + 12 <= data.size) {
        if (commence(pos, "RIFF".toByteArray(Charsets.US_ASCII)) &&
            commence(pos + 8, "WAVE".toByteArray(Charsets.US_ASCII))) {
            if (meilleur == null || pos < meilleur.first) meilleur = pos to "wav"
            break
        }
        pos++
    }
    // Frame MP3 : synchro 11 bits, couche non réservée.
    pos = 0
    while (pos + 2 <= data.size) {
        val b0 = data[pos].toInt() and 0xff
        val b1 = data[pos + 1].toInt() and 0xff
        if (b0 == 0xff && b1 and 0xe0 == 0xe0 && b1 and 0x18 != 0x08 && b1 and 0x06 != 0) {
            if (meilleur == null || pos < meilleur.first) meilleur = pos to "mp3"
            break
        }
        pos++
    }
    return meilleur
}

private fun upAudioLocaliser(modele: UModele, sf: USf, clip: UObjet): Pair<ByteArray, String>? {
    upSignatureAudio(clip.payload)?.let { (pos, ext) ->
        return clip.payload.copyOfRange(pos, clip.payload.size) to ext
    }
    val stream = try { upStreamSlice(modele, clip.payload, sf.le) } catch (e: Exception) { null }
    if (stream != null && stream.data.isNotEmpty()) {
        upSignatureAudio(stream.data)?.let { (pos, ext) ->
            return stream.data.copyOfRange(pos, stream.data.size) to ext
        }
        return stream.data to "bin"
    }
    return null
}

fun uAudios(modele: UModele): List<UAudioInfo> {
    modele.chargerTout()
    val sortie = mutableListOf<UAudioInfo>()
    for ((fichier, sf) in modele.fichiers) {
        for (o in sf.objets) if (o.classId == 83) {
            val localise = upAudioLocaliser(modele, sf, o)
            sortie.add(UAudioInfo(fichier, sf, o, upNomBrut(sf, o),
                localise?.second ?: "bin", localise?.first?.size ?: 0))
        }
    }
    return sortie
}

fun uAudioOctets(modele: UModele, info: UAudioInfo): ByteArray? =
    upAudioLocaliser(modele, info.sf, info.clip)?.first

// ───────────────────────── textures ─────────────────────────

data class UTextureInfo(val fichier: String, val sf: USf, val tex: UObjet, val nom: String,
                        val largeur: Int, val hauteur: Int, val format: Int)

private val UP_FORMATS_TEXTURE = setOf(1, 2, 3, 4, 5, 7, 10, 12, 13, 14)

private class UpMetaTexture(val largeur: Int, val hauteur: Int, val format: Int,
                            val posLargeur: Int, val posHauteur: Int, val posFormat: Int,
                            val tailleComplete: Long = 0)

private fun upTailleImageBase(largeur: Int, hauteur: Int, format: Int): Long {
    if (largeur <= 0 || hauteur <= 0) return 0
    val pixels = largeur.toLong() * hauteur
    return when (format) {
        1 -> pixels                 // Alpha8
        2, 7, 13 -> pixels * 2     // ARGB4444, RGB565, RGBA4444
        3 -> pixels * 3             // RGB24
        4, 5, 14 -> pixels * 4      // RGBA32, ARGB32, BGRA32
        10 -> max(1, (largeur + 3) / 4).toLong() * max(1, (hauteur + 3) / 4) * 8   // DXT1
        12 -> max(1, (largeur + 3) / 4).toLong() * max(1, (hauteur + 3) / 4) * 16  // DXT5
        else -> 0
    }
}

private fun upTailleImageMips(largeur: Int, hauteur: Int, format: Int): Long {
    var total = 0L; var l = largeur; var h = hauteur
    while (true) {
        total += upTailleImageBase(l, h, format)
        if (l == 1 && h == 1) break
        l = max(1, l / 2); h = max(1, h / 2)
    }
    return total
}

private fun upMetaTexture(sf: USf, tex: UObjet): UpMetaTexture? {
    // Arbre de types si disponible.
    if (sf.types.getOrNull(tex.typeId)?.arbre != null) {
        try {
            uDecoderObjet(sf, tex, complet = true)
            val l = (tex.champs?.get("m_Width") as? Number)?.toInt()
            val h = (tex.champs?.get("m_Height") as? Number)?.toInt()
            val f = (tex.champs?.get("m_TextureFormat") as? Number)?.toInt()
            if (l != null && h != null && f != null && l in 1..16384 && h in 1..16384) {
                return UpMetaTexture(l, h, f,
                    tex.spans["m_Width"]?.offset ?: -1,
                    tex.spans["m_Height"]?.offset ?: -1,
                    tex.spans["m_TextureFormat"]?.offset ?: -1,
                    (tex.champs?.get("m_CompleteImageSize") as? Number)?.toLong() ?: 0)
            }
        } catch (e: Exception) { }
    }
    // Heuristique : largeur, hauteur, format plausibles près du début.
    val payload = tex.payload
    val (_, finNom) = uLireChaine(payload, 0, sf.le)
    val debut = if (finNom > 0) finNom else 0
    var meilleur: UpMetaTexture? = null
    var meilleurScore = Int.MIN_VALUE
    var pos = debut
    val limite = min(payload.size - 12, debut + 256)
    while (pos <= limite) {
        val l = uLireI32(payload, pos, sf.le)
        val h = uLireI32(payload, pos + 4, sf.le)
        if (l in 1..16384 && h in 1..16384) {
            // Format juste après, ou après m_CompleteImageSize (+12),
            // ou après deux ints intermédiaires (+16) selon la version.
            for (decalageFormat in listOf(8, 12, 16)) {
                if (pos + decalageFormat + 4 > payload.size) continue
                val f = uLireI32(payload, pos + decalageFormat, sf.le)
                if (f !in UP_FORMATS_TEXTURE) continue
                var score = -pos - decalageFormat
                if (l and (l - 1) == 0) score += 100
                if (h and (h - 1) == 0) score += 100
                val base = upTailleImageBase(l, h, f)
                val mips = upTailleImageMips(l, h, f)
                if (base in 1..payload.size.toLong()) score += 200
                if (payload.size - base in 0..1024 || payload.size - mips in 0..1024) score += 500
                if (decalageFormat == 12) {
                    val complete = uLireI32(payload, pos + 8, sf.le).toLong() and 0xffffffffL
                    if (complete == base || complete == mips) score += 600
                }
                if (score > meilleurScore) {
                    meilleurScore = score
                    val complete = if (decalageFormat == 12)
                        uLireI32(payload, pos + 8, sf.le).toLong() and 0xffffffffL else 0L
                    meilleur = UpMetaTexture(l, h, f, pos, pos + 4, pos + decalageFormat, complete)
                }
            }
        }
        pos += 4
    }
    return meilleur
}

fun uTextures(modele: UModele): List<UTextureInfo> {
    modele.chargerTout()
    val sortie = mutableListOf<UTextureInfo>()
    for ((fichier, sf) in modele.fichiers) {
        for (o in sf.objets) if (o.classId == 28) {
            val meta = upMetaTexture(sf, o)
            sortie.add(UTextureInfo(fichier, sf, o, upNomBrut(sf, o),
                meta?.largeur ?: 0, meta?.hauteur ?: 0, meta?.format ?: -1))
        }
    }
    return sortie
}

/** Bloc image localisé : source (payload ou .resS), offset, taille, index nœud (-1 = payload). */
private class UpBlocImage(val source: ByteArray, val offset: Int, val taille: Int, val noeudIndex: Int, val streamOffset: Long)

private fun upLocaliserImage(modele: UModele, sf: USf, tex: UObjet, meta: UpMetaTexture): UpBlocImage? {
    val base = upTailleImageBase(meta.largeur, meta.hauteur, meta.format)
    if (base <= 0) return null
    val mips = upTailleImageMips(meta.largeur, meta.hauteur, meta.format)
    val stream = try { upStreamSlice(modele, tex.payload, sf.le) } catch (e: Exception) { null }
    if (stream != null && stream.data.size >= base) {
        val taille = when {
            meta.tailleComplete in base..mips && stream.data.size >= meta.tailleComplete -> meta.tailleComplete
            stream.data.size.toLong() == mips -> mips
            stream.data.size.toLong() == base -> base
            else -> min(stream.data.size.toLong(), mips)
        }
        return UpBlocImage(stream.data, 0, taille.toInt(), stream.noeudIndex, stream.offset)
    }
    val payload = tex.payload
    // Image en fin de payload, éventuellement suivie du StreamingInfo.
    val taillesCandidates = if (meta.tailleComplete in base..mips)
        listOf(meta.tailleComplete, mips, base).distinct() else listOf(mips, base).distinct()
    for (tailleCandidate in taillesCandidates) {
        if (tailleCandidate > payload.size) continue
        for (queue in listOf(0, 16, 20, 24, 28, 32, 48, 64, 96, 128, 192, 256, 384, 512)) {
            val offset = payload.size - queue - tailleCandidate.toInt()
            if (offset < 8) continue
            if (queue == 0 || String(payload, payload.size - queue, queue, Charsets.ISO_8859_1)
                    .lowercase().contains(".res")) {
                return UpBlocImage(payload, offset, tailleCandidate.toInt(), -1, 0)
            }
        }
    }
    // Repli : plus grand bloc plausible en fin de payload (base exacte).
    if (base <= payload.size - 8) {
        return UpBlocImage(payload, payload.size - base.toInt(), base.toInt(), -1, 0)
    }
    return null
}

private fun upArgb(a: Int, r: Int, g: Int, b: Int): Int =
    ((a and 0xff) shl 24) or ((r and 0xff) shl 16) or ((g and 0xff) shl 8) or (b and 0xff)

private fun upDecoderDxt(data: ByteArray, offset: Int, largeur: Int, hauteur: Int, dxt5: Boolean): IntArray {
    val sortieBas = IntArray(largeur * hauteur)
    val tailleBloc = if (dxt5) 16 else 8
    fun rgb565(v: Int): IntArray {
        val r = (v shr 11) and 0x1f; val g = (v shr 5) and 0x3f; val b = v and 0x1f
        return intArrayOf((r shl 3) or (r shr 2), (g shl 2) or (g shr 4), (b shl 3) or (b shr 2))
    }
    var pos = offset
    var by = 0
    while (by < hauteur) {
        var bx = 0
        while (bx < largeur) {
            if (pos + tailleBloc > data.size) return upFlipVertical(sortieBas, largeur, hauteur)
            val alphas = IntArray(16) { 255 }
            var posCouleur = pos
            if (dxt5) {
                val a0 = data[pos].toInt() and 0xff
                val a1 = data[pos + 1].toInt() and 0xff
                val table = IntArray(8)
                table[0] = a0; table[1] = a1
                if (a0 > a1) for (i in 2..7) table[i] = ((8 - i) * a0 + (i - 1) * a1) / 7
                else {
                    for (i in 2..5) table[i] = ((6 - i) * a0 + (i - 1) * a1) / 5
                    table[6] = 0; table[7] = 255
                }
                var bits = 0L
                for (i in 0 until 6) bits = bits or ((data[pos + 2 + i].toLong() and 0xff) shl (8 * i))
                for (i in 0 until 16) alphas[i] = table[((bits shr (3 * i)) and 7).toInt()]
                posCouleur = pos + 8
            }
            val c0 = (data[posCouleur].toInt() and 0xff) or ((data[posCouleur + 1].toInt() and 0xff) shl 8)
            val c1 = (data[posCouleur + 2].toInt() and 0xff) or ((data[posCouleur + 3].toInt() and 0xff) shl 8)
            val col0 = rgb565(c0); val col1 = rgb565(c1)
            val couleurs = Array(4) { IntArray(4) }
            couleurs[0] = intArrayOf(col0[0], col0[1], col0[2], 255)
            couleurs[1] = intArrayOf(col1[0], col1[1], col1[2], 255)
            if (c0 > c1 || dxt5) {
                couleurs[2] = intArrayOf((2 * col0[0] + col1[0]) / 3, (2 * col0[1] + col1[1]) / 3, (2 * col0[2] + col1[2]) / 3, 255)
                couleurs[3] = intArrayOf((col0[0] + 2 * col1[0]) / 3, (col0[1] + 2 * col1[1]) / 3, (col0[2] + 2 * col1[2]) / 3, 255)
            } else {
                couleurs[2] = intArrayOf((col0[0] + col1[0]) / 2, (col0[1] + col1[1]) / 2, (col0[2] + col1[2]) / 2, 255)
                couleurs[3] = intArrayOf(0, 0, 0, 0)
            }
            for (j in 0 until 4) {
                val ligneBits = data[posCouleur + 4 + j].toInt() and 0xff
                for (i in 0 until 4) {
                    val x = bx + i; val y = by + j
                    if (x >= largeur || y >= hauteur) continue
                    val idx = (ligneBits shr (2 * i)) and 3
                    val c = couleurs[idx]
                    val a = if (dxt5) alphas[j * 4 + i] else c[3]
                    sortieBas[y * largeur + x] = upArgb(a, c[0], c[1], c[2])
                }
            }
            pos += tailleBloc
            bx += 4
        }
        by += 4
    }
    return upFlipVertical(sortieBas, largeur, hauteur)
}

private fun upFlipVertical(pixelsBas: IntArray, largeur: Int, hauteur: Int): IntArray {
    val sortie = IntArray(pixelsBas.size)
    for (y in 0 until hauteur) {
        val source = (hauteur - 1 - y) * largeur
        pixelsBas.copyInto(sortie, y * largeur, source, source + largeur)
    }
    return sortie
}

fun uTexturePixels(modele: UModele, info: UTextureInfo): IntArray? {
    val meta = upMetaTexture(info.sf, info.tex) ?: return null
    if (meta.format !in UP_FORMATS_TEXTURE) return null
    val bloc = upLocaliserImage(modele, info.sf, info.tex, meta) ?: return null
    val data = bloc.source; val debut = bloc.offset
    val l = meta.largeur; val h = meta.hauteur
    if (l <= 0 || h <= 0 || l.toLong() * h > 64_000_000L) return null
    if (meta.format == 10 || meta.format == 12)
        return upDecoderDxt(data, debut, l, h, meta.format == 12)
    val base = upTailleImageBase(l, h, meta.format)
    if (debut + base > data.size) return null
    val pixelsBas = IntArray(l * h)
    for (i in 0 until l * h) {
        pixelsBas[i] = when (meta.format) {
            1 -> upArgb(data[debut + i].toInt() and 0xff, 255, 255, 255)
            2 -> { // ARGB4444
                val v = (data[debut + i * 2].toInt() and 0xff) or ((data[debut + i * 2 + 1].toInt() and 0xff) shl 8)
                val a = (v shr 12) and 0xf; val r = (v shr 8) and 0xf
                val g = (v shr 4) and 0xf; val b = v and 0xf
                upArgb(a * 17, r * 17, g * 17, b * 17)
            }
            3 -> upArgb(255, data[debut + i * 3].toInt() and 0xff,
                data[debut + i * 3 + 1].toInt() and 0xff, data[debut + i * 3 + 2].toInt() and 0xff)
            4 -> upArgb(data[debut + i * 4 + 3].toInt() and 0xff, data[debut + i * 4].toInt() and 0xff,
                data[debut + i * 4 + 1].toInt() and 0xff, data[debut + i * 4 + 2].toInt() and 0xff)
            5 -> upArgb(data[debut + i * 4].toInt() and 0xff, data[debut + i * 4 + 1].toInt() and 0xff,
                data[debut + i * 4 + 2].toInt() and 0xff, data[debut + i * 4 + 3].toInt() and 0xff)
            7 -> { // RGB565
                val v = (data[debut + i * 2].toInt() and 0xff) or ((data[debut + i * 2 + 1].toInt() and 0xff) shl 8)
                val r = (v shr 11) and 0x1f; val g = (v shr 5) and 0x3f; val b = v and 0x1f
                upArgb(255, (r shl 3) or (r shr 2), (g shl 2) or (g shr 4), (b shl 3) or (b shr 2))
            }
            13 -> { // RGBA4444
                val v = (data[debut + i * 2].toInt() and 0xff) or ((data[debut + i * 2 + 1].toInt() and 0xff) shl 8)
                val r = (v shr 12) and 0xf; val g = (v shr 8) and 0xf
                val b = (v shr 4) and 0xf; val a = v and 0xf
                upArgb(a * 17, r * 17, g * 17, b * 17)
            }
            14 -> upArgb(data[debut + i * 4 + 3].toInt() and 0xff, data[debut + i * 4 + 2].toInt() and 0xff,
                data[debut + i * 4 + 1].toInt() and 0xff, data[debut + i * 4].toInt() and 0xff)
            else -> return null
        }
    }
    return upFlipVertical(pixelsBas, l, h)
}

fun uRemplacerTexturePng(modele: UModele, info: UTextureInfo, pixels: IntArray, l: Int, h: Int): String {
    if (l <= 0 || h <= 0 || pixels.size < l * h)
        throw UabeaErreur("pixels PNG insuffisants pour ${l}x$h")
    val meta = upMetaTexture(info.sf, info.tex)
        ?: throw UabeaErreur("dimensions/format de « ${info.nom} » introuvables : remplacement refusé")
    val bloc = upLocaliserImage(modele, info.sf, info.tex, meta)
        ?: throw UabeaErreur("bloc image de « ${info.nom} » introuvable dans le payload/.resS : remplacement refusé")
    // RGBA32, ligne du bas d'abord (stockage Unity).
    val octets = ByteArray(l * h * 4)
    for (y in 0 until h) {
        val ySource = h - 1 - y
        for (x in 0 until l) {
            val argb = pixels[ySource * l + x]
            val pos = (y * l + x) * 4
            octets[pos] = (argb shr 16).toByte()
            octets[pos + 1] = (argb shr 8).toByte()
            octets[pos + 2] = argb.toByte()
            octets[pos + 3] = (argb shr 24).toByte()
        }
    }
    if (bloc.noeudIndex >= 0) {
        val bundle = modele.bundle ?: throw UabeaErreur("bundle absent pour le .resS")
        val noeud = bundle.noeuds[bloc.noeudIndex]
        val dataNoeud = bundle.noeudData(bloc.noeudIndex)
        val debut = bloc.streamOffset.toInt()
        if (debut < 0 || debut + bloc.taille > dataNoeud.size)
            throw UabeaErreur("slice .resS incohérente : remplacement refusé")
        noeud.data = dataNoeud.copyOfRange(0, debut) + octets +
            dataNoeud.copyOfRange(debut + bloc.taille, dataNoeud.size)
    } else {
        info.tex.payload = info.tex.payload.copyOfRange(0, bloc.offset) + octets +
            info.tex.payload.copyOfRange(bloc.offset + bloc.taille, info.tex.payload.size)
    }
    // Dimensions et format mis à jour quand localisés (payload, pas .resS).
    if (meta.posLargeur >= 0 && meta.posLargeur + 4 <= info.tex.payload.size)
        uPatchI32(info.tex.payload, meta.posLargeur, l, info.sf.le)
    if (meta.posHauteur >= 0 && meta.posHauteur + 4 <= info.tex.payload.size)
        uPatchI32(info.tex.payload, meta.posHauteur, h, info.sf.le)
    if (meta.posFormat >= 0 && meta.posFormat + 4 <= info.tex.payload.size)
        uPatchI32(info.tex.payload, meta.posFormat, 4, info.sf.le)
    info.tex.modifie = true; info.tex.champs = null
    modele.modifie = true
    return "✅ Texture « ${info.nom} » remplacée en RGBA32 ${l}x$h" +
        (if (bloc.noeudIndex >= 0) " (dans le .resS)" else "") +
        ". Sauvegarde (Ctrl+S / copie) pour écrire le fichier ; si le jeu attendait des mipmaps, " +
        "le niveau de base seul est fourni."
}

// ───────────────────────── copier composant / matériaux ─────────────────────────

private fun upNomGo(sf: USf, go: UObjet): String =
    upParserGo(sf, go)?.nom?.ifEmpty { null } ?: upNomBrut(sf, go)

private fun upInscrireComposant(sf: USf, go: UObjet, compPath: Long) {
    val nom = upNomGo(sf, go)
    val comps = upComposants(sf, go).map { it.pathId }.toMutableList()
    if (compPath !in comps) comps.add(compPath)
    go.payload = uPayloadGo(sf, nom, comps, go)
    go.modifie = true; go.champs = null
}

fun uCopierComposant(modele: UModele, sf: USf, source: UObjet, cibleGo: UObjet): String {
    if (source !in sf.objets)
        throw UabeaErreur("composant source absent de ${sf.nom} : copie entre fichiers refusée")
    if (cibleGo !in sf.objets || cibleGo.classId != 1)
        throw UabeaErreur("cible absente de ${sf.nom} ou pas un GameObject")
    if (source.classId == 4 || source.classId == 224)
        throw UabeaErreur("Transform/RectTransform ne se copie pas (un seul par objet)")
    if (source.classId == 1)
        throw UabeaErreur("c'est un GameObject : duplique l'objet ou copie un de ses composants")
    val clone = uCloneComposant(sf, source, cibleGo.pathId)
    try {
        upInscrireComposant(sf, cibleGo, clone.pathId)
    } catch (e: Exception) {
        sf.objets.remove(clone)
        throw UabeaErreur("copie du composant échouée, rien créé : ${e.message}")
    }
    clone.modifie = true
    if (source.classId == 114) {
        try {
            uDecoderObjet(sf, source, complet = false)
            val m = source.champs?.get("m_Script") as? Map<*, *>
            val fileId = (m?.get("file") as? Number)?.toInt() ?: 0
            val pathId = (m?.get("\$pptr") as? Number)?.toLong() ?: 0L
            if (pathId != 0L && sf.scriptTypes.none { it.fichier == fileId && it.pathId == pathId }) {
                sf.scriptTypes.add(UScriptType(fileId, pathId, null))
                sf.structureDirty = true
            }
        } catch (e: Exception) { }
    }
    modele.modifie = true
    return "✅ Composant ${source.typeNom} copié sur ${upNomGo(sf, cibleGo)} (valeurs conservées). Pense à sauvegarder."
}

fun uMateriauxObjet(modele: UModele, sf: USf, go: UObjet): List<Pair<USf, UObjet>> {
    if (go.classId == 21) return listOf(sf to go)
    val sortie = mutableListOf<Pair<USf, UObjet>>()
    val vus = mutableSetOf<Pair<String, Long>>()
    val composants = if (go.classId == 1) upComposants(sf, go) else listOf(go)
    for (comp in composants) {
        if (comp.classId !in listOf(23, 137, 212)) continue
        for ((fileId, pathId, _) in upPptrs(sf, comp)) {
            val cible = upResoudre(modele, sf, fileId, pathId, 21) ?: continue
            if (vus.add(cible.first.nom to cible.second.pathId)) sortie.add(cible)
        }
    }
    return sortie
}

/** Offset des 4 floats _Color/_BaseColor dans le payload matériau, ou -1. */
private fun upOffsetCouleur(sf: USf, mat: UObjet): Int {
    // Via spans de l'arbre : m_Colors[i].second.r ou _Color.r.
    try {
        if (sf.types.getOrNull(mat.typeId)?.arbre != null) {
            uDecoderObjet(sf, mat, complet = true)
            // Nom associé : m_Colors est une liste de paires first/second ;
            // les spans first[i] portent le nom, second[i].r la couleur.
            val noms = mutableMapOf<String, String>()
            for ((cle, span) in mat.spans) {
                if (cle.contains("m_Colors") && cle.endsWith(".first") && span.type == "string") {
                    val (texte, _) = uLireChaine(mat.payload, span.offset, sf.le)
                    noms[cle.removeSuffix(".first")] = texte
                }
            }
            for ((cle, span) in mat.spans) {
                if (!cle.endsWith(".r") || span.type != "float") continue
                val base = cle.removeSuffix(".r")
                val nomAssocie = noms[base.removeSuffix(".second")] ?: ""
                if (nomAssocie == "_Color" || nomAssocie == "_BaseColor" ||
                    cle.contains("_Color") || cle.contains("_BaseColor")) {
                    if (span.offset + 16 <= mat.payload.size) return span.offset
                }
            }
        }
    } catch (e: Exception) { }
    // Scan : chaîne _Color/_BaseColor puis 4 floats plausibles proches.
    val payload = mat.payload
    for (nom in listOf("_BaseColor", "_Color")) {
        val aiguille = nom.toByteArray(Charsets.US_ASCII)
        var pos = 0
        while (pos + aiguille.size <= payload.size) {
            var egal = true
            for (i in aiguille.indices) if (payload[pos + i] != aiguille[i]) { egal = false; break }
            if (egal) {
                val apres = pos + aiguille.size
                val suivant = if (apres < payload.size) payload[apres].toInt() and 0xff else 0
                val estIdent = suivant in 48..57 || suivant in 65..90 || suivant in 97..122 || suivant == 95
                if (!estIdent) {
                    var candidat = (apres + 3) / 4 * 4
                    val limite = min(payload.size - 16, apres + 64)
                    while (candidat <= limite) {
                        val r = uLireF32(payload, candidat, sf.le)
                        val g = uLireF32(payload, candidat + 4, sf.le)
                        val b = uLireF32(payload, candidat + 8, sf.le)
                        val a = uLireF32(payload, candidat + 12, sf.le)
                        if (listOf(r, g, b).all { it.isFinite() && it in 0f..16f } &&
                            a.isFinite() && a in 0f..1f && (r + g + b + a) > 0f)
                            return candidat
                        candidat += 4
                    }
                }
            }
            pos++
        }
    }
    return -1
}

fun uCouleurMateriau(sf: USf, mat: UObjet): Int? {
    val offset = upOffsetCouleur(sf, mat)
    if (offset < 0) return null
    fun canal(pos: Int): Int = (uLireF32(mat.payload, pos, sf.le).coerceIn(0f, 1f) * 255f).roundToInt()
    return upArgb(canal(offset + 12), canal(offset), canal(offset + 4), canal(offset + 8))
}

fun uReglerCouleurMateriau(sf: USf, mat: UObjet, argb: Int): String {
    val offset = upOffsetCouleur(sf, mat)
    if (offset < 0)
        throw UabeaErreur("couleur _Color/_BaseColor introuvable dans « ${upNomBrut(sf, mat)} » : rien modifié")
    uPatchF32(mat.payload, offset, ((argb shr 16) and 0xff) / 255f, sf.le)
    uPatchF32(mat.payload, offset + 4, ((argb shr 8) and 0xff) / 255f, sf.le)
    uPatchF32(mat.payload, offset + 8, (argb and 0xff) / 255f, sf.le)
    uPatchF32(mat.payload, offset + 12, ((argb shr 24) and 0xff) / 255f, sf.le)
    mat.modifie = true; mat.champs = null
    return "✅ Couleur de « ${upNomBrut(sf, mat)} » réglée. Sauvegarde pour écrire le fichier."
}

// ───────────────────────── code script ─────────────────────────

fun uCodeScript(modele: UModele, sf: USf, compOuScript: UObjet): String {
    var classe = compOuScript.scriptNom
    var namespace = ""
    var assembly = compOuScript.scriptAssembly
    var comp: UObjet? = if (compOuScript.classId == 114) compOuScript else null
    if (compOuScript.classId == 115) {
        uDecoderObjet(sf, compOuScript, complet = true)
        classe = (compOuScript.champs?.get("m_ClassName") as? String)?.ifEmpty { null }
            ?: upNomBrut(sf, compOuScript)
        namespace = (compOuScript.champs?.get("m_Namespace") as? String) ?: ""
        assembly = (compOuScript.champs?.get("m_AssemblyName") as? String) ?: assembly
    } else if (comp != null) {
        modele.chargerScripts()
        try {
            uDecoderObjet(sf, comp, complet = false)
            val m = comp.champs?.get("m_Script") as? Map<*, *>
            val fileId = (m?.get("file") as? Number)?.toInt() ?: 0
            val pathId = (m?.get("\$pptr") as? Number)?.toLong() ?: 0L
            val cible = if (pathId != 0L) upResoudre(modele, sf, fileId, pathId, 115) else null
            if (cible != null) {
                uDecoderObjet(cible.first, cible.second, complet = true)
                classe = (cible.second.champs?.get("m_ClassName") as? String)?.ifEmpty { null } ?: classe
                namespace = (cible.second.champs?.get("m_Namespace") as? String) ?: ""
                assembly = (cible.second.champs?.get("m_AssemblyName") as? String)?.ifEmpty { null } ?: assembly
            }
        } catch (e: Exception) { }
        if (classe.isEmpty()) classe = "ScriptInconnu"
    } else {
        throw UabeaErreur("sélectionne un MonoBehaviour ou un MonoScript pour voir son squelette C#")
    }
    val nomClasseSur = classe.replace(Regex("[^A-Za-z0-9_]"), "_").ifEmpty { "Script" }
    val sb = StringBuilder()
    sb.append("// Squelette généré par ColaNet UABEA depuis les données sérialisées.\n")
    sb.append("// Le code compilé du script n'est PAS dans le bundle (DLL / IL2CPP) :\n")
    sb.append("// ceci reconstruit la classe et ses champs, à recompiler dans Unity.\n")
    if (assembly.isNotEmpty()) sb.append("// Assembly d'origine : ").append(assembly).append('\n')
    sb.append("using UnityEngine;\n\n")
    val indent = if (namespace.isNotEmpty()) "    " else ""
    if (namespace.isNotEmpty()) sb.append("namespace ").append(namespace).append("\n{\n")
    sb.append(indent).append("public class ").append(nomClasseSur).append(" : MonoBehaviour\n")
    sb.append(indent).append("{\n")
    if (comp != null) {
        val champs = try { uDecoderObjet(sf, comp, complet = true) }
            catch (e: Exception) { uDecoderObjet(sf, comp, complet = false) }
        val ignores = setOf("m_GameObject", "m_Enabled", "m_Script", "m_Name")
        var nbChamps = 0
        for ((cle, valeur) in champs) {
            if (cle in ignores) continue
            val nomChamp = cle.replace(Regex("[^A-Za-z0-9_]"), "_")
            val (typeCs, defaut) = when (valeur) {
                is Boolean -> "bool" to if (valeur) " = true" else ""
                is Int -> "int" to if (valeur != 0) " = $valeur" else ""
                is Long -> "long" to if (valeur != 0L) " = ${valeur}L" else ""
                is Float -> "float" to if (valeur != 0f) " = ${valeur}f" else ""
                is Double -> "double" to if (valeur != 0.0) " = $valeur" else ""
                is String -> "string" to " = \"${valeur.replace("\\", "\\\\").replace("\"", "\\\"")}\""
                is List<*> -> "System.Collections.Generic.List<object>" to
                    " // ${valeur.size} élément(s) sérialisé(s), type exact inconnu sans Managed"
                is Map<*, *> -> if (valeur.containsKey("\$pptr"))
                    "UnityEngine.Object" to " // PPtr file=${valeur["file"]} path=${valeur["\$pptr"]}"
                    else "object" to " // structure sérialisée, type exact inconnu sans Managed"
                null -> "object" to ""
                else -> "object" to " // $valeur"
            }
            sb.append(indent).append("    public ").append(typeCs).append(' ').append(nomChamp)
                .append(defaut).append(";\n")
            nbChamps++
        }
        if (nbChamps == 0) sb.append(indent).append("    // Aucun champ sérialisé décodé.\n")
        if (comp.sourceChamps.isNotEmpty())
            sb.append(indent).append("    // Champs : ").append(comp.sourceChamps).append('\n')
    } else {
        sb.append(indent).append("    // Ouvre une instance (MonoBehaviour) pour lister ses champs.\n")
    }
    sb.append('\n').append(indent).append("    void Start() { }\n")
    sb.append(indent).append("    void Update() { }\n")
    sb.append(indent).append("}\n")
    if (namespace.isNotEmpty()) sb.append("}\n")
    return sb.toString()
}

// ───────────────────────── symétrie / clone d'objet ─────────────────────────

/** Clone récursif borné d'un GO + composants + enfants. Retourne le clone racine. */
private fun upClonerObjet(modele: UModele, sf: USf, source: UObjet, parent: UObjet?,
                          compteur: IntArray, profondeur: Int = 0): UObjet {
    if (profondeur > 32) throw UabeaErreur("hiérarchie trop profonde pour cloner")
    if (++compteur[0] > 500) throw UabeaErreur("trop d'objets à cloner (max 500)")
    val templateGo = sf.objets.firstOrNull { it.classId == 1 }
    val go = UObjet(sf.nouveauPath(), source.typeId, 1, source.typeNom, ByteArray(0), null, 0, 0)
    sf.objets.add(go); sf.structureDirty = true
    val trSource = upTransformDe(sf, source)
    val trPayload = if (trSource != null && trSource.payload.size >= 68) {
        val p = trSource.payload.copyOf()
        uPatchI32(p, 0, 0, sf.le); uPatchI64(p, 4, go.pathId, sf.le)
        // m_Children vidé (reconstruit), m_Father = parent.
        val compte = uLireI32(p, 52, sf.le)
        val finEnfants = if (compte in 0..100000) 56 + compte * 12 else 56
        val queue = if (finEnfants + 12 < p.size) p.copyOfRange(finEnfants + 12, p.size) else ByteArray(0)
        val out = ByteArrayOutputStream(); out.write(p, 0, 52)
        uEcrireI32(out, 0, sf.le)
        val parentTrId = parent?.let { upTransformDe(sf, it)?.pathId } ?: 0L
        uEcrireI32(out, 0, sf.le); uEcrireI64(out, parentTrId, sf.le)
        out.write(queue)
        out.toByteArray()
    } else {
        val templateTr = sf.objets.firstOrNull { it.classId == 4 }
        uPayloadTransform(sf, go.pathId, parent?.let { upTransformDe(sf, it)?.pathId } ?: 0L, templateTr)
    }
    val classeTr = trSource?.classId ?: 4
    val tr = UObjet(sf.nouveauPath(), trSource?.typeId ?: uTypePourClasse(sf, classeTr),
        classeTr, trSource?.typeNom ?: "Transform", trPayload, null, 0, 0)
    sf.objets.add(tr)
    val composants = mutableListOf(tr.pathId)
    for (comp in upComposants(sf, source)) {
        if (comp.classId == 4 || comp.classId == 224) continue
        composants.add(uCloneComposant(sf, comp, go.pathId).pathId)
    }
    go.payload = uPayloadGo(sf, upNomGo(sf, source), composants, templateGo)
    go.modifie = true; go.champs = null
    uParentTransform(sf, parent, tr)
    for (enfant in upEnfants(sf, source)) {
        upClonerObjet(modele, sf, enfant, go, compteur, profondeur + 1)
    }
    return go
}

private fun upAvecRollback(modele: UModele, sf: USf, parent: UObjet?, bloc: () -> String): String {
    val objetsAvant = sf.objets.toList()
    val structureDirtyAvant = sf.structureDirty
    val modifieAvant = modele.modifie
    val parentTr = parent?.let { upTransformDe(sf, it) }
    val parentPayloadAvant = parentTr?.payload?.copyOf()
    val parentModifieAvant = parentTr?.modifie ?: false
    // uParentTransform peut aussi toucher le transform du parent du clone :
    // snapshot de tous les transforms modifiés pendant l'opération via
    // comparaison finale impossible, donc snapshot léger des payloads Transform.
    val transformsAvant = sf.objets.filter { it.classId == 4 || it.classId == 224 }
        .associate { it.pathId to (it.payload.copyOf() to it.modifie) }
    try {
        return bloc()
    } catch (e: Exception) {
        sf.objets.clear(); sf.objets.addAll(objetsAvant)
        sf.structureDirty = structureDirtyAvant
        modele.modifie = modifieAvant
        for (o in sf.objets) {
            val avant = transformsAvant[o.pathId] ?: continue
            o.payload = avant.first; o.modifie = avant.second; o.champs = null
        }
        if (parentTr != null && parentPayloadAvant != null) {
            parentTr.payload = parentPayloadAvant; parentTr.modifie = parentModifieAvant
            parentTr.champs = null
        }
        if (e is UabeaErreur) throw e
        throw UabeaErreur("opération échouée, rien créé : ${e.message}")
    }
}

fun uSymetrie(modele: UModele, sf: USf, go: UObjet, axe: Int): String {
    if (go.classId != 1) throw UabeaErreur("symétrie : sélectionne un GameObject")
    if (axe !in 0..2) throw UabeaErreur("symétrie : axe 0 (X), 1 (Y) ou 2 (Z)")
    val inverse = upInverseEnfants(sf)
    val parent = upParentGo(sf, go, inverse)
    val lettre = "XYZ"[axe]
    return upAvecRollback(modele, sf, parent) {
        val compteur = intArrayOf(0)
        val clone = upClonerObjet(modele, sf, go, parent, compteur)
        val nom = "${upNomGo(sf, go)} (miroir $lettre)"
        val comps = upComposants(sf, clone).map { it.pathId }
        clone.payload = uPayloadGo(sf, nom, comps, go)
        clone.modifie = true; clone.champs = null
        val tr = upTransformDe(sf, clone)
            ?: throw UabeaErreur("transform du clone introuvable")
        if (tr.payload.size < 52) throw UabeaErreur("transform du clone illisible")
        val posAxe = 28 + axe * 4
        val echelleAxe = 40 + axe * 4
        uPatchF32(tr.payload, posAxe, -uLireF32(tr.payload, posAxe, sf.le), sf.le)
        uPatchF32(tr.payload, echelleAxe, -uLireF32(tr.payload, echelleAxe, sf.le), sf.le)
        tr.modifie = true; tr.champs = null
        modele.modifie = true
        "✅ Miroir $lettre créé : $nom (${compteur[0]} GameObject(s) cloné(s) avec enfants, " +
            "position et échelle $lettre inversées). Pense à sauvegarder."
    }
}

// ───────────────────────── TextMeshPro ─────────────────────────

fun uCreerTextMeshPro(modele: UModele, sf: USf, parent: UObjet?, texte: String,
                      taille: Float, argb: Int): UObjet {
    fun chercherModele(): Triple<USf, UObjet, UObjet>? {
        for ((_, autre) in modele.fichiers) {
            for (o in autre.objets) {
                if (o.classId != 114) continue
                val nomScript = o.scriptNom
                if (!nomScript.contains("TextMeshPro", true) && !nomScript.contains("TMP_Text", true)) continue
                if (autre != sf) continue // clone dans le même fichier seulement
                for (go in autre.objets) if (go.classId == 1) {
                    if (upComposants(autre, go).any { it.pathId == o.pathId })
                        return Triple(autre, go, o)
                }
            }
        }
        return null
    }
    modele.chargerScripts()
    var modeleTmp = chercherModele()
    if (modeleTmp == null) { modele.chargerTout(); modeleTmp = chercherModele() }
    if (modeleTmp == null)
        throw UabeaErreur("aucun TextMeshPro existant dans ${sf.nom} : impossible de créer un vrai TMP " +
            "sans modèle du jeu (police/matériau TMP absents). Ouvre un level qui contient déjà un texte TMP.")
    val (_, goModele, _) = modeleTmp
    val parentEffectif = parent ?: sf.objets.firstOrNull { go ->
        go.classId == 1 && upComposants(sf, go).any { it.classId == 223 }
    }
    var resultat: UObjet? = null
    upAvecRollback(modele, sf, parentEffectif) {
        val compteur = intArrayOf(0)
        val clone = upClonerObjet(modele, sf, goModele, parentEffectif, compteur)
        val compTmp = upComposants(sf, clone).firstOrNull {
            it.classId == 114 && (it.scriptNom.contains("TextMeshPro", true) ||
                it.scriptNom.contains("TMP_Text", true))
        } ?: throw UabeaErreur("composant TMP du clone introuvable")
        // m_text : span string, sinon recherche de l'ancien texte.
        var texteRegle = false
        try {
            uDecoderObjet(sf, compTmp, complet = true)
            val cleTexte = compTmp.spans.keys.firstOrNull {
                it == "m_text" || it.endsWith(".m_text") }
            if (cleTexte != null && compTmp.spans[cleTexte]?.type == "string") {
                uAppliquerValeur(sf, compTmp, cleTexte, texte)
                texteRegle = true
            }
        } catch (e: Exception) { }
        if (!texteRegle) {
            uDecoderObjet(sf, compTmp, complet = true)
            val ancien = compTmp.champs?.entries?.firstOrNull {
                it.key == "m_text" || it.key.endsWith("m_text")
            }?.value as? String
            if (ancien != null) {
                val aiguille = uChaineUnity(ancien, sf.le)
                var pos = 0; var trouve = -1
                while (pos + aiguille.size <= compTmp.payload.size) {
                    var egal = true
                    for (i in aiguille.indices) if (compTmp.payload[pos + i] != aiguille[i]) { egal = false; break }
                    if (egal) { trouve = pos; break }
                    pos++
                }
                if (trouve >= 0) {
                    val nouveau = uChaineUnity(texte, sf.le)
                    compTmp.payload = compTmp.payload.copyOfRange(0, trouve) + nouveau +
                        compTmp.payload.copyOfRange(trouve + aiguille.size, compTmp.payload.size)
                    compTmp.modifie = true; compTmp.champs = null
                    texteRegle = true
                }
            }
        }
        if (!texteRegle)
            throw UabeaErreur("m_text du modèle TMP introuvable (span et ancien texte absents) : rien créé")
        // Taille et couleur si spans connus.
        try {
            uDecoderObjet(sf, compTmp, complet = true)
            val cleTaille = compTmp.spans.keys.firstOrNull {
                it == "m_fontSize" || it.endsWith(".m_fontSize") }
            if (cleTaille != null && compTmp.spans[cleTaille]?.type == "float")
                uAppliquerValeur(sf, compTmp, cleTaille, taille.toString())
            uDecoderObjet(sf, compTmp, complet = true)
            for ((suffixe, valeur) in listOf(
                ".r" to ((argb shr 16) and 0xff) / 255f,
                ".g" to ((argb shr 8) and 0xff) / 255f,
                ".b" to (argb and 0xff) / 255f,
                ".a" to ((argb shr 24) and 0xff) / 255f)) {
                val cle = compTmp.spans.keys.firstOrNull {
                    (it.contains("m_fontColor") && it.endsWith(suffixe)) }
                if (cle != null && compTmp.spans[cle]?.type == "float")
                    uAppliquerValeur(sf, compTmp, cle, valeur.toString())
            }
        } catch (e: Exception) { /* taille/couleur best-effort, texte déjà réglé */ }
        val comps = upComposants(sf, clone).map { it.pathId }
        clone.payload = uPayloadGo(sf, "Text (TMP)", comps, goModele)
        clone.modifie = true; clone.champs = null
        modele.modifie = true
        resultat = clone
        "✅ Text (TMP) créé"
    }
    return resultat ?: throw UabeaErreur("création TextMeshPro échouée")
}

// ───────────────────────── Scene 3D Canvas ─────────────────────────
// Gris neutre 0.82, diffus par normale de face, fond ciel dégradé,
// grille au sol, tri peintre. Aucune texture, aucune couleur matériau.

class UabeaSceneVue(ctx: Context, private val entrees: List<USceneEntree>,
                    selectionPath: Long, etiquettesInit: Boolean,
                    private val onSelect: (UObjet) -> Unit) : View(ctx) {

    var etiquettes: Boolean = etiquettesInit
        set(value) { field = value; invalidate() }

    private var selection: Long = selectionPath
    private val densite = resources.displayMetrics.density

    // Géométrie monde précalculée (objets actifs avec mesh seulement :
    // les inactifs ne doivent ni déformer le cadrage ni manger le budget).
    private val sommetsMonde: FloatArray
    private val faceSommets: IntArray
    private val faceEntree: IntArray
    private val faceNormales: FloatArray
    private val faceCentres: FloatArray
    private val entreeCentre: FloatArray
    private val entreeRayon: FloatArray
    private val entreeBornes: FloatArray // min xyz, max xyz par entrée
    private val entreeDebutFace: IntArray
    private val entreeNbFaces: IntArray
    private val entreeDessinable: BooleanArray
    private val totalTriangles: Int
    private val nbMesh: Int
    private val centreScene = floatArrayOf(0f, 0f, 0f)
    private val bornesBas = floatArrayOf(-2f, -2f, -2f)
    private val bornesHaut = floatArrayOf(2f, 2f, 2f)
    private var rayonScene = 5f
    private var solY = 0f

    // Caméra orbitale, auto-cadrée tant que cola n'y a pas touché.
    private var lacet = -0.6f
    private var tangage = 0.45f
    private var distance = 12f
    private val cible = floatArrayOf(0f, 0f, 0f)
    private var cameraManuelle = false

    // Budget adaptatif : objets ENTIERS par importance à l'écran,
    // jamais 1 triangle sur N (trous et pointes déformées, capture 1.4.1).
    private var budgetTriangles = 70_000
    private var dureeDessinMs = 0f

    private val peinture = Paint(Paint.ANTI_ALIAS_FLAG)
    private val peintureTexte = Paint(Paint.ANTI_ALIAS_FLAG)
    private val chemin = Path()
    private var degradeCiel: LinearGradient? = null
    private var degradeHauteur = 0
    private var fpsAffiche = 0f
    private var camSommets = FloatArray(0)
    private var dernierDessin = 0L
    private val ordreFaces: IntArray
    private val ordreFacesTmp: IntArray
    private val profondeurFaces: FloatArray
    private val entreeCam: FloatArray // x, y, z caméra + rayon écran par entrée
    private val entreeIncluse: BooleanArray

    init {
        minimumHeight = (240 * densite).toInt()
        entreeCentre = FloatArray(entrees.size * 3)
        entreeRayon = FloatArray(entrees.size)
        entreeBornes = FloatArray(entrees.size * 6)
        entreeDebutFace = IntArray(entrees.size)
        entreeNbFaces = IntArray(entrees.size)
        entreeDessinable = BooleanArray(entrees.size)
        entreeCam = FloatArray(entrees.size * 4)
        entreeIncluse = BooleanArray(entrees.size)
        var totalSommets = 0
        var mesh = 0
        for ((index, e) in entrees.withIndex()) {
            entreeCentre[index * 3] = e.matrice[12]
            entreeCentre[index * 3 + 1] = e.matrice[13]
            entreeCentre[index * 3 + 2] = e.matrice[14]
            entreeRayon[index] = 0.5f
            val geo = e.geo
            if (e.actif && geo != null && geo.positions.isNotEmpty() && geo.tris.size >= 3) {
                entreeDessinable[index] = true
                mesh++
                totalSommets += geo.positions.size / 3
            }
        }
        nbMesh = mesh
        sommetsMonde = FloatArray(totalSommets * 3)
        // Faces par entrée, collectées avant aplatissement (le regroupement
        // de sommets des très gros meshes change leur nombre de triangles).
        val facesParEntree = arrayOfNulls<IntArray>(entrees.size)
        var baseSommet = 0
        var totalFaces = 0
        for ((index, e) in entrees.withIndex()) {
            if (!entreeDessinable[index]) continue
            val geo = e.geo!!
            val mat = e.matrice
            val nbSommets = geo.positions.size / 3
            val mins = floatArrayOf(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE)
            val maxs = floatArrayOf(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
            for (i in 0 until nbSommets) {
                val x = geo.positions[i * 3]; val y = geo.positions[i * 3 + 1]; val z = geo.positions[i * 3 + 2]
                val wx = mat[0] * x + mat[4] * y + mat[8] * z + mat[12]
                val wy = mat[1] * x + mat[5] * y + mat[9] * z + mat[13]
                val wz = mat[2] * x + mat[6] * y + mat[10] * z + mat[14]
                val pos = (baseSommet + i) * 3
                sommetsMonde[pos] = wx; sommetsMonde[pos + 1] = wy; sommetsMonde[pos + 2] = wz
                if (wx < mins[0]) mins[0] = wx; if (wx > maxs[0]) maxs[0] = wx
                if (wy < mins[1]) mins[1] = wy; if (wy > maxs[1]) maxs[1] = wy
                if (wz < mins[2]) mins[2] = wz; if (wz > maxs[2]) maxs[2] = wz
            }
            for (a in 0..2) {
                entreeCentre[index * 3 + a] = (mins[a] + maxs[a]) / 2
                entreeBornes[index * 6 + a] = mins[a]
                entreeBornes[index * 6 + 3 + a] = maxs[a]
            }
            val dx = maxs[0] - mins[0]; val dy = maxs[1] - mins[1]; val dz = maxs[2] - mins[2]
            entreeRayon[index] = max(0.05f, 0.5f * sqrt(dx * dx + dy * dy + dz * dz))
            val trisBruts = geo.tris.size / 3
            val faces = if (trisBruts > 40_000)
                regrouperSommets(geo, baseSommet, mins, maxs, 45_000)
            else {
                val copie = IntArray(trisBruts * 3)
                var n = 0
                var t = 0
                while (t + 2 < geo.tris.size) {
                    val a = geo.tris[t]; val b = geo.tris[t + 1]; val c = geo.tris[t + 2]
                    if (a in 0 until nbSommets && b in 0 until nbSommets && c in 0 until nbSommets &&
                        a != b && b != c && a != c) {
                        copie[n++] = baseSommet + a; copie[n++] = baseSommet + b; copie[n++] = baseSommet + c
                    }
                    t += 3
                }
                copie.copyOf(n)
            }
            facesParEntree[index] = faces
            entreeDebutFace[index] = totalFaces
            entreeNbFaces[index] = faces.size / 3
            totalFaces += faces.size / 3
            baseSommet += nbSommets
        }
        totalTriangles = totalFaces
        faceSommets = IntArray(totalFaces * 3)
        faceEntree = IntArray(totalFaces)
        faceNormales = FloatArray(totalFaces * 3)
        faceCentres = FloatArray(totalFaces * 3)
        profondeurFaces = FloatArray(totalFaces)
        ordreFaces = IntArray(totalFaces)
        ordreFacesTmp = IntArray(totalFaces)
        for ((index, faces) in facesParEntree.withIndex()) {
            if (faces == null) continue
            val debut = entreeDebutFace[index]
            for (f in 0 until faces.size / 3) {
                val face = debut + f
                val a = faces[f * 3]; val b = faces[f * 3 + 1]; val c = faces[f * 3 + 2]
                faceSommets[face * 3] = a; faceSommets[face * 3 + 1] = b; faceSommets[face * 3 + 2] = c
                faceEntree[face] = index
                val ax = sommetsMonde[a * 3]; val ay = sommetsMonde[a * 3 + 1]; val az = sommetsMonde[a * 3 + 2]
                val ux = sommetsMonde[b * 3] - ax; val uy = sommetsMonde[b * 3 + 1] - ay; val uz = sommetsMonde[b * 3 + 2] - az
                val vx = sommetsMonde[c * 3] - ax; val vy = sommetsMonde[c * 3 + 1] - ay; val vz = sommetsMonde[c * 3 + 2] - az
                var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
                val norme = sqrt(nx * nx + ny * ny + nz * nz)
                if (norme > 1e-12f && norme.isFinite()) { nx /= norme; ny /= norme; nz /= norme }
                else { nx = 0f; ny = 1f; nz = 0f }
                faceNormales[face * 3] = nx; faceNormales[face * 3 + 1] = ny; faceNormales[face * 3 + 2] = nz
                faceCentres[face * 3] = (ax + sommetsMonde[b * 3] + sommetsMonde[c * 3]) / 3
                faceCentres[face * 3 + 1] = (ay + sommetsMonde[b * 3 + 1] + sommetsMonde[c * 3 + 1]) / 3
                faceCentres[face * 3 + 2] = (az + sommetsMonde[b * 3 + 2] + sommetsMonde[c * 3 + 2]) / 3
            }
        }
        calculerBornesRobustes()
        cible[0] = centreScene[0]; cible[1] = centreScene[1]; cible[2] = centreScene[2]
        distance = rayonScene * 2.6f
        peintureTexte.textSize = 12f * densite
    }

    /**
     * LOD d'un très gros mesh par regroupement de sommets sur une grille
     * monde (comme le PC) : la silhouette reste, aucun trou ni pointe.
     * Retourne les indices monde des triangles gardés.
     */
    private fun regrouperSommets(geo: UGeo, baseSommet: Int, mins: FloatArray,
                                 maxs: FloatArray, cibleTris: Int): IntArray {
        val nbSommets = geo.positions.size / 3
        val etendue = max(maxs[0] - mins[0], max(maxs[1] - mins[1], maxs[2] - mins[2]))
        if (etendue <= 0f || !etendue.isFinite()) return IntArray(0)
        var meilleur: IntArray? = null
        for (divisions in intArrayOf(192, 144, 108, 80, 60, 44, 32, 22, 15, 10)) {
            val cellule = etendue / divisions
            val representant = HashMap<Int, Int>()
            val remap = IntArray(nbSommets)
            for (i in 0 until nbSommets) {
                val pos = (baseSommet + i) * 3
                val ix = ((sommetsMonde[pos] - mins[0]) / cellule).toInt().coerceIn(0, 255)
                val iy = ((sommetsMonde[pos + 1] - mins[1]) / cellule).toInt().coerceIn(0, 255)
                val iz = ((sommetsMonde[pos + 2] - mins[2]) / cellule).toInt().coerceIn(0, 255)
                val cle = (ix shl 16) or (iy shl 8) or iz
                remap[i] = representant.getOrPut(cle) { baseSommet + i }
            }
            val vus = HashSet<Long>()
            val sortie = ArrayList<Int>()
            var t = 0
            while (t + 2 < geo.tris.size) {
                val ia = geo.tris[t]; val ib = geo.tris[t + 1]; val ic = geo.tris[t + 2]
                t += 3
                if (ia !in 0 until nbSommets || ib !in 0 until nbSommets || ic !in 0 until nbSommets) continue
                val a = remap[ia]; val b = remap[ib]; val c = remap[ic]
                if (a == b || b == c || a == c) continue
                if (a < (1 shl 21) && b < (1 shl 21) && c < (1 shl 21)) {
                    val s = intArrayOf(a, b, c).sorted()
                    val cle = (s[0].toLong() shl 42) or (s[1].toLong() shl 21) or s[2].toLong()
                    if (!vus.add(cle)) continue
                }
                sortie.add(a); sortie.add(b); sortie.add(c)
            }
            meilleur = sortie.toIntArray()
            if (sortie.size / 3 <= cibleTris) break
        }
        return meilleur ?: IntArray(0)
    }

    /**
     * Bornes robustes façon PC : percentile 2 %/98 % des centres d'objets,
     * élargies aux bornes des meshes centrés sur la scène (gros sol,
     * Combined Mesh), en écartant les meshes aberrants très loin.
     */
    private fun calculerBornesRobustes() {
        val centres = mutableListOf<Int>()
        for (index in entrees.indices) if (entreeDessinable[index]) centres.add(index)
        if (centres.isEmpty()) {
            if (entrees.isNotEmpty()) {
                var sx = 0f; var sy = 0f; var sz = 0f
                for (e in entrees) { sx += e.matrice[12]; sy += e.matrice[13]; sz += e.matrice[14] }
                centreScene[0] = sx / entrees.size; centreScene[1] = sy / entrees.size
                centreScene[2] = sz / entrees.size
                for (a in 0..2) { bornesBas[a] = centreScene[a] - 2f; bornesHaut[a] = centreScene[a] + 2f }
                rayonScene = 3.5f; solY = centreScene[1] - 1f
            }
            return
        }
        fun percentile(axe: Int, fraction: Float): Float {
            val valeurs = FloatArray(centres.size) { entreeCentre[centres[it] * 3 + axe] }
            valeurs.sort()
            val rang = (fraction * valeurs.size).toInt().coerceIn(0, valeurs.size - 1)
            return valeurs[rang]
        }
        val bas = FloatArray(3) { percentile(it, 0.02f) }
        val haut = FloatArray(3) { percentile(it, 0.98f) }
        val centrePos = FloatArray(3) { (bas[it] + haut[it]) / 2 }
        var etenduePos = 4f
        for (a in 0..2) etenduePos = max(etenduePos, haut[a] - bas[a])
        for (index in centres) {
            var pres = true
            for (a in 0..2) {
                if (abs(entreeCentre[index * 3 + a] - centrePos[a]) > etenduePos * 1.5f + 10f) {
                    pres = false; break
                }
            }
            if (!pres) continue
            for (a in 0..2) {
                bas[a] = min(bas[a], entreeBornes[index * 6 + a])
                haut[a] = max(haut[a], entreeBornes[index * 6 + 3 + a])
            }
        }
        for (a in 0..2) {
            bornesBas[a] = bas[a]; bornesHaut[a] = haut[a]
            centreScene[a] = (bas[a] + haut[a]) / 2
        }
        val dx = haut[0] - bas[0]; val dy = haut[1] - bas[1]; val dz = haut[2] - bas[2]
        rayonScene = max(0.5f, 0.5f * sqrt(dx * dx + dy * dy + dz * dz))
        solY = bas[1]
    }

    /** Focale PC : en paysage, min(w,h) seul écrasait la scène au centre. */
    private fun focalePour(w: Int, h: Int): Float =
        max(min(w, h) * 0.95f, min(w * 0.72f, h * 1.45f)).coerceAtLeast(1f)

    private fun axesCamera(): Array<FloatArray> {
        val dirX = sin(lacet) * cos(tangage)
        val dirY = sin(tangage)
        val dirZ = cos(lacet) * cos(tangage)
        val avant = floatArrayOf(-dirX, -dirY, -dirZ)
        var rx = -avant[2]; var rz = avant[0]
        val normeR = sqrt(rx * rx + rz * rz)
        if (normeR < 1e-6f) { rx = 1f; rz = 0f } else { rx /= normeR; rz /= normeR }
        val droite = floatArrayOf(rx, 0f, rz)
        val haut = floatArrayOf(
            droite[1] * avant[2] - droite[2] * avant[1],
            droite[2] * avant[0] - droite[0] * avant[2],
            droite[0] * avant[1] - droite[1] * avant[0])
        return arrayOf(avant, droite, haut)
    }

    /** Distance pour que les 8 coins des bornes robustes tiennent à l'écran. */
    private fun cadrerAuto() {
        if (cameraManuelle || width <= 0 || height <= 0) return
        cible[0] = centreScene[0]; cible[1] = centreScene[1]; cible[2] = centreScene[2]
        val (avant, droite, haut) = axesCamera()
        val focale = focalePour(width, height)
        var d = rayonScene * 1.15f + 0.5f
        for (coinX in floatArrayOf(bornesBas[0], bornesHaut[0]))
            for (coinY in floatArrayOf(bornesBas[1], bornesHaut[1]))
                for (coinZ in floatArrayOf(bornesBas[2], bornesHaut[2])) {
                    val relX = coinX - cible[0]; val relY = coinY - cible[1]; val relZ = coinZ - cible[2]
                    val xCam = relX * droite[0] + relY * droite[1] + relZ * droite[2]
                    val yCam = relX * haut[0] + relY * haut[1] + relZ * haut[2]
                    val zCam = relX * avant[0] + relY * avant[1] + relZ * avant[2]
                    d = max(d, abs(xCam) * focale / (0.92f * max(width / 2f, 1f)) - zCam)
                    d = max(d, abs(yCam) * focale / (0.92f * max(height / 2f, 1f)) - zCam)
                }
        distance = d.coerceIn(rayonScene * 0.2f, rayonScene * 30f + 100f)
    }

    fun recentrer() {
        cameraManuelle = false
        cadrerAuto()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        degradeCiel = null
        cadrerAuto()
    }

    private class Camera(val oeil: FloatArray, val avant: FloatArray,
                         val droite: FloatArray, val haut: FloatArray, val focale: Float)

    private fun camera(): Camera {
        val (avant, droite, haut) = axesCamera()
        val dirX = -avant[0]; val dirY = -avant[1]; val dirZ = -avant[2]
        val oeil = floatArrayOf(cible[0] + dirX * distance, cible[1] + dirY * distance,
            cible[2] + dirZ * distance)
        return Camera(oeil, avant, droite, haut, focalePour(width, height))
    }

    /** Clip Sutherland d'un polygone caméra contre un plan v(x,y,z) <= 0. */
    private fun clipPlan(polyX: FloatArray, polyY: FloatArray, polyZ: FloatArray,
                         nbPoints: Int, plan: Int, proche: Float,
                         tanH: Float, tanV: Float,
                         sortieX: FloatArray, sortieY: FloatArray, sortieZ: FloatArray): Int {
        fun valeur(x: Float, y: Float, z: Float): Float = when (plan) {
            0 -> proche - z
            1 -> x - z * tanH
            2 -> -x - z * tanH
            3 -> y - z * tanV
            else -> -y - z * tanV
        }
        var nb = 0
        for (j in 0 until nbPoints) {
            val precedent = (j + nbPoints - 1) % nbPoints
            val v = valeur(polyX[j], polyY[j], polyZ[j])
            val vPrec = valeur(polyX[precedent], polyY[precedent], polyZ[precedent])
            val dedans = v <= 0f
            val dedansPrec = vPrec <= 0f
            if (dedans != dedansPrec) {
                val t = if (vPrec - v != 0f) vPrec / (vPrec - v) else 0f
                sortieX[nb] = polyX[precedent] + (polyX[j] - polyX[precedent]) * t
                sortieY[nb] = polyY[precedent] + (polyY[j] - polyY[precedent]) * t
                sortieZ[nb] = polyZ[precedent] + (polyZ[j] - polyZ[precedent]) * t
                nb++
            }
            if (dedans) {
                sortieX[nb] = polyX[j]; sortieY[nb] = polyY[j]; sortieZ[nb] = polyZ[j]
                nb++
            }
        }
        return nb
    }

    /** Segment caméra clippé au frustum, dessiné ou rien. */
    private fun dessinerSegment(canvas: Canvas, cam: Camera, cx: Float, cy: Float,
                                proche: Float, tanH: Float, tanV: Float,
                                a: FloatArray, b: FloatArray) {
        // Plans v <= 0, interpolation paramétrique t dans [0,1].
        var t0 = 0f; var t1 = 1f
        for (plan in 0..4) {
            fun valeur(x: Float, y: Float, z: Float): Float = when (plan) {
                0 -> proche - z
                1 -> x - z * tanH
                2 -> -x - z * tanH
                3 -> y - z * tanV
                else -> -y - z * tanV
            }
            val va = valeur(a[0], a[1], a[2])
            val vb = valeur(b[0], b[1], b[2])
            val dv = vb - va
            if (abs(dv) < 1e-12f) {
                if (va > 0f) return
            } else {
                val t = -va / dv
                if (dv > 0f) t1 = min(t1, t) else t0 = max(t0, t)
                if (t0 > t1) return
            }
        }
        val x0 = a[0] + (b[0] - a[0]) * t0; val y0 = a[1] + (b[1] - a[1]) * t0
        val z0 = a[2] + (b[2] - a[2]) * t0
        val x1 = a[0] + (b[0] - a[0]) * t1; val y1 = a[1] + (b[1] - a[1]) * t1
        val z1 = a[2] + (b[2] - a[2]) * t1
        if (z0 < proche * 0.5f || z1 < proche * 0.5f) return
        canvas.drawLine(cx + x0 * cam.focale / z0, cy - y0 * cam.focale / z0,
            cx + x1 * cam.focale / z1, cy - y1 * cam.focale / z1, peinture)
    }

    /** Tri radix des faces incluses, profondeur décroissante (painter). */
    private fun trierFaces(nb: Int) {
        if (nb < 2) return
        var source = ordreFaces
        var destination = ordreFacesTmp
        val comptes = IntArray(256)
        for (passe in 0..3) {
            comptes.fill(0)
            for (i in 0 until nb) {
                val bits = profondeurFaces[source[i]].toRawBits()
                val cle = if (bits >= 0) bits xor Int.MIN_VALUE else bits.inv()
                comptes[((cle.inv() ushr (passe * 8)) and 0xff)]++
            }
            var somme = 0
            for (i in 0..255) { val c = comptes[i]; comptes[i] = somme; somme += c }
            for (i in 0 until nb) {
                val face = source[i]
                val bits = profondeurFaces[face].toRawBits()
                val cle = if (bits >= 0) bits xor Int.MIN_VALUE else bits.inv()
                destination[comptes[((cle.inv() ushr (passe * 8)) and 0xff)]++] = face
            }
            val echange = source; source = destination; destination = echange
        }
        // 4 passes (pair) : le résultat est revenu dans ordreFaces.
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val debutNs = System.nanoTime()
        if (dernierDessin != 0L) {
            val dt = (debutNs - dernierDessin) / 1e9f
            if (dt in 0.001f..1f) {
                val fps = 1f / dt
                fpsAffiche = if (fpsAffiche == 0f) fps else fpsAffiche * 0.8f + fps * 0.2f
            }
        }
        dernierDessin = debutNs
        if (width == 0 || height == 0) return
        if (degradeCiel == null || degradeHauteur != height) {
            degradeHauteur = height
            degradeCiel = LinearGradient(0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.rgb(92, 140, 199), Color.rgb(199, 217, 230), Color.rgb(77, 74, 69)),
                floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
        }
        peinture.style = Paint.Style.FILL
        peinture.shader = degradeCiel
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), peinture)
        peinture.shader = null
        val cam = camera()
        val cx = width / 2f; val cy = height / 2f
        val proche = min(0.25f, max(0.02f, distance * 0.004f)).coerceAtMost(distance * 0.1f + 0.001f)
        val tanH = (width / 2f) / cam.focale * 1.03f
        val tanV = (height / 2f) / cam.focale * 1.03f
        fun projeter(x: Float, y: Float, z: Float, sortie: FloatArray) {
            val dx = x - cam.oeil[0]; val dy = y - cam.oeil[1]; val dz = z - cam.oeil[2]
            sortie[0] = dx * cam.droite[0] + dy * cam.droite[1] + dz * cam.droite[2]
            sortie[1] = dx * cam.haut[0] + dy * cam.haut[1] + dz * cam.haut[2]
            sortie[2] = dx * cam.avant[0] + dy * cam.avant[1] + dz * cam.avant[2]
        }
        // Grille au sol, segments clippés au frustum.
        peinture.style = Paint.Style.STROKE
        peinture.strokeWidth = 1f
        peinture.color = Color.argb(90, 255, 255, 255)
        val pasBrut = rayonScene / 5f
        val pas = 10f.pow(floor(Math.log10(max(0.001f, pasBrut).toDouble())).toFloat())
        val pasGrille = when {
            pasBrut / pas >= 5 -> pas * 5
            pasBrut / pas >= 2 -> pas * 2
            else -> pas
        }
        val etendue = rayonScene * 1.3f
        val tmpA = FloatArray(3); val tmpB = FloatArray(3)
        var gx = floor((centreScene[0] - etendue) / pasGrille) * pasGrille
        var garde = 0
        while (gx <= centreScene[0] + etendue && garde++ < 64) {
            projeter(gx, solY, centreScene[2] - etendue, tmpA)
            projeter(gx, solY, centreScene[2] + etendue, tmpB)
            dessinerSegment(canvas, cam, cx, cy, proche, tanH, tanV, tmpA, tmpB)
            gx += pasGrille
        }
        var gz = floor((centreScene[2] - etendue) / pasGrille) * pasGrille
        garde = 0
        while (gz <= centreScene[2] + etendue && garde++ < 64) {
            projeter(centreScene[0] - etendue, solY, gz, tmpA)
            projeter(centreScene[0] + etendue, solY, gz, tmpB)
            dessinerSegment(canvas, cam, cx, cy, proche, tanH, tanV, tmpA, tmpB)
            gz += pasGrille
        }
        // Sommets en espace caméra.
        val nbSommets = sommetsMonde.size / 3
        if (camSommets.size != sommetsMonde.size) camSommets = FloatArray(sommetsMonde.size)
        for (i in 0 until nbSommets) {
            val dx = sommetsMonde[i * 3] - cam.oeil[0]
            val dy = sommetsMonde[i * 3 + 1] - cam.oeil[1]
            val dz = sommetsMonde[i * 3 + 2] - cam.oeil[2]
            camSommets[i * 3] = dx * cam.droite[0] + dy * cam.droite[1] + dz * cam.droite[2]
            camSommets[i * 3 + 1] = dx * cam.haut[0] + dy * cam.haut[1] + dz * cam.haut[2]
            camSommets[i * 3 + 2] = dx * cam.avant[0] + dy * cam.avant[1] + dz * cam.avant[2]
        }
        // Culling par sphère englobante + importance écran, budget objets entiers.
        val candidats = ArrayList<Int>()
        val loin = distance + rayonScene * 6f
        for (index in entrees.indices) {
            entreeIncluse[index] = false
            if (!entreeDessinable[index]) continue
            val tmp = FloatArray(3)
            projeter(entreeCentre[index * 3], entreeCentre[index * 3 + 1],
                entreeCentre[index * 3 + 2], tmp)
            val rayon = entreeRayon[index]
            entreeCam[index * 4] = tmp[0]; entreeCam[index * 4 + 1] = tmp[1]
            entreeCam[index * 4 + 2] = tmp[2]
            entreeCam[index * 4 + 3] = rayon * cam.focale / max(tmp[2], proche)
            if (tmp[2] + rayon < proche) continue
            if (tmp[2] - rayon > loin) continue
            if (tmp[2] > proche) {
                if (abs(tmp[0]) - rayon > tmp[2] * tanH) continue
                if (abs(tmp[1]) - rayon > tmp[2] * tanV) continue
            }
            candidats.add(index)
        }
        candidats.sortWith(compareByDescending<Int> {
            if (entrees[it].go.pathId == selection) Float.MAX_VALUE
            else min(entreeCam[it * 4 + 3], width.toFloat())
        })
        var facesIncluses = 0
        var objetsInclus = 0
        for (index in candidats) {
            val nb = entreeNbFaces[index]
            val choisi = entrees[index].go.pathId == selection
            if (!choisi && facesIncluses > 0 && facesIncluses + nb > budgetTriangles) continue
            entreeIncluse[index] = true
            objetsInclus++
            for (f in entreeDebutFace[index] until entreeDebutFace[index] + nb) {
                val dx = faceCentres[f * 3] - cam.oeil[0]
                val dy = faceCentres[f * 3 + 1] - cam.oeil[1]
                val dz = faceCentres[f * 3 + 2] - cam.oeil[2]
                profondeurFaces[f] = dx * cam.avant[0] + dy * cam.avant[1] + dz * cam.avant[2]
                ordreFaces[facesIncluses++] = f
            }
        }
        trierFaces(facesIncluses)
        val lx = 0.321f; val ly = 0.766f; val lz = -0.557f
        var polyX = FloatArray(16); var polyY = FloatArray(16); var polyZ = FloatArray(16)
        var clipX = FloatArray(16); var clipY = FloatArray(16); var clipZ = FloatArray(16)
        var trianglesDessines = 0
        for (rang in 0 until facesIncluses) {
            val f = ordreFaces[rang]
            if (profondeurFaces[f] < proche * 0.5f) continue
            var nbPoints = 3
            for (j in 0..2) {
                val sommet = faceSommets[f * 3 + j]
                polyX[j] = camSommets[sommet * 3]
                polyY[j] = camSommets[sommet * 3 + 1]
                polyZ[j] = camSommets[sommet * 3 + 2]
            }
            // Clip frustum complet : proche + 4 côtés, coordonnées bornées.
            for (plan in 0..4) {
                nbPoints = clipPlan(polyX, polyY, polyZ, nbPoints, plan, proche,
                    tanH, tanV, clipX, clipY, clipZ)
                if (nbPoints < 3) break
                val ex = polyX; polyX = clipX; clipX = ex
                val ey = polyY; polyY = clipY; clipY = ey
                val ez = polyZ; polyZ = clipZ; clipZ = ez
            }
            if (nbPoints < 3) continue
            var nx = faceNormales[f * 3]; var ny = faceNormales[f * 3 + 1]; var nz = faceNormales[f * 3 + 2]
            val vueX = cam.oeil[0] - faceCentres[f * 3]
            val vueY = cam.oeil[1] - faceCentres[f * 3 + 1]
            val vueZ = cam.oeil[2] - faceCentres[f * 3 + 2]
            if (nx * vueX + ny * vueY + nz * vueZ < 0) { nx = -nx; ny = -ny; nz = -nz }
            val diffus = max(0f, nx * lx + ny * ly + nz * lz)
            val intensite = 0.38f + 0.62f * diffus
            val gris = (0.82f * intensite * 255f).roundToInt().coerceIn(0, 255)
            val indexEntree = faceEntree[f]
            val selectionne = entrees[indexEntree].go.pathId == selection
            peinture.color = if (selectionne) Color.rgb(
                (gris + (255 - gris) * 0.55f).roundToInt(),
                (gris + (140 - gris) * 0.55f).roundToInt().coerceIn(0, 255),
                (gris * 0.45f).roundToInt())
            else Color.rgb(gris, gris, gris)
            chemin.reset()
            for (j in 0 until nbPoints) {
                val sx = cx + polyX[j] * cam.focale / polyZ[j]
                val sy = cy - polyY[j] * cam.focale / polyZ[j]
                if (j == 0) chemin.moveTo(sx, sy) else chemin.lineTo(sx, sy)
            }
            chemin.close()
            peinture.style = Paint.Style.FILL
            canvas.drawPath(chemin, peinture)
            trianglesDessines++
            if (selectionne && entreeCam[indexEntree * 4 + 3] > 14 * densite) {
                peinture.style = Paint.Style.STROKE
                peinture.strokeWidth = 1.4f * densite
                peinture.color = Color.rgb(255, 110, 0)
                canvas.drawPath(chemin, peinture)
            }
        }
        // Boîte englobante orange de la sélection (lisible, pas un gribouillis).
        val indexSel = entrees.indexOfFirst { it.go.pathId == selection }
        if (indexSel >= 0 && entreeDessinable[indexSel]) {
            peinture.style = Paint.Style.STROKE
            peinture.strokeWidth = 2f * densite
            peinture.color = Color.rgb(255, 110, 0)
            val coins = Array(8) { FloatArray(3) }
            for (i in 0..7) {
                projeter(
                    if (i and 1 == 0) entreeBornes[indexSel * 6] else entreeBornes[indexSel * 6 + 3],
                    if (i and 2 == 0) entreeBornes[indexSel * 6 + 1] else entreeBornes[indexSel * 6 + 4],
                    if (i and 4 == 0) entreeBornes[indexSel * 6 + 2] else entreeBornes[indexSel * 6 + 5],
                    coins[i])
            }
            for ((a, b) in listOf(0 to 1, 1 to 3, 3 to 2, 2 to 0, 4 to 5, 5 to 7, 7 to 6, 6 to 4,
                    0 to 4, 1 to 5, 2 to 6, 3 to 7))
                dessinerSegment(canvas, cam, cx, cy, proche, tanH, tanV, coins[a], coins[b])
        }
        // Étiquettes limitées : gros objets à l'écran + sélection, max 24.
        if (etiquettes) {
            data class Etiquette(val index: Int, val sx: Float, val sy: Float, val rayonEcran: Float)
            val candidates = mutableListOf<Etiquette>()
            for (index in candidats) {
                val choisi = entrees[index].go.pathId == selection
                val rayonEcran = entreeCam[index * 4 + 3]
                if (!choisi && rayonEcran < 22 * densite) continue
                val z = entreeCam[index * 4 + 2]
                if (z < proche) continue
                val sx = cx + entreeCam[index * 4] * cam.focale / z
                val sy = cy - entreeCam[index * 4 + 1] * cam.focale / z
                if (sx < 0 || sx > width || sy < 0 || sy > height) continue
                candidates.add(Etiquette(index, sx, sy, if (choisi) Float.MAX_VALUE else rayonEcran))
            }
            candidates.sortByDescending { it.rayonEcran }
            val cellules = mutableSetOf<Long>()
            var dessinees = 0
            peintureTexte.textAlign = Paint.Align.CENTER
            for (etiquette in candidates) {
                if (dessinees >= 24) break
                val celluleX = (etiquette.sx / (140 * densite)).toInt()
                val celluleY = (etiquette.sy / (36 * densite)).toInt()
                val cle = (celluleX + 1000).toLong() * 100000L + (celluleY + 1000)
                if (!cellules.add(cle)) continue
                val nom = entrees[etiquette.index].nom.take(22)
                if (nom.isEmpty()) continue
                val largeurTexte = peintureTexte.measureText(nom)
                peinture.style = Paint.Style.FILL
                peinture.color = Color.argb(150, 0, 0, 0)
                canvas.drawRoundRect(RectF(etiquette.sx - largeurTexte / 2 - 4 * densite,
                    etiquette.sy - 13 * densite, etiquette.sx + largeurTexte / 2 + 4 * densite,
                    etiquette.sy + 4 * densite), 4 * densite, 4 * densite, peinture)
                peintureTexte.color = if (entrees[etiquette.index].go.pathId == selection)
                    Color.rgb(255, 160, 60) else Color.WHITE
                canvas.drawText(nom, etiquette.sx, etiquette.sy, peintureTexte)
                dessinees++
            }
        }
        // Compteurs réels du dessin.
        peinture.style = Paint.Style.FILL
        peinture.color = Color.argb(160, 0, 0, 0)
        val texteCompteurs = buildString {
            if (fpsAffiche > 0) append("${fpsAffiche.roundToInt()} FPS · ")
            append("$objetsInclus/$nbMesh mesh · ")
            if (trianglesDessines < totalTriangles) append("$trianglesDessines/$totalTriangles triangles")
            else append("$totalTriangles triangles")
        }
        peintureTexte.textAlign = Paint.Align.LEFT
        val largeurCompteurs = peintureTexte.measureText(texteCompteurs)
        canvas.drawRoundRect(RectF(8 * densite, 8 * densite,
            16 * densite + largeurCompteurs, 32 * densite), 6 * densite, 6 * densite, peinture)
        peintureTexte.color = Color.WHITE
        canvas.drawText(texteCompteurs, 12 * densite, 25 * densite, peintureTexte)
        if (nbMesh == 0) {
            peintureTexte.textAlign = Paint.Align.CENTER
            peintureTexte.color = Color.WHITE
            canvas.drawText("Aucun mesh actif décodé dans ce fichier", cx, cy, peintureTexte)
        }
        // Budget adaptatif selon le temps de dessin mesuré.
        val ms = (System.nanoTime() - debutNs) / 1e6f
        dureeDessinMs = if (dureeDessinMs == 0f) ms else dureeDessinMs * 0.8f + ms * 0.2f
        if (dureeDessinMs > 30f) budgetTriangles = max(25_000, (budgetTriangles * 0.92f).toInt())
        else if (dureeDessinMs < 15f) budgetTriangles = min(140_000, (budgetTriangles * 1.05f).toInt() + 1)
    }

    // ── Touch : orbite 1 doigt, pinch zoom, pan 2 doigts / long-press, tap sélection ──
    private var dernierX = 0f; private var dernierY = 0f
    private var debutX = 0f; private var debutY = 0f
    private var debutTemps = 0L
    private var modePan = false
    private var modeDecide = false
    private var distancePinch = 0f
    private var centrePinchX = 0f; private var centrePinchY = 0f

    override fun performClick(): Boolean { super.performClick(); return true }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dernierX = event.x; dernierY = event.y
                debutX = event.x; debutY = event.y
                debutTemps = event.eventTime
                modePan = false; modeDecide = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount >= 2) {
                    distancePinch = distanceDoigts(event)
                    centrePinchX = (event.getX(0) + event.getX(1)) / 2
                    centrePinchY = (event.getY(0) + event.getY(1)) / 2
                    modeDecide = true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount >= 2) {
                    cameraManuelle = true
                    val nouvelleDistance = distanceDoigts(event)
                    if (distancePinch > 0 && nouvelleDistance > 0) {
                        distance = (distance * distancePinch / nouvelleDistance)
                            .coerceIn(rayonScene * 0.05f, rayonScene * 30f + 100f)
                    }
                    distancePinch = nouvelleDistance
                    val nouveauCentreX = (event.getX(0) + event.getX(1)) / 2
                    val nouveauCentreY = (event.getY(0) + event.getY(1)) / 2
                    pan(nouveauCentreX - centrePinchX, nouveauCentreY - centrePinchY)
                    centrePinchX = nouveauCentreX; centrePinchY = nouveauCentreY
                    invalidate()
                } else if (event.pointerCount == 1) {
                    val dx = event.x - dernierX
                    val dy = event.y - dernierY
                    if (!modeDecide) {
                        val deplacement = sqrt((event.x - debutX) * (event.x - debutX) +
                            (event.y - debutY) * (event.y - debutY))
                        if (event.eventTime - debutTemps > 450 && deplacement < 24 * densite) {
                            modePan = true; modeDecide = true
                        } else if (deplacement > 12 * densite) {
                            modePan = false; modeDecide = true
                        }
                    }
                    if (modeDecide) cameraManuelle = true
                    if (modePan) pan(dx, dy)
                    else {
                        lacet -= dx * 0.008f
                        tangage = (tangage + dy * 0.008f).coerceIn(-1.45f, 1.45f)
                    }
                    dernierX = event.x; dernierY = event.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                val deplacement = sqrt((event.x - debutX) * (event.x - debutX) +
                    (event.y - debutY) * (event.y - debutY))
                if (event.eventTime - debutTemps < 300 && deplacement < 12 * densite) {
                    performClick()
                    selectionner(event.x, event.y)
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val restant = if (event.actionIndex == 0) 1 else 0
                if (restant < event.pointerCount) {
                    dernierX = event.getX(restant); dernierY = event.getY(restant)
                    debutX = dernierX; debutY = dernierY
                    debutTemps = event.eventTime
                    modeDecide = true; modePan = false
                }
            }
        }
        return true
    }

    private fun distanceDoigts(event: MotionEvent): Float {
        val dx = event.getX(0) - event.getX(1)
        val dy = event.getY(0) - event.getY(1)
        return sqrt(dx * dx + dy * dy)
    }

    private fun pan(dx: Float, dy: Float) {
        val cam = camera()
        val echelle = distance / cam.focale
        for (a in 0..2) {
            cible[a] -= cam.droite[a] * dx * echelle
            cible[a] += cam.haut[a] * dy * echelle
        }
    }

    private fun selectionner(x: Float, y: Float) {
        if (width == 0 || height == 0) return
        val cam = camera()
        val cx = width / 2f; val cy = height / 2f
        val proche = min(0.25f, max(0.02f, distance * 0.004f))
        var meilleur: UObjet? = null
        var meilleurScore = Float.MAX_VALUE
        for ((index, e) in entrees.withIndex()) {
            if (!e.actif) continue
            val dx = entreeCentre[index * 3] - cam.oeil[0]
            val dy = entreeCentre[index * 3 + 1] - cam.oeil[1]
            val dz = entreeCentre[index * 3 + 2] - cam.oeil[2]
            val camZ = dx * cam.avant[0] + dy * cam.avant[1] + dz * cam.avant[2]
            if (camZ < proche) continue
            val camX = dx * cam.droite[0] + dy * cam.droite[1] + dz * cam.droite[2]
            val camY = dx * cam.haut[0] + dy * cam.haut[1] + dz * cam.haut[2]
            val sx = cx + camX * cam.focale / camZ
            val sy = cy - camY * cam.focale / camZ
            val rayonEcran = entreeRayon[index] * cam.focale / camZ
            val distEcran = sqrt((x - sx) * (x - sx) + (y - sy) * (y - sy))
            // Un sol géant ne doit pas capturer tous les taps.
            val seuil = max(40 * densite, min(rayonEcran, 120 * densite))
            if (distEcran > seuil) continue
            var score = distEcran - min(rayonEcran, 80 * densite) * 0.5f + camZ * 0.01f
            if (e.geo == null) score += 200 * densite
            if (rayonEcran > 300 * densite) score += rayonEcran * 0.1f
            if (score < meilleurScore) { meilleurScore = score; meilleur = e.go }
        }
        meilleur?.let {
            selection = it.pathId
            invalidate()
            onSelect(it)
        }
    }
}
