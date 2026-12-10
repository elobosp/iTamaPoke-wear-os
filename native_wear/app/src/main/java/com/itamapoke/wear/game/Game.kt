// Owns the core's lifecycle: load before the first tick, tick per frame,
// save every few seconds and whenever the app goes away.
package com.itamapoke.wear.game

/** What Game needs from the native core (NativeCore on the device). */
interface PetCore {
    fun seed(seed: Int)
    fun importState(data: ByteArray)
    fun exportState(): ByteArray
    fun tick(nowMs: Int)

    /** The core stayed alive without ticks for a while; see tp_resume. */
    fun resume(nowMs: Int)
}

private const val AUTOSAVE_MS = 15_000L

/** A gap between ticks this long is time away, not play: screen off, app in
 *  the background. Shorter ones the core replays as ordinary minutes; its
 *  offline rules ignore anything under two. */
private const val ABSENCE_MS = 120_000L

class Game(
    private val store: SaveStore,
    private val core: PetCore,
    private val newSeed: () -> Int = { System.nanoTime().toInt() },
) {
    private var started = false
    private var lastSaveMs = 0L
    private var lastSeenMs = 0L

    /** Call once the clock is known; later calls do nothing. True if there
     *  was no save to load. */
    fun start(nowMs: Long): Boolean {
        if (started) return false
        core.seed(newSeed())
        // The core reads the store on its first tick, so import goes first.
        // It ignores malformed data, which leaves a fresh game.
        val saved = store.read()
        saved?.let { core.importState(it) }
        // Android may keep the process, and with it the core, across
        // activities; a core that has not started yet ignores this.
        core.resume(nowMs.toInt())
        core.tick(nowMs.toInt())
        lastSeenMs = nowMs
        lastSaveMs = nowMs
        started = true
        return saved == null
    }

    /** [frozen]: a decision dialog is open, so time must not pass for the pet. */
    fun frame(nowMs: Long, frozen: Boolean = false) {
        if (!started || frozen) return
        catchUp(nowMs)
        core.tick(nowMs.toInt())
        if (nowMs - lastSaveMs >= AUTOSAVE_MS) {
            lastSaveMs = nowMs
            saveNow(nowMs)
        }
    }

    fun pause(nowMs: Long) = saveNow(nowMs)

    fun saveNow(nowMs: Long) {
        // Before start() the core holds defaults, which must never replace a
        // save that has not been loaded yet.
        if (!started) return
        // Exporting stamps the state as current, so time away goes in first.
        catchUp(nowMs)
        store.write(core.exportState())
    }

    private fun catchUp(nowMs: Long) {
        if (nowMs - lastSeenMs >= ABSENCE_MS) core.resume(nowMs.toInt())
        lastSeenMs = nowMs
    }
}
