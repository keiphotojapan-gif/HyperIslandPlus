package jp.keiphoto.hyperisland.core

import java.util.Locale

/** Closed set of allowed actions. No arbitrary intents, shell commands, or notification publishing. */
sealed interface AssistantCommand {
    data object Start : AssistantCommand
    data object Stop : AssistantCommand
    data object Status : AssistantCommand
    data object Help : AssistantCommand
    data class Mode(val mode: DisplayMode) : AssistantCommand
    data class Duration(val duration: IdleDuration) : AssistantCommand
    data class Label(val label: String) : AssistantCommand
    data class Profile(val slot: ProfileSlot) : AssistantCommand
}

object AssistantParser {
    private val duration = Regex("^(?:表示時間を?)?(10|30|60)分(?:にして|に設定|に設定して)?$")
    private val profile = Regex("^プロファイル\\s*([123])(?:を適用|を適用して|にして)?$")
    private val quotedLabel = Regex("^ひとことを?[「『](.+)[」』](?:にして|に設定|に設定して)$")
    private val spokenLabel = Regex("^ひとことを([^「」『』]+?)(?:に設定して|に設定|にして)$")
    private val plainLabel = Regex("^ひとこと[ :：　]+(.+)$")

    fun parse(raw: String): AssistantCommand? {
        if (raw.length > 256 || raw.codePoints().anyMatch {
            Character.isISOControl(it) || Character.getType(it) in setOf(
                Character.FORMAT.toInt(), Character.SURROGATE.toInt(),
                Character.LINE_SEPARATOR.toInt(), Character.PARAGRAPH_SEPARATOR.toInt())
        }) return null
        val input = raw.trim().removeSuffix("。").trim()
        // Keep the label content unchanged; normalize only digits/ASCII syntax for other commands.
        if (input in listOf("ひとことを消して", "ひとことをクリア", "ひとことを空欄にして"))
            return AssistantCommand.Label("")
        val label = (quotedLabel.matchEntire(input) ?: spokenLabel.matchEntire(input) ?: plainLabel.matchEntire(input))?.groupValues?.get(1)
        if (label != null) return LiveLabel.normalize(label)?.takeIf { it.isNotEmpty() }?.let { AssistantCommand.Label(it) }
        val syntax = input.map { if (it in '０'..'９') ('0'.code + it.code - '０'.code).toChar() else if (it == '　') ' ' else it }
            .joinToString("").lowercase(Locale.ROOT)
        when (syntax) {
            "開始", "開始して", "アイランドを開始", "アイランドを開始して", "表示を開始", "表示を開始して", "start" -> return AssistantCommand.Start
            "停止", "停止して", "アイランドを停止", "アイランドを停止して", "表示を停止", "表示を停止して", "stop" -> return AssistantCommand.Stop
            "状態", "状態を教えて", "表示状態", "今の状態", "status" -> return AssistantCommand.Status
            "ヘルプ", "何ができる", "何ができる？", "help" -> return AssistantCommand.Help
            "standard", "standardにして", "スタンダード", "スタンダードにして", "標準モードにして" -> return AssistantCommand.Mode(DisplayMode.STANDARD)
            "always-on", "always on", "always-onにして", "always onにして", "オールウェイズオン", "オールウェイズオンにして", "常時表示", "常時表示にして" -> return AssistantCommand.Mode(DisplayMode.ALWAYS_ON)
        }
        duration.matchEntire(syntax)?.let { match ->
            val seconds = match.groupValues[1].toInt() * 60
            return IdleDuration.entries.firstOrNull { it.seconds == seconds }?.let { AssistantCommand.Duration(it) }
        }
        profile.matchEntire(syntax)?.let { match ->
            return ProfileSlot.entries.firstOrNull { it.number == match.groupValues[1].toInt() }?.let { AssistantCommand.Profile(it) }
        }
        return null
    }
}

/** The UI and dispatcher use the same gate; original ProbeRuntime remains the final start authority. */
data class AssistantAvailability(
    val mode: DisplayMode,
    val editable: Boolean,
    val canStart: Boolean,
    val canStop: Boolean,
    val savedProfiles: Set<ProfileSlot>
) {
    fun allows(command: AssistantCommand): Boolean = when (command) {
        AssistantCommand.Start -> canStart
        AssistantCommand.Stop -> canStop
        AssistantCommand.Status, AssistantCommand.Help -> true
        is AssistantCommand.Mode -> editable
        is AssistantCommand.Duration, is AssistantCommand.Label -> editable && mode == DisplayMode.ALWAYS_ON
        is AssistantCommand.Profile -> editable && mode == DisplayMode.ALWAYS_ON && command.slot in savedProfiles
    }
}
