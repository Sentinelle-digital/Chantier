package com.example.core

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.text.Normalizer

/**
 * Sanitizes incoming UTF-8 strings from external APIs (e.g. EU TED Europa notices)
 * and user pastes so multi-language text (FR, NL, EN, DE, RO, PL, PT, ES) renders
 * cleanly without mojibake, broken Romanian diacritics, or leftover HTML entities.
 */
object TextSanitizer {

    private val WINDOWS_1252: Charset = Charset.forName("windows-1252")
    private val UTF_8: Charset = Charsets.UTF_8

    // Markers strongly associated with UTF-8 bytes mis-decoded as Latin-1 / Windows-1252
    private val MOJIBAKE_MARKER_REGEX = Regex(
        "Ã[\\u0080-\\u00BF¡¢£¤¥¦§¨©ª«¬®¯°±²³´µ¶·¸¹º»¼½¾¿À-ÖØ-öø-ÿ]|" +
            "Ä[\\u0080-\\u00BF‚ƒ„…†‡ˆ‰Š‹ŒŽ]|" +
            "Å[\\u0080-\\u00BF‚ƒ„…†‡ˆ‰Š‹ŒŽ‘’“”•–—˜™š›œžŸ£Ÿ]|" +
            "È[\\u0080-\\u00BF™›]|" +
            "É[\\u0080-\\u00BF™]|" +
            "â€[\\u0080-\\u00BF‚ƒ„…†‡ˆ‰Š‹ŒŽ‘’“”•–—˜™š›œžŸ]?|" +
            "â‚¬|" +
            "Â[\\u00A0-\\u00BF€\\s]"
    )

    private val NAMED_ENTITIES: Map<String, String> = mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to " ",
        "ensp" to " ",
        "emsp" to " ",
        "thinsp" to " ",
        "rsquo" to "’",
        "lsquo" to "‘",
        "rdquo" to "”",
        "ldquo" to "“",
        "laquo" to "«",
        "raquo" to "»",
        "ndash" to "–",
        "mdash" to "—",
        "hellip" to "…",
        "euro" to "€",
        "deg" to "°",
        "sect" to "§",
        "copy" to "©",
        "reg" to "®",
        "middot" to "·",
        "bull" to "•",
        "eacute" to "é",
        "egrave" to "è",
        "ecirc" to "ê",
        "euml" to "ë",
        "agrave" to "à",
        "acirc" to "â",
        "ccedil" to "ç",
        "icirc" to "î",
        "iuml" to "ï",
        "ocirc" to "ô",
        "ugrave" to "ù",
        "ucirc" to "û",
        "uuml" to "ü",
        "szlig" to "ß",
        "ntilde" to "ñ",
        "atilde" to "ã",
        "otilde" to "õ",
        "Eacute" to "É",
        "Egrave" to "È",
        "Agrave" to "À",
        "Ccedil" to "Ç",
    )

    private val HTML_ENTITY_REGEX = Regex("&(#x[0-9a-fA-F]{1,6}|#[0-9]{1,7}|[a-zA-Z]{2,10});")

    // Windows-1252 characters 0x80..0x9F mapped back to their single byte values
    private val CP1252_REVERSE: Map<Char, Byte> = mapOf(
        '\u20AC' to 0x80.toByte(),
        '\u201A' to 0x82.toByte(),
        '\u0192' to 0x83.toByte(),
        '\u201E' to 0x84.toByte(),
        '\u2026' to 0x85.toByte(),
        '\u2020' to 0x86.toByte(),
        '\u2021' to 0x87.toByte(),
        '\u02C6' to 0x88.toByte(),
        '\u2030' to 0x89.toByte(),
        '\u0160' to 0x8A.toByte(),
        '\u2039' to 0x8B.toByte(),
        '\u0152' to 0x8C.toByte(),
        '\u017D' to 0x8E.toByte(),
        '\u2018' to 0x91.toByte(),
        '\u2019' to 0x92.toByte(),
        '\u201C' to 0x93.toByte(),
        '\u201D' to 0x94.toByte(),
        '\u2022' to 0x95.toByte(),
        '\u2013' to 0x96.toByte(),
        '\u2014' to 0x97.toByte(),
        '\u02DC' to 0x98.toByte(),
        '\u2122' to 0x99.toByte(),
        '\u0161' to 0x9A.toByte(),
        '\u203A' to 0x9B.toByte(),
        '\u0153' to 0x9C.toByte(),
        '\u017E' to 0x9E.toByte(),
        '\u0178' to 0x9F.toByte(),
    )

    fun clean(raw: String): String {
        if (raw.isEmpty()) return ""
        var text = raw
            .replace("\uFEFF", "")
            .replace("\uFFFD", "")
            .replace('\u00A0', ' ')
            .replace('\u2007', ' ')
            .replace('\u202F', ' ')

        // Remove ASCII control characters except tab, LF, CR
        text = buildString(text.length) {
            for (ch in text) {
                if (ch.code >= 0x20 || ch == '\n' || ch == '\t' || ch == '\r') {
                    append(ch)
                }
            }
        }

        // Decode HTML entities up to 2 passes (handles double-escaped &amp;rsquo;)
        repeat(2) {
            val decoded = decodeHtmlEntities(text)
            if (decoded == text) return@repeat
            text = decoded
        }

        // Repair UTF-8-as-Windows-1252/ISO-8859-1 mojibake only when markers are present
        repeat(2) {
            if (!containsMojibake(text)) return@repeat
            val fixed = attemptMojibakeRepair(text) ?: return@repeat
            if (mojibakeScore(fixed) < mojibakeScore(text) && !fixed.contains('\uFFFD')) {
                text = fixed
            } else {
                return@repeat
            }
        }

        // Normalize legacy Romanian cedilla forms (U+015E/015F/0162/0163) to proper comma-below
        text = text
            .replace('\u015F', '\u0219') // ş -> ș
            .replace('\u015E', '\u0218') // Ş -> Ș
            .replace('\u0163', '\u021B') // ţ -> ț
            .replace('\u0162', '\u021A') // Ţ -> Ț

        // Normalize to canonical composed Unicode (NFC)
        text = Normalizer.normalize(text, Normalizer.Form.NFC)

        // Collapse stray spaces around newlines/tabs while preserving paragraph breaks
        return text
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("\\r\\n?"), "\n")
            .trim()
    }

    fun containsMojibake(text: String): Boolean =
        text.contains('\uFFFD') || MOJIBAKE_MARKER_REGEX.containsMatchIn(text)

    private fun mojibakeScore(text: String): Int =
        MOJIBAKE_MARKER_REGEX.findAll(text).count() + text.count { it == '\uFFFD' }

    private fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        return HTML_ENTITY_REGEX.replace(input) { match ->
            val token = match.groupValues[1]
            when {
                token.startsWith("#x", ignoreCase = true) -> {
                    val cp = token.substring(2).toIntOrNull(16)
                    if (cp != null && Character.isValidCodePoint(cp) && cp >= 0x20) {
                        String(Character.toChars(cp))
                    } else match.value
                }
                token.startsWith("#") -> {
                    val cp = token.substring(1).toIntOrNull(10)
                    if (cp != null && Character.isValidCodePoint(cp) && cp >= 0x20) {
                        String(Character.toChars(cp))
                    } else match.value
                }
                else -> NAMED_ENTITIES[token] ?: NAMED_ENTITIES[token.lowercase()] ?: match.value
            }
        }
    }

    /**
     * Re-encodes Windows-1252 / Latin-1 segments into bytes and strictly decodes as UTF-8.
     * Works line-by-line / word-by-word so a single valid emoji or Romanian char next to a
     * corrupted word doesn't block repairing the corrupted word.
     */
    private fun attemptMojibakeRepair(input: String): String? {
        val whole = tryDecodeUtf8(input)
        if (whole != null && mojibakeScore(whole) < mojibakeScore(input)) {
            return whole
        }
        // Fallback: repair per whitespace-delimited token so mixed clean + mojibake text recovers
        val parts = Regex("(\\S+)").replace(input) { m ->
            val token = m.value
            if (containsMojibake(token)) {
                val fixed = tryDecodeUtf8(token)
                if (fixed != null && mojibakeScore(fixed) < mojibakeScore(token)) fixed else token
            } else token
        }
        return if (parts != input) parts else null
    }

    private fun tryDecodeUtf8(text: String): String? {
        val bytes = ByteArray(text.length)
        for (i in text.indices) {
            val ch = text[i]
            val code = ch.code
            bytes[i] = when {
                code in 0..0xFF -> code.toByte()
                else -> CP1252_REVERSE[ch] ?: return null
            }
        }
        val decoder = UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }
}
