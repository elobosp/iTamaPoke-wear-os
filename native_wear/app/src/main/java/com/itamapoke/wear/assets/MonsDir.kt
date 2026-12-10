// The player's own mons/ files, pushed into the app's external files dir.
package com.itamapoke.wear.assets

import com.itamapoke.wear.dex.Thumbs
import com.itamapoke.wear.dex.parseEntries
import java.io.File

/** Where new files belong: beside the ones pushed straight into [root], or
 *  else in mons/. A new mons/ next to the former would hide them. */
fun monsWriteDir(root: File): File {
    val mons = File(root, "mons")
    val pushedIntoRoot = !mons.isDirectory && root.list()?.any {
        it.endsWith(".bin") || it.startsWith("psnd") || it.startsWith("dex_entries")
    } == true
    return if (pushedIntoRoot) root else mons.apply { mkdirs() }
}

class MonsDir(private val root: File, private val cacheSize: Int = 24) {
    // Access order, so the least recently drawn species goes first. A null
    // value remembers a miss: this is called every frame.
    private val cache = object : LinkedHashMap<String, Tpk2Sprite?>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Tpk2Sprite?>) =
            size > cacheSize
    }

    private val dir: File
        get() = File(root, "mons").let { if (it.isDirectory) it else root }

    fun sprite(dex: Int, shiny: Boolean): Tpk2Sprite? {
        val normal = "p%03d.bin".format(java.util.Locale.ROOT, dex)
        return (if (shiny) load("ps%03d.bin".format(java.util.Locale.ROOT, dex)) else null)
            ?: load(normal)
    }

    private var thumbsRead = false
    private var thumbs: Thumbs? = null
    private val texts = HashMap<String, Map<Int, String>>()

    /** The Pokedex thumbnail atlas, if the player pushed one. */
    fun thumbs(): Thumbs? {
        if (!thumbsRead) {
            thumbsRead = true
            thumbs = runCatching { Thumbs.parse(File(dir, "thumbs.bin").readBytes()) }.getOrNull()
        }
        return thumbs
    }

    /** The entry for [dex] in [language], or in English where that is missing. */
    fun entry(dex: Int, language: String): String? =
        entries(language)[dex] ?: entries("en")[dex]

    fun cry(dex: Int): File? {
        val base = "psnd%03d".format(java.util.Locale.ROOT, dex)
        return listOf("m4a", "mp3", "wav", "ogg").map { File(dir, "$base.$it") }
            .firstOrNull { it.isFile }
    }

    private fun entries(language: String) = texts.getOrPut(language) {
        runCatching { parseEntries(File(dir, "dex_entries_$language.txt").readText()) }
            .getOrDefault(emptyMap())
    }

    /** False until the player has pushed at least one sprite. */
    fun hasAny(): Boolean =
        dir.list()?.any { it.startsWith("p") && it.endsWith(".bin") } == true

    /** Forget everything, misses included: files may have been pushed since. */
    fun clearCache() {
        cache.clear()
        texts.clear()
        thumbs = null
        thumbsRead = false
    }

    private fun load(name: String): Tpk2Sprite? {
        if (cache.containsKey(name)) return cache[name]
        val file = File(dir, name)
        val sprite = runCatching { Tpk2.parse(file.readBytes()) }.getOrNull()
        cache[name] = sprite
        return sprite
    }
}
