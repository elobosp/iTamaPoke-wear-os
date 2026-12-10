// The player's mons/ files, fetched from their public sources straight onto
// the watch. Nothing of it ships with the app. Only what is missing is
// fetched, and a file appears only once it is whole.
package com.itamapoke.wear.download

import com.itamapoke.wear.dex.Thumbs
import com.itamapoke.wear.dex.parseEntries
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONObject

const val SPECIES = 386

private const val SPRITES = "https://raw.githubusercontent.com/PMDCollab/SpriteCollab/master/sprite"
private const val CRIES = "https://raw.githubusercontent.com/PokeAPI/cries/main/cries/pokemon/latest"
private const val TEXTS = "https://pokeapi.co/api/v2/pokemon-species"
private val LANGUAGES = listOf("es", "en", "fr", "de", "it", "ko")
private val CRY_KINDS = listOf("m4a", "mp3", "wav", "ogg")
private const val WORKERS = 4
private const val GIVE_UP = 20     // failures in a row: the network is gone
private const val SAVE_EVERY = 25  // species between writes of the texts

private const val TRIES = 5      // failed runs before saying so

private const val ENOUGH = 50    // percent of battery to work unplugged

fun powered(charging: Boolean, level: Int): Boolean = charging || level >= ENOUGH

enum class Verdict { Done, Wait, Again, GiveUp }

/** What a run that ended leaves to do. Losing the power or the network
 *  [blocked] it; that is not one of its [failures]. */
fun verdict(complete: Boolean, blocked: Boolean, failures: Int): Verdict = when {
    complete -> Verdict.Done
    blocked -> Verdict.Wait
    failures < TRIES -> Verdict.Again
    else -> Verdict.GiveUp
}

private fun number(dex: Int) = "%03d".format(Locale.ROOT, dex)

/** [fetch] answers null for what does not exist and throws on trouble. */
class Content(
    private val dir: File,
    private val count: Int,
    private val fetch: (String) -> ByteArray?,
    private val decode: (ByteArray) -> Pixels?,
) {
    private val entries = LANGUAGES.associateWith { sortedMapOf<Int, String>() }
    private var unsaved = 0

    /** True once nothing is left to fetch. */
    fun run(cancelled: () -> Boolean = { false }, progress: (done: Int, total: Int) -> Unit): Boolean {
        dir.mkdirs()
        for ((language, known) in entries) {
            val file = textFile(language)
            if (file.isFile) known.putAll(parseEntries(file.readText()))
        }
        val jobs = (1..count).flatMap { dex ->
            listOf({ sprite(dex, false) }, { sprite(dex, true) }, { cry(dex) }, { text(dex) })
        }
        val total = jobs.size + 1  // and the thumbnails
        val done = AtomicInteger()
        val failures = AtomicInteger()
        val inARow = AtomicInteger()
        val pool = Executors.newFixedThreadPool(WORKERS)
        for (job in jobs) {
            pool.execute {
                if (cancelled() || inARow.get() >= GIVE_UP) {
                    failures.incrementAndGet()
                    return@execute
                }
                runCatching { job() }
                    .onSuccess { inARow.set(0) }
                    .onFailure { failures.incrementAndGet(); inARow.incrementAndGet() }
                progress(done.incrementAndGet(), total)
            }
        }
        pool.shutdown()
        pool.awaitTermination(1, TimeUnit.DAYS)
        saveTexts()
        if (cancelled()) return false
        thumbs()
        progress(done.incrementAndGet(), total)
        return failures.get() == 0
    }

    private fun sprite(dex: Int, shiny: Boolean) {
        val name = (if (shiny) "ps" else "p") + number(dex) + ".bin"
        if (File(dir, name).isFile) return
        val folder = "$SPRITES/%04d".format(Locale.ROOT, dex) + if (shiny) "/0000/0001" else ""
        val anims = fetch("$folder/AnimData.xml") ?: return  // no such sheet
        val bytes = packSprite(parseAnims(anims)) { sheet ->
            fetch("$folder/$sheet-Anim.png")?.let {
                decode(it) ?: throw IOException("unreadable sheet")
            }
        } ?: return
        write(name, bytes)
    }

    private fun cry(dex: Int) {
        val base = "psnd" + number(dex)
        if (CRY_KINDS.any { File(dir, "$base.$it").isFile }) return
        fetch("$CRIES/$dex.ogg")?.let { write("$base.ogg", it) }
    }

    private fun text(dex: Int) {
        if (synchronized(entries) { entries.values.all { dex in it } }) return
        val json = fetch("$TEXTS/$dex/") ?: return
        val texts = flavourTexts(String(json, Charsets.UTF_8))
        synchronized(entries) {
            for ((language, known) in entries) texts[language]?.let { known.putIfAbsent(dex, it) }
            if (++unsaved >= SAVE_EVERY) saveTexts()
        }
    }

    /** The newest text in each language, on one line of plain punctuation. */
    private fun flavourTexts(json: String): Map<String, String> {
        val all = JSONObject(json).getJSONArray("flavor_text_entries")
        val texts = HashMap<String, String>()
        for (i in 0 until all.length()) {  // oldest first
            val entry = all.getJSONObject(i)
            texts[entry.getJSONObject("language").getString("name")] = entry.getString("flavor_text")
        }
        return texts.mapValues { (_, raw) -> plain(raw) }
    }

    private fun plain(raw: String) = raw
        .replace("­\n", "").replace("­", "")
        .replace(Regex("[\\s\\u000c]+"), " ").trim()
        .replace('’', '\'').replace('‘', '\'')
        .replace('“', '"').replace('”', '"')
        .replace('–', '-').replace('—', '-')

    private fun textFile(language: String) = File(dir, "dex_entries_$language.txt")

    private fun saveTexts() = synchronized(entries) {
        if (unsaved == 0) return@synchronized
        for ((language, known) in entries) {
            val lines = known.entries.joinToString("") { "${it.key}|${it.value}\n" }
            write(textFile(language).name, lines.toByteArray(Charsets.UTF_8))
        }
        unsaved = 0
    }

    /** Rebuilt only when a sprite on disk has no thumbnail. */
    private fun thumbs() {
        val file = File(dir, "thumbs.bin")
        val atlas = file.takeIf(File::isFile)?.let { Thumbs.parse(it.readBytes()) }
        fun sprite(dex: Int) = File(dir, "p${number(dex)}.bin").takeIf(File::isFile)
        val complete = atlas != null &&
            (1..count).all { sprite(it) == null || atlas.thumb(it, false) != null }
        if (complete) return
        write(file.name, buildThumbs(count) { sprite(it)?.readBytes() })
    }

    private fun write(name: String, bytes: ByteArray) {
        val part = File(dir, "$name.part")
        part.writeBytes(bytes)
        Files.move(part.toPath(), File(dir, name).toPath(), REPLACE_EXISTING)
    }
}
