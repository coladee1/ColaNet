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
