package jp.keiphoto.hyperisland.core

/** Only explicitly saved, short, single-line user text. Empty means the unchanged M1 title. */
object LiveLabel {
    const val MAX_CODE_POINTS = 12

    fun normalize(raw: String): String? {
        // Reject controls, bidi/format markers and broken Unicode rather than silently removing them.
        if (raw.codePoints().anyMatch { cp ->
                Character.isISOControl(cp) || Character.getType(cp) in setOf(
                    Character.FORMAT.toInt(), Character.SURROGATE.toInt(),
                    Character.LINE_SEPARATOR.toInt(), Character.PARAGRAPH_SEPARATOR.toInt()
                )
            }) return null
        val value = raw.trim()
        return value.takeIf { it.codePointCount(0, it.length) <= MAX_CODE_POINTS }
    }

    fun title(mode: DisplayMode, label: String): String =
        if (mode == DisplayMode.STANDARD) "TEST" else label.ifEmpty { "待機" }
}
