package com.example.util

/**
 * Pure-Kotlin equivalent of npm's `string-width`:
 * calculates the visual display column width of a string, stripping ANSI escape
 * sequences by default and accounting for zero-width and full-width/CJK/emoji code points.
 */
object StringWidthUtils {

    private val ANSI_ESCAPE_REGEX = Regex(
        "(?:\u001B\\[|\u009B)[0-9;?]*[ -/]*[@-~]|" +
            "\u001B\\][^\u0007\u001B]*(?:\u0007|\u001B\\\\)|" +
            "\u001B[@-Z\\\\_-]"
    )

    fun stripAnsi(input: String): String {
        if (input.isEmpty()) return input
        return ANSI_ESCAPE_REGEX.replace(input, "")
    }

    fun stringWidth(
        input: String,
        ambiguousIsNarrow: Boolean = true,
        countAnsiEscapeCodes: Boolean = false
    ): Int {
        if (input.isEmpty()) return 0

        val text = if (countAnsiEscapeCodes) input else stripAnsi(input)
        if (text.isEmpty()) return 0

        var width = 0
        var i = 0
        var afterZwj = false

        while (i < text.length) {
            val codePoint = Character.codePointAt(text, i)
            val charCount = Character.charCount(codePoint)
            i += charCount

            if (codePoint == 0x200D) {
                afterZwj = true
                continue
            }

            if (isZeroWidthCodePoint(codePoint)) {
                continue
            }

            if (afterZwj) {
                // Skip trailing joined glyph inside an emoji ZWJ sequence.
                afterZwj = false
                continue
            }

            // Combine Regional Indicator pairs (flag emojis) into a single width-2 cluster.
            if (codePoint in 0x1F1E6..0x1F1FF && i < text.length) {
                val nextCodePoint = Character.codePointAt(text, i)
                if (nextCodePoint in 0x1F1E6..0x1F1FF) {
                    i += Character.charCount(nextCodePoint)
                    width += 2
                    continue
                }
            }

            width += when {
                isFullWidthCodePoint(codePoint) -> 2
                !ambiguousIsNarrow && isAmbiguousEastAsian(codePoint) -> 2
                else -> 1
            }
        }

        return width
    }

    private fun isZeroWidthCodePoint(cp: Int): Boolean {
        if (cp <= 0x1F || cp in 0x7F..0x9F) return true
        if (cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF) return true
        if (cp == 0x200B || cp == 0x200C || cp == 0x200D || cp == 0xFEFF) return true
        if (cp in 0x1F3FB..0x1F3FF) return true // Emoji skin tone modifiers
        return when (Character.getType(cp)) {
            Character.NON_SPACING_MARK.toInt(),
            Character.ENCLOSING_MARK.toInt(),
            Character.COMBINING_SPACING_MARK.toInt(),
            Character.CONTROL.toInt(),
            Character.FORMAT.toInt(),
            Character.SURROGATE.toInt() -> true
            else -> false
        }
    }

    private fun isFullWidthCodePoint(cp: Int): Boolean {
        if (cp < 0x1100) return false
        return cp in 0x1100..0x115F || // Hangul Jamo init. consonants
            cp == 0x2329 || cp == 0x232A ||
            cp in 0x231A..0x231B || // Watch, Hourglass
            cp in 0x23E9..0x23F3 ||
            cp in 0x23F8..0x23FA ||
            cp in 0x25FD..0x25FE ||
            cp in 0x2614..0x2615 ||
            cp in 0x2648..0x2653 ||
            cp == 0x267F || cp == 0x2693 || cp == 0x26A1 ||
            cp in 0x26AA..0x26AB ||
            cp in 0x26BD..0x26BE ||
            cp in 0x26C4..0x26C5 ||
            cp == 0x26CE || cp == 0x26D4 || cp == 0x26EA ||
            cp in 0x26F2..0x26F3 ||
            cp == 0x26F5 || cp == 0x26FA || cp == 0x26FD ||
            cp == 0x2705 ||
            cp in 0x270A..0x270B ||
            cp == 0x2728 || cp == 0x274C || cp == 0x274E ||
            cp in 0x2753..0x2755 || cp == 0x2757 ||
            cp in 0x2795..0x2797 || cp == 0x27B0 || cp == 0x27BF ||
            cp in 0x2B1B..0x2B1C || cp == 0x2B50 || cp == 0x2B55 ||
            cp in 0x2E80..0x303E || // CJK Radicals Supplement .. CJK Symbols and Punctuation
            cp in 0x3040..0xA4CF || // Hiragana, Katakana, Bopomofo, CJK Unified Ideographs, Yi
            cp in 0xA960..0xA97F || // Hangul Jamo Extended-A
            cp in 0xAC00..0xD7A3 || // Hangul Syllables
            cp in 0xF900..0xFAFF || // CJK Compatibility Ideographs
            cp in 0xFE10..0xFE19 || // Vertical forms
            cp in 0xFE30..0xFE6F || // CJK Compatibility Forms
            cp in 0xFF00..0xFF60 || // Fullwidth Forms
            cp in 0xFFE0..0xFFE6 || // Fullwidth Symbol Forms
            cp in 0x1F004..0x1F0CF ||
            cp in 0x1F18E..0x1F251 ||
            cp in 0x1F300..0x1F64F || // Misc Symbols & Pictographs, Emoticons
            cp in 0x1F680..0x1F6FF || // Transport & Map Symbols
            cp in 0x1F900..0x1FAFF || // Supplemental Symbols and Pictographs
            cp in 0x20000..0x3FFFD // CJK Unified Ideographs Extensions B-G
    }

    /**
     * Truncates [input] (after stripping ANSI escape sequences) so its display column width
     * does not exceed [maxWidth], appending [ellipsis] when truncated.
     */
    fun truncateToWidth(
        input: String,
        maxWidth: Int,
        ellipsis: String = "…"
    ): String {
        if (maxWidth <= 0 || input.isEmpty()) return ""
        val clean = stripAnsi(input)
        if (stringWidth(clean) <= maxWidth) return clean

        val ellipsisWidth = stringWidth(ellipsis)
        if (maxWidth <= ellipsisWidth) {
            return takePrefixByWidth(clean, maxWidth)
        }

        val budget = maxWidth - ellipsisWidth
        val prefix = takePrefixByWidth(clean, budget)
        return prefix + ellipsis
    }

    private fun takePrefixByWidth(text: String, maxWidth: Int): String {
        if (maxWidth <= 0 || text.isEmpty()) return ""
        val sb = StringBuilder()
        var currentWidth = 0
        var i = 0
        var afterZwj = false

        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            val count = Character.charCount(cp)

            val cpWidth = when {
                cp == 0x200D -> {
                    afterZwj = true
                    0
                }
                isZeroWidthCodePoint(cp) -> 0
                afterZwj -> {
                    afterZwj = false
                    0
                }
                cp in 0x1F1E6..0x1F1FF && i + count < text.length -> {
                    val nextCp = Character.codePointAt(text, i + count)
                    if (nextCp in 0x1F1E6..0x1F1FF) {
                        if (currentWidth + 2 > maxWidth) break
                        sb.appendCodePoint(cp)
                        sb.appendCodePoint(nextCp)
                        currentWidth += 2
                        i += count + Character.charCount(nextCp)
                        continue
                    } else 1
                }
                isFullWidthCodePoint(cp) -> 2
                else -> 1
            }

            if (cpWidth > 0 && currentWidth + cpWidth > maxWidth) {
                break
            }

            sb.appendCodePoint(cp)
            currentWidth += cpWidth
            i += count
        }

        return sb.toString()
    }

    private fun isAmbiguousEastAsian(cp: Int): Boolean =
        cp in 0x00A1..0x00FF ||
            cp in 0x0391..0x0451 ||
            cp in 0x2010..0x203E ||
            cp in 0x2500..0x257F
}

fun stringWidth(input: String): Int = StringWidthUtils.stringWidth(input)
