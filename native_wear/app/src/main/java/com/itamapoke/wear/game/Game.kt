// Owns the core's lifecycle: load before the first tick, tick per frame,
// save every few seconds and whenever the app goes away.
package com.itamapoke.wear.game

/** What Game needs from the native core (NativeCore on the device). */
interface PetCore {
    fun seed(seed: Int)
    fun importState(data: ByteArray)
    fun exportState(): ByteArray
    fun tick(nowMs: Int)
}

private const val AUTOSAVE_MS = 15_000L

class Game(
    private val store: SaveStore,
    private val core: PetCore,
    private val newSeed: () -> Int = { System.nanoTime().toInt() },
) {
    private var started = false
    private var lastSaveMs = 0L

    /** Call once the clock is known; later calls do nothing. True if there
     *  was no save to load. */
    fun start(nowMs: Long): Boolean {
        if (started) return false
        core.seed(newSeed())
        // The core reads the store on its first tick, so import goes first.
        // It ignores malformed data, which leaves a fresh game.
        val saved = store.read()
        saved?.let { core.importState(it) }
        core.tick(nowMs.toInt())
        lastSaveMs = nowMs
        started = true
        return saved == null
    }

    /** [frozen]: a decision dialog is open, so time must not pass for the pet. */
    fun frame(nowMs: Long, frozen: Boolean = false) {
        if (!started || frozen) return
        core.tick(nowMs.toInt())
        if (nowMs - lastSaveMs >= AUTOSAVE_MS) {
            lastSaveMs = nowMs
            saveNow()
        }
    }

    fun pause() = saveNow()

    fun saveNow() {
        // Before start() the core holds defaults, which must never replace a
        // save that has not been loaded yet.
        if (!started) return
        store.write(core.exportState())
    }
}
