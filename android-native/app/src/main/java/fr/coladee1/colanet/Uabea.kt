package fr.coladee1.colanet

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class UabeaErreur(message: String) : Exception(message)

// Chargement borné : progression + annulation/timeout vérifiés dans les boucles lourdes.
object UChargement {
    @Volatile var annule = false
    @Volatile var limiteMs = 0L
    @Volatile var progression: ((String) -> Unit)? = null
    private var dernierEnvoi = 0L
    fun demarrer(secondes: Long = 120, prog: ((String) -> Unit)? = null) {
        annule = false; limiteMs = System.currentTimeMillis() + secondes * 1000; progression = prog; dernierEnvoi = 0
    }
    fun terminer() { limiteMs = 0; progression = null }
    fun verifier() {
        if (annule) throw UabeaErreur("chargement annulé")
        if (limiteMs > 0 && System.currentTimeMillis() > limiteMs)
            throw UabeaErreur("délai dépassé pendant la lecture (fichier trop gros ou format non reconnu)")
    }
    fun dire(msg: String, force: Boolean = false) {
        verifier()
        val now = System.currentTimeMillis()
        if (force || now - dernierEnvoi >= 250) { dernierEnvoi = now; progression?.invoke(msg) }
    }
}

class ULecteur(val data: ByteArray, var le: Boolean = true) {
    var pos = 0
    fun reste() = data.size - pos
    fun brut(n: Int): ByteArray {
        if (n < 0 || pos + n > data.size) throw UabeaErreur("fichier tronqué à $pos (+$n/${data.size})")
        val r = data.copyOfRange(pos, pos + n); pos += n; return r
    }
    fun u8(): Int = brut(1)[0].toInt() and 0xff
    fun i16(): Int = ByteBuffer.wrap(brut(2)).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).short.toInt()
    fun u16(): Int = i16() and 0xffff
    fun i32(): Int = ByteBuffer.wrap(brut(4)).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).int
    fun u32(): Long = i32().toLong() and 0xffffffffL
    fun i64(): Long = ByteBuffer.wrap(brut(8)).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).long
    fun f32(): Float = ByteBuffer.wrap(brut(4)).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).float
    fun f64(): Double = ByteBuffer.wrap(brut(8)).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).double
    fun cstring(max: Int = 100000): String {
        val debut = pos
        while (pos < data.size && data[pos].toInt() != 0 && pos - debut < max) pos++
        if (pos >= data.size) throw UabeaErreur("chaîne non terminée à $debut")
        val s = String(data, debut, pos - debut, Charsets.UTF_8); pos++; return s
    }
    fun aligner(n: Int) { val r = pos % n; if (r != 0) brut(n - r) }
}

fun uEcrireI32(out: ByteArrayOutputStream, v: Int, le: Boolean) {
    val b = ByteBuffer.allocate(4).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putInt(v).array(); out.write(b)
}
fun uEcrireI64(out: ByteArrayOutputStream, v: Long, le: Boolean) {
    val b = ByteBuffer.allocate(8).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putLong(v).array(); out.write(b)
}
fun uPatchI32(data: ByteArray, pos: Int, v: Int, le: Boolean) {
    ByteBuffer.wrap(data).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putInt(pos, v)
}
fun uPatchI64(data: ByteArray, pos: Int, v: Long, le: Boolean) {
    ByteBuffer.wrap(data).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putLong(pos, v)
}
fun uPatchF32(data: ByteArray, pos: Int, v: Float, le: Boolean) {
    ByteBuffer.wrap(data).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putFloat(pos, v)
}
fun uLireI32(data: ByteArray, pos: Int, le: Boolean): Int =
    ByteBuffer.wrap(data, pos, 4).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).int
fun uLireI64(data: ByteArray, pos: Int, le: Boolean): Long =
    ByteBuffer.wrap(data, pos, 8).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).long
fun uLireF32(data: ByteArray, pos: Int, le: Boolean): Float =
    ByteBuffer.wrap(data, pos, 4).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).float

fun uLz4(data: ByteArray, attendu: Int): ByteArray {
    if (attendu < 0) throw UabeaErreur("LZ4 taille invalide")
    val out = ByteArray(attendu); var pos = 0; var ecrit = 0
    while (pos < data.size) {
        if ((pos and 0x3fff) == 0) UChargement.verifier()
        val token = data[pos++].toInt() and 0xff
        var lit = token shr 4
        if (lit == 15) { var b: Int; do { if (pos >= data.size) throw UabeaErreur("LZ4 tronqué"); b = data[pos++].toInt() and 0xff; lit += b } while (b == 255) }
        if (pos + lit > data.size || ecrit + lit > attendu) throw UabeaErreur("LZ4 tronqué")
        System.arraycopy(data, pos, out, ecrit, lit); pos += lit; ecrit += lit
        if (pos >= data.size) break
        if (pos + 2 > data.size) throw UabeaErreur("LZ4 tronqué")
        val offset = (data[pos].toInt() and 0xff) or ((data[pos + 1].toInt() and 0xff) shl 8); pos += 2
        if (offset <= 0 || offset > ecrit) throw UabeaErreur("LZ4 décalage invalide")
        var match = token and 15
        if (match == 15) { var b: Int; do { if (pos >= data.size) throw UabeaErreur("LZ4 tronqué"); b = data[pos++].toInt() and 0xff; match += b } while (b == 255) }
        match += 4
        if (ecrit + match > attendu) throw UabeaErreur("LZ4 plus grand que prévu")
        var debut = ecrit - offset
        var resteMatch = match
        while (resteMatch > 0) {
            val n = minOf(resteMatch, offset, attendu - ecrit)
            System.arraycopy(out, debut, out, ecrit, n)
            debut += n; ecrit += n; resteMatch -= n
        }
    }
    if (ecrit != attendu) throw UabeaErreur("LZ4 : $ecrit octets au lieu de $attendu")
    return out
}

fun uDecompresser(data: ByteArray, compression: Int, attendu: Int): ByteArray = when (compression) {
    0 -> data.copyOf(minOf(data.size, attendu))
    1 -> {
        // LZMA alone Unity : props(1)+dict(4)+taille(8 absente) -> reconstruire en-tête
        try {
            val entete = ByteArrayOutputStream()
            entete.write(data, 0, 5)
            uEcrireI64(entete, attendu.toLong(), true)
            entete.write(data, 5, data.size - 5)
            val flux = org.tukaani.xz.LZMAInputStream(ByteArrayInputStream(entete.toByteArray()))
            val r = flux.readBytes(); flux.close()
            if (r.size != attendu) r.copyOf(attendu) else r
        } catch (e: Exception) { throw UabeaErreur("LZMA illisible : ${e.message}") }
    }
    2, 3 -> uLz4(data, attendu)
    else -> throw UabeaErreur("compression Unity $compression non prise en charge")
}

data class UNoeudType(val type: String, val nom: String, val niveau: Int, val meta: Int, val taille: Int,
                      val enfants: MutableList<UNoeudType> = mutableListOf())
data class UType(val classId: Int, var scriptIndex: Int, val raw: ByteArray, val arbre: UNoeudType? = null,
                 val nomArbre: String = "", val classeRef: String = "", val namespaceRef: String = "", val assemblyRef: String = "")
data class UScriptType(var fichier: Int, var pathId: Long, val raw: ByteArray?)
data class UExternal(val raw: ByteArray?, val chemin: String)

class UObjet(var pathId: Long, var typeId: Int, var classId: Int, var typeNom: String,
             payloadInitial: ByteArray?, val entryRaw: ByteArray?, var posStart: Int, var posSize: Int,
             var scriptIndex: Int = -1) {
    // Lazy : à l'ouverture, aucun payload copié. Lu depuis le fichier source à la demande.
    private var payloadStocke: ByteArray? = payloadInitial
    var sourceData: ByteArray? = null
    var sourceDebut = 0
    var sourceTaille = 0
    var payload: ByteArray
        get() = payloadStocke ?: run {
            val src = sourceData ?: return ByteArray(0)
            val p = src.copyOfRange(sourceDebut, sourceDebut + sourceTaille)
            payloadStocke = p; p
        }
        set(v) { payloadStocke = v }
    val taillePayload: Int get() = payloadStocke?.size ?: sourceTaille
    var modifie = false
    var champs: LinkedHashMap<String, Any?>? = null
    var spans: Map<String, USpan> = emptyMap()
    var sourceChamps = ""
    var scriptNom = ""
    var scriptAssembly = ""
}

data class USpan(val offset: Int, val taille: Int, val type: String)

class USf(val nom: String, val version: Int, val le: Boolean, val unityVersion: String,
          val enableTree: Boolean, val types: MutableList<UType>, val objets: MutableList<UObjet>,
          val scriptTypes: MutableList<UScriptType>, val externals: MutableList<UExternal>,
          val refTypes: MutableList<UType>, val brut: ByteArray, val dataOffset: Long,
          val headerLen: Int, val typeCountPos: Int, val bigIdPos: Int, val objectCountPos: Int,
          val userPos: Int, val complet: Boolean, val bigId: Int) {
    var structureDirty = false
    // Index PathID + caches Hierarchy : sans eux, chaque objet relançait un
    // balayage linéaire de tout le level (gel infini sur un gros data.unity3d).
    private var indexPath: Map<Long, UObjet>? = null
    private var indexTaille = -1
    val cacheComposants = mutableMapOf<Long, List<UObjet>>()
    val cacheEnfants = mutableMapOf<Long, List<UObjet>>()
    var cacheRacines: List<UObjet>? = null
    private fun verifierIndex() {
        if (indexPath == null || indexTaille != objets.size) {
            indexPath = objets.associateBy { it.pathId }; indexTaille = objets.size
            cacheComposants.clear(); cacheEnfants.clear(); cacheRacines = null
        }
    }
    fun parPath(id: Long): UObjet? { verifierIndex(); return indexPath!![id] }
    fun pathIds(): Set<Long> { verifierIndex(); return indexPath!!.keys }
    fun nouveauPath(): Long { var m = 0L; for (o in objets) if (o.pathId > m) m = o.pathId; return m + 1 }
}

class UBundle(val version: Int, val player: String, val engine: String,
              val noeuds: MutableList<UNoeud>, val blocs: List<UBloc>, val data: ByteArray) {
    val cacheBlocs = mutableMapOf<Int, ByteArray>()
    fun noeudData(index: Int): ByteArray {
        val n = noeuds[index]; n.data?.let { return it }
        val debut = n.offset; val fin = n.offset + n.taille
        val out = ByteArrayOutputStream()
        blocs.forEachIndexed { bi, b ->
            val bd = b.decompOff; val bf = bd + b.tailleDecomp
            if (bf > debut && bd < fin) {
                UChargement.dire("⏳ Décompression de ${n.nom}… bloc ${bi + 1}/${blocs.size}")
                if (!cacheBlocs.containsKey(bi)) {
                    if (cacheBlocs.size >= 32) cacheBlocs.clear()
                    cacheBlocs[bi] = uDecompresser(data.copyOfRange(b.compOff, b.compOff + b.tailleComp), b.flags and 0x3f, b.tailleDecomp)
                }
                val bdta = cacheBlocs[bi]!!
                val s = (maxOf(debut, bd) - bd).toInt(); val e = (minOf(fin, bf) - bd).toInt()
                out.write(bdta, s, e - s)
            }
        }
        n.data = out.toByteArray(); cacheBlocs.clear(); return n.data!!
    }
}
data class UNoeud(val nom: String, val flags: Int, val offset: Long, val taille: Long, var data: ByteArray? = null)
data class UBloc(val decompOff: Long, val tailleDecomp: Int, val compOff: Int, val tailleComp: Int, val flags: Int)

class UModele(val nomSource: String, val bundle: UBundle?, val sfUnique: USf?) {
    val fichiers = linkedMapOf<String, USf>()
    val erreurs = linkedMapOf<String, String>()
    var modifie = false
    init { if (sfUnique != null) fichiers[sfUnique.nom] = sfUnique }
    fun nomsFichiers(): List<String> = bundle?.noeuds?.map { it.nom } ?: fichiers.keys.toList()
    fun estRessource(nom: String) = nom.lowercase().endsWith(".ress") || nom.lowercase().endsWith(".resource")
    fun charger(nom: String): USf? {
        fichiers[nom]?.let { return it }
        if (erreurs.containsKey(nom) || estRessource(nom)) return null
        val b = bundle ?: return null
        val idx = b.noeuds.indexOfFirst { it.nom == nom }; if (idx < 0) return null
        return try {
            UChargement.dire("⏳ Lecture de $nom (${b.noeuds[idx].taille / 1048576} Mo)…", true)
            val sf = uLireSerialized(b.noeudData(idx), nom)
            fichiers[nom] = sf
            // Hierarchy préparée ici (thread de fond) : l'affichage ne gèle plus.
            try { uRacines(sf) } catch (e: Exception) { if (e is UabeaErreur) throw e }
            sf
        } catch (e: OutOfMemoryError) { erreurs[nom] = "mémoire insuffisante sur le téléphone pour $nom"; null }
        catch (e: Exception) { erreurs[nom] = e.message ?: "illisible"; null }
    }
    fun chargerScripts() {
        for (nom in nomsFichiers()) {
            val bas = nom.lowercase()
            if (!estRessource(nom) && (bas.contains("globalgamemanagers") || bas.contains("sharedassets") || bas.contains("resources")))
                charger(nom)
        }
        annoterScripts()
    }
    fun chargerTout() { for (nom in nomsFichiers()) if (!estRessource(nom)) charger(nom); annoterScripts() }
    fun annoterScripts() {
        // MonoScripts par fichier (PathID unique seulement dans son fichier)
        val scriptsParFichier = mutableMapOf<String, Map<Long, UObjet>>()
        val sfParScript = mutableMapOf<UObjet, USf>()
        for ((nom, sf) in fichiers) {
            scriptsParFichier[nom] = sf.objets.filter { it.classId == 115 }.associateBy { it.pathId }
            for (script in scriptsParFichier[nom]!!.values) sfParScript[script] = sf
        }
        var vus = 0
        for ((nom, sf) in fichiers) {
            for (o in sf.objets) if (o.classId == 114 && vus++ < 5000) {
                if ((vus and 255) == 0) UChargement.verifier()
                uDecoderObjet(sf, o, complet = false)
                val pptr = o.champs?.get("m_Script") as? Map<*, *> ?: continue
                val fileId = (pptr["file"] as? Number)?.toInt() ?: 0
                val pathId = (pptr["\$pptr"] as? Number)?.toLong() ?: 0L
                var cible: UObjet? = null
                if (fileId == 0) cible = scriptsParFichier[nom]?.get(pathId)
                else {
                    val ext = sf.externals.getOrNull(fileId - 1)?.chemin ?: ""
                    val base = ext.substringAfterLast('/').substringAfterLast('\\')
                    val sfExt = fichiers.entries.firstOrNull { it.key.equals(base, true) || it.key.endsWith("/$base", true) }?.value
                    cible = sfExt?.parPath(pathId)?.takeIf { it.classId == 115 }
                }
                if (cible == null) {
                    val tous = scriptsParFichier.values.mapNotNull { it[pathId] }
                    if (tous.size == 1) cible = tous[0]
                }
                if (cible != null) {
                    val sfCible = sfParScript[cible] ?: sf
                    uDecoderObjet(sfCible, cible, complet = true)
                    o.scriptNom = (cible.champs?.get("m_ClassName") as? String)?.ifEmpty { null }
                        ?: (cible.champs?.get("m_Name") as? String) ?: ""
                    o.scriptAssembly = (cible.champs?.get("m_AssemblyName") as? String) ?: ""
                }
            }
        }
    }
    fun sauver(): ByteArray {
        val b = bundle
        if (b == null) return uReconstruireSerialized(sfUnique ?: fichiers.values.first())
        val contenus = b.noeuds.map { n ->
            val sf = fichiers[n.nom]
            if (sf != null && !estRessource(n.nom)) uReconstruireSerialized(sf)
            else b.noeudData(b.noeuds.indexOf(n))
        }
        return uReconstruireBundle(b, contenus)
    }
}

val U_CLASSES = mapOf(1 to "GameObject", 4 to "Transform", 20 to "Camera", 21 to "Material",
    23 to "MeshRenderer", 28 to "Texture2D", 33 to "MeshFilter", 43 to "Mesh", 49 to "TextAsset",
    54 to "Rigidbody", 64 to "MeshCollider", 65 to "BoxCollider", 82 to "AudioSource", 83 to "AudioClip",
    95 to "Animator", 102 to "TextMesh", 108 to "Light", 114 to "MonoBehaviour", 115 to "MonoScript",
    135 to "SphereCollider", 136 to "CapsuleCollider", 137 to "SkinnedMeshRenderer",
    143 to "CharacterController", 212 to "SpriteRenderer", 213 to "Sprite", 224 to "RectTransform",
    222 to "CanvasRenderer", 223 to "Canvas", 225 to "CanvasGroup")

fun uLireBundle(data: ByteArray): UBundle {
    val r = ULecteur(data, false)
    val sig = r.cstring(64)
    if (sig != "UnityFS") throw UabeaErreur("signature « $sig » : seuls UnityFS et .assets sont pris en charge")
    val version = r.i32(); val player = r.cstring(); val engine = r.cstring()
    r.i64(); val comp = r.i32(); val decomp = r.i32(); val flags = r.i32()
    if (version >= 7) r.aligner(16)
    val debutEntete = r.pos
    val debutInfo: Int; val debutDonnees: Int
    if (flags and 0x80 != 0) { debutInfo = data.size - comp; debutDonnees = debutEntete }
    else {
        debutInfo = debutEntete
        var dd = debutEntete + comp
        if (flags and 0x200 != 0) dd = (dd + 15) / 16 * 16
        debutDonnees = dd
    }
    if (debutInfo < 0 || debutInfo + comp > data.size) throw UabeaErreur("table de blocs hors du fichier")
    val info = uDecompresser(data.copyOfRange(debutInfo, debutInfo + comp), flags and 0x3f, decomp)
    val ri = ULecteur(info, false); ri.brut(16)
    val nbBlocs = ri.i32(); if (nbBlocs !in 0..100000) throw UabeaErreur("nombre de blocs invalide")
    val blocsBruts = List(nbBlocs) { Triple(ri.i32(), ri.i32(), ri.u16()) }
    val nbNoeuds = ri.i32(); if (nbNoeuds !in 0..100000) throw UabeaErreur("nombre de fichiers internes invalide")
    val noeuds = mutableListOf<UNoeud>()
    repeat(nbNoeuds) { val off = ri.i64(); val taille = ri.i64(); val nf = ri.i32(); val nom = ri.cstring(); noeuds.add(UNoeud(nom, nf, off, taille)) }
    val blocs = mutableListOf<UBloc>(); var pos = debutDonnees; var decompOff = 0L
    for ((td, tc, bf) in blocsBruts) {
        if (pos + tc > data.size) throw UabeaErreur("données du bundle tronquées")
        blocs.add(UBloc(decompOff, td, pos, tc, bf)); pos += tc; decompOff += td
    }
    for (n in noeuds) if (n.offset < 0 || n.taille < 0 || n.offset + n.taille > decompOff)
        throw UabeaErreur("fichier interne « ${n.nom} » hors du bundle")
    return UBundle(version, player, engine, noeuds, blocs, data)
}

val U_CHAINES = mapOf(0 to "AABB", 80 to "bool", 85 to "char", 100 to "Component", 110 to "data",
    121 to "double", 165 to "float", 176 to "GameObject", 226 to "int", 235 to "long long",
    267 to "MonoBehaviour", 281 to "MonoScript", 353 to "m_Enabled", 378 to "m_GameObject",
    431 to "m_Name", 495 to "m_Script", 541 to "Object", 569 to "PPtr<GameObject>",
    586 to "PPtr<Material>", 621 to "PPtr<MonoScript>", 638 to "PPtr<Object>",
    707 to "PPtr<Texture2D>", 723 to "PPtr<Transform>", 746 to "Quaternionf", 800 to "size",
    805 to "SInt16", 812 to "SInt32", 819 to "SInt64", 826 to "SInt8", 845 to "string",
    889 to "Transform", 899 to "TypelessData", 913 to "UInt16", 920 to "UInt32",
    927 to "UInt64", 934 to "UInt8", 940 to "unsigned int", 987 to "vector",
    994 to "Vector2f", 1003 to "Vector3f", 1012 to "Vector4f", 128 to "dynamic_array",
    59 to "Base", 159 to "first", 783 to "second", 90 to "ColorRGBA", 758 to "Rectf")

fun uLireArbre(r: ULecteur, version: Int): UNoeudType? {
    if (version < 12 && version != 10) {
        fun noeud(niveau: Int): UNoeudType {
            val type = r.cstring(); val nom = r.cstring(); val taille = r.i32()
            if (version == 2) r.i32()
            r.i32(); r.i32(); r.i32(); if (version != 3) r.i32()
            val n = UNoeudType(type, nom, niveau, 0, taille)
            val nb = r.i32(); repeat(nb) { n.enfants.add(noeud(niveau + 1)) }
            return n
        }
        return noeud(0)
    }
    val nb = r.i32(); val tailleChaines = r.i32()
    if (nb !in 0..100000 || tailleChaines !in 0..10000000) throw UabeaErreur("arbre de types invalide")
    data class Brut(val niveau: Int, val meta: Int, val typeOff: Long, val nomOff: Long, val taille: Int)
    val bruts = mutableListOf<Brut>()
    repeat(nb) {
        r.i16(); val niveau = r.u8(); r.u8(); val typeOff = r.u32(); val nomOff = r.u32()
        val taille = r.i32(); r.i32(); val meta = r.i32()
        if (version >= 19) r.brut(8)
        bruts.add(Brut(niveau, meta, typeOff, nomOff, taille))
    }
    val chaines = r.brut(tailleChaines)
    fun chaine(off: Long): String {
        if (off and 0x80000000L != 0L) return U_CHAINES[(off and 0x7fffffffL).toInt()] ?: ""
        if (off >= chaines.size) return ""
        var fin = off.toInt(); while (fin < chaines.size && chaines[fin].toInt() != 0) fin++
        return String(chaines, off.toInt(), fin - off.toInt(), Charsets.UTF_8)
    }
    val noeuds = bruts.map { UNoeudType(chaine(it.typeOff), chaine(it.nomOff), it.niveau, it.meta, it.taille) }
    val pile = mutableListOf<UNoeudType>()
    for (n in noeuds) {
        while (pile.isNotEmpty() && pile.last().niveau >= n.niveau) pile.removeAt(pile.size - 1)
        if (pile.isNotEmpty()) pile.last().enfants.add(n)
        pile.add(n)
    }
    return noeuds.firstOrNull()
}

fun uLireType(r: ULecteur, data: ByteArray, version: Int, enableTree: Boolean, ref: Boolean = false): UType {
    val debut = r.pos
    val classId = r.i32()
    if (version >= 16) r.u8()
    val scriptIndex = if (version >= 17) r.i16() else -1
    if (ref) {
        val classe = r.cstring(); val ns = r.cstring(); val asm = r.cstring()
        return UType(classId, scriptIndex, data.copyOfRange(debut, r.pos), null, classe, classe, ns, asm)
    }
    if (version >= 13) {
        if ((version < 16 && classId < 0) || (version >= 16 && classId == 114)) r.brut(16)
        r.brut(16)
    }
    var arbre: UNoeudType? = null; var nomArbre = ""
    if (enableTree) {
        arbre = uLireArbre(r, version); nomArbre = arbre?.type ?: ""
        if (version >= 21) { val nbDep = r.i32(); repeat(nbDep) { r.i32() } }
    }
    return UType(classId, scriptIndex, data.copyOfRange(debut, r.pos), arbre, nomArbre)
}

fun uNomObjet(payload: ByteArray, le: Boolean): String {
    if (payload.size < 4) return ""
    val longueur = uLireI32(payload, 0, le)
    if (longueur <= 0 || longueur > 512 || 4 + longueur > payload.size) return ""
    val nom = try { String(payload, 4, longueur, Charsets.UTF_8) } catch (e: Exception) { return "" }
    return if (nom.any { it.code < 32 }) "" else nom
}

fun uLireSerialized(data: ByteArray, nomFichier: String): USf {
    if (data.size < 20) throw UabeaErreur("fichier trop petit pour un .assets Unity")
    val r = ULecteur(data, false)
    var metadataSize = r.u32(); var fileSize = r.u32(); val version = r.i32(); var dataOffset = r.u32()
    if (version !in 5..30) throw UabeaErreur("version SerializedFile $version non reconnue")
    var le = false
    if (version >= 9) { val octet = r.u8(); r.brut(3); if (octet !in 0..1) throw UabeaErreur("endianness invalide"); le = octet == 0 }
    if (version >= 22) { metadataSize = r.u32(); fileSize = r.i64(); dataOffset = r.i64(); r.i64() }
    if (dataOffset < 0 || dataOffset > data.size) throw UabeaErreur("data_offset hors du fichier")
    r.le = le
    val unityVersion = if (version >= 7) r.cstring() else ""
    if (version >= 8) r.i32()
    val enableTree = if (version >= 13) r.u8() != 0 else true
    val headerLen = 16 + (if (version >= 9) 4 else 0) + (if (version >= 22) 28 else 0)
    val typeCountPos = r.pos
    val nbTypes = r.i32(); if (nbTypes !in 0..100000) throw UabeaErreur("table des types invalide")
    val types = mutableListOf<UType>()
    repeat(nbTypes) { types.add(uLireType(r, data, version, enableTree)) }
    val bigIdPos = r.pos
    var bigId = 0; if (version in 7..13) bigId = r.i32()
    val objectCountPos = r.pos
    val nbObjets = r.i32(); if (nbObjets !in 0..2000000) throw UabeaErreur("table des objets invalide")
    val objets = mutableListOf<UObjet>()
    UChargement.dire("⏳ $nomFichier : $nbObjets objets…", true)
    repeat(nbObjets) { idxObjet ->
        if ((idxObjet and 1023) == 0) UChargement.dire("⏳ $nomFichier : objet ${idxObjet + 1}/$nbObjets")
        val entreeBrut = r.pos
        if (version >= 14) r.aligner(4)
        val entreePos = r.pos
        val pathId = when { version >= 14 || bigId != 0 -> r.i64(); else -> r.i32().toLong() }
        val posStart = r.pos
        val byteStart = if (version >= 22) r.i64() else r.u32()
        val posSize = r.pos
        val byteSize = r.i32(); val typeId = r.i32()
        var classId: Int? = null
        if (version < 16) classId = r.u16()
        if (version < 11) r.u16()
        var scriptIndex = -1
        if (version in 11..16) scriptIndex = r.i16()
        if (version == 15 || version == 16) r.u8()
        if (classId == null) classId = types.getOrNull(typeId)?.classId ?: -1
        val debut = dataOffset + byteStart
        if (byteStart < 0 || debut < 0 || debut + byteSize > data.size || byteSize < 0) return@repeat
        val nomType = types.getOrNull(typeId)?.nomArbre?.ifEmpty { null } ?: U_CLASSES[classId] ?: "ClassID $classId"
        val objet = UObjet(pathId, typeId, classId, nomType, null,
            data.copyOfRange(entreePos, r.pos), posStart, posSize, scriptIndex)
        objet.sourceData = data; objet.sourceDebut = debut.toInt(); objet.sourceTaille = byteSize
        objets.add(objet)
    }
    if (nbObjets > 0 && objets.isEmpty()) throw UabeaErreur("aucun objet lisible")
    val scriptTypes = mutableListOf<UScriptType>(); val externals = mutableListOf<UExternal>()
    val refTypes = mutableListOf<UType>(); var userPos = r.pos; var complet = false
    try {
        if (version >= 11) {
            val nb = r.i32(); if (nb !in 0..100000) throw UabeaErreur("script types invalides")
            repeat(nb) {
                val debut = r.pos; val fichier = r.i32()
                val id = if (version < 14) r.i32().toLong() else { r.aligner(4); r.i64() }
                scriptTypes.add(UScriptType(fichier, id, data.copyOfRange(debut, r.pos)))
            }
        }
        val nbExt = r.i32(); if (nbExt !in 0..100000) throw UabeaErreur("externals invalides")
        repeat(nbExt) {
            val debut = r.pos
            if (version >= 6) r.cstring()
            if (version >= 5) { r.brut(16); r.i32() }
            val chemin = r.cstring()
            externals.add(UExternal(data.copyOfRange(debut, r.pos), chemin))
        }
        if (version >= 20) {
            val nbRef = r.i32(); if (nbRef !in 0..100000) throw UabeaErreur("ref types invalides")
            repeat(nbRef) { refTypes.add(uLireType(r, data, version, enableTree, ref = true)) }
        }
        userPos = r.pos
        if (version >= 5) r.cstring()
        complet = true
    } catch (e: Exception) { /* queue tolérée, objets déjà lus */ }
    val sf = USf(nomFichier, version, le, unityVersion, enableTree, types, objets, scriptTypes,
        externals, refTypes, data, dataOffset, headerLen, typeCountPos, bigIdPos, objectCountPos,
        userPos, complet, bigId)
    // Lazy : aucun décodage de champs ici (gros levels = blocage). Décodé à l'affichage/sélection.
    return sf
}

fun uOuvrir(nom: String, data: ByteArray): UModele {
    if (data.size >= 8 && String(data, 0, 7, Charsets.UTF_8) == "UnityFS") {
        val bundle = uLireBundle(data)
        val modele = UModele(nom, bundle, null)
        UChargement.dire("⏳ Bundle indexé : ${bundle.noeuds.size} fichier(s) interne(s), Unity ${bundle.engine}", true)
        val premier = bundle.noeuds.map { it.nom }.firstOrNull { it.lowercase().startsWith("level") }
            ?: bundle.noeuds.map { it.nom }.firstOrNull { !modele.estRessource(it) }
        // Un seul level au départ ; sharedassets/resources/scripts seulement sur demande (Load all / script).
        if (premier != null) modele.charger(premier)
        return modele
    }
    val sf = uLireSerialized(data, nom)
    try { uRacines(sf) } catch (e: Exception) { if (e is UabeaErreur) throw e }
    return UModele(nom, null, sf)
}

// ── Décodage des champs ──
fun uLireChaine(payload: ByteArray, pos: Int, le: Boolean): Pair<String, Int> {
    if (pos + 4 > payload.size) return "" to pos
    val longueur = uLireI32(payload, pos, le)
    if (longueur < 0 || longueur > 1000000 || pos + 4 + longueur > payload.size) return "" to pos
    val s = String(payload, pos + 4, longueur, Charsets.UTF_8)
    var fin = pos + 4 + longueur
    val reste = fin % 4; if (reste != 0) fin += 4 - reste
    return s to minOf(fin, payload.size)
}
fun uChaineUnity(texte: String, le: Boolean): ByteArray {
    val brut = texte.toByteArray(Charsets.UTF_8)
    val out = ByteArrayOutputStream(); uEcrireI32(out, brut.size, le); out.write(brut)
    while (out.size() % 4 != 0) out.write(0)
    return out.toByteArray()
}
fun uPptr(payload: ByteArray, pos: Int, le: Boolean): Pair<Int, Long>? {
    if (pos + 12 > payload.size) return null
    return uLireI32(payload, pos, le) to uLireI64(payload, pos + 4, le)
}
fun uPptrMap(file: Int, path: Long, cible: String = ""): LinkedHashMap<String, Any?> =
    linkedMapOf("\$pptr" to path, "file" to file, "cible" to cible)

fun uChampsHeuristiques(sf: USf, o: UObjet): LinkedHashMap<String, Any?> {
    val payload = o.payload; val le = sf.le
    val champs = linkedMapOf<String, Any?>(); val spans = mutableMapOf<String, USpan>()
    o.spans = spans
    val pathIds = sf.pathIds()
    fun ptrOk(pos: Int): Long? { val p = uPptr(payload, pos, le) ?: return null; return if (p.first == 0 && p.second in pathIds) p.second else null }
    when {
        o.classId == 1 && payload.size >= 4 -> {
            val compte = uLireI32(payload, 0, le)
            if (compte in 0..512) for (pas in listOf(12, 16)) {
                val comps = mutableListOf<Long>()
                for (i in 0 until compte) {
                    val base = 4 + i * pas + if (pas == 16) 4 else 0
                    ptrOk(base)?.let { comps.add(it); spans["m_Component[$i]"] = USpan(base, 12, "PPtr") }
                }
                val posLayer = 4 + compte * pas; val posNom = posLayer + 4
                val (nom, finNom) = uLireChaine(payload, posNom, le)
                if (nom.isNotEmpty() || comps.size == compte) {
                    champs["m_Component"] = comps.map { uPptrMap(0, it) }
                    if (posLayer + 4 <= payload.size) {
                        champs["m_Layer"] = uLireI32(payload, posLayer, le)
                        spans["m_Layer"] = USpan(posLayer, 4, "SInt32")
                    }
                    if (nom.isNotEmpty() || posNom + 4 <= payload.size) {
                        champs["m_Name"] = nom; spans["m_Name"] = USpan(posNom, finNom - posNom, "string")
                        if (finNom + 2 <= payload.size) {
                            champs["m_Tag"] = (payload[finNom].toInt() and 0xff) or ((payload[finNom + 1].toInt() and 0xff) shl 8)
                            spans["m_Tag"] = USpan(finNom, 2, "UInt16")
                        }
                        if (finNom + 3 <= payload.size) {
                            champs["m_IsActive"] = payload[finNom + 2].toInt() != 0
                            spans["m_IsActive"] = USpan(finNom + 2, 1, "bool")
                        }
                    }
                    break
                }
            }
        }
        o.classId == 4 || o.classId == 224 -> {
            ptrOk(0)?.let { champs["m_GameObject"] = uPptrMap(0, it, "GameObject"); spans["m_GameObject"] = USpan(0, 12, "PPtr") }
            if (payload.size >= 52) {
                for ((cle, axes, pos) in listOf(Triple("m_LocalRotation", "xyzw", 12),
                    Triple("m_LocalPosition", "xyz", 28), Triple("m_LocalScale", "xyz", 40))) {
                    val m = linkedMapOf<String, Any?>()
                    axes.forEachIndexed { j, axe ->
                        m[axe.toString()] = uLireF32(payload, pos + 4 * j, le)
                        spans["$cle.$axe"] = USpan(pos + 4 * j, 4, "float")
                    }
                    champs[cle] = m
                }
                if (payload.size >= 56) {
                    val compte = uLireI32(payload, 52, le)
                    if (compte in 0..100000 && 56 + compte * 12 + 12 <= payload.size) {
                        val enfants = mutableListOf<Any?>()
                        for (i in 0 until compte) ptrOk(56 + i * 12)?.let {
                            enfants.add(uPptrMap(0, it, "Transform")); spans["m_Children[$i]"] = USpan(56 + i * 12, 12, "PPtr") }
                        champs["m_Children"] = enfants
                        uPptr(payload, 56 + compte * 12, le)?.let {
                            champs["m_Father"] = uPptrMap(it.first, it.second, "Transform")
                            spans["m_Father"] = USpan(56 + compte * 12, 12, "PPtr") }
                    }
                }
            }
        }
        o.classId == 115 -> {
            val (nom, pos) = uLireChaine(payload, 0, le)
            if (nom.isNotEmpty()) {
                champs["m_Name"] = nom; spans["m_Name"] = USpan(0, pos, "string")
                for (saut in listOf(4, 20, 24, 8, 0)) {
                    val chaines = mutableListOf<String>(); var curseur = pos + saut
                    repeat(3) {
                        val (texte, curseur2) = uLireChaine(payload, curseur, le)
                        if (texte.isEmpty() && curseur2 == curseur) {
                            if (curseur + 4 <= payload.size && uLireI32(payload, curseur, le) == 0) { chaines.add(""); curseur += 4 }
                        } else { chaines.add(texte); curseur = curseur2 }
                    }
                    if (chaines.size == 3 && (chaines[2].endsWith(".dll") || chaines[2].contains("Assembly") || chaines[0].isNotEmpty())) {
                        champs["m_ClassName"] = chaines[0].ifEmpty { nom }
                        champs["m_Namespace"] = chaines[1]; champs["m_AssemblyName"] = chaines[2]; break
                    }
                }
                if (!champs.containsKey("m_ClassName")) champs["m_ClassName"] = nom
            }
        }
        else -> {
            ptrOk(0)?.let { champs["m_GameObject"] = uPptrMap(0, it, "GameObject"); spans["m_GameObject"] = USpan(0, 12, "PPtr") }
            if (o.classId == 114 && payload.size >= 28) {
                champs["m_Enabled"] = payload[12].toInt() != 0; spans["m_Enabled"] = USpan(12, 1, "bool")
                uPptr(payload, 16, le)?.let { champs["m_Script"] = uPptrMap(it.first, it.second, "MonoScript"); spans["m_Script"] = USpan(16, 12, "PPtr") }
                val (nom, fin) = uLireChaine(payload, 28, le)
                if (nom.isNotEmpty() || (payload.size >= 32 && uLireI32(payload, 28, le) == 0)) {
                    champs["m_Name"] = nom; spans["m_Name"] = USpan(28, maxOf(4, fin - 28), "string")
                }
            } else if (payload.size >= 4) {
                val nom = uNomObjet(payload, le)
                if (nom.isNotEmpty()) { champs["m_Name"] = nom; spans["m_Name"] = USpan(0, 4 + nom.toByteArray().size, "string") }
            }
        }
    }
    return champs
}

fun uDecoderNoeud(noeud: UNoeudType, r: ULecteur, spans: MutableMap<String, USpan>, chemin: String, profondeur: Int = 0): Any? {
    if (profondeur > 64) throw UabeaErreur("arbre trop profond")
    val debut = r.pos; val type = noeud.type; val enfants = noeud.enfants
    val valeur: Any? = when {
        type == "bool" || type == "UInt8" || type == "SInt8" || type == "char" -> {
            val v = r.u8(); spans[chemin] = USpan(debut, 1, type); if (type == "bool") v != 0 else v }
        type in listOf("SInt16", "short") -> { val v = r.i16(); spans[chemin] = USpan(debut, 2, type); v }
        type in listOf("UInt16", "unsigned short") -> { val v = r.u16(); spans[chemin] = USpan(debut, 2, type); v }
        type in listOf("SInt32", "int", "UInt32", "unsigned int") -> { val v = r.i32(); spans[chemin] = USpan(debut, 4, type); v }
        type == "float" -> { val v = r.f32(); spans[chemin] = USpan(debut, 4, type); v }
        type in listOf("SInt64", "long long", "UInt64", "unsigned long long") -> { val v = r.i64(); spans[chemin] = USpan(debut, 8, type); v }
        type == "double" -> { val v = r.f64(); spans[chemin] = USpan(debut, 8, type); v }
        type == "string" -> {
            val longueur = r.i32(); if (longueur < 0 || longueur > 10000000) throw UabeaErreur("chaîne invalide")
            val s = String(r.brut(longueur), Charsets.UTF_8); r.aligner(4)
            spans[chemin] = USpan(debut, r.pos - debut, "string"); s }
        type == "TypelessData" -> {
            val longueur = r.i32(); if (longueur < 0 || longueur > 100000000) throw UabeaErreur("TypelessData invalide")
            val brut = r.brut(longueur); linkedMapOf("\$octets" to longueur, "hex" to brut.take(32).joinToString("") { "%02x".format(it) }) }
        type in listOf("vector", "staticvector", "set", "dynamic_array", "Array", "map") ||
            (enfants.isNotEmpty() && enfants[0].type == "Array") -> {
            val noeudArray = if (enfants.isNotEmpty() && enfants[0].type == "Array") enfants[0] else noeud
            val fils = noeudArray.enfants
            if (fils.size < 2) throw UabeaErreur("tableau sans élément")
            val compte = r.i32(); if (compte < 0 || compte > 5000000) throw UabeaErreur("tableau invalide")
            val element = fils[1]
            if (element.type in listOf("UInt8", "char", "SInt8")) {
                val brut = r.brut(compte)
                linkedMapOf("\$octets" to compte, "hex" to brut.take(32).joinToString("") { "%02x".format(it) })
            } else {
                val liste = mutableListOf<Any?>()
                for (i in 0 until compte) {
                    val item = uDecoderNoeud(element, r, spans, "$chemin[$i]", profondeur + 1)
                    if (i < 2000) liste.add(item)
                }
                if (compte > 2000) linkedMapOf("\$tableau" to compte, "premiers" to liste) else liste
            }
        }
        type.startsWith("PPtr<") || type == "PPtr" -> {
            var file = 0; var path = 0L
            if (enfants.isEmpty()) { file = r.i32(); path = r.i64() }
            else for (e in enfants) {
                val v = uDecoderNoeud(e, r, spans, "$chemin.${e.nom}", profondeur + 1)
                if (e.nom == "m_FileID") file = (v as? Number)?.toInt() ?: 0
                if (e.nom == "m_PathID") path = (v as? Number)?.toLong() ?: 0L
            }
            spans[chemin] = USpan(debut, 12, "PPtr")
            uPptrMap(file, path, if (type.startsWith("PPtr<")) type.substring(5, type.length - 1) else "")
        }
        enfants.isNotEmpty() -> {
            val m = linkedMapOf<String, Any?>(); val occurrences = mutableMapOf<String, Int>()
            for (e in enfants) {
                val cle0 = e.nom.ifEmpty { e.type.ifEmpty { "champ" } }
                val occ = (occurrences[cle0] ?: 0) + 1; occurrences[cle0] = occ
                val cheminEnfant = if (chemin.isEmpty()) cle0 else "$chemin.$cle0"
                val item = uDecoderNoeud(e, r, spans, cheminEnfant, profondeur + 1)
                if (m.containsKey(cle0)) {
                    val actuel = m[cle0]
                    m[cle0] = if (actuel is MutableList<*>) { @Suppress("UNCHECKED_CAST") (actuel as MutableList<Any?>).add(item); actuel }
                    else mutableListOf(actuel, item)
                } else m[cle0] = item
            }
            m
        }
        noeud.taille > 0 -> {
            val brut = r.brut(noeud.taille)
            linkedMapOf("\$octets" to brut.size, "hex" to brut.take(32).joinToString("") { "%02x".format(it) }) }
        else -> null
    }
    if (noeud.meta and 0x4000 != 0) r.aligner(4)
    return valeur
}

fun uDecoderScriptInfere(sf: USf, o: UObjet): LinkedHashMap<String, Any?> {
    // Sans arbre ni Managed : champs déduits, consommation exacte du payload
    val payload = o.payload; val le = sf.le
    val base = uChampsHeuristiques(sf, o)
    val spans = o.spans.toMutableMap()
    val debutNom = spans["m_Name"] ?: return base
    var pos = debutNom.offset + debutNom.taille
    if (pos >= payload.size) return base
    val pathIds = sf.pathIds()
    data class Tok(val type: String, val valeur: Any?, val fin: Int, val spanType: String)
    val memo = mutableMapOf<Int, List<Tok>?>()
    fun chaineOk(p: Int): Tok? {
        if (p + 4 > payload.size) return null
        val longueur = uLireI32(payload, p, le)
        if (longueur !in 0..4096 || p + 4 + longueur > payload.size) return null
        val brut = payload.copyOfRange(p + 4, p + 4 + longueur)
        val s = try { String(brut, Charsets.UTF_8) } catch (e: Exception) { return null }
        if (s.any { it.code < 9 || it.code in 14..31 }) return null
        var fin = p + 4 + longueur; val reste = fin % 4; if (reste != 0) fin += 4 - reste
        if (fin > payload.size) fin = payload.size
        return Tok("string", s, fin, "string")
    }
    fun pptrOk(p: Int): Tok? {
        val pp = uPptr(payload, p, le) ?: return null
        if (pp.first !in 0..64) return null
        if (pp.second != 0L && pp.first == 0 && pp.second !in pathIds) return null
        if (pp.second == 0L && pp.first != 0) return null
        return Tok("PPtr", uPptrMap(pp.first, pp.second), p + 12, "PPtr")
    }
    fun resoudre(p: Int, profondeur: Int): List<Tok>? {
        if (p == payload.size) return emptyList()
        if (p > payload.size || profondeur > 200) return null
        memo[p]?.let { return it }
        if (memo.containsKey(p)) return null
        memo[p] = null
        val candidats = mutableListOf<Tok>()
        chaineOk(p)?.let { if ((it.valeur as String).isNotEmpty() || p + 4 == payload.size) candidats.add(it) }
        // vector
        if (p + 4 <= payload.size) {
            val compte = uLireI32(payload, p, le)
            if (compte in 0..10000) {
                // vector<string/PPtr/int> essayé par consommation
                for (genre in listOf("string", "PPtr", "int")) {
                    var curseur = p + 4; val elements = mutableListOf<Any?>(); var ok = true
                    for (i in 0 until compte) {
                        when (genre) {
                            "string" -> { val t = chaineOk(curseur); if (t == null) { ok = false; break }; elements.add(t.valeur); curseur = t.fin }
                            "PPtr" -> { val t = pptrOk(curseur); if (t == null) { ok = false; break }; elements.add(t.valeur); curseur = t.fin }
                            else -> { if (curseur + 4 > payload.size) { ok = false; break }; elements.add(uLireI32(payload, curseur, le)); curseur += 4 }
                        }
                    }
                    if (ok && compte > 0) candidats.add(Tok("vector", elements, curseur, "vector"))
                    if (ok && compte == 0) candidats.add(Tok("vector", elements, p + 4, "vector"))
                }
            }
        }
        pptrOk(p)?.let { candidats.add(it) }
        if (p + 4 <= payload.size) {
            val f = uLireF32(payload, p, le)
            if (f.isFinite() && f != 0f && abs(f) in 0.0001f..1000000f && f % 1f != 0f)
                candidats.add(Tok("float", f, p + 4, "float"))
            candidats.add(Tok("int", uLireI32(payload, p, le), p + 4, "SInt32"))
        }
        if (p + 1 <= payload.size && payload[p].toInt() in 0..1) {
            var fin = p + 1; val reste = fin % 4; if (reste != 0) fin += 4 - reste
            if (fin <= payload.size) candidats.add(Tok("bool", payload[p].toInt() != 0, fin, "bool"))
        }
        for (c in candidats) {
            val suite = resoudre(c.fin, profondeur + 1)
            if (suite != null) { val r = listOf(c) + suite; memo[p] = r; return r }
        }
        return null
    }
    val tokens = resoudre(pos, 0) ?: return base
    var curseur = pos
    tokens.forEachIndexed { i, tok ->
        val cle = "champ_%02d".format(i + 1)
        base[cle] = tok.valeur
        spans[cle] = USpan(curseur, tok.fin - curseur, tok.spanType)
        curseur = tok.fin
    }
    o.spans = spans
    o.sourceChamps = "inféré sans arbre (noms inconnus, valeurs éditables)"
    return base
}

fun uDecoderObjet(sf: USf, o: UObjet, complet: Boolean = true): LinkedHashMap<String, Any?> {
    if (!complet && o.champs != null) return o.champs!!
    val arbre = sf.types.getOrNull(o.typeId)?.arbre
    var champs: LinkedHashMap<String, Any?>? = null
    if (arbre != null && (complet || o.classId != 114)) {
        try {
            val spans = mutableMapOf<String, USpan>()
            val r = ULecteur(o.payload, sf.le)
            val v = uDecoderNoeud(arbre, r, spans, "")
            @Suppress("UNCHECKED_CAST")
            champs = if (v is LinkedHashMap<*, *>) v as LinkedHashMap<String, Any?> else linkedMapOf("valeur" to v)
            o.spans = spans; o.sourceChamps = "arbre de types"
        } catch (e: Exception) { champs = null }
    }
    if (champs == null) {
        champs = if (complet && o.classId == 114) uDecoderScriptInfere(sf, o) else uChampsHeuristiques(sf, o)
        if (o.sourceChamps.isEmpty()) o.sourceChamps = "heuristique (sans arbre de types)"
        // fusion secours GO/script
        if (o.classId in listOf(1, 114, 115)) {
            val spansAvant = o.spans
            val secours = uChampsHeuristiques(sf, o)
            for ((k, v) in secours) if (!champs.containsKey(k)) champs[k] = v
            val fusion = spansAvant.toMutableMap(); fusion.putAll(o.spans); o.spans = fusion
        }
    }
    o.champs = champs
    return champs
}

fun uNomAffiche(sf: USf, o: UObjet): String {
    uDecoderObjet(sf, o, complet = false)
    val nom = (o.champs?.get("m_Name") as? String)?.ifEmpty { null }
    return when {
        o.classId == 114 && o.scriptNom.isNotEmpty() -> "📜 ${o.scriptNom}"
        o.classId == 115 -> (o.champs?.get("m_ClassName") as? String) ?: nom ?: "MonoScript"
        nom != null -> nom
        else -> "${o.typeNom} #${o.pathId}"
    }
}

fun uComposants(sf: USf, go: UObjet): List<UObjet> {
    sf.cacheComposants[go.pathId]?.let { return it }
    uDecoderObjet(sf, go, complet = false)
    val liste = go.champs?.get("m_Component") as? List<*> ?: return emptyList<UObjet>().also { sf.cacheComposants[go.pathId] = it }
    val r = liste.mapNotNull { item ->
        val m = item as? Map<*, *> ?: return@mapNotNull null
        val path = (m["\$pptr"] as? Number)?.toLong() ?: return@mapNotNull null
        sf.parPath(path)
    }
    sf.cacheComposants[go.pathId] = r; return r
}
fun uTransformDe(sf: USf, go: UObjet): UObjet? =
    uComposants(sf, go).firstOrNull { it.classId == 4 || it.classId == 224 }
fun uEnfants(sf: USf, go: UObjet): List<UObjet> {
    sf.cacheEnfants[go.pathId]?.let { return it }
    val tr = uTransformDe(sf, go) ?: return emptyList<UObjet>().also { sf.cacheEnfants[go.pathId] = it }
    uDecoderObjet(sf, tr, complet = false)
    val liste = tr.champs?.get("m_Children") as? List<*> ?: return emptyList<UObjet>().also { sf.cacheEnfants[go.pathId] = it }
    val r = liste.mapNotNull { item ->
        val m = item as? Map<*, *> ?: return@mapNotNull null
        val path = (m["\$pptr"] as? Number)?.toLong() ?: return@mapNotNull null
        val trEnfant = sf.parPath(path) ?: return@mapNotNull null
        uDecoderObjet(sf, trEnfant, complet = false)
        val goMap = trEnfant.champs?.get("m_GameObject") as? Map<*, *>
        val goPath = (goMap?.get("\$pptr") as? Number)?.toLong() ?: return@mapNotNull null
        sf.parPath(goPath)
    }
    sf.cacheEnfants[go.pathId] = r; return r
}
fun uRacines(sf: USf): List<UObjet> {
    sf.cacheRacines?.let { return it }
    val enfantsIds = mutableSetOf<Long>()
    var vus = 0
    for (o in sf.objets) if (o.classId == 1) {
        if ((++vus and 511) == 0) UChargement.dire("⏳ Hierarchy de ${sf.nom} : $vus GameObjects…")
        for (e in uEnfants(sf, o)) enfantsIds.add(e.pathId)
    }
    val r = sf.objets.filter { it.classId == 1 && it.pathId !in enfantsIds }
    sf.cacheRacines = r; return r
}

// ── Édition ──
fun uAppliquerValeur(sf: USf, o: UObjet, cle: String, texte: String): String {
    uDecoderObjet(sf, o, complet = true)
    val span = o.spans[cle] ?: throw UabeaErreur("champ $cle non éditable")
    when (span.type) {
        "string" -> {
            val nouveau = uChaineUnity(texte, sf.le)
            o.payload = o.payload.copyOfRange(0, span.offset) + nouveau +
                o.payload.copyOfRange(span.offset + span.taille, o.payload.size)
        }
        "bool", "UInt8", "SInt8", "char" -> {
            val v = when (texte.lowercase()) { "true", "1", "oui" -> 1; "false", "0", "non" -> 0; else -> texte.toIntOrNull() ?: throw UabeaErreur("valeur booléenne attendue") }
            o.payload[span.offset] = v.toByte()
        }
        "float" -> uPatchF32(o.payload, span.offset, texte.replace(',', '.').toFloatOrNull() ?: throw UabeaErreur("nombre attendu"), sf.le)
        "SInt16", "UInt16" -> {
            val v = texte.toIntOrNull() ?: throw UabeaErreur("entier attendu")
            val b = ByteBuffer.allocate(2).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putShort(v.toShort()).array()
            b.copyInto(o.payload, span.offset)
        }
        "SInt64", "UInt64", "long long" -> uPatchI64(o.payload, span.offset, texte.toLongOrNull() ?: throw UabeaErreur("entier attendu"), sf.le)
        "double" -> {
            val v = texte.replace(',', '.').toDoubleOrNull() ?: throw UabeaErreur("nombre attendu")
            val b = ByteBuffer.allocate(8).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putDouble(v).array()
            b.copyInto(o.payload, span.offset)
        }
        else -> uPatchI32(o.payload, span.offset, texte.toIntOrNull() ?: throw UabeaErreur("entier attendu"), sf.le)
    }
    o.modifie = true; o.champs = null
    return "✅ $cle = $texte"
}

fun uPayloadGo(sf: USf, nom: String, composants: List<Long>, template: UObjet?): ByteArray {
    // Reprendre la disposition du template si possible
    var pas = 16
    if (template != null) {
        val compte = if (template.payload.size >= 4) uLireI32(template.payload, 0, sf.le) else 0
        for (p in listOf(12, 16)) {
            val posNom = 4 + compte * p + 4
            val (n, _) = uLireChaine(template.payload, posNom, sf.le)
            if (n.isNotEmpty()) { pas = p; break }
        }
    }
    val out = ByteArrayOutputStream()
    uEcrireI32(out, composants.size, sf.le)
    for (c in composants) {
        if (pas == 16) uEcrireI32(out, 0, sf.le)
        uEcrireI32(out, 0, sf.le); uEcrireI64(out, c, sf.le)
    }
    uEcrireI32(out, 0, sf.le) // layer
    out.write(uChaineUnity(nom, sf.le))
    out.write(0); out.write(0); out.write(1) // tag + actif
    return out.toByteArray()
}
fun uPayloadTransform(sf: USf, goPath: Long, parentTr: Long, template: UObjet?): ByteArray {
    if (template != null && template.payload.size >= 68) {
        val p = template.payload.copyOf()
        uPatchI32(p, 0, 0, sf.le); uPatchI64(p, 4, goPath, sf.le)
        // rotation identité, position 0, échelle 1
        uPatchF32(p, 12, 0f, sf.le); uPatchF32(p, 16, 0f, sf.le); uPatchF32(p, 20, 0f, sf.le); uPatchF32(p, 24, 1f, sf.le)
        uPatchF32(p, 28, 0f, sf.le); uPatchF32(p, 32, 0f, sf.le); uPatchF32(p, 36, 0f, sf.le)
        uPatchF32(p, 40, 1f, sf.le); uPatchF32(p, 44, 1f, sf.le); uPatchF32(p, 48, 1f, sf.le)
        uPatchI32(p, 52, 0, sf.le)
        val base = p.copyOfRange(0, 56)
        val out = ByteArrayOutputStream(); out.write(base)
        uEcrireI32(out, 0, sf.le); uEcrireI64(out, parentTr, sf.le)
        if (p.size > 68) out.write(p, 68, p.size - 68)
        return out.toByteArray()
    }
    val out = ByteArrayOutputStream()
    uEcrireI32(out, 0, sf.le); uEcrireI64(out, goPath, sf.le)
    listOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 1f, 1f).forEach { uPatchF32(ByteArray(4), 0, it, sf.le).let { }; val b = ByteBuffer.allocate(4).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putFloat(it).array(); out.write(b) }
    uEcrireI32(out, 0, sf.le); uEcrireI32(out, 0, sf.le); uEcrireI64(out, parentTr, sf.le)
    return out.toByteArray()
}
fun uTypePourClasse(sf: USf, classId: Int): Int {
    val idx = sf.types.indexOfFirst { it.classId == classId && classId != 114 }
    if (idx >= 0) return idx
    // cloner un type existant de même famille ou créer minimal sans arbre
    val modele = sf.types.firstOrNull { it.classId == classId } ?: sf.types.firstOrNull()
        ?: throw UabeaErreur("aucun type dans le fichier")
    if (sf.enableTree && modele.classId != classId)
        throw UabeaErreur("type $classId absent (arbre de types) : création refusée pour ne pas corrompre")
    val raw = modele.raw.copyOf()
    if (raw.size >= 4) uPatchI32(raw, 0, classId, sf.le)
    sf.types.add(UType(classId, -1, raw, modele.arbre, U_CLASSES[classId] ?: ""))
    sf.structureDirty = true
    return sf.types.size - 1
}
fun uAjouterObjet(sf: USf, classId: Int, payload: ByteArray): UObjet {
    val typeId = uTypePourClasse(sf, classId)
    val o = UObjet(sf.nouveauPath(), typeId, classId, U_CLASSES[classId] ?: "ClassID $classId",
        payload, null, 0, 0)
    sf.objets.add(o); sf.structureDirty = true
    return o
}
fun uCloneComposant(sf: USf, template: UObjet, goPath: Long): UObjet {
    val payload = template.payload.copyOf()
    if (payload.size >= 12) { uPatchI32(payload, 0, 0, sf.le); uPatchI64(payload, 4, goPath, sf.le) }
    val o = UObjet(sf.nouveauPath(), template.typeId, template.classId, template.typeNom, payload, null, 0, 0, template.scriptIndex)
    o.scriptNom = template.scriptNom; o.scriptAssembly = template.scriptAssembly
    sf.objets.add(o); sf.structureDirty = true
    return o
}
fun uParentTransform(sf: USf, parentGo: UObjet?, enfantTr: UObjet) {
    if (parentGo == null) return
    val parentTr = uTransformDe(sf, parentGo) ?: return
    uDecoderObjet(sf, parentTr, complet = false)
    val enfants = (parentTr.champs?.get("m_Children") as? List<*>)?.mapNotNull {
        ((it as? Map<*, *>)?.get("\$pptr") as? Number)?.toLong() }?.toMutableList() ?: mutableListOf()
    if (enfantTr.pathId !in enfants) enfants.add(enfantTr.pathId)
    // réécrire m_Children + m_Father du parent (base 52)
    val p = parentTr.payload
    if (p.size < 56) return
    val compteActuel = uLireI32(p, 52, sf.le)
    val finEnfants = 56 + compteActuel * 12
    val pere = uPptr(p, finEnfants, sf.le) ?: (0 to 0L)
    val queue = if (finEnfants + 12 < p.size) p.copyOfRange(finEnfants + 12, p.size) else ByteArray(0)
    val out = ByteArrayOutputStream(); out.write(p, 0, 52)
    uEcrireI32(out, enfants.size, sf.le)
    for (e in enfants) { uEcrireI32(out, 0, sf.le); uEcrireI64(out, e, sf.le) }
    uEcrireI32(out, pere.first, sf.le); uEcrireI64(out, pere.second, sf.le)
    out.write(queue)
    parentTr.payload = out.toByteArray(); parentTr.modifie = true; parentTr.champs = null
    // m_Father de l'enfant
    val ep = enfantTr.payload
    if (ep.size >= 56) {
        val compteE = uLireI32(ep, 52, sf.le)
        val posPere = 56 + compteE * 12
        if (posPere + 12 <= ep.size) { uPatchI32(ep, posPere, 0, sf.le); uPatchI64(ep, posPere + 4, parentTr.pathId, sf.le) }
    }
}

fun uCreerObjetUnity(modele: UModele, sf: USf, genre: String, parent: UObjet?): UObjet {
    val nomBase = when (genre) { "Empty" -> "GameObject"; "Light" -> "Directional Light"; "Text" -> "Text"; else -> genre }
    var nom = nomBase; var n = 1
    val noms = sf.objets.filter { it.classId == 1 }.map { uNomAffiche(sf, it) }.toSet()
    while (nom in noms) { nom = "$nomBase ($n)"; n++ }
    val templateGo = sf.objets.firstOrNull { it.classId == 1 }
    val templateTr = sf.objets.firstOrNull { it.classId == 4 }
    // créer GO + Transform d'abord (PathID réservés)
    val go = uAjouterObjet(sf, 1, ByteArray(0))
    val parentTrId = parent?.let { uTransformDe(sf, it)?.pathId } ?: 0L
    val tr = uAjouterObjet(sf, 4, uPayloadTransform(sf, go.pathId, parentTrId, templateTr))
    val composants = mutableListOf(tr.pathId)
    when (genre) {
        "Cube", "Sphere", "Capsule", "Cylinder", "Plane", "Quad" -> {
            val meshNom = genre
            // modèle : un GO avec MeshFilter+MeshRenderer (mesh primitif si trouvé)
            var modeleGo: UObjet? = null
            for (candidat in sf.objets.filter { it.classId == 1 }) {
                val comps = uComposants(sf, candidat)
                val mf = comps.firstOrNull { it.classId == 33 } ?: continue
                uDecoderObjet(sf, mf, complet = true)
                val meshMap = mf.champs?.values?.firstOrNull { it is Map<*, *> && (it["cible"] as? String)?.contains("Mesh") == true } as? Map<*, *>
                val meshPath = (meshMap?.get("\$pptr") as? Number)?.toLong()
                val mesh = meshPath?.let { sf.parPath(it) }
                if (mesh != null && uNomAffiche(sf, mesh).equals(meshNom, true)) { modeleGo = candidat; break }
                if (modeleGo == null && comps.any { it.classId == 23 }) modeleGo = candidat
            }
            val base = modeleGo ?: throw UabeaErreur("aucun MeshFilter/MeshRenderer modèle chargé : ouvre un level avec un objet 3D")
            for (comp in uComposants(sf, base)) {
                if (comp.classId in listOf(33, 23, 65, 135, 136, 64)) {
                    val clone = uCloneComposant(sf, comp, go.pathId)
                    // collider adapté si modèle différent : garder celui du modèle (honnête)
                    composants.add(clone.pathId)
                }
            }
        }
        "Light" -> {
            val template = sf.objets.firstOrNull { it.classId == 108 }
                ?: throw UabeaErreur("aucune Light modèle dans les fichiers chargés")
            composants.add(uCloneComposant(sf, template, go.pathId).pathId)
        }
        "Camera" -> {
            val template = sf.objets.firstOrNull { it.classId == 20 }
                ?: throw UabeaErreur("aucune Camera modèle dans les fichiers chargés")
            composants.add(uCloneComposant(sf, template, go.pathId).pathId)
            sf.objets.firstOrNull { it.classId == 81 }?.let { composants.add(uCloneComposant(sf, it, go.pathId).pathId) }
        }
        "Text" -> {
            val template = sf.objets.firstOrNull { it.classId == 102 }
                ?: sf.objets.firstOrNull { it.classId == 114 && it.scriptNom.contains("Text", true) }
                ?: throw UabeaErreur("aucun Text modèle dans les fichiers chargés")
            composants.add(uCloneComposant(sf, template, go.pathId).pathId)
        }
    }
    go.payload = uPayloadGo(sf, nom, composants, templateGo)
    go.modifie = true; go.champs = null
    uParentTransform(sf, parent, tr)
    modele.modifie = true
    return go
}

fun uSupprimerObjet(modele: UModele, sf: USf, go: UObjet): String {
    val aSupprimer = mutableSetOf<Long>()
    fun collecter(g: UObjet) {
        if (!aSupprimer.add(g.pathId)) return
        for (c in uComposants(sf, g)) aSupprimer.add(c.pathId)
        for (e in uEnfants(sf, g)) collecter(e)
    }
    collecter(go)
    val nbGo = sf.objets.count { it.pathId in aSupprimer && it.classId == 1 }
    // retirer des m_Children des parents restants
    for (o in sf.objets) if ((o.classId == 4 || o.classId == 224) && o.pathId !in aSupprimer) {
        uDecoderObjet(sf, o, complet = false)
        val enfants = (o.champs?.get("m_Children") as? List<*>)?.mapNotNull {
            ((it as? Map<*, *>)?.get("\$pptr") as? Number)?.toLong() } ?: continue
        if (enfants.any { it in aSupprimer }) {
            val gardes = enfants.filter { it !in aSupprimer }
            val p = o.payload; if (p.size < 56) continue
            val compteActuel = uLireI32(p, 52, sf.le)
            val finEnfants = 56 + compteActuel * 12
            val pere = uPptr(p, finEnfants, sf.le) ?: (0 to 0L)
            val queue = if (finEnfants + 12 < p.size) p.copyOfRange(finEnfants + 12, p.size) else ByteArray(0)
            val out = ByteArrayOutputStream(); out.write(p, 0, 52)
            uEcrireI32(out, gardes.size, sf.le)
            for (e in gardes) { uEcrireI32(out, 0, sf.le); uEcrireI64(out, e, sf.le) }
            uEcrireI32(out, pere.first, sf.le); uEcrireI64(out, pere.second, sf.le); out.write(queue)
            o.payload = out.toByteArray(); o.modifie = true; o.champs = null
        }
    }
    sf.objets.removeAll { it.pathId in aSupprimer }
    sf.structureDirty = true; modele.modifie = true
    return "✅ Supprimé : ${uNomAffiche(sf, go)} ($nbGo GameObject(s), ${aSupprimer.size} objets)"
}

fun uAjouterScript(modele: UModele, sf: USf, go: UObjet, script: UObjet, sfScript: USf): String {
    // instance existante du même script comme modèle de payload
    var instance: UObjet? = null; var sfInstance: USf? = null
    for ((_, autre) in modele.fichiers) for (o in autre.objets) if (o.classId == 114) {
        uDecoderObjet(autre, o, complet = false)
        val m = o.champs?.get("m_Script") as? Map<*, *> ?: continue
        val path = (m["\$pptr"] as? Number)?.toLong() ?: continue
        val fileId = (m["file"] as? Number)?.toInt() ?: 0
        val meme = if (sfScript == autre && fileId == 0) path == script.pathId
        else o.scriptNom.isNotEmpty() && o.scriptNom == uNomAffiche(sfScript, script)
        if (meme) { instance = o; sfInstance = autre; break }
    }
    val payload: ByteArray
    if (instance != null) {
        payload = instance.payload.copyOf()
        if (payload.size >= 28) {
            uPatchI32(payload, 0, 0, sf.le); uPatchI64(payload, 4, go.pathId, sf.le)
            payload[12] = 1
            // m_Script : même fichier si script local, sinon external
            if (sfScript == sf) { uPatchI32(payload, 16, 0, sf.le); uPatchI64(payload, 20, script.pathId, sf.le) }
            else {
                var fileId = sf.externals.indexOfFirst { it.chemin.endsWith(sfScript.nom, true) } + 1
                if (fileId == 0) {
                    val out = ByteArrayOutputStream(); out.write(0)
                    out.write(ByteArray(16)); uEcrireI32(out, 0, sf.le)
                    out.write(sfScript.nom.toByteArray(Charsets.UTF_8)); out.write(0)
                    sf.externals.add(UExternal(out.toByteArray(), sfScript.nom))
                    sf.structureDirty = true; fileId = sf.externals.size
                }
                uPatchI32(payload, 16, fileId, sf.le); uPatchI64(payload, 20, script.pathId, sf.le)
            }
        }
    } else {
        // payload minimal : GO + enabled + script + nom vide (champs par défaut inconnus)
        val out = ByteArrayOutputStream()
        uEcrireI32(out, 0, sf.le); uEcrireI64(out, go.pathId, sf.le)
        out.write(1); out.write(0); out.write(0); out.write(0)
        if (sfScript == sf) { uEcrireI32(out, 0, sf.le); uEcrireI64(out, script.pathId, sf.le) }
        else {
            var fileId = sf.externals.indexOfFirst { it.chemin.endsWith(sfScript.nom, true) } + 1
            if (fileId == 0) {
                val ext = ByteArrayOutputStream(); ext.write(0); ext.write(ByteArray(16))
                uEcrireI32(ext, 0, sf.le); ext.write(sfScript.nom.toByteArray(Charsets.UTF_8)); ext.write(0)
                sf.externals.add(UExternal(ext.toByteArray(), sfScript.nom)); sf.structureDirty = true
                fileId = sf.externals.size
            }
            uEcrireI32(out, fileId, sf.le); uEcrireI64(out, script.pathId, sf.le)
        }
        out.write(uChaineUnity("", sf.le))
        payload = out.toByteArray()
    }
    val typeId = sf.types.indexOfFirst { it.classId == 114 }
    val comp = if (typeId >= 0) {
        val o = UObjet(sf.nouveauPath(), typeId, 114, "MonoBehaviour", payload, null, 0, 0)
        sf.objets.add(o); sf.structureDirty = true; o
    } else uAjouterObjet(sf, 114, payload)
    comp.scriptNom = uNomAffiche(sfScript, script)
    // inscrire dans m_Component du GO
    val comps = uComposants(sf, go).map { it.pathId }.toMutableList(); comps.add(comp.pathId)
    val nomGo = (go.champs?.get("m_Name") as? String) ?: uNomAffiche(sf, go)
    go.payload = uPayloadGo(sf, nomGo, comps, go); go.modifie = true; go.champs = null
    // ScriptType
    val fileIdScript = if (sfScript == sf) 0 else sf.externals.indexOfFirst { it.chemin.endsWith(sfScript.nom, true) } + 1
    if (sf.scriptTypes.none { it.fichier == fileIdScript && it.pathId == script.pathId }) {
        sf.scriptTypes.add(UScriptType(fileIdScript, script.pathId, null)); sf.structureDirty = true
    }
    modele.modifie = true
    return "✅ Script ${comp.scriptNom} ajouté sur $nomGo" +
        if (instance == null) " (aucune instance modèle : champs par défaut minimaux)" else " (valeurs copiées d'une instance)"
}

fun uRetirerScript(modele: UModele, sf: USf, go: UObjet, scriptComp: UObjet): String {
    val comps = uComposants(sf, go).filter { it.pathId != scriptComp.pathId }.map { it.pathId }
    val nomGo = (go.champs?.get("m_Name") as? String) ?: uNomAffiche(sf, go)
    go.payload = uPayloadGo(sf, nomGo, comps, go); go.modifie = true; go.champs = null
    sf.objets.removeAll { it.pathId == scriptComp.pathId }
    sf.structureDirty = true; modele.modifie = true
    return "✅ Script retiré de $nomGo"
}

// ── Reconstruction / sauvegarde ──
fun uEntreeRaw(sf: USf, o: UObjet, offset: Long, taille: Int): ByteArray {
    val taillePath = if (sf.version >= 14 || sf.bigId != 0) 8 else 4
    val tailleStart = if (sf.version >= 22) 8 else 4
    var attendu = taillePath + tailleStart + 4 + 4
    if (sf.version < 16) attendu += 2
    if (sf.version < 11) attendu += 2
    if (sf.version in 11..16) attendu += 2
    if (sf.version == 15 || sf.version == 16) attendu += 1
    val raw = if (o.entryRaw != null && o.entryRaw.size == attendu) o.entryRaw.copyOf() else ByteArray(attendu)
    var pos = 0
    if (taillePath == 8) { uPatchI64(raw, pos, o.pathId, sf.le); pos += 8 }
    else { uPatchI32(raw, pos, o.pathId.toInt(), sf.le); pos += 4 }
    if (tailleStart == 8) { uPatchI64(raw, pos, offset, sf.le); pos += 8 }
    else { uPatchI32(raw, pos, offset.toInt(), sf.le); pos += 4 }
    uPatchI32(raw, pos, taille, sf.le); pos += 4
    uPatchI32(raw, pos, o.typeId, sf.le); pos += 4
    if (sf.version < 16) { val b = ByteBuffer.allocate(2).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putShort(o.classId.toShort()).array(); b.copyInto(raw, pos); pos += 2 }
    if (sf.version < 11) pos += 2
    if (sf.version in 11..16) {
        val idx = if (o.scriptIndex >= 0) o.scriptIndex else sf.types.getOrNull(o.typeId)?.scriptIndex ?: -1
        val b = ByteBuffer.allocate(2).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putShort(idx.toShort()).array(); b.copyInto(raw, pos)
    }
    return raw
}

fun uReconstruireSerialized(sf: USf): ByteArray {
    val zone = ByteArrayOutputStream(); val offsets = mutableListOf<Long>()
    for (o in sf.objets) {
        while (zone.size() % 8 != 0) zone.write(0)
        offsets.add(zone.size().toLong()); zone.write(o.payload)
    }
    val zoneBytes = zone.toByteArray()
    if (!sf.structureDirty) {
        val data = sf.brut.copyOfRange(0, sf.dataOffset.toInt())
        sf.objets.forEachIndexed { i, o ->
            if (sf.version >= 22) uPatchI64(data, o.posStart, offsets[i], sf.le)
            else uPatchI32(data, o.posStart, offsets[i].toInt(), sf.le)
            uPatchI32(data, o.posSize, o.payload.size, sf.le)
        }
        val total = sf.dataOffset + zoneBytes.size
        if (sf.version >= 22) uPatchI64(data, 24, total, false) else uPatchI32(data, 4, total.toInt(), false)
        return data + zoneBytes
    }
    if (!sf.complet) throw UabeaErreur("métadonnées incomplètes : sauvegarde structurelle impossible sûrement")
    val meta = ByteArrayOutputStream()
    meta.write(sf.brut, sf.headerLen, sf.typeCountPos - sf.headerLen)
    uEcrireI32(meta, sf.types.size, sf.le)
    for (t in sf.types) {
        val raw = t.raw.copyOf()
        if (sf.version >= 17 && raw.size >= 7) {
            val pos = 4 + if (sf.version >= 16) 1 else 0
            val b = ByteBuffer.allocate(2).order(if (sf.le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN).putShort(t.scriptIndex.toShort()).array()
            b.copyInto(raw, pos)
        }
        meta.write(raw)
    }
    meta.write(sf.brut, sf.bigIdPos, sf.objectCountPos - sf.bigIdPos)
    uEcrireI32(meta, sf.objets.size, sf.le)
    sf.objets.forEachIndexed { i, o ->
        if (sf.version >= 14) while ((sf.headerLen + meta.size()) % 4 != 0) meta.write(0)
        meta.write(uEntreeRaw(sf, o, offsets[i], o.payload.size))
    }
    if (sf.version >= 11) {
        uEcrireI32(meta, sf.scriptTypes.size, sf.le)
        for (s in sf.scriptTypes) {
            if (s.raw != null) {
                val raw = s.raw.copyOf(); uPatchI32(raw, 0, s.fichier, sf.le)
                if (sf.version < 14) uPatchI32(raw, 4, s.pathId.toInt(), sf.le)
                else uPatchI64(raw, raw.size - 8, s.pathId, sf.le)
                meta.write(raw)
            } else {
                uEcrireI32(meta, s.fichier, sf.le)
                if (sf.version < 14) uEcrireI32(meta, s.pathId.toInt(), sf.le)
                else { while ((sf.headerLen + meta.size()) % 4 != 0) meta.write(0); uEcrireI64(meta, s.pathId, sf.le) }
            }
        }
    }
    uEcrireI32(meta, sf.externals.size, sf.le)
    for (e in sf.externals) {
        if (e.raw != null) meta.write(e.raw)
        else {
            if (sf.version >= 6) meta.write(0)
            if (sf.version >= 5) { meta.write(ByteArray(16)); uEcrireI32(meta, 0, sf.le) }
            meta.write(e.chemin.toByteArray(Charsets.UTF_8)); meta.write(0)
        }
    }
    if (sf.version >= 20) {
        uEcrireI32(meta, sf.refTypes.size, sf.le)
        for (r in sf.refTypes) meta.write(r.raw)
    }
    meta.write(sf.brut, sf.userPos, sf.dataOffset.toInt() - sf.userPos)
    val dataOffset = (sf.headerLen + meta.size() + 7) / 8 * 8
    while (sf.headerLen + meta.size() < dataOffset) meta.write(0)
    val entete = sf.brut.copyOfRange(0, sf.headerLen)
    val total = dataOffset + zoneBytes.size
    if (sf.version >= 22) {
        uPatchI32(entete, 20, meta.size(), false); uPatchI64(entete, 24, total.toLong(), false); uPatchI64(entete, 32, dataOffset.toLong(), false)
    } else {
        uPatchI32(entete, 0, meta.size(), false); uPatchI32(entete, 4, total, false); uPatchI32(entete, 12, dataOffset, false)
    }
    return entete + meta.toByteArray() + zoneBytes
}

fun uReconstruireBundle(bundle: UBundle, contenus: List<ByteArray>): ByteArray {
    val flux = ByteArrayOutputStream(); val metaNoeuds = mutableListOf<Triple<String, Int, Pair<Long, Long>>>()
    bundle.noeuds.forEachIndexed { i, n ->
        metaNoeuds.add(Triple(n.nom, n.flags, flux.size().toLong() to contenus[i].size.toLong()))
        flux.write(contenus[i])
    }
    val fluxBytes = flux.toByteArray()
    val info = ByteArrayOutputStream(); info.write(ByteArray(16))
    uEcrireI32(info, 1, false)
    uEcrireI32(info, fluxBytes.size, false); uEcrireI32(info, fluxBytes.size, false)
    info.write(0); info.write(0)
    uEcrireI32(info, metaNoeuds.size, false)
    for ((nom, flags, offTaille) in metaNoeuds) {
        uEcrireI64(info, offTaille.first, false); uEcrireI64(info, offTaille.second, false)
        uEcrireI32(info, flags, false); info.write(nom.toByteArray(Charsets.UTF_8)); info.write(0)
    }
    val infoBytes = info.toByteArray()
    val entete = ByteArrayOutputStream()
    entete.write("UnityFS".toByteArray(Charsets.UTF_8)); entete.write(0)
    uEcrireI32(entete, 6, false)
    entete.write((bundle.player.ifEmpty { "5.x.x" }).toByteArray(Charsets.UTF_8)); entete.write(0)
    entete.write((bundle.engine.ifEmpty { "2020.3.0f1" }).toByteArray(Charsets.UTF_8)); entete.write(0)
    val total = entete.size() + 8 + 4 + 4 + 4 + infoBytes.size + fluxBytes.size
    uEcrireI64(entete, total.toLong(), false)
    uEcrireI32(entete, infoBytes.size, false); uEcrireI32(entete, infoBytes.size, false); uEcrireI32(entete, 0x40, false)
    return entete.toByteArray() + infoBytes + fluxBytes
}

// ── Aperçu texte / hex / texture ──
fun uFormaterValeur(v: Any?, profondeur: Int = 0): String = when (v) {
    null -> "null"
    is String -> "\"$v\""
    is Boolean -> if (v) "true" else "false"
    is Float -> v.toString()
    is Map<*, *> -> {
        if (v.containsKey("\$pptr")) "PPtr<${v["cible"]}> file=${v["file"]} path=${v["\$pptr"]}"
        else if (v.containsKey("\$octets")) "${v["\$octets"]} octets ${v["hex"]}"
        else if (v.containsKey("\$tableau")) "tableau ${v["\$tableau"]} éléments"
        else "{" + v.entries.take(12).joinToString(", ") { "${it.key}=${uFormaterValeur(it.value, profondeur + 1)}" } + "}"
    }
    is List<*> -> if (v.size <= 12) "[" + v.joinToString(", ") { uFormaterValeur(it, profondeur + 1) } + "]"
        else "[${v.size} éléments : " + v.take(6).joinToString(", ") { uFormaterValeur(it, profondeur + 1) } + " …]"
    else -> v.toString()
}
fun uHex(payload: ByteArray, max: Int = 512): String {
    val sb = StringBuilder()
    val n = minOf(payload.size, max)
    var i = 0
    while (i < n) {
        sb.append("%08x  ".format(i))
        for (j in 0 until 16) {
            if (i + j < n) sb.append("%02x ".format(payload[i + j])) else sb.append("   ")
        }
        sb.append(" ")
        for (j in 0 until 16) if (i + j < n) {
            val c = payload[i + j].toInt() and 0xff
            sb.append(if (c in 32..126) c.toChar() else '.')
        }
        sb.append("\n"); i += 16
    }
    if (payload.size > max) sb.append("… ${payload.size - max} octets de plus")
    return sb.toString()
}
