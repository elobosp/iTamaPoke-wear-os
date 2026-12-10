// Chip-tune effects, a port of web/audio.js (itself of the firmware's
// audio.cpp): note tables, four waveforms, 16 kHz, anti-click envelope. The
// table is generated from audio.js; SynthTest compares the samples.
package com.itamapoke.wear.audio

import kotlin.math.roundToInt

private const val SQUARE = 0
private const val TRIANGLE = 1
private const val SOFTWAVE = 2
private const val NOISE = 3

private class Note(val f: Int, val ms: Int, val slide: Int, val vol: Int, val wave: Int)

private fun SQ(f: Int, ms: Int, v: Int) = Note(f, ms, 0, v, SQUARE)
private fun TRI(f: Int, ms: Int, v: Int) = Note(f, ms, 0, v, TRIANGLE)
private fun SOFT(f: Int, ms: Int, v: Int) = Note(f, ms, 0, v, SOFTWAVE)
private fun NS(ms: Int, v: Int) = Note(0, ms, 0, v, NOISE)
private fun SL(f: Int, ms: Int, to: Int, v: Int, w: Int) = Note(f, ms, to - f, v, w)
private fun SIL(ms: Int) = Note(0, ms, 0, 0, SQUARE)

private val EFFECTS = listOf(
    listOf(SQ(1175, 52, 88)), // 0 tap
    listOf(SOFT(523, 42, 64), SIL(12), SOFT(659, 50, 70)), // 1 eat
    listOf(SL(760, 65, 1080, 92, TRIANGLE), SQ(1397, 55, 86)), // 2 play
    listOf(SOFT(1047, 70, 56), SIL(18), SOFT(1319, 105, 68)), // 3 heart
    listOf(TRI(523, 70, 60), TRI(659, 70, 64), TRI(784, 95, 68), SL(880, 190, 1320, 72, TRIANGLE)), // 4 hatch
    listOf(SL(392, 100, 560, 58, TRIANGLE), SL(523, 100, 740, 62, TRIANGLE), SL(659, 110, 960, 66, TRIANGLE), SL(880, 210, 1480, 76, SOFTWAVE)), // 5 evolve
    listOf(TRI(784, 60, 66), SIL(22), TRI(1047, 68, 72), SIL(20), SL(1175, 210, 1568, 78, TRIANGLE)), // 6 medal
    listOf(SL(330, 120, 230, 70, SQUARE), SL(220, 150, 160, 64, SQUARE)), // 7 deny
    listOf(SOFT(784, 130, 58), SOFT(659, 140, 55), SL(523, 260, 392, 54, SOFTWAVE)), // 8 bye
    listOf(TRI(784, 65, 64), TRI(1047, 80, 70), SOFT(1319, 130, 70)), // 9 level
    listOf(TRI(659, 58, 66), TRI(784, 58, 68), TRI(988, 80, 72), SL(1175, 170, 1568, 76, TRIANGLE)), // 10 battleWin
    listOf(SL(392, 140, 330, 66, SOFTWAVE), SL(330, 140, 247, 62, SOFTWAVE), SOFT(196, 220, 56)), // 11 battleLoss
    listOf(TRI(784, 55, 68), TRI(988, 65, 72), SL(1175, 180, 1568, 78, TRIANGLE)), // 12 catchOK
    listOf(NS(55, 50), SL(523, 80, 392, 64, SQUARE), SIL(16), SL(392, 180, 247, 62, SOFTWAVE)), // 13 catchFail
    listOf(TRI(1175, 50, 68), SIL(22), TRI(1568, 70, 74), SOFT(1760, 95, 68)), // 14 dailyGoal
    listOf(NS(35, 36), TRI(1568, 42, 56), TRI(1976, 62, 60), SIL(18), TRI(1760, 56, 54)), // 15 eventSparkle
    listOf(SL(523, 125, 392, 48, SOFTWAVE), SOFT(330, 170, 42)), // 16 rest
    listOf(SL(784, 75, 1175, 62, TRIANGLE), SIL(16), SQ(1568, 70, 74), NS(40, 42)), // 17 counter
    listOf(TRI(988, 56, 84), SQ(1319, 62, 90)), // 18 menu
    listOf(TRI(659, 58, 72), TRI(880, 64, 78), SQ(1175, 74, 82)), // 19 gameStart
    listOf(SL(820, 42, 520, 72, SQUARE)), // 20 ballBounce
    listOf(NS(55, 56), SL(360, 110, 210, 68, SOFTWAVE)), // 21 ballMiss
    listOf(SQ(1047, 54, 68)), // 22 memoStep
    listOf(SOFT(698, 82, 135)), // 23 memoPad0
    listOf(TRI(1047, 82, 105)), // 24 memoPad1
    listOf(TRI(1568, 82, 96)), // 25 memoPad2
    listOf(SQ(2093, 82, 72)), // 26 memoPad3
    listOf(SL(980, 42, 1320, 90, TRIANGLE), SQ(1760, 38, 82)), // 27 attackQuick
    listOf(NS(36, 46), SL(330, 74, 700, 92, SQUARE), SQ(880, 52, 86)), // 28 attackHeavy
    listOf(SL(300, 70, 190, 82, SQUARE), NS(38, 44)), // 29 enemyHit
    listOf(TRI(988, 48, 82), TRI(1319, 54, 90), SQ(1760, 64, 86)), // 30 effective
    listOf(SOFT(420, 70, 58), SOFT(360, 90, 50)), // 31 weakHit
    listOf(SL(1047, 46, 1568, 88, TRIANGLE), TRI(1760, 42, 78)), // 32 minigameOK
    listOf(NS(42, 52), SL(300, 95, 180, 70, SOFTWAVE)), // 33 minigameBad
    listOf(SQ(740, 70, 74), SIL(38), SQ(740, 70, 74)), // 34 lowHP
    listOf(TRI(523, 52, 64), TRI(659, 62, 70), SL(784, 115, 1047, 72, TRIANGLE)), // 35 expeditionStart
    listOf(TRI(784, 55, 70), TRI(1047, 58, 76), TRI(1319, 65, 78), SOFT(1568, 130, 72)), // 36 expeditionFound
    listOf(SOFT(988, 55, 66), TRI(1319, 70, 74), SL(1568, 115, 1976, 76, TRIANGLE)), // 37 expeditionClaim
    listOf(SOFT(659, 48, 62), SL(784, 95, 1175, 70, TRIANGLE)), // 38 itemUse
)

private const val BASE_AMP = 9200.0 / 32768.0
private const val FULL_GAIN = 1.18

object Synth {
    const val RATE = 16_000
    val count: Int get() = EFFECTS.size

    /** 16-bit mono samples of effect [id], or null for an id there is none of. */
    fun render(id: Int): ShortArray? {
        val notes = EFFECTS.getOrNull(id) ?: return null
        val out = ShortArray(notes.sumOf { RATE * it.ms / 1000 })
        var noise = 0xACE1  // every effect starts the noise generator afresh
        var w = 0
        for (note in notes) {
            val total = RATE * note.ms / 1000
            val amp = BASE_AMP * note.vol / 100 * FULL_GAIN
            var phase = 0
            for (i in 0 until total) {
                var s = 0.0
                if (note.wave == NOISE || note.f > 0) {
                    var f = note.f.toDouble()
                    if (note.slide != 0 && total > 1) f = maxOf(20.0, note.f + note.slide.toDouble() * i / total)
                    val period = maxOf(2, if (f > 0) (RATE / f).roundToInt() else 2)
                    s = if (note.wave == NOISE) {
                        noise = (noise shr 1) xor (if (noise and 1 != 0) 0xB400 else 0)
                        if (noise and 1 != 0) amp else -amp
                    } else {
                        sample(note.wave, phase % period, period, amp)
                    }
                    if (i < 64) s *= i / 64.0 else if (i > total - 96) s *= (total - i) / 96.0
                    phase += 1
                }
                out[w++] = (s * 32767).roundToInt().toShort()
            }
        }
        return out
    }

    private fun sample(wave: Int, p: Int, period: Int, amp: Double): Double {
        val half = period / 2.0
        return when (wave) {
            TRIANGLE ->
                if (p < half) -amp + 2 * amp * p / half
                else amp - 2 * amp * (p - half) / (period - half)
            SOFTWAVE -> {
                val q = if (p < half) p.toDouble() else (period - p).toDouble()
                (2 * amp * q / half - amp) * 0.75
            }
            else -> if (p < half) amp else -amp
        }
    }
}
