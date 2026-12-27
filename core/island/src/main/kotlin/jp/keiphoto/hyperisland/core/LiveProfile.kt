package jp.keiphoto.hyperisland.core

/** Stable keys for three independent local profile slots; no notification or runtime behavior. */
enum class ProfileSlot(val key: String, val number: Int) {
    FIRST("profile_slot_1", 1), SECOND("profile_slot_2", 2), THIRD("profile_slot_3", 3)
}

/** Versioned local format. Only the final field may contain the separator. */
object LiveProfileCodec {
    fun encode(settings: IdleSettings): String {
        require(LiveLabel.normalize(settings.label) == settings.label)
        return listOf("1", settings.duration.name, settings.icon.name, if (settings.autoResume) "1" else "0", settings.label).joinToString("|")
    }

    fun decode(value: String?): IdleSettings? {
        if (value == null) return null
        val fields = value.split('|', limit = 5)
        if (fields.size != 5 || fields[0] != "1") return null
        val duration = IdleDuration.entries.firstOrNull { it.name == fields[1] } ?: return null
        val icon = IdleIcon.entries.firstOrNull { it.name == fields[2] } ?: return null
        val restore = when (fields[3]) { "1" -> true; "0" -> false; else -> return null }
        val label = LiveLabel.normalize(fields[4]) ?: return null
        if (label != fields[4]) return null
        return IdleSettings(duration, restore, icon, label)
    }
}
