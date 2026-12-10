// Where everything goes in the 466-unit square the whole app is drawn in
// (the coordinate space of TamaPoke and web/main.js). The watch is round, so
// text lives in slots that LayoutTest keeps inside the visible circle.
package com.itamapoke.wear.ui

import kotlin.math.hypot

object TP {
    const val screen = 466f
    const val cx = 233f
    const val cy = 233f
    const val petCY = 202f
    const val petGround = 304f
    const val horizon = 232f
    const val btnHalf = 26f

    const val panelTop = 305f
    const val barWidth = 100f
    const val barHeight = 18f

    const val rowLeft = 70f
    const val rowWidth = 326f
    const val rowTop = 120f
    const val rowHeight = 72f
    const val rowGap = 14f
    const val rows = 3

    const val pillLeft = 310f
    const val pillTop = 84f
    const val pillWidth = 84f
    const val pillHeight = 34f

    const val foodLeft = 101f
    const val foodTop = 288f
    const val foodColumn = 66f
    const val foodHeight = 64f

    // The evolve button and the wider farewell/runaway one (TP.evoBtn/farBtn).
    const val evoLeft = 105f
    const val evoTop = 172f
    const val evoWidth = 256f
    const val evoHeight = 64f
    const val farLeft = 29f
    const val farTop = 176f
    const val farWidth = 408f
    const val farHeight = 58f

    const val dialogLeft = 63f
    const val dialogTop = 140f
    const val dialogWidth = 340f
    const val dialogHeight = 200f
    const val answerLeft = 93f
    const val answerWidth = 280f
    const val answerHeight = 52f
    const val answerTop = 196f
    const val answerGap = 14f
}

/** The four buttons under the pet, in bezel focus order. */
enum class Action(val x: Float, val y: Float) {
    Feed(140f, 390f), Play(202f, 404f), Light(264f, 404f), Clean(326f, 390f)
}

/** A line of text: [left]..left+[maxWidth], centred vertically on [cy].
 *  [minChars] is the longest string it must hold at the smallest size. */
enum class TextSlot(
    val left: Float,
    val cy: Float,
    val maxWidth: Float,
    val role: TextRole,
    val minChars: Int,
) {
    Header(93f, 66f, 280f, TextRole.Title, 12),
    Status(53f, 104f, 360f, TextRole.Status, 20),
    EggRarity(63f, 334f, 340f, TextRole.Value, 18),
    Pokedex(63f, 366f, 340f, TextRole.Value, 18),
    StarterTitle(93f, 66f, 280f, TextRole.Title, 16),
    Generation(173f, 100f, 120f, TextRole.Hint, 6),
    Language(314f, 101f, 76f, TextRole.ButtonLabel, 4),
    BarTopLeft(62f, 319f, 56f, TextRole.Label, 3),
    BarTopRight(240f, 319f, 56f, TextRole.Label, 3),
    BarBottomLeft(62f, 345f, 56f, TextRole.Label, 3),
    BarBottomRight(240f, 345f, 56f, TextRole.Label, 3),
    Starter0(152f, 156f, 238f, TextRole.Status, 10),
    Starter1(152f, 242f, 238f, TextRole.Status, 10),
    Starter2(152f, 328f, 238f, TextRole.Status, 10),
    FallbackName(93f, 264f, 280f, TextRole.Status, 10),
    Sleeping(310f, 140f, 60f, TextRole.Status, 2),
    CtaEvolve(117f, 204f, 232f, TextRole.ButtonLabel, 12),
    CtaEnding(41f, 205f, 384f, TextRole.ButtonLabel, 20),
    DialogTitle(83f, 168f, 300f, TextRole.Status, 20),
    Answer0(105f, 222f, 256f, TextRole.ButtonLabel, 12),
    Answer1(105f, 288f, 256f, TextRole.ButtonLabel, 12),
    DialogNote(83f, 328f, 300f, TextRole.Value, 20),
    Streak(226f, 28f, 40f, TextRole.Hint, 3),
    BannerTitle(93f, 180f, 280f, TextRole.Status, 18),
    BannerDetail(93f, 218f, 280f, TextRole.Value, 18),
    MenuTitle(133f, 106f, 200f, TextRole.Title, 8),
    TileBall(98f, 178f, 126f, TextRole.ButtonLabel, 8),
    TileCatch(242f, 178f, 126f, TextRole.ButtonLabel, 8),
    TileMemo(98f, 262f, 126f, TextRole.ButtonLabel, 8),
    TileClean(242f, 262f, 126f, TextRole.ButtonLabel, 8),
    TileType(98f, 336f, 270f, TextRole.ButtonLabel, 12),
    GameTitle(133f, 52f, 200f, TextRole.Title, 12),
    GameRecord(113f, 88f, 240f, TextRole.Value, 16),
    MemoPhase(103f, 241f, 260f, TextRole.Value, 16),
    TypeEnemy(123f, 152f, 220f, TextRole.Title, 7),
    Row0(103f, 232f, 260f, TextRole.ButtonLabel, 7),
    Row1(103f, 292f, 260f, TextRole.ButtonLabel, 7),
    Row2(103f, 352f, 260f, TextRole.ButtonLabel, 7),
    SackCount(163f, 296f, 140f, TextRole.Title, 4),
    SackHint(63f, 334f, 340f, TextRole.Value, 18),
    ExpHud(40f, 152f, 106f, TextRole.ButtonLabel, 8),
    ResultScore(83f, 170f, 300f, TextRole.Title, 14),
    ResultGain(83f, 222f, 300f, TextRole.Status, 14),
    ResultRecord(83f, 272f, 300f, TextRole.Value, 20),
    ResultJoy(83f, 314f, 300f, TextRole.Value, 20),
    AmbientTime(123f, 110f, 220f, TextRole.Title, 5),
    AmbientNote(93f, 350f, 280f, TextRole.Status, 18),
    TipTitle(123f, 76f, 220f, TextRole.Title, 12),
    TipLine0(83f, 232f, 300f, TextRole.Value, 18),
    TipLine1(83f, 270f, 300f, TextRole.Value, 18),
    TipLine2(83f, 308f, 300f, TextRole.Value, 18),
    TipLine3(83f, 346f, 300f, TextRole.Value, 18),
    DexNumber(183f, 36f, 100f, TextRole.Status, 4),
    DexName(93f, 90f, 280f, TextRole.Title, 12),
    DexTypeLeft(110f, 132f, 118f, TextRole.TypeChip, 7),
    DexTypeRight(238f, 132f, 118f, TextRole.TypeChip, 7),
    DexTypeOnly(174f, 132f, 118f, TextRole.TypeChip, 7),
    DexUnknown(183f, 245f, 100f, TextRole.Title, 3),
    DexMark(63f, 312f, 340f, TextRole.Value, 20),
    DexBack(120f, 424f, 226f, TextRole.Hint, 17),
    PromptTitle(93f, 180f, 280f, TextRole.Status, 16),
    PromptLine(93f, 208f, 280f, TextRole.Value, 18),
    PromptLater(103f, 250f, 260f, TextRole.ButtonLabel, 12),
    PromptFight(103f, 304f, 260f, TextRole.ButtonLabel, 12),
    BattleTitle(126f, 42f, 214f, TextRole.Status, 16),
    RunButton(185f, 86f, 96f, TextRole.ButtonLabel, 7),
    PlayerLabel(33f, 128f, 199f, TextRole.Value, 15),
    EnemyLabel(234f, 128f, 199f, TextRole.Value, 15),
    PlayerType(59f, 188f, 110f, TextRole.TypeChip, 7),
    EnemyType(297f, 188f, 110f, TextRole.TypeChip, 7),
    EnemyMissing(294f, 250f, 60f, TextRole.Title, 1),
    BattleMessage(63f, 318f, 340f, TextRole.Value, 22),
    BattleHurt(102f, 214f, 80f, TextRole.Status, 4),
    BattleRound(193f, 188f, 80f, TextRole.Hint, 4),
    QuickAttack(79f, 317f, 140f, TextRole.ButtonLabel, 10),
    HeavyAttack(247f, 317f, 140f, TextRole.ButtonLabel, 10),
    Attack(66f, 377f, 96f, TextRole.ButtonLabel, 7),
    Dodge(185f, 377f, 96f, TextRole.ButtonLabel, 7),
    Rest(304f, 377f, 96f, TextRole.ButtonLabel, 7),
    BattleRounds(93f, 188f, 280f, TextRole.Value, 16),
    BattleResult(133f, 312f, 200f, TextRole.Title, 8),
    BattleDamage(63f, 218f, 340f, TextRole.Value, 22),
    BattleExtra(63f, 352f, 340f, TextRole.Value, 22),
    CatchWild(98f, 398f, 128f, TextRole.ButtonLabel, 8),
    LeaveWild(240f, 398f, 128f, TextRole.ButtonLabel, 8),
    BattleOk(123f, 398f, 220f, TextRole.ButtonLabel, 8),
}

object Layout {
    /** Nothing smaller is readable on the watch. */
    const val minTextUnits = 22f

    /** Wider than the 52-unit button: a fingertip on a watch is not precise. */
    private const val HIT_RADIUS = 36f

    fun textSize(role: TextRole): Float = when (role) {
        TextRole.Title -> 34f
        TextRole.Status -> 28f
        TextRole.Label, TextRole.Value, TextRole.ButtonLabel -> 24f
        TextRole.Hint, TextRole.TypeChip -> 22f
    }

    fun hitTest(x: Float, y: Float): Action? =
        Action.values()
            .minByOrNull { hypot(x - it.x, y - it.y) }
            ?.takeIf { hypot(x - it.x, y - it.y) <= HIT_RADIUS }

    fun onCta(cta: Cta, x: Float, y: Float): Boolean =
        if (cta == Cta.Evolve) {
            inside(x, y, TP.evoLeft, TP.evoTop, TP.evoWidth, TP.evoHeight)
        } else {
            inside(x, y, TP.farLeft, TP.farTop, TP.farWidth, TP.farHeight)
        }

    const val expeditionLeft = 36f
    const val expeditionTop = 134f
    const val expeditionWidth = 114f
    const val expeditionHeight = 36f

    /** The chip that says how the expedition goes. */
    fun onExpedition(x: Float, y: Float): Boolean =
        inside(x, y, expeditionLeft, expeditionTop, expeditionWidth, expeditionHeight)

    /** The creature's name, which opens the menu. */
    fun onName(x: Float, y: Float): Boolean = inside(x, y, TP.cx - 140, 44f, 280f, 44f)

    fun answerTop(index: Int): Float = TP.answerTop + index * (TP.answerHeight + TP.answerGap)

    fun onAnswer(index: Int, x: Float, y: Float): Boolean =
        inside(x, y, TP.answerLeft, answerTop(index), TP.answerWidth, TP.answerHeight)

    private fun inside(x: Float, y: Float, left: Float, top: Float, width: Float, height: Float) =
        x >= left && x <= left + width && y >= top && y <= top + height

    /** Column of the food menu: 0..2 are berries, 3 is candy. */
    fun foodAt(x: Float, y: Float): Int? {
        val inside = x >= TP.foodLeft && x <= TP.foodLeft + 4 * TP.foodColumn &&
            y >= TP.foodTop && y <= TP.foodTop + TP.foodHeight
        return if (inside) ((x - TP.foodLeft) / TP.foodColumn).toInt().coerceAtMost(3) else null
    }

    fun starterRowTop(row: Int): Float = TP.rowTop + row * (TP.rowHeight + TP.rowGap)

    fun starterRowAt(x: Float, y: Float): Int? {
        if (x < TP.rowLeft || x > TP.rowLeft + TP.rowWidth) return null
        return (0 until TP.rows).firstOrNull {
            y >= starterRowTop(it) && y <= starterRowTop(it) + TP.rowHeight
        }
    }

    /** Shrinks [text] to fit, never below [minTextUnits], then cuts it. */
    fun fitText(
        text: String,
        size: Float,
        maxWidth: Float,
        measure: (String, Float) -> Float,
    ): Pair<String, Float> {
        var s = size
        while (s > minTextUnits && measure(text, s) > maxWidth) s = (s - 1f).coerceAtLeast(minTextUnits)
        if (measure(text, s) <= maxWidth) return text to s
        var keep = text.length - 1
        while (keep > 0 && measure(text.take(keep) + "…", s) > maxWidth) keep--
        return text.take(keep) + "…" to s
    }
}
