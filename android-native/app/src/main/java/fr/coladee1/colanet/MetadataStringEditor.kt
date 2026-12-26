package fr.coladee1.colanet

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.Normalizer
import kotlin.math.abs

// MetadataStringEditor mobile : même moteur que PC 1.6.1.
// global-metadata.dat : header, table stringLiteral (length/offset),
// zone stringLiteralData. Save = copie (jamais l'original écrasé sur
// Android), données sur place si ça tient sinon fin de fichier.

class MetaErreur(message: String) : Exception(message)

class MetaDoc(
    val nom: String, val data: ByteArray, val version: Int,
    val litOff: Int, val dataOff: Int, val dataSize: Int,
    val originaux: List<ByteArray>, val strings: MutableList<ByteArray>
) {
    fun texte(i: Int) = String(strings[i], Charsets.UTF_8)
    fun original(i: Int) = String(originaux[i], Charsets.UTF_8)
    fun modifie(i: Int) = !strings[i].contentEquals(originaux[i])
    val nbModifiees get() = strings.indices.count { modifie(it) }
}

fun metaLire(nom: String, data: ByteArray): MetaDoc {
    if (data.size < 24) throw MetaErreur("Fichier trop petit : header global-metadata illisible.")
    val b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
    val magic = b.getInt(0); val version = b.getInt(4)
    val litOff = b.getInt(8); val litSize = b.getInt(12)
    val dataOff = b.getInt(16); val dataSize = b.getInt(20)
    if (magic != 0xFAB11BAF.toInt())
        throw MetaErreur("Magie 0x%08x au lieu de 0xFAB11BAF (metadata chiffré/obfusqué ou mauvais fichier).".format(magic))
    if (litOff < 0 || litSize < 0 || litSize % 8 != 0 || litOff + litSize > data.size)
        throw MetaErreur("Table stringLiteral hors fichier ou taille invalide.")
    if (dataOff < 0 || dataSize < 0 || dataOff + dataSize > data.size)
        throw MetaErreur("Zone stringLiteralData hors fichier.")
    val strings = mutableListOf<ByteArray>()
    for (i in 0 until litSize / 8) {
        val longueur = b.getInt(litOff + i * 8); val offset = b.getInt(litOff + i * 8 + 4)
        if (longueur < 0 || offset < 0 || offset + longueur > dataSize)
            throw MetaErreur("String #$i hors zone de données.")
        strings.add(data.copyOfRange(dataOff + offset, dataOff + offset + longueur))
    }
    return MetaDoc(nom, data, version, litOff, dataOff, dataSize,
        strings.map { it.copyOf() }, strings)
}

fun metaEcrire(doc: MetaDoc): ByteArray {
    val blob = doc.strings.fold(ByteArray(0)) { acc, s -> acc + s }
    val pad = (-(doc.dataOff + blob.size)) and 3
    val totalPad = blob.size + pad
    var dataOff = doc.dataOff
    if (totalPad > doc.dataSize && doc.dataOff + doc.dataSize < doc.data.size)
        dataOff = doc.data.size
    val besoin = dataOff + totalPad
    val out = ByteArray(maxOf(doc.data.size, besoin))
    doc.data.copyInto(out)
    blob.copyInto(out, dataOff)
    for (i in 0 until pad) out[dataOff + blob.size + i] = 0
    val b = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
    var offset = 0
    doc.strings.forEachIndexed { i, brut ->
        b.putInt(doc.litOff + i * 8, brut.size)
        b.putInt(doc.litOff + i * 8 + 4, offset)
        offset += brut.size
    }
    b.putInt(16, dataOff); b.putInt(20, totalPad)
    return out
}

fun metaExporter(doc: MetaDoc, csv: Boolean): ByteArray {
    val sb = StringBuilder()
    for (i in doc.strings.indices) {
        val t = doc.texte(i)
        if (csv) sb.append('"').append(t.replace("\"", "\"\"")).append("\"\r\n")
        else sb.append(t).append('\n')
    }
    return sb.toString().toByteArray(Charsets.UTF_8)
}

// ── Couleurs / mise en forme Unity ───────────────────────────────────
val META_COULEURS = listOf(
    "red" to "#FF0000", "green" to "#00FF00", "blue" to "#0000FF",
    "yellow" to "#FFFF00", "orange" to "#FFA500", "purple" to "#800080",
    "pink" to "#FFC0CB", "cyan" to "#00FFFF", "magenta" to "#FF00FF",
    "white" to "#FFFFFF", "black" to "#000000", "gray" to "#808080",
    "brown" to "#A52A2A", "lime" to "#00FF00", "maroon" to "#800000",
    "navy" to "#000080", "olive" to "#808000", "silver" to "#C0C0C0",
    "teal" to "#008080")

fun metaBalise(texte: String, debut: Int, fin: Int, balise: String): String {
    var d = debut.coerceIn(0, texte.length); var f = fin.coerceIn(d, texte.length)
    if (d == f) { d = 0; f = texte.length }
    val nom = balise.substringBefore('=')
    return texte.substring(0, d) + "<$balise>" + texte.substring(d, f) + "</$nom>" + texte.substring(f)
}

fun metaTaille(texte: String, debut: Int, fin: Int, taille: Int): String {
    var d = debut.coerceIn(0, texte.length); var f = fin.coerceIn(d, texte.length)
    if (d == f) { d = 0; f = texte.length }
    val segment = texte.substring(d, f).replace(Regex("</?size(=[^>]*)?>", RegexOption.IGNORE_CASE), "")
    return texte.substring(0, d) + "<size=${taille.coerceIn(1, 300)}>" + segment + "</size>" + texte.substring(f)
}

fun metaRetirerCouleurs(texte: String) =
    texte.replace(Regex("</?color(=[^>]*)?>", RegexOption.IGNORE_CASE), "")

// Aperçu : segments (texte, couleurHex?, gras, italique, souligné, barré, taille)
data class MetaSegment(val texte: String, val couleur: String?, val gras: Boolean,
                       val italique: Boolean, val souligne: Boolean, val barre: Boolean, val taille: Int?)
fun metaSegments(texte: String): List<MetaSegment> {
    val noms = META_COULEURS.toMap()
    val segments = mutableListOf<MetaSegment>()
    val pile = mutableListOf<Pair<String, String?>>()
    val motif = Regex("<(/?)(color|b|i|u|s|size)(=([^>]+))?>", RegexOption.IGNORE_CASE)
    var pos = 0
    fun ajouter(fin: Int) {
        if (fin <= pos) return
        var couleur: String? = null; var taille: Int? = null
        var gras = false; var ital = false; var soul = false; var barre = false
        for ((nom, val_) in pile) when (nom) {
            "color" -> couleur = if (val_?.startsWith("#") == true) val_ else noms[val_?.lowercase()]
            "size" -> taille = val_?.toFloatOrNull()?.toInt()?.coerceIn(8, 72)
            "b" -> gras = true; "i" -> ital = true; "u" -> soul = true; "s" -> barre = true
        }
        segments.add(MetaSegment(texte.substring(pos, fin), couleur, gras, ital, soul, barre, taille))
    }
    for (m in motif.findAll(texte)) {
        ajouter(m.range.first)
        val nom = m.groupValues[2].lowercase()
        if (m.groupValues[1] == "/") {
            val j = pile.indexOfLast { it.first == nom }; if (j >= 0) pile.removeAt(j)
        } else pile.add(nom to m.groupValues[4].ifEmpty { null })
        pos = m.range.last + 1
    }
    ajouter(texte.length)
    return segments.ifEmpty { listOf(MetaSegment("", null, false, false, false, false, null)) }
}

// ── Caractères spéciaux Unity/TextMeshPro (BMP, comme PC) ────────────
private fun metaPlage(debut: Int, fin: Int): String {
    val sb = StringBuilder()
    for (code in debut..fin) {
        val type = Character.getType(code.toChar())
        if (type == Character.UNASSIGNED.toInt() || type == Character.CONTROL.toInt() ||
            type == Character.FORMAT.toInt() || type == Character.PRIVATE_USE.toInt() ||
            type == Character.SURROGATE.toInt() || type == Character.LINE_SEPARATOR.toInt() ||
            type == Character.PARAGRAPH_SEPARATOR.toInt() || type == Character.SPACE_SEPARATOR.toInt() ||
            type == Character.NON_SPACING_MARK.toInt() || type == Character.ENCLOSING_MARK.toInt()) continue
        sb.append(code.toChar())
    }
    return sb.toString()
}

val META_CARACTERES: List<Pair<String, List<String>>> = listOf(
    "Smileys" to "☺☻☹☠☢☣☮☯☸♀♂⚥⚧⚪⚫⛔⛏⛑⛓⛲⛳⛴⛵⛷⛸⛹⛺⛽".map { it.toString() },
    "Kaomoji" to listOf("(◕‿◕)", "(^_^)", "(¬_¬)", "(╯°□°)╯", "¯\\_(ツ)_/¯", "(•_•)", "(>_<)",
        "(T_T)", "(^o^)", "(o_o)", "(-_-)", "(♥_♥)", "(★_★)", "ʕ•ᴥ•ʔ", "(ง'̀-'́)ง"),
    "Cœurs" to "♥♡❤❥❣❦❧ღ".map { it.toString() },
    "Étoiles" to "★☆✦✧✩✪✫✬✭✮✯✰✱✲✳✴✵✶✷✸✹✺✻✼✽✾✿❀❁❂❃❄❅❆❇❈❉❊❋✡✢✣✤✥☀☁☂☃☄☇☈☉☊☋☌☍".map { it.toString() },
    "Symboles" to metaPlage(0x2600, 0x26FF).map { it.toString() },
    "Flèches" to (metaPlage(0x2190, 0x21FF) + metaPlage(0x27F0, 0x27FF) + metaPlage(0x2900, 0x297F) +
        "⬅⬆⬇⬈⬉⬊⬋⬌⬍⬎⬏⬐⬑⬒⬓⬔⬕⬖⬗⬘⬙⬚").map { it.toString() },
    "Maths" to (metaPlage(0x2200, 0x22FF) + "±×÷¼½¾¹²³√∞≠≤≥≈≡∑∏∫∂∇∈∉⊂⊃∪∩∧∨¬⇒⇔∀∃∅°′″‴").map { it.toString() },
    "Monnaie" to ("$€£¥¢₹₽₩₪₫₭₮₯₰₱₲₳₴₵₶₷₸₺₻₼₾₿" + metaPlage(0x20A0, 0x20BF)).map { it.toString() },
    "Ponctuation" to ("©®™«»‹›“”„‘’‚¡¿…–—•·‣⁃※‼‽§¶†‡‰′″" + metaPlage(0x2000, 0x206F)).map { it.toString() },
    "Lettres accentuées" to (metaPlage(0x00C0, 0x00FF) + metaPlage(0x0100, 0x024F) +
        metaPlage(0x0250, 0x02AF) + metaPlage(0x1E00, 0x1EFF)).map { it.toString() },
    "Grec" to metaPlage(0x0370, 0x03FF).map { it.toString() },
    "Cyrillique" to metaPlage(0x0400, 0x04FF).map { it.toString() },
    "Arménien" to metaPlage(0x0530, 0x058F).map { it.toString() },
    "Hébreu" to metaPlage(0x0590, 0x05FF).map { it.toString() },
    "Arabe" to metaPlage(0x0600, 0x06FF).map { it.toString() },
    "Thaï" to metaPlage(0x0E00, 0x0E7F).map { it.toString() },
    "Géorgien" to metaPlage(0x10A0, 0x10FF).map { it.toString() },
    "Japonais kana" to (metaPlage(0x3040, 0x30FF) + metaPlage(0xFF66, 0xFF9D)).map { it.toString() },
    "Coréen" to (metaPlage(0x3131, 0x3163) +
        "안녕하세요감사합니다사랑게임플레이시작종료설정방만들기입장퇴장승리패배점수시간친구채팅음악소리화면언어한국어").map { it.toString() },
    "Chinois courant" to ("的一是不了人我在有他这为之大来以个中上们到说国和地也子时道出而要于就下得可你年生自会那后能对着事其里所去行过家十用发天如然作方成者多日都三小军二无同么经法当起与好看学进种将还分此心前面又定见只主没公从" +
        "游戏玩家开始结束设置房间创建加入退出胜利失败分数时间朋友聊天音乐声音画面语言中文谢谢你好再见没有可以请问怎么什么为什么哪里谁多少大小上下左右前后里外这里那里今天明天昨天现在以后以前").map { it.toString() },
    "Dingbats" to metaPlage(0x2700, 0x27BF).map { it.toString() },
    "Formes" to (metaPlage(0x25A0, 0x25FF) + metaPlage(0x2B00, 0x2BFF)).map { it.toString() },
    "Musique" to "♩♪♫♬♭♮♯".map { it.toString() },
    "Jeu" to "♠♥♦♣♤♡♢♧♔♕♖♗♘♙♚♛♜♝♞♟⚀⚁⚂⚃⚄⚅⚑⚐".map { it.toString() },
    "Tech et clavier" to (metaPlage(0x2300, 0x23FF) + "⌘⌥⇧⌃⏎⌫⌦⎋⏏⏻⚙✉☎⌨").map { it.toString() },
    "Cadres et blocs" to metaPlage(0x2500, 0x259F).map { it.toString() },
    "Braille" to metaPlage(0x2800, 0x28FF).map { it.toString() },
    "Cerclés et encadrés" to metaPlage(0x2460, 0x24FF).map { it.toString() },
    "Pleine largeur" to metaPlage(0xFF01, 0xFF5E).map { it.toString() },
    "Unités et exposants" to ("°℃℉Ωµ‰‱²³¹¼½¾" + metaPlage(0x2070, 0x209F) +
        metaPlage(0x2150, 0x215F) + metaPlage(0x02B0, 0x02FF) + metaPlage(0x1D2C, 0x1D6A)).map { it.toString() })

data class MetaCaractere(val texte: String, val categorie: String, val recherche: String)
val META_CARACTERES_ENTREES: List<MetaCaractere> by lazy {
    val mots = mapOf("Cœurs" to "coeur heart amour", "Étoiles" to "etoile star soleil lune",
        "Flèches" to "fleche arrow direction", "Maths" to "mathematiques calcul",
        "Monnaie" to "argent monnaie prix devise", "Lettres accentuées" to "accent lettre latin",
        "Grec" to "grec", "Cyrillique" to "russe cyrillique", "Japonais kana" to "japonais hiragana katakana",
        "Coréen" to "coreen hangul", "Chinois courant" to "chinois hanzi",
        "Musique" to "musique note", "Jeu" to "jeu carte de echecs",
        "Tech et clavier" to "tech clavier touche", "Cadres et blocs" to "cadre bloc ascii",
        "Braille" to "braille", "Cerclés et encadrés" to "cercle encadre numero lettre",
        "Pleine largeur" to "pleine largeur fullwidth", "Unités et exposants" to "unite degre exposant fraction",
        "Smileys" to "sourire visage smiley", "Kaomoji" to "visage emoticon texte")
    val out = mutableListOf<MetaCaractere>()
    for ((cat, contenu) in META_CARACTERES) {
        val vus = mutableSetOf<String>()
        for (c in contenu) {
            if (!vus.add(c)) continue
            val code = if (c.length == 1) "u+%04x %04x".format(c[0].code, c[0].code) else ""
            out.add(MetaCaractere(c, cat, metaNormaliser("$cat ${mots[cat] ?: ""} $code")))
        }
    }
    out
}

fun metaNormaliser(t: String): String =
    Normalizer.normalize(t, Normalizer.Form.NFKD).replace(Regex("\\p{Mn}+"), "").lowercase()

private val META_LETTRE_MANUEL = mapOf(
    'Æ' to "ae", 'æ' to "ae", 'Œ' to "oe", 'œ' to "oe", 'Ø' to "o", 'ø' to "o",
    'Ð' to "d", 'ð' to "d", 'Đ' to "d", 'đ' to "d", 'Þ' to "t", 'þ' to "t",
    'Ł' to "l", 'ł' to "l", 'ß' to "s", 'Ŋ' to "n", 'ŋ' to "n",
    '©' to "c", '®' to "r", 'µ' to "u", 'ƒ' to "f", 'ʃ' to "s", 'ʒ' to "z")

fun metaLettreBase(c: String): String {
    if (c.length != 1) return ""
    META_LETTRE_MANUEL[c[0]]?.let { return it }
    val base = Normalizer.normalize(c, Normalizer.Form.NFKD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
    return if (base.isNotEmpty() && base.all { it.lowercaseChar() in 'a'..'z' }) base.lowercase() else ""
}

fun metaCaracteresChercher(requete: String, categorie: String?): List<MetaCaractere> {
    val base = META_CARACTERES_ENTREES.filter { categorie == null || categorie == "Toutes" || it.categorie == categorie }
    val q = metaNormaliser(requete.trim())
    if (q.isEmpty()) return base.distinctBy { it.texte }
    if (q.length == 1 && q[0] in 'a'..'z') {
        val variantes = base.filter { q in metaLettreBase(it.texte) }.distinctBy { it.texte }
        if (variantes.isNotEmpty()) return variantes
    }
    val exacts = base.filter { it.texte == requete.trim() }
    val autres = base.filter { it.texte != requete.trim() && q.split(' ').all { mot -> mot in it.recherche } }
    return (exacts + autres).distinctBy { it.texte }
}

// ── Police du jeu (data.unity3d) : vert = supporté, rouge = absent ──
data class MetaPolice(val codes: Set<Int>, val polices: List<String>,
                      val dynamique: Boolean, val avertissements: List<String>, val diagnostic: String)

private fun metaCodeValide(code: Int) =
    code in 0x20..0x10FFFF && code !in 0xD800..0xDFFF && code != 0xFFFE && code != 0xFFFF

private fun metaScanTmp(payload: ByteArray, le: Boolean): Set<Int> {
    val b = ByteBuffer.wrap(payload).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
    var meilleur: Set<Int>? = null; var meilleurScore = 0
    var off = 0
    while (off + 8 <= payload.size) {
        val compte = b.getInt(off)
        if (compte in 8..60000 && off + 4 + compte * 16 <= payload.size) {
            val codes = mutableSetOf<Int>(); var bons = 0; var ascii = 0
            for (i in 0 until compte) {
                val p = off + 4 + i * 16
                val etype = b.getInt(p); val code = b.getInt(p + 4)
                val glyphe = b.getInt(p + 8); val echelle = b.getFloat(p + 12)
                if (etype in 0..2 && metaCodeValide(code) && glyphe in 0 until 200000 &&
                    (echelle == 0f || abs(echelle) in 0.001f..100f)) {
                    bons++; codes.add(code); if (code in 65..122) ascii++
                }
            }
            if (bons >= maxOf(8, (compte * 0.92).toInt()) && codes.size >= compte * 0.7 && ascii >= 10 &&
                bons > meilleurScore) { meilleurScore = bons; meilleur = codes }
        }
        off += 4
    }
    return meilleur ?: emptySet()
}

private fun metaScanFontRects(payload: ByteArray, le: Boolean): Set<Int> {
    val b = ByteBuffer.wrap(payload).order(if (le) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
    var meilleur: Set<Int>? = null; var meilleurScore = 0
    for (stride in intArrayOf(52, 48, 44)) {
        var off = 0
        while (off + 8 <= payload.size) {
            val compte = b.getInt(off)
            if (compte in 8..60000 && off + 4 + compte * stride <= payload.size) {
                val codes = mutableSetOf<Int>(); var bons = 0; var ascii = 0
                for (i in 0 until compte) {
                    val p = off + 4 + i * stride
                    val code = b.getInt(p)
                    val uvOk = (0..3).all { b.getFloat(p + 4 + it * 4) in -0.2f..1.2f }
                    if (metaCodeValide(code) && uvOk) {
                        bons++; codes.add(code); if (code in 65..122) ascii++
                    }
                }
                if (bons >= maxOf(8, (compte * 0.92).toInt()) && codes.size >= compte * 0.7 && ascii >= 10 &&
                    bons > meilleurScore) { meilleurScore = bons; meilleur = codes }
            }
            off += 4
        }
    }
    return meilleur ?: emptySet()
}

private fun metaCmapCodes(font: ByteArray): Set<Int> {
    val codes = mutableSetOf<Int>()
    var donnees = font
    fun u16(d: ByteArray, p: Int) = ((d[p].toInt() and 0xff) shl 8) or (d[p + 1].toInt() and 0xff)
    fun u32(d: ByteArray, p: Int) = ((d[p].toInt() and 0xff) shl 24) or ((d[p + 1].toInt() and 0xff) shl 16) or
        ((d[p + 2].toInt() and 0xff) shl 8) or (d[p + 3].toInt() and 0xff)
    try {
        if (donnees.size >= 16 && String(donnees, 0, 4, Charsets.US_ASCII) == "ttcf")
            donnees = donnees.copyOfRange(u32(donnees, 12), donnees.size)
        if (donnees.size < 12) return codes
        val sig = String(donnees, 0, 4, Charsets.ISO_8859_1)
        if (sig !in listOf("\u0000\u0001\u0000\u0000", "OTTO", "true", "typ1")) return codes
        var cmapOff = -1; var cmapLen = 0
        for (i in 0 until u16(donnees, 4)) {
            val p = 12 + i * 16
            if (p + 16 > donnees.size) break
            if (String(donnees, p, 4, Charsets.US_ASCII) == "cmap") {
                cmapOff = u32(donnees, p + 8); cmapLen = u32(donnees, p + 12); break
            }
        }
        if (cmapOff < 0 || cmapOff + cmapLen > donnees.size) return codes
        val cmap = donnees.copyOfRange(cmapOff, cmapOff + cmapLen)
        val sous = mutableListOf<Triple<Int, Int, Int>>()
        for (i in 0 until u16(cmap, 2)) {
            val plateforme = u16(cmap, 4 + i * 8); val encodage = u16(cmap, 6 + i * 8)
            val off = u32(cmap, 8 + i * 8)
            if (off in 0 until cmap.size - 2) {
                val prio = when (plateforme to encodage) { 3 to 10 -> 0; 3 to 1 -> 1; else -> if (plateforme == 0) 2 else 3 }
                sous.add(Triple(prio, u16(cmap, off), off))
            }
        }
        for ((prio, fmt, off) in sous.sortedBy { it.first }) {
            val avant = codes.size
            when (fmt) {
                12 -> {
                    val nb = u32(cmap, off + 12)
                    for (i in 0 until minOf(nb, 200000)) {
                        val debut = u32(cmap, off + 16 + i * 12)
                        val fin = u32(cmap, off + 20 + i * 12)
                        val glyphe = u32(cmap, off + 24 + i * 12)
                        if (fin - debut in 0..0x110000) for (code in debut..fin)
                            if (glyphe + (code - debut) != 0 && metaCodeValide(code)) codes.add(code)
                    }
                }
                4 -> {
                    val segX2 = u16(cmap, off + 6); val seg = segX2 / 2
                    val fins = off + 14; val debuts = fins + segX2 + 2
                    val deltas = debuts + segX2; val ranges = deltas + segX2
                    for (i in 0 until seg) {
                        val fin = u16(cmap, fins + i * 2); val debut = u16(cmap, debuts + i * 2)
                        val delta = u16(cmap, deltas + i * 2).toShort().toInt()
                        val rangeOff = u16(cmap, ranges + i * 2)
                        for (code in debut..minOf(fin, 0xFFFE)) {
                            var glyphe: Int
                            if (rangeOff == 0) glyphe = (code + delta) and 0xFFFF
                            else {
                                val p = ranges + i * 2 + rangeOff + (code - debut) * 2
                                if (p + 2 > cmap.size) continue
                                glyphe = u16(cmap, p)
                                if (glyphe != 0) glyphe = (glyphe + delta) and 0xFFFF
                            }
                            if (glyphe != 0 && metaCodeValide(code)) codes.add(code)
                        }
                    }
                }
                6 -> {
                    val premier = u16(cmap, off + 6); val compte = u16(cmap, off + 8)
                    for (i in 0 until compte)
                        if (u16(cmap, off + 10 + i * 2) != 0 && metaCodeValide(premier + i)) codes.add(premier + i)
                }
            }
            if (codes.size > avant && prio <= 1) break
        }
    } catch (e: Exception) { /* police illisible : codes partiels */ }
    return codes
}

private fun metaScanFontData(payload: ByteArray): Set<Int> {
    var meilleur: Set<Int> = emptySet()
    val signatures = listOf(byteArrayOf(0, 1, 0, 0), "OTTO".toByteArray(), "true".toByteArray(), "ttcf".toByteArray())
    for (sig in signatures) {
        var debut = 0
        while (true) {
            var pos = -1
            outer@ for (i in debut..payload.size - 4) {
                for (j in 0..3) if (payload[i + j] != sig[j]) continue@outer
                pos = i; break
            }
            if (pos < 0) break
            val trouves = metaCmapCodes(payload.copyOfRange(pos, payload.size))
            if (trouves.size > meilleur.size) meilleur = trouves
            debut = pos + 4
            if (meilleur.size > 200) return meilleur
        }
    }
    return meilleur
}

fun metaPoliceDetecter(nom: String, data: ByteArray): MetaPolice {
    val codes = mutableSetOf<Int>(); val polices = mutableListOf<String>()
    val avertissements = mutableListOf<String>(); var dynamique = false
    val diag = mutableListOf("Fichier choisi : $nom")
    val modele = uOuvrir(nom, data)
    diag.add("Fichiers internes : ${modele.nomsFichiers().joinToString(", ")}")
    for (nomFichier in modele.nomsFichiers()) {
        if (modele.estRessource(nomFichier)) continue
        val sf = modele.charger(nomFichier)
        if (sf == null) { diag.add("  $nomFichier : ERREUR ${modele.erreurs[nomFichier]}"); continue }
        val fonts = sf.objets.count { it.classId == 128 }
        val monos = sf.objets.count { it.classId == 114 }
        diag.add("  $nomFichier : Unity ${sf.unityVersion} · arbre ${if (sf.enableTree) "oui" else "NON (build joueur)"}" +
            " · ${sf.objets.size} objets · Font(128)=$fonts MonoBehaviour(114)=$monos")
        for (o in sf.objets) {
            if (o.classId !in listOf(114, 128)) continue
            val trouves = mutableSetOf<Int>(); val methodes = mutableListOf<String>()
            if (o.classId == 114) {
                val tmp = metaScanTmp(o.payload, sf.le)
                if (tmp.isNotEmpty()) { trouves += tmp; methodes.add("m_CharacterTable TMP") }
            } else {
                val rects = metaScanFontRects(o.payload, sf.le)
                if (rects.isNotEmpty()) { trouves += rects; methodes.add("m_CharacterRects Font") }
                val cmap = metaScanFontData(o.payload)
                if (cmap.isNotEmpty()) { trouves += cmap; methodes.add("m_FontData cmap"); dynamique = true }
            }
            if (trouves.isEmpty()) continue
            val nomPolice = uNomObjet(o.payload, sf.le).ifEmpty { if (o.classId == 128) "Font" else "TMP Font" }
            codes += trouves
            polices.add("$nomPolice (${trouves.size} glyphes)")
            diag.add("    police $nomPolice [class ${o.classId}] : ${trouves.size} glyphes via ${methodes.joinToString(", ")}")
        }
    }
    if (polices.isEmpty()) avertissements.add("aucune police Font/TMP trouvée (essaie le data.unity3d complet)")
    if (dynamique) avertissements.add("police dynamique : un caractère rouge peut quand même s'afficher en jeu")
    if (polices.size > 1) avertissements.add("plusieurs polices/fallback : un caractère rouge peut venir d'une police de secours")
    diag.add("TOTAL : ${polices.size} police(s), ${codes.size} caractères supportés, dynamique=$dynamique")
    avertissements.forEach { diag.add("AVERTISSEMENT : $it") }
    return MetaPolice(codes, polices, dynamique, avertissements, diag.joinToString("\n"))
}
