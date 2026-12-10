// A nickname as the core can keep it.
package com.itamapoke.wear.panel

private const val MAX_LETTERS = 11  // as the web keyboard stops

/** The nickname to set, or null when something was typed and none of it can
 *  be kept. Blank asks for no nickname. */
fun typedNickname(typed: String, maxBytes: Int): String? =
    trimName(typed, maxBytes).takeIf { it.isNotEmpty() || typed.isBlank() }

/** [typed] without surrounding space, cut to [maxBytes] of UTF-8 and to
 *  eleven letters, never through the middle of one. */
fun trimName(typed: String, maxBytes: Int): String {
    val out = StringBuilder()
    var bytes = 0
    var letters = 0
    var i = 0
    // A leading star is how the core marks a shiny.
    val name = typed.trim().trimStart { it == '*' || it.isWhitespace() }
    while (i < name.length && letters < MAX_LETTERS) {
        val point = name.codePointAt(i)
        i += Character.charCount(point)
        // JNI spells these differently from UTF-8 and the core would mangle them.
        if (Character.isSupplementaryCodePoint(point)) continue
        val letter = String(Character.toChars(point))
        val size = letter.toByteArray(Charsets.UTF_8).size
        if (bytes + size > maxBytes) break
        out.append(letter)
        bytes += size
        letters += 1
    }
    return out.toString()
}
