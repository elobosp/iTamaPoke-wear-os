// The player's own mons/ files, pushed into the app's external files dir.
package com.itamapoke.wear.assets

import java.io.File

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

    /** False until the player has pushed at least one sprite. */
    fun hasAny(): Boolean =
        dir.list()?.any { it.startsWith("p") && it.endsWith(".bin") } == true

    /** Forget everything, misses included: files may have been pushed since. */
    fun clearCache() = cache.clear()

    private fun load(name: String): Tpk2Sprite? {
        if (cache.containsKey(name)) return cache[name]
        val file = File(dir, name)
        val sprite = runCatching { Tpk2.parse(file.readBytes()) }.getOrNull()
        cache[name] = sprite
        return sprite
    }
}
