package fr.coladee1.colanet

import java.io.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.zip.*

/** Moteur natif Android du Décompilateur APK (sans Java/apktool). */
class ApkErreur(message: String) : Exception(message)

data class ApkInfos(
    val nom: String, val taille: Long, val entrees: Int, val dex: Int,
    val libs: Int, val signeV1: Boolean, val signeV2: Boolean,
    val packageName: String = "", val versionName: String = "",
    val versionCode: Long = -1, val minSdk: Int = -1, val targetSdk: Int = -1,
    val label: String = ""
)

object ApkEasy {
    private fun le16(b: ByteArray, o: Int) = (b[o].toInt() and 255) or ((b[o + 1].toInt() and 255) shl 8)
    private fun le32(b: ByteArray, o: Int): Long =
        (b[o].toLong() and 255) or ((b[o + 1].toLong() and 255) shl 8) or
        ((b[o + 2].toLong() and 255) shl 16) or ((b[o + 3].toLong() and 255) shl 24)

    fun sha256(octets: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(octets).joinToString("") { "%02x".format(it) }
    fun sha256(fichier: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        fichier.inputStream().buffered().use { entree ->
            val tampon = ByteArray(128 * 1024)
            while (true) { val n = entree.read(tampon); if (n < 0) break; md.update(tampon, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
    private fun copierVerifie(entree: InputStream, cible: File): Pair<Long, String> {
        val md = MessageDigest.getInstance("SHA-256"); var total = 0L
        FileOutputStream(cible).use { brut ->
            val sortie = BufferedOutputStream(brut)
            val tampon = ByteArray(128 * 1024)
            while (true) {
                val n = entree.read(tampon); if (n < 0) break
                sortie.write(tampon, 0, n); md.update(tampon, 0, n); total += n
            }
            sortie.flush(); brut.fd.sync()
        }
        return total to md.digest().joinToString("") { "%02x".format(it) }
    }

    fun infos(nom: String, octets: ByteArray): ApkInfos {
        val noms = mutableListOf<String>()
        var manifest: ByteArray? = null
        try {
            ZipInputStream(ByteArrayInputStream(octets)).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    noms += e.name
                    if (e.name == "AndroidManifest.xml") manifest = zip.readBytes()
                    e = zip.nextEntry
                }
            }
        } catch (e: Exception) { throw ApkErreur("APK/ZIP illisible : ${e.message}") }
        if (noms.isEmpty()) throw ApkErreur("Aucune entrée ZIP : ce n'est pas un APK.")
        var pkg = ""; var vn = ""; var vc = -1L; var min = -1; var target = -1; var label = ""
        manifest?.let {
            try {
                val attrs = Axml.attributsRacine(it)
                pkg = attrs["package"] ?: ""
                vn = attrs["versionName"] ?: ""
                vc = attrs["versionCode"]?.toLongOrNull() ?: -1
                // uses-sdk est un enfant : on relit tout le XML décodé
                val xml = Axml.decoder(it)
                Regex("""android:minSdkVersion="(\d+)"""").find(xml)?.let { m -> min = m.groupValues[1].toInt() }
                Regex("""android:targetSdkVersion="(\d+)"""").find(xml)?.let { m -> target = m.groupValues[1].toInt() }
                Regex("""<application[^>]*android:label="([^"]*)"""").find(xml)?.let { m -> label = m.groupValues[1] }
            } catch (e: Exception) { /* infos ZIP quand même */ }
        }
        return ApkInfos(nom, octets.size.toLong(), noms.size,
            noms.count { it.matches(Regex("classes\\d*\\.dex")) },
            noms.count { it.startsWith("lib/") && it.endsWith(".so") },
            noms.any { it.startsWith("META-INF/") && (it.endsWith(".RSA") || it.endsWith(".DSA") || it.endsWith(".EC")) },
            contientSignatureV2(octets), pkg, vn, vc, min, target, label)
    }

    fun contientSignatureV2(octets: ByteArray): Boolean {
        val magic = "APK Sig Block 42".toByteArray(Charsets.US_ASCII)
        if (octets.size < magic.size) return false
        outer@ for (i in 0..octets.size - magic.size) {
            for (j in magic.indices) if (octets[i + j] != magic[j]) continue@outer
            return true
        }
        return false
    }

    private data class EntreeCD(val nom: String, val methode: Int, val crc: Long,
        val compresse: Long, val taille: Long, val offsetLocal: Long)

    private fun le64(b: ByteArray, o: Int): Long {
        var v = 0L; for (i in 7 downTo 0) v = (v shl 8) or (b[o + i].toLong() and 255); return v
    }

    /** Répertoire central lu directement : chaque entrée garde SON offset
     * local. ZipFile.getInputStream(entrée) peut relire la première entrée
     * du même nom sur Android : avec un doublon data.unity3d, on extrayait
     * alors le mauvais (petit/tronqué) binaire. Ici, impossible. */
    private fun repertoireCentral(octets: ByteArray): List<EntreeCD> {
        var eocd = -1
        val debut = maxOf(0, octets.size - 22 - 65536)
        for (i in octets.size - 22 downTo debut) {
            if (le32(octets, i) == 0x06054b50L && i + 22 + le16(octets, i + 20) == octets.size) { eocd = i; break }
        }
        if (eocd < 0) throw ApkErreur("APK/ZIP illisible : fin de répertoire central introuvable (fichier tronqué ?)")
        var nb = le16(octets, eocd + 10).toLong()
        var tailleCD = le32(octets, eocd + 12)
        var offsetCD = le32(octets, eocd + 16)
        if (nb == 0xFFFFL || tailleCD == 0xFFFFFFFFL || offsetCD == 0xFFFFFFFFL) {
            // ZIP64 : locator juste avant l'EOCD, puis enregistrement ZIP64
            val loc = eocd - 20
            if (loc < 0 || le32(octets, loc) != 0x07064b50L) throw ApkErreur("ZIP64 illisible (locator absent)")
            val rec = le64(octets, loc + 8)
            if (rec < 0 || rec + 56 > octets.size || le32(octets, rec.toInt()) != 0x06064b50L)
                throw ApkErreur("ZIP64 illisible (enregistrement absent)")
            nb = le64(octets, rec.toInt() + 32)
            tailleCD = le64(octets, rec.toInt() + 40)
            offsetCD = le64(octets, rec.toInt() + 48)
        }
        if (offsetCD < 0 || tailleCD < 0 || offsetCD + tailleCD > octets.size)
            throw ApkErreur("répertoire central hors fichier (APK tronqué ?)")
        val entrees = mutableListOf<EntreeCD>()
        var o = offsetCD.toInt()
        val fin = (offsetCD + tailleCD).toInt()
        while (o + 46 <= fin && entrees.size.toLong() < nb) {
            if (le32(octets, o) != 0x02014b50L) throw ApkErreur("répertoire central corrompu à l'entrée ${entrees.size + 1}")
            val methode = le16(octets, o + 10)
            val crc = le32(octets, o + 16)
            var compresse = le32(octets, o + 20)
            var taille = le32(octets, o + 24)
            val nNom = le16(octets, o + 28); val nExtra = le16(octets, o + 30); val nComment = le16(octets, o + 32)
            var offsetLocal = le32(octets, o + 42)
            if (o + 46 + nNom + nExtra + nComment > fin) throw ApkErreur("répertoire central tronqué")
            val nom = String(octets, o + 46, nNom, Charsets.UTF_8)
            // Extra ZIP64 (0x0001) : valeurs dans l'ordre taille, compressé, offset
            var x = o + 46 + nNom; val finExtra = x + nExtra
            while (x + 4 <= finExtra) {
                val tag = le16(octets, x); val len = le16(octets, x + 2); var q = x + 4
                if (tag == 0x0001) {
                    if (taille == 0xFFFFFFFFL) { taille = le64(octets, q); q += 8 }
                    if (compresse == 0xFFFFFFFFL) { compresse = le64(octets, q); q += 8 }
                    if (offsetLocal == 0xFFFFFFFFL) { offsetLocal = le64(octets, q); q += 8 }
                }
                x += 4 + len
            }
            entrees += EntreeCD(nom, methode, crc, compresse, taille, offsetLocal)
            o += 46 + nNom + nExtra + nComment
        }
        if (entrees.isEmpty()) throw ApkErreur("Aucune entrée ZIP : ce n'est pas un APK.")
        return entrees
    }

    /** En-tête UnityFS : signature + taille totale déclarée. Un data.unity3d
     * tronqué ou issu d'un doublon est refusé ici, pas découvert dans UABEA. */
    private fun verifierUnityFS(fichier: File, nom: String): String {
        val tete = ByteArray(128)
        val lu = fichier.inputStream().buffered().use { it.read(tete) }
        if (lu <= 0) throw ApkErreur("« $nom » vide après extraction")
        val zero = tete.indexOf(0)
        val signature = if (zero > 0) String(tete, 0, zero, Charsets.US_ASCII) else ""
        if (signature !in listOf("UnityFS", "UnityWeb", "UnityRaw"))
            throw ApkErreur("« $nom » illisible : en-tête « $signature » au lieu de UnityFS (binaire corrompu/doublon ?)")
        if (signature == "UnityFS") {
            // UnityFS : sig\0, version u32 BE, version Unity\0, révision\0, taille totale i64 BE
            var q = zero + 1 + 4
            fun chaine(): String {
                val z = (q until lu).firstOrNull { tete[it].toInt() == 0 }
                    ?: throw ApkErreur("« $nom » : en-tête UnityFS tronqué")
                val v = String(tete, q, z - q, Charsets.US_ASCII); q = z + 1; return v
            }
            val versionUnity = chaine(); chaine()
            if (q + 8 > lu) throw ApkErreur("« $nom » : en-tête UnityFS tronqué")
            var declaree = 0L; for (i in 0 until 8) declaree = (declaree shl 8) or (tete[q + i].toLong() and 255)
            if (declaree != fichier.length())
                throw ApkErreur("« $nom » tronqué : en-tête UnityFS déclare $declaree octets, fichier ${fichier.length()} octets")
            return "UnityFS $versionUnity, taille déclarée = fichier ✅"
        }
        return "$signature ✅"
    }

    /** Extraction protégée zip-slip et conflits fichier/dossier, binaire
     * exact par offsets du répertoire central (jamais par nom). */
    fun extraire(octets: ByteArray, dossier: File, progression: (String) -> Unit = {}): Int {
        if (dossier.exists() && !dossier.isDirectory)
            throw ApkErreur("la sortie « ${dossier.name} » est un fichier, pas un dossier")
        dossier.parentFile?.mkdirs()
        if (!dossier.mkdirs() && !dossier.isDirectory)
            throw ApkErreur("dossier de sortie impossible à créer : ${dossier.name}")
        val racine = dossier.canonicalFile
        var nb = 0
        fun preparerParents(cible: File) {
            val parents = mutableListOf<File>()
            var p = cible.parentFile
            while (p != null && p != racine && p.path.startsWith(racine.path)) { parents += p; p = p.parentFile }
            for (parent in parents.asReversed()) {
                if (parent.exists() && !parent.isDirectory)
                    throw ApkErreur("conflit fichier/dossier sur « ${parent.name} » : extraction arrêtée sans renommer.")
                if (!parent.mkdirs() && !parent.isDirectory)
                    throw ApkErreur("dossier impossible à créer : ${parent.name}")
            }
        }
        fun normaliser(brut: String): String =
            brut.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != "." }.joinToString("/")
        val parChemin = LinkedHashMap<String, MutableList<EntreeCD>>()
        for (e in repertoireCentral(octets)) {
            val nom = normaliser(e.nom)
            if (nom.isBlank()) continue
            if (nom.split('/').any { it == ".." }) throw ApkErreur("Entrée dangereuse refusée : ${e.nom}")
            parChemin.getOrPut(nom) { mutableListOf() } += e
        }
        for ((nom, entrees) in parChemin) {
            val demandee = File(racine, nom).canonicalFile
            if (!demandee.path.startsWith(racine.path + File.separator))
                throw ApkErreur("Entrée dangereuse refusée : $nom")
            // Doublons : la plus grosse entrée, lue à SON offset local exact.
            val e = entrees.maxByOrNull { it.taille } ?: continue
            if (entrees.size > 1)
                progression("⚠ ${entrees.size} entrées « $nom » : tailles ${entrees.map { it.taille }} · gardée ${e.taille} octets à l'offset ${e.offsetLocal}, au chemin exact.")
            if (e.nom.endsWith("/") || e.nom.endsWith("\\")) {
                preparerParents(File(demandee, ".colanet-dossier"))
                if (demandee.exists() && !demandee.isDirectory)
                    throw ApkErreur("conflit fichier/dossier sur « $nom » : extraction arrêtée sans renommer.")
                if (!demandee.mkdirs() && !demandee.isDirectory)
                    throw ApkErreur("dossier impossible à créer : ${demandee.name}")
                continue
            }
            preparerParents(demandee)
            if (demandee.isDirectory)
                throw ApkErreur("conflit dossier/fichier sur « $nom » : extraction arrêtée sans renommer.")
            val o = e.offsetLocal
            if (o < 0 || o + 30 > octets.size || le32(octets, o.toInt()) != 0x04034b50L)
                throw ApkErreur("« $nom » : en-tête local introuvable à l'offset $o (APK tronqué ?)")
            val debutDonnees = o.toInt() + 30 + le16(octets, o.toInt() + 26) + le16(octets, o.toInt() + 28)
            if (debutDonnees < 0 || debutDonnees + e.compresse > octets.size)
                throw ApkErreur("« $nom » tronqué dans l'APK : données hors fichier")
            val brut = ByteArrayInputStream(octets, debutDonnees, e.compresse.toInt())
            val flux: InputStream = when (e.methode) {
                0 -> brut
                8 -> InflaterInputStream(brut, Inflater(true))
                else -> throw ApkErreur("« $nom » : méthode ZIP ${e.methode} non supportée")
            }
            val (total, hash) = flux.use { copierVerifie(it, demandee) }
            if (total != e.taille)
                throw ApkErreur("« $nom » tronqué : $total/${e.taille} octets. Réessaie l'extraction.")
            val crc = CRC32()
            demandee.inputStream().buffered().use { f ->
                val tampon = ByteArray(128 * 1024)
                while (true) { val n = f.read(tampon); if (n < 0) break; crc.update(tampon, 0, n) }
            }
            if (crc.value != e.crc)
                throw ApkErreur("« $nom » corrompu à l'extraction (CRC différent). Réessaie.")
            if (nom.endsWith(".unity3d", true)) {
                val entete = verifierUnityFS(demandee, nom)
                progression("🔎 $nom : $total octets · SHA-256 $hash · $entete (binaire exact, CRC vérifié)")
            }
            nb++
            if (nb % 200 == 0) progression("Extraction : $nb fichiers…")
        }
        return nb
    }

    /**
     * « Décompilation » native : extraction + AndroidManifest.xml décodé en XML
     * lisible + analyse DEX (classes/méthodes/chaînes) + chaînes resources.arsc.
     * Limite honnête : pas de smali complet ni ressources XML décodées comme
     * apktool (il faudrait Java/apktool, impossibles dans l'APK).
     */
    private fun ecrireTexteSur(dossier: File, nom: String, texte: String) {
        dossier.mkdirs()
        var cible = File(dossier, nom)
        if (cible.isDirectory) cible = File(dossier, "$nom (fichier)")
        cible.parentFile?.mkdirs()
        cible.writeText(texte)
    }

    fun decompiler(octets: ByteArray, dossier: File, progression: (String) -> Unit = {}): String {
        val nb = extraire(octets, dossier, progression)
        val notes = StringBuilder()
        notes.append("Extraction : $nb fichiers\n")
        val manifest = File(dossier, "AndroidManifest.xml")
        if (manifest.exists()) {
            try {
                val xml = Axml.decoder(manifest.readBytes())
                ecrireTexteSur(dossier, "AndroidManifest.decode.xml", xml)
                notes.append("AndroidManifest décodé → AndroidManifest.decode.xml\n")
            } catch (e: Exception) { notes.append("Manifest non décodé : ${e.message}\n") }
        }
        val arsc = File(dossier, "resources.arsc")
        if (arsc.exists()) {
            try {
                val chaines = Axml.chainesArsc(arsc.readBytes())
                ecrireTexteSur(dossier, "resources_chaines.txt", chaines.joinToString("\n"))
                notes.append("resources.arsc : ${chaines.size} chaînes → resources_chaines.txt\n")
            } catch (e: Exception) { notes.append("resources.arsc non lu : ${e.message}\n") }
        }
        dossier.listFiles()?.filter { it.name.matches(Regex("classes\\d*\\.dex")) }?.sortedBy { it.name }?.forEach { dex ->
            try {
                val analyse = Dex.analyser(dex.readBytes())
                val base = dex.name.removeSuffix(".dex")
                ecrireTexteSur(dossier, base + "_classes.txt", analyse.classes.joinToString("\n"))
                ecrireTexteSur(dossier, base + "_methodes.txt", analyse.methodes.joinToString("\n"))
                ecrireTexteSur(dossier, base + "_chaines.txt", analyse.chaines.joinToString("\n"))
                notes.append("${dex.name} : ${analyse.classes.size} classes, ${analyse.methodes.size} méthodes, ${analyse.chaines.size} chaînes\n")
            } catch (e: Exception) { notes.append("${dex.name} non analysé : ${e.message}\n") }
        }
        dossier.walkTopDown().filter { it.isFile && it.name.equals("data.unity3d", true) }.forEach { f ->
            val relatif = f.relativeTo(dossier).path.replace(File.separatorChar, '/')
            notes.append("🔎 $relatif : ${f.length()} octets · SHA-256 ${sha256(f)}\n")
        }
        notes.append("Limite Android : pas de smali complet ni res/ XML comme apktool (Java impossible dans l'APK). Utilise le PC pour ça.")
        return notes.toString()
    }

    /**
     * Export zip du décompilé, vérifié : gros binaires stockés sans
     * recompression, zip rouvert et chaque fichier comparé en SHA-256.
     */
    fun exporterZip(dossier: File, cible: File, progression: (String) -> Unit = {}): String {
        val racine = dossier.canonicalFile
        // Chemins canoniques des deux côtés : sur Android /data/data/... et
        // /data/user/0/... désignent le même dossier, sinon relativeTo
        // produit des ../.. partout dans le zip.
        val fichiers = racine.walkTopDown().filter { it.isFile }
            .map { it.canonicalFile }.sortedBy { it.path }.toList()
        if (fichiers.isEmpty()) throw ApkErreur("dossier décompilé vide : rien à exporter")
        val hashes = LinkedHashMap<String, String>()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(cible))).use { zip ->
            val prefixe = racine.name.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim(' ', '.').ifEmpty { "decompile" }
            val dossiersVus = HashSet<String>()
            fun entreeDossier(chemin: String) {
                val propre = chemin.trim('/')
                if (propre.isEmpty() || !dossiersVus.add(propre)) return
                zip.putNextEntry(ZipEntry("$propre/")); zip.closeEntry()
            }
            entreeDossier(prefixe)
            for (f in fichiers) {
                val relatif = f.relativeTo(racine).path.replace(File.separatorChar, '/')
                if (relatif.isBlank() || relatif.split('/').any { it == ".." || it == "." })
                    throw ApkErreur("chemin d'export invalide refusé : $relatif")
                val nom = "$prefixe/$relatif"
                val parties = nom.split('/')
                for (i in 1 until parties.size) entreeDossier(parties.subList(0, i).joinToString("/"))
                hashes[nom] = sha256(f)
                val entree = ZipEntry(nom)
                val binaire = listOf(".unity3d", ".so", ".dex", ".arsc", ".dat", ".resS", ".resource")
                    .any { nom.endsWith(it, true) } || f.length() > 8L * 1024 * 1024
                if (binaire) {
                    entree.method = ZipEntry.STORED
                    entree.size = f.length(); entree.compressedSize = f.length()
                    val crc = CRC32()
                    f.inputStream().buffered().use { flux ->
                        val tampon = ByteArray(128 * 1024)
                        while (true) { val n = flux.read(tampon); if (n < 0) break; crc.update(tampon, 0, n) }
                    }
                    entree.crc = crc.value
                }
                zip.putNextEntry(entree)
                f.inputStream().buffered().use { it.copyTo(zip, 128 * 1024) }
                zip.closeEntry()
            }
        }
        val notes = StringBuilder()
        ZipFile(cible).use { zip ->
            for (e in zip.entries().toList()) {
                val n = e.name.replace('\\', '/')
                if (n.startsWith("/") || n.split('/').any { it == ".." || it == "." })
                    throw ApkErreur("export invalide : entrée « ${e.name} » refusée")
            }
            for ((nom, hashAvant) in hashes) {
                val e = zip.getEntry(nom) ?: throw ApkErreur("export incomplet : « $nom » absent du zip")
                val md = MessageDigest.getInstance("SHA-256"); var total = 0L
                zip.getInputStream(e).use { flux ->
                    val tampon = ByteArray(128 * 1024)
                    while (true) { val n = flux.read(tampon); if (n < 0) break; md.update(tampon, 0, n); total += n }
                }
                val hashApres = md.digest().joinToString("") { "%02x".format(it) }
                if (hashApres != hashAvant)
                    throw ApkErreur("export corrompu : « $nom » a changé pendant la création du zip")
                if (nom.endsWith("data.unity3d", true)) {
                    val entete = verifierUnityFS(File(racine, nom.substringAfter('/').ifEmpty { nom }), nom)
                    notes.append("🔎 $nom : $total octets · SHA-256 avant $hashAvant · après $hashApres ✅ identique · $entete\n")
                }
            }
        }
        progression("Export vérifié : ${hashes.size} fichiers, hashes identiques.")
        notes.append("Export zip vérifié : ${hashes.size} fichiers, binaires exacts (SHA-256).")
        return notes.toString()
    }

    /**
     * Rezip d'un dossier décompilé/extrait, aligné (zipalign natif) :
     * entrées stockées alignées 4 octets, .so alignés 4096, resources.arsc
     * stocké. Les anciennes signatures META-INF sont retirées.
     */
    fun rezipper(dossier: File, progression: (String) -> Unit = {}): ByteArray {
        val racine = dossier.canonicalFile
        val fichiers = mutableListOf<File>()
        racine.walkTopDown().forEach { if (it.isFile) fichiers += it.canonicalFile }
        val entrees = fichiers.map { it.relativeTo(racine).path.replace(File.separatorChar, '/') to it }
            .filter { (nom, _) ->
                !nom.startsWith("META-INF/") || !(nom.endsWith(".SF") || nom.endsWith(".RSA") ||
                    nom.endsWith(".DSA") || nom.endsWith(".EC") || nom == "META-INF/MANIFEST.MF")
            }
            .filter { (nom, _) -> nom.isNotBlank() && nom.split('/').none { it == ".." || it == "." } }
            .filter { (nom, _) -> !nom.endsWith("_decode.xml") && !nom.endsWith("_classes.txt") &&
                !nom.endsWith("_methodes.txt") && !nom.endsWith("_chaines.txt") && nom != "resources_chaines.txt" }
            .sortedBy { it.first }
        if (entrees.none { it.first == "AndroidManifest.xml" })
            throw ApkErreur("AndroidManifest.xml absent du dossier : compile impossible.")
        return zipAligne(entrees.map { (nom, f) -> nom to f.readBytes() }, progression)
    }

    fun zipAligne(entrees: List<Pair<String, ByteArray>>, progression: (String) -> Unit = {}): ByteArray {
        val sortie = ByteArrayOutputStream()
        data class Centrale(val nom: String, val crc: Long, val comp: Int, val brut: Int,
                            val methode: Int, val offset: Int)
        val centrales = mutableListOf<Centrale>()
        for ((nom, donnees) in entrees) {
            val stocke = nom == "resources.arsc" || nom.endsWith(".so") ||
                nom.endsWith(".png") || nom.endsWith(".jpg") || nom.endsWith(".webp") ||
                nom.endsWith(".mp3") || nom.endsWith(".mp4") || nom.endsWith(".ogg")
            val alignement = if (nom.endsWith(".so")) 4096 else 4
            val crc = CRC32().apply { update(donnees) }.value
            val compresse = if (stocke) donnees else {
                val baos = ByteArrayOutputStream()
                DeflaterOutputStream(baos, Deflater(Deflater.BEST_COMPRESSION, true)).use { it.write(donnees) }
                baos.toByteArray()
            }
            val methode = if (stocke) 0 else 8
            val nomBytes = nom.toByteArray(Charsets.UTF_8)
            val offset = sortie.size()
            // extra d'alignement : les données stockées commencent alignées
            var extra = ByteArray(0)
            if (stocke) {
                val debutDonnees = offset + 30 + nomBytes.size
                val pad = (alignement - debutDonnees % alignement) % alignement
                if (pad > 0) {
                    val total = if (pad < 4) pad + alignement else pad
                    extra = ByteArray(total)
                    // champ extra 0xd935 (alignement) + taille, reste en zéros
                    extra[0] = 0x35; extra[1] = 0xd9.toByte()
                    extra[2] = ((total - 4) and 255).toByte(); extra[3] = (((total - 4) shr 8) and 255).toByte()
                }
            }
            val entete = ByteBuffer.allocate(30).order(ByteOrder.LITTLE_ENDIAN)
            entete.putInt(0x04034b50); entete.putShort(20); entete.putShort(0x800) // UTF-8
            entete.putShort(methode.toShort()); entete.putShort(0); entete.putShort(0x21)
            entete.putInt(crc.toInt()); entete.putInt(compresse.size); entete.putInt(donnees.size)
            entete.putShort(nomBytes.size.toShort()); entete.putShort(extra.size.toShort())
            sortie.write(entete.array()); sortie.write(nomBytes); sortie.write(extra); sortie.write(compresse)
            centrales += Centrale(nom, crc, compresse.size, donnees.size, methode, offset)
            if (centrales.size % 200 == 0) progression("Zip : ${centrales.size} fichiers…")
        }
        val debutCentrale = sortie.size()
        for (c in centrales) {
            val nomBytes = c.nom.toByteArray(Charsets.UTF_8)
            val entete = ByteBuffer.allocate(46).order(ByteOrder.LITTLE_ENDIAN)
            entete.putInt(0x02014b50); entete.putShort(20); entete.putShort(20)
            entete.putShort(0x800); entete.putShort(c.methode.toShort())
            entete.putShort(0); entete.putShort(0x21)
            entete.putInt(c.crc.toInt()); entete.putInt(c.comp); entete.putInt(c.brut)
            entete.putShort(nomBytes.size.toShort()); entete.putShort(0); entete.putShort(0)
            entete.putShort(0); entete.putShort(0); entete.putInt(0); entete.putInt(c.offset)
            sortie.write(entete.array()); sortie.write(nomBytes)
        }
        val tailleCentrale = sortie.size() - debutCentrale
        val fin = ByteBuffer.allocate(22).order(ByteOrder.LITTLE_ENDIAN)
        fin.putInt(0x06054b50); fin.putShort(0); fin.putShort(0)
        fin.putShort(centrales.size.toShort()); fin.putShort(centrales.size.toShort())
        fin.putInt(tailleCentrale); fin.putInt(debutCentrale); fin.putShort(0)
        sortie.write(fin.array())
        return sortie.toByteArray()
    }

    // ── Patch Quest : certificat ColaNet intégré à l'APK du jeu ──
    // Sans apktool/aapt sur téléphone, on réutilise deux ressources fichier
    // existantes : un res/**/*.xml devient le networkSecurityConfig compilé,
    // une autre ressource fichier contient le PEM de la CA ColaNet. Le
    // manifest binaire pointe android:networkSecurityConfig dessus.
    private fun poolChaines(b: ByteArray, debut: Int): List<String> {
        if (debut + 28 > b.size || le16(b, debut) != 0x0001) return emptyList()
        val headerSize = le16(b, debut + 2)
        val nb = le32(b, debut + 8).toInt()
        val flags = le32(b, debut + 16).toInt()
        val stringsStart = le32(b, debut + 20).toInt()
        val utf8 = flags and 0x100 != 0
        val res = mutableListOf<String>()
        for (i in 0 until nb) {
            val off = debut + stringsStart + le32(b, debut + headerSize + i * 4).toInt()
            if (off < 0 || off >= b.size) { res += ""; continue }
            if (utf8) {
                var p = off
                fun longueur(): Int {
                    var v = b[p++].toInt() and 255
                    if (v and 0x80 != 0) v = ((v and 0x7f) shl 8) or (b[p++].toInt() and 255)
                    return v
                }
                longueur(); val n = longueur()
                res += String(b, p, minOf(n, b.size - p), Charsets.UTF_8)
            } else {
                var p = off; var n = le16(b, p); p += 2
                if (n and 0x8000 != 0) { n = ((n and 0x7fff) shl 16) or le16(b, p); p += 2 }
                res += String(b, p, minOf(n * 2, b.size - p), Charsets.UTF_16LE)
            }
        }
        return res
    }
    private fun poolUtf8(chaines: List<String>): ByteArray {
        fun longueur(v: Int, out: ByteArrayOutputStream) {
            if (v < 0x80) out.write(v) else { out.write(0x80 or (v shr 8)); out.write(v and 255) }
        }
        val donnees = ByteArrayOutputStream(); val offsets = mutableListOf<Int>()
        for (s in chaines) {
            offsets += donnees.size()
            val utf8 = s.toByteArray(Charsets.UTF_8)
            longueur(s.length, donnees); longueur(utf8.size, donnees)
            donnees.write(utf8); donnees.write(0)
        }
        while (donnees.size() % 4 != 0) donnees.write(0)
        val headerSize = 28; val stringsStart = headerSize + chaines.size * 4
        val total = stringsStart + donnees.size()
        val out = ByteArrayOutputStream()
        val h = ByteBuffer.allocate(headerSize).order(ByteOrder.LITTLE_ENDIAN)
        h.putShort(0x0001); h.putShort(headerSize.toShort()); h.putInt(total)
        h.putInt(chaines.size); h.putInt(0); h.putInt(0x100); h.putInt(stringsStart); h.putInt(0)
        out.write(h.array())
        offsets.forEach { out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(it).array()) }
        out.write(donnees.toByteArray()); return out.toByteArray()
    }
    private fun morceauxAxml(b: ByteArray): List<Triple<Int, Int, Int>> {
        val res = mutableListOf<Triple<Int, Int, Int>>(); var pos = 8
        while (pos + 8 <= b.size) {
            val type = le16(b, pos); val taille = le32(b, pos + 4).toInt()
            if (taille < 8 || pos + taille > b.size) break
            res += Triple(type, pos, taille); pos += taille
        }
        return res
    }
    private fun patcherManifestQuest(manifest: ByteArray, configId: Int): ByteArray {
        var b = manifest
        val uri = "http://schemas.android.com/apk/res/android"
        // Ajouter les chaînes manquantes au pool + resource map
        var morceaux = morceauxAxml(b)
        val poolMorceau = morceaux.firstOrNull { it.first == 0x0001 }
            ?: throw ApkErreur("AndroidManifest binaire illisible (string pool absent).")
        var chaines = poolChaines(b, poolMorceau.second).toMutableList()
        val ajouts = listOf(uri, "networkSecurityConfig").filter { it !in chaines }
        if (ajouts.isNotEmpty()) {
            val ancienNb = chaines.size; chaines.addAll(ajouts)
            val nouveauPool = poolUtf8(chaines)
            val avant = b.copyOfRange(0, poolMorceau.second)
            val apres = b.copyOfRange(poolMorceau.second + poolMorceau.third, b.size)
            b = avant + nouveauPool + apres
            // Resource map : une entrée par chaîne, id android pour l'attribut
            morceaux = morceauxAxml(b)
            val rm = morceaux.firstOrNull { it.first == 0x0180 }
            if (rm != null) {
                val nbEntrees = (rm.third - 8) / 4
                if (nbEntrees < chaines.size) {
                    val extra = ByteArrayOutputStream()
                    for (i in nbEntrees until chaines.size) {
                        val id = if (chaines[i] == "networkSecurityConfig") 0x01010527 else 0
                        extra.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(id).array())
                    }
                    val ajout = extra.toByteArray()
                    val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
                    bb.putInt(rm.second + 4, rm.third + ajout.size)
                    b = b.copyOfRange(0, rm.second + rm.third) + ajout +
                        b.copyOfRange(rm.second + rm.third, b.size)
                }
            }
            @Suppress("UNUSED_VARIABLE") val ignore = ancienNb
        }
        // S'assurer que l'id d'attribut est dans la resource map
        morceaux = morceauxAxml(b)
        val rm2 = morceaux.firstOrNull { it.first == 0x0180 }
        val idxAttr = chaines.indexOf("networkSecurityConfig")
        val idxUri = chaines.indexOf(uri)
        if (rm2 != null && (rm2.third - 8) / 4 > idxAttr) {
            ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(rm2.second + 8 + idxAttr * 4, 0x01010527)
        }
        // Trouver <application>
        morceaux = morceauxAxml(b)
        for ((type, debut, taille) in morceaux) {
            if (type != 0x0102) continue
            val nomIdx = le32(b, debut + 20).toInt()
            if (chaines.getOrNull(nomIdx) != "application") continue
            val attrStart = le16(b, debut + 24); val attrSize = le16(b, debut + 26)
            val attrCount = le16(b, debut + 28)
            val attrsDebut = debut + 16 + attrStart
            for (i in 0 until attrCount) {
                val a = attrsDebut + i * attrSize
                if (le32(b, a + 4).toInt() == idxAttr) {
                    val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
                    bb.putInt(a, idxUri); bb.putInt(a + 8, -1)
                    bb.putShort(a + 12, 8); bb.put(a + 14, 0.toByte()); bb.put(a + 15, 0x01.toByte())
                    bb.putInt(a + 16, configId)
                    return b
                }
            }
            // Insérer l'attribut à la fin de la liste
            val attr = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
            attr.putInt(idxUri); attr.putInt(idxAttr); attr.putInt(-1)
            attr.putShort(8); attr.put(0.toByte()); attr.put(0x01.toByte()); attr.putInt(configId)
            val insertion = attrsDebut + attrCount * attrSize
            val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
            bb.putInt(debut + 4, taille + 20)
            bb.putShort(debut + 28, (attrCount + 1).toShort())
            bb.putInt(4, b.size + 20)
            return b.copyOfRange(0, insertion) + attr.array() + b.copyOfRange(insertion, b.size)
        }
        throw ApkErreur("Balise <application> introuvable dans le manifest.")
    }
    private fun axmlNetworkConfig(certId: Int?): ByteArray {
        val chaines = mutableListOf<String>()
        fun idx(s: String): Int { val i = chaines.indexOf(s); if (i >= 0) return i; chaines += s; return chaines.size - 1 }
        data class Attr(val nom: String, val type: Int, val data: Int, val brut: String?)
        data class Elem(val nom: String, val attrs: List<Attr>, val enfants: List<Elem>)
        val certs = mutableListOf(
            Elem("certificates", listOf(Attr("src", 0x03, idx("system"), "system")), emptyList()),
            Elem("certificates", listOf(Attr("src", 0x03, idx("user"), "user")), emptyList()))
        if (certId != null) certs += Elem("certificates",
            listOf(Attr("src", 0x01, certId, null)), emptyList())
        val racine = Elem("network-security-config", emptyList(), listOf(
            Elem("base-config",
                listOf(Attr("cleartextTrafficPermitted", 0x12, -1, "true")),
                listOf(Elem("trust-anchors", emptyList(), certs)))))
        // Pré-enregistrer tous les noms
        fun enregistrer(e: Elem) { idx(e.nom); e.attrs.forEach { idx(it.nom); it.brut?.let { v -> idx(v) } }; e.enfants.forEach { enregistrer(it) } }
        enregistrer(racine)
        val corps = ByteArrayOutputStream()
        fun ecrire(e: Elem) {
            val debut = ByteBuffer.allocate(36).order(ByteOrder.LITTLE_ENDIAN)
            debut.putShort(0x0102); debut.putShort(36); debut.putInt(36 + e.attrs.size * 20)
            debut.putInt(0); debut.putInt(-1); debut.putInt(-1); debut.putInt(idx(e.nom))
            debut.putShort(20); debut.putShort(20); debut.putShort(e.attrs.size.toShort())
            debut.putShort(0); debut.putShort(0); debut.putShort(0)
            corps.write(debut.array())
            for (a in e.attrs) {
                val ab = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
                ab.putInt(-1); ab.putInt(idx(a.nom))
                ab.putInt(if (a.brut != null) idx(a.brut) else -1)
                ab.putShort(8); ab.put(0.toByte()); ab.put(a.type.toByte())
                ab.putInt(if (a.type == 0x03 && a.brut != null) idx(a.brut) else a.data)
                corps.write(ab.array())
            }
            e.enfants.forEach { ecrire(it) }
            val fin = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            fin.putShort(0x0103); fin.putShort(24); fin.putInt(24)
            fin.putInt(0); fin.putInt(-1); fin.putInt(-1); fin.putInt(idx(e.nom))
            corps.write(fin.array())
        }
        ecrire(racine)
        val pool = poolUtf8(chaines)
        val total = 8 + pool.size + corps.size()
        val out = ByteArrayOutputStream()
        val entete = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        entete.putShort(0x0003); entete.putShort(8); entete.putInt(total)
        out.write(entete.array())
        out.write(pool); out.write(corps.toByteArray())
        return out.toByteArray()
    }
    /** id ressource -> chemins fichier (toutes configurations) depuis resources.arsc */
    private fun ressourcesFichiers(arsc: ByteArray): Map<Int, List<String>> {
        val res = mutableMapOf<Int, MutableList<String>>()
        if (arsc.size < 12 || le16(arsc, 0) != 0x0002) return res
        val headerSize = le16(arsc, 2)
        val globales = poolChaines(arsc, headerSize)
        var pos = headerSize
        while (pos + 8 <= arsc.size) {
            val type = le16(arsc, pos); val taille = le32(arsc, pos + 4).toInt()
            if (taille < 8 || pos + taille > arsc.size) break
            if (type == 0x0200) {
                val pkgHeader = le16(arsc, pos + 2)
                val pkgId = le32(arsc, pos + 8).toInt()
                var p = pos + pkgHeader
                val finPkg = pos + taille
                while (p + 8 <= finPkg) {
                    val t = le16(arsc, p); val s = le32(arsc, p + 4).toInt()
                    if (s < 8 || p + s > finPkg) break
                    if (t == 0x0201) {
                        val th = le16(arsc, p + 2)
                        val typeId = arsc[p + 8].toInt() and 255
                        val nb = le32(arsc, p + 12).toInt()
                        val entriesStart = le32(arsc, p + 16).toInt()
                        for (i in 0 until nb) {
                            val offPos = p + th + i * 4
                            if (offPos + 4 > p + s) break
                            val off = le32(arsc, offPos).toInt()
                            if (off < 0) continue
                            val e = p + entriesStart + off
                            if (e + 16 > p + s) continue
                            val flags = le16(arsc, e + 2)
                            if (flags and 0x0001 != 0) continue
                            val vType = arsc[e + 11].toInt() and 255
                            val vData = le32(arsc, e + 12).toInt()
                            if (vType == 0x03) {
                                val chemin = globales.getOrNull(vData) ?: continue
                                if (chemin.startsWith("res/")) {
                                    val id = (pkgId shl 24) or (typeId shl 16) or i
                                    val liste = res.getOrPut(id) { mutableListOf() }
                                    if (chemin !in liste) liste += chemin
                                }
                            }
                        }
                    }
                    p += s
                }
            }
            pos += taille
        }
        return res
    }
    /**
     * Patch Quest sur un dossier extrait : networkSecurityConfig
     * (system + user + CA ColaNet intégrée) + manifest. Retourne les notes.
     */
    fun patcherQuestCertificat(dossier: File, pemCa: String): String {
        val manifest = File(dossier, "AndroidManifest.xml")
        val arsc = File(dossier, "resources.arsc")
        if (!manifest.isFile) throw ApkErreur("AndroidManifest.xml absent : patch impossible.")
        if (!arsc.isFile) throw ApkErreur("resources.arsc absent (APK split ?) : patch Quest impossible sur cet APK.")
        val ressources = ressourcesFichiers(arsc.readBytes())
            .filterValues { chemins -> chemins.any { File(dossier, it).isFile } }
        if (ressources.isEmpty()) throw ApkErreur("Aucune ressource fichier lisible dans resources.arsc : patch impossible.")
        fun scoreConfig(chemins: List<String>): Int {
            val p = chemins.first().lowercase()
            var s = when {
                "network_security" in p -> 0
                "res/xml/backup" in p -> 1
                "data_extraction" in p -> 2
                "file_paths" in p -> 3
                p.startsWith("res/xml") -> 4
                p.endsWith(".xml") -> 5
                else -> 100
            }
            if ("widget" in p || "shortcut" in p || "launcher" in p) s += 20
            return s
        }
        val config = ressources.entries.filter { scoreConfig(it.value) < 100 }
            .minByOrNull { scoreConfig(it.value) }
            ?: throw ApkErreur("Aucune ressource XML réutilisable pour le networkSecurityConfig : patch impossible sans apktool (PC).")
        fun scoreCert(chemins: List<String>): Int {
            val p = chemins.first().lowercase()
            var s = when {
                "/raw" in p -> 0
                p.startsWith("res/xml") -> 1
                p.endsWith(".png") || p.endsWith(".jpg") || p.endsWith(".webp") -> 2
                else -> 3
            }
            if ("launcher" in p || "ic_launcher" in p || "icon" in p) s += 20
            return s
        }
        val cert = ressources.entries.filter { it.key != config.key }
            .minByOrNull { scoreCert(it.value) }
        // Écrire config + certificat intégré (toutes configurations)
        val configBytes = axmlNetworkConfig(cert?.key)
        config.value.forEach { chemin ->
            val f = File(dossier, chemin); f.parentFile?.mkdirs(); f.writeBytes(configBytes)
        }
        cert?.value?.forEach { chemin ->
            val f = File(dossier, chemin); f.parentFile?.mkdirs()
            f.writeBytes(pemCa.toByteArray(Charsets.UTF_8))
        }
        manifest.writeBytes(patcherManifestQuest(manifest.readBytes(), config.key))
        return "Patch Quest : networkSecurityConfig → ${config.value.first()} " +
            "(system + user" + (if (cert != null) " + CA ColaNet intégrée dans ${cert.value.first()}" else ", CA intégrée impossible : user seulement") + ").\n" +
            "⚠ Ressources réutilisées : la fonction d'origine de ces fichiers peut être perdue.\n" +
            "⚠ Signature différente : désinstalle l'original avant d'installer le patché (données du jeu perdues).\n" +
            "⚠ Certificate pinning du jeu = toujours bloquant, même patché."
    }


    /** Empreinte SHA-256 courte d'un PEM CA (comparaison patch vs proxy). */
    fun empreintePem(pem: String): String {
        val b64 = pem.lines().filter { !it.startsWith("-----") }.joinToString("").trim()
        val der = try { java.util.Base64.getDecoder().decode(b64) } catch (e: Exception) { return "illisible" }
        return sha256(der).take(16)
    }

    /**
     * Diagnostic Patch Quest sur l'APK final signé : manifest, config,
     * CA intégrée vs CA du proxy de CET appareil, signature, Unity natif.
     */
    fun diagnostiquerPatchQuest(octets: ByteArray, pemCaProxy: String): String {
        val sb = StringBuilder()
        fun ligne(ok: Boolean?, texte: String) {
            sb.append(when (ok) { true -> "✅ "; false -> "❌ "; null -> "⚠️ " }).append(texte).append("\n")
        }
        val entrees = mutableMapOf<String, ByteArray>()
        var nbEntrees = 0
        try {
            ZipInputStream(ByteArrayInputStream(octets)).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    nbEntrees++
                    if (e.name == "AndroidManifest.xml" || e.name == "resources.arsc" ||
                        e.name.startsWith("res/")) entrees[e.name] = zip.readBytes()
                    e = zip.nextEntry
                }
            }
        } catch (ex: Exception) { return "❌ APK illisible : ${ex.javaClass.simpleName} ${ex.message ?: ""}" }
        ligne(true, "APK lisible : $nbEntrees entrées, ${octets.size / 1024} Ko")
        val infos = try { infos("patch.apk", octets) } catch (ex: Exception) { null }
        if (infos != null) {
            ligne(infos.packageName.isNotEmpty(), "Package : ${infos.packageName.ifEmpty { "?" }} ${infos.versionName} (code ${infos.versionCode})")
            ligne(infos.signeV2, "Signature v2 : ${if (infos.signeV2) "présente" else "ABSENTE (installation Quest refusée)"}")
        }
        val unity = entrees.keys.any { it.contains("libil2cpp") || it.endsWith("data.unity3d") } ||
            octets.let { false }
        // libil2cpp est dans lib/, non chargé ci-dessus : recherche brute bornée
        val unityBrut = String(octets, Charsets.ISO_8859_1).let {
            it.contains("libil2cpp.so") || it.contains("assets/bin/Data/data.unity3d") }
        if (unity || unityBrut) ligne(null,
            "Jeu Unity IL2CPP détecté : UnityWebRequest natif peut IGNORER networkSecurityConfig et la CA intégrée (TLS natif mbedTLS). Si le HTTPS reste chiffré malgré un patch ✅, c'est cette limite, pas le patch.")
        val manifest = entrees["AndroidManifest.xml"]
        if (manifest == null) { ligne(false, "AndroidManifest.xml absent"); return sb.toString().trim() }
        val morceaux = morceauxAxml(manifest)
        val pool = morceaux.firstOrNull { it.first == 0x0001 }
        if (pool == null) { ligne(false, "Manifest binaire illisible (pool absent)"); return sb.toString().trim() }
        val chaines = poolChaines(manifest, pool.second)
        var configId = -1; var appTrouvee = false
        for ((type, debut, _) in morceaux) {
            if (type != 0x0102) continue
            val nomIdx = le32(manifest, debut + 20).toInt()
            if (chaines.getOrNull(nomIdx) != "application") continue
            appTrouvee = true
            val attrStart = le16(manifest, debut + 24); val attrSize = le16(manifest, debut + 26)
            val attrCount = le16(manifest, debut + 28)
            val attrsDebut = debut + 16 + attrStart
            for (i in 0 until attrCount) {
                val a = attrsDebut + i * attrSize
                if (a + 20 > manifest.size) break
                if (chaines.getOrNull(le32(manifest, a + 4).toInt()) == "networkSecurityConfig") {
                    val typeVal = manifest[a + 15].toInt() and 255
                    configId = le32(manifest, a + 16).toInt()
                    ligne(typeVal == 0x01, "Manifest <application> android:networkSecurityConfig = @${"%08x".format(configId)} (type ${if (typeVal == 0x01) "référence OK" else "0x%02x INVALIDE".format(typeVal)})")
                }
            }
        }
        ligne(appTrouvee, "Balise <application> ${if (appTrouvee) "trouvée" else "INTROUVABLE"}")
        if (configId < 0) { ligne(false, "networkSecurityConfig ABSENT du manifest : APK non patchée"); return sb.toString().trim() }
        val arsc = entrees["resources.arsc"]
        if (arsc == null) { ligne(false, "resources.arsc absent"); return sb.toString().trim() }
        val ressources = ressourcesFichiers(arsc)
        val cheminsConfig = ressources[configId]
        ligne(cheminsConfig != null, "Ressource config @${"%08x".format(configId)} → ${cheminsConfig?.joinToString(", ") ?: "INTROUVABLE dans resources.arsc"}")
        val configBytes = cheminsConfig?.firstNotNullOfOrNull { entrees[it] }
        if (configBytes == null) { ligne(false, "Fichier config absent de l'APK"); return sb.toString().trim() }
        // Parser la config compilée
        val mConfig = morceauxAxml(configBytes)
        val poolConfig = mConfig.firstOrNull { it.first == 0x0001 }
        val chainesConfig = if (poolConfig != null) poolChaines(configBytes, poolConfig.second) else emptyList()
        var certId = -1; var system = false; var user = false; var racine = false
        for ((type, debut, _) in mConfig) {
            if (type != 0x0102) continue
            val nom = chainesConfig.getOrNull(le32(configBytes, debut + 20).toInt()) ?: continue
            if (nom == "network-security-config") racine = true
            if (nom != "certificates") continue
            val attrStart = le16(configBytes, debut + 24); val attrSize = le16(configBytes, debut + 26)
            val attrCount = le16(configBytes, debut + 28)
            val attrsDebut = debut + 16 + attrStart
            for (i in 0 until attrCount) {
                val a = attrsDebut + i * attrSize
                if (a + 20 > configBytes.size) break
                if (chainesConfig.getOrNull(le32(configBytes, a + 4).toInt()) != "src") continue
                val typeVal = configBytes[a + 15].toInt() and 255
                val data = le32(configBytes, a + 16).toInt()
                when {
                    typeVal == 0x03 && chainesConfig.getOrNull(data) == "system" -> system = true
                    typeVal == 0x03 && chainesConfig.getOrNull(data) == "user" -> user = true
                    typeVal == 0x01 -> certId = data
                }
            }
        }
        ligne(racine, "Config <network-security-config> ${if (racine) "valide" else "INVALIDE (racine absente)"}")
        ligne(system, "Trust anchor system : ${if (system) "oui" else "NON"}")
        ligne(user, "Trust anchor user : ${if (user) "oui" else "NON"}")
        if (certId < 0) { ligne(false, "CA ColaNet intégrée ABSENTE de la config"); return sb.toString().trim() }
        val cheminsCert = ressources[certId]
        ligne(cheminsCert != null, "Ressource CA @${"%08x".format(certId)} → ${cheminsCert?.joinToString(", ") ?: "INTROUVABLE"}")
        val certBytes = cheminsCert?.firstNotNullOfOrNull { entrees[it] }
        if (certBytes == null) { ligne(false, "Fichier CA absent de l'APK"); return sb.toString().trim() }
        val pemIntegre = String(certBytes, Charsets.UTF_8)
        val empIntegre = empreintePem(pemIntegre)
        val empProxy = empreintePem(pemCaProxy)
        ligne(pemIntegre.contains("BEGIN CERTIFICATE"), "CA intégrée : PEM ${if (pemIntegre.contains("BEGIN CERTIFICATE")) "présent" else "INVALIDE"} (${certBytes.size} octets)")
        ligne(empIntegre == empProxy,
            "Empreinte CA intégrée $empIntegre vs CA proxy de CET appareil $empProxy : " +
            if (empIntegre == empProxy) "IDENTIQUES ✅"
            else "DIFFÉRENTES ❌ → patche sur le MÊME appareil que celui qui lance le proxy (Quest), ou le jeu rejettera le certificat du proxy")
        ligne(null, "Rappel : désinstaller l'original avant d'installer le patché ; pinning du jeu = bloquant ; LANCER le proxy AVANT le jeu.")
        return sb.toString().trim()
    }

    /** Vérifie l'alignement des entrées stockées (check align). */
    fun verifierAlignement(octets: ByteArray): String {
        var pos = 0; var ok = 0; var ko = 0; val exemples = mutableListOf<String>()
        while (pos + 30 <= octets.size && le32(octets, pos) == 0x04034b50L) {
            val methode = le16(octets, pos + 8)
            val comp = le32(octets, pos + 18).toInt()
            val nomLen = le16(octets, pos + 26); val extraLen = le16(octets, pos + 28)
            val nom = String(octets, pos + 30, nomLen, Charsets.UTF_8)
            val debut = pos + 30 + nomLen + extraLen
            if (methode == 0) {
                val requis = if (nom.endsWith(".so")) 4096 else 4
                if (debut % requis == 0) ok++ else { ko++; if (exemples.size < 5) exemples += nom }
            }
            pos = debut + comp
        }
        return if (ko == 0) "✅ Alignement OK ($ok entrées stockées alignées)"
               else "⚠ $ko entrée(s) mal alignée(s) : ${exemples.joinToString(", ")}"
    }

    /**
     * Signature APK v2 native (RSA SHA-256), comme apksigner.
     * L'APK doit déjà être aligné ; le bloc de signature est inséré avant
     * le répertoire central.
     */
    fun signerV2(apkAligne: ByteArray, cle: PrivateKey, certificat: X509Certificate): ByteArray {
        // Trouver l'EOCD
        var eocd = -1
        for (i in apkAligne.size - 22 downTo maxOf(0, apkAligne.size - 22 - 65536)) {
            if (le32(apkAligne, i) == 0x06054b50L && i + 22 + le16(apkAligne, i + 20) == apkAligne.size) { eocd = i; break }
        }
        if (eocd < 0) throw ApkErreur("Répertoire central ZIP introuvable.")
        val debutCentrale = le32(apkAligne, eocd + 16).toInt()
        val section1 = apkAligne.copyOfRange(0, debutCentrale)
        val section3 = apkAligne.copyOfRange(debutCentrale, eocd)
        val eocdModifie = apkAligne.copyOfRange(eocd, apkAligne.size)
        // L'offset du répertoire central dans l'EOCD signé = début du bloc
        ByteBuffer.wrap(eocdModifie).order(ByteOrder.LITTLE_ENDIAN).putInt(16, debutCentrale)
        val contenu = section1 + section3 + eocdModifie
        // Digest par morceaux de 1 Mo (schéma v2)
        val md = MessageDigest.getInstance("SHA-256")
        val morceaux = mutableListOf<ByteArray>()
        var pos = 0
        while (pos < contenu.size) {
            val fin = minOf(pos + 1024 * 1024, contenu.size)
            val m = MessageDigest.getInstance("SHA-256")
            m.update(0xa5.toByte())
            m.update(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(fin - pos).array())
            m.update(contenu, pos, fin - pos)
            morceaux += m.digest(); pos = fin
        }
        md.update(0x5a.toByte())
        md.update(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(morceaux.size).array())
        morceaux.forEach { md.update(it) }
        val digestContenu = md.digest()

        fun prefixe(donnees: ByteArray): ByteArray =
            ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(donnees.size).array() + donnees
        fun sequence(elements: List<ByteArray>): ByteArray =
            prefixe(elements.fold(ByteArray(0)) { acc, e -> acc + prefixe(e) })
        val algoRsaSha256 = 0x0103
        val digests = sequence(listOf(
            ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(algoRsaSha256).array() + prefixe(digestContenu)))
        val certificats = sequence(listOf(certificat.encoded))
        val attributs = prefixe(ByteArray(0))
        val donneesSignees = digests + certificats + attributs
        val signature = java.security.Signature.getInstance("SHA256withRSA").apply {
            initSign(cle); update(donneesSignees)
        }.sign()
        val signatures = sequence(listOf(
            ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(algoRsaSha256).array() + prefixe(signature)))
        val clePublique = certificat.publicKey.encoded
        val signataire = prefixe(donneesSignees) + signatures + prefixe(clePublique)
        val signataires = sequence(listOf(signataire))
        // Bloc : taille + (taille paire + id + valeur) + taille + magic
        val paire = ByteBuffer.allocate(8 + 4).order(ByteOrder.LITTLE_ENDIAN)
            .putLong((4 + signataires.size).toLong()).putInt(0x7109871a).array() + signataires
        val tailleBloc = (paire.size + 8 + 16).toLong() // hors premier champ taille
        val bloc = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(tailleBloc).array() +
            paire +
            ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(tailleBloc).array() +
            "APK Sig Block 42".toByteArray(Charsets.US_ASCII)
        val resultat = ByteArrayOutputStream()
        resultat.write(section1); resultat.write(bloc); resultat.write(section3)
        val nouvelEocd = apkAligne.copyOfRange(eocd, apkAligne.size)
        ByteBuffer.wrap(nouvelEocd).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(16, debutCentrale + bloc.size)
        resultat.write(nouvelEocd)
        return resultat.toByteArray()
    }
}

/** Décodeur AndroidManifest.xml binaire (AXML) + chaînes resources.arsc. */
object Axml {
    private fun le16(b: ByteArray, o: Int) = (b[o].toInt() and 255) or ((b[o + 1].toInt() and 255) shl 8)
    private fun le32(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 255) or ((b[o + 1].toInt() and 255) shl 8) or
        ((b[o + 2].toInt() and 255) shl 16) or ((b[o + 3].toInt() and 255) shl 24)

    private fun poolChaines(b: ByteArray, debut: Int): List<String> {
        // ResStringPool_header : type(2) headerSize(2) size(4) stringCount(4)
        // styleCount(4) flags(4) stringsStart(4) stylesStart(4)
        val nb = le32(b, debut + 8)
        val flags = le32(b, debut + 16)
        val utf8 = flags and 0x100 != 0
        val debutChaines = debut + le32(b, debut + 20)
        val resultat = ArrayList<String>(nb)
        for (i in 0 until nb) {
            val off = debutChaines + le32(b, debut + 28 + i * 4)
            try {
                if (utf8) {
                    var p = off
                    // longueur UTF-16 puis longueur UTF-8, encodées 1-2 octets
                    fun longueur(): Int {
                        var v = b[p].toInt() and 255; p++
                        if (v and 0x80 != 0) { v = ((v and 0x7f) shl 8) or (b[p].toInt() and 255); p++ }
                        return v
                    }
                    longueur(); val len = longueur()
                    resultat += String(b, p, len, Charsets.UTF_8)
                } else {
                    var p = off
                    var len = le16(b, p); p += 2
                    if (len and 0x8000 != 0) { len = ((len and 0x7fff) shl 16) or le16(b, p); p += 2 }
                    resultat += String(b, p, len * 2, Charsets.UTF_16LE)
                }
            } catch (e: Exception) { resultat += "" }
        }
        return resultat
    }

    fun chainesArsc(b: ByteArray): List<String> {
        val toutes = mutableListOf<String>()
        var pos = 0
        while (pos + 8 <= b.size) {
            val type = le16(b, pos); val taille = le32(b, pos + 4)
            if (taille < 8 || pos + taille > b.size + 8) break
            if (type == 0x0001) { // RES_STRING_POOL_TYPE
                try { toutes += poolChaines(b, pos).filter { it.isNotBlank() } } catch (e: Exception) { }
            }
            // Descendre dans les chunks conteneurs (table/package/type)
            if (type == 0x0002 || type == 0x0200 || type == 0x0201 || type == 0x0202) {
                val headerSize = le16(b, pos + 2)
                var enfant = pos + headerSize
                val fin = minOf(pos + taille, b.size)
                while (enfant + 8 <= fin) {
                    val t2 = le16(b, enfant); val s2 = le32(b, enfant + 4)
                    if (s2 < 8) break
                    if (t2 == 0x0001) {
                        try { toutes += poolChaines(b, enfant).filter { it.isNotBlank() } } catch (e: Exception) { }
                    }
                    enfant += s2
                }
            }
            pos += taille
        }
        return toutes.distinct()
    }

    private data class Morceau(val type: Int, val debut: Int, val taille: Int, val headerSize: Int)

    private fun morceaux(b: ByteArray): List<Morceau> {
        val liste = mutableListOf<Morceau>()
        var pos = le16(b, 2) // headerSize du fichier
        while (pos + 8 <= b.size) {
            val type = le16(b, pos); val hs = le16(b, pos + 2); val taille = le32(b, pos + 4)
            if (taille < 8) break
            liste += Morceau(type, pos, taille, hs)
            pos += taille
        }
        return liste
    }

    fun attributsRacine(b: ByteArray): Map<String, String> {
        val xml = decoder(b)
        val premiere = Regex("""<manifest([^>]*)>""").find(xml)?.groupValues?.get(1) ?: return emptyMap()
        return Regex("""([\w:]+)="([^"]*)"""").findAll(premiere)
            .associate { it.groupValues[1].substringAfter(':') to it.groupValues[2] }
    }

    fun decoder(b: ByteArray): String {
        if (b.size < 8 || le16(b, 0) != 0x0003) throw ApkErreur("pas un XML binaire Android")
        val chunks = morceaux(b)
        val pool = chunks.firstOrNull { it.type == 0x0001 }?.let { poolChaines(b, it.debut) }
            ?: throw ApkErreur("pool de chaînes absent")
        fun chaine(idx: Int) = if (idx in pool.indices) pool[idx] else ""
        val sb = StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")
        var profondeur = 0
        for (c in chunks) {
            when (c.type) {
                0x0100 -> { // start namespace
                    val prefixe = chaine(le32(b, c.debut + 16))
                    val uri = chaine(le32(b, c.debut + 20))
                    sb.append("<!-- xmlns:$prefixe=\"$uri\" -->\n")
                }
                0x0102 -> { // start element
                    val nom = chaine(le32(b, c.debut + 20))
                    val debutAttr = c.debut + 16 + le16(b, c.debut + 24)
                    val tailleAttr = le16(b, c.debut + 26)
                    val nbAttr = le16(b, c.debut + 28)
                    sb.append("  ".repeat(profondeur)).append("<").append(nom)
                    for (i in 0 until nbAttr) {
                        val a = debutAttr + i * tailleAttr
                        val ns = le32(b, a); val attrNom = chaine(le32(b, a + 4))
                        val brut = le32(b, a + 8)
                        val typeVal = b[a + 15].toInt() and 255
                        val donnee = le32(b, a + 16)
                        val valeur = when {
                            brut != -1 -> chaine(brut)
                            typeVal == 0x03 -> chaine(donnee)
                            typeVal == 0x12 -> if (donnee != 0) "true" else "false"
                            typeVal == 0x10 -> donnee.toString()
                            typeVal == 0x11 -> "0x" + donnee.toString(16)
                            typeVal == 0x01 -> "@" + donnee.toString(16)
                            typeVal == 0x02 -> "?" + donnee.toString(16)
                            typeVal == 0x04 -> Float.fromBits(donnee).toString()
                            else -> donnee.toString()
                        }
                        val prefixe = if (ns != -1) {
                            val uri = chaine(ns)
                            if (uri.contains("android")) "android:" else ""
                        } else ""
                        sb.append(" ").append(prefixe).append(attrNom).append("=\"")
                            .append(valeur.replace("&", "&amp;").replace("\"", "&quot;")).append("\"")
                    }
                    sb.append(">\n"); profondeur++
                }
                0x0103 -> { // end element
                    profondeur = maxOf(0, profondeur - 1)
                    val nom = chaine(le32(b, c.debut + 20))
                    sb.append("  ".repeat(profondeur)).append("</").append(nom).append(">\n")
                }
                0x0104 -> { // text
                    val texte = chaine(le32(b, c.debut + 16))
                    if (texte.isNotBlank())
                        sb.append("  ".repeat(profondeur)).append(texte).append("\n")
                }
            }
        }
        return sb.toString()
    }
}

/** Analyse DEX native : classes, méthodes, chaînes (pas de smali complet). */
object Dex {
    data class Analyse(val classes: List<String>, val methodes: List<String>, val chaines: List<String>)
    private fun le16(b: ByteArray, o: Int) = (b[o].toInt() and 255) or ((b[o + 1].toInt() and 255) shl 8)
    private fun le32(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 255) or ((b[o + 1].toInt() and 255) shl 8) or
        ((b[o + 2].toInt() and 255) shl 16) or ((b[o + 3].toInt() and 255) shl 24)

    fun analyser(b: ByteArray): Analyse {
        if (b.size < 112 || String(b, 0, 3, Charsets.US_ASCII) != "dex")
            throw ApkErreur("pas un fichier DEX")
        val nbChaines = le32(b, 56); val offChaines = le32(b, 60)
        val nbTypes = le32(b, 64); val offTypes = le32(b, 68)
        val nbMethodes = le32(b, 88); val offMethodes = le32(b, 92)
        val nbClasses = le32(b, 96); val offClasses = le32(b, 100)
        fun chaineDex(index: Int): String {
            if (index !in 0 until nbChaines) return ""
            var p = le32(b, offChaines + index * 4)
            // uleb128 longueur
            var shift = 0; var len = 0
            while (true) {
                val octet = b[p].toInt() and 255; p++
                len = len or ((octet and 0x7f) shl shift); shift += 7
                if (octet and 0x80 == 0) break
            }
            // MUTF-8 : décodage approché UTF-8 jusqu'au zéro
            var fin = p
            while (fin < b.size && b[fin].toInt() != 0) fin++
            return try { String(b, p, fin - p, Charsets.UTF_8) } catch (e: Exception) { "" }
        }
        fun typeNom(index: Int): String {
            if (index !in 0 until nbTypes) return "?"
            return chaineDex(le32(b, offTypes + index * 4))
        }
        val chaines = (0 until minOf(nbChaines, 200000)).map { chaineDex(it) }.filter { it.isNotEmpty() }
        val classes = mutableListOf<String>()
        for (i in 0 until nbClasses) {
            val o = offClasses + i * 32
            if (o + 32 > b.size) break
            classes += typeNom(le32(b, o))
        }
        val methodes = mutableListOf<String>()
        for (i in 0 until minOf(nbMethodes, 200000)) {
            val o = offMethodes + i * 8
            if (o + 8 > b.size) break
            val classe = typeNom(le16(b, o))
            val nom = chaineDex(le32(b, o + 4))
            methodes += "$classe->$nom"
        }
        return Analyse(classes.sorted(), methodes.sorted(), chaines)
    }
}
