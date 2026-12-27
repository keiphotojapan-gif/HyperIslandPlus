package jp.keiphoto.hyperisland.core

enum class IdleDuration(val seconds: Int) { TEN(600), THIRTY(1800), SIXTY(3600) }
enum class IdleIcon { CLASSIC, ORBIT, PULSE, SPARK;
    companion object {
        fun fromPreference(value: String?): IdleIcon = entries.firstOrNull { it.name == value } ?: CLASSIC
    }
}
data class IdleSettings(val duration: IdleDuration = IdleDuration.TEN, val autoResume: Boolean = false, val icon: IdleIcon = IdleIcon.CLASSIC, val label: String = "")
data class DisplayOptions(val mode: DisplayMode, val durationSeconds: Int, val autoResume: Boolean, val icon: IdleIcon = IdleIcon.CLASSIC, val label: String = "") {
    init {
        require(if (mode == DisplayMode.STANDARD) durationSeconds == ProbePolicy.DURATION_SECONDS && !autoResume && icon == IdleIcon.CLASSIC && label.isEmpty()
            else IdleDuration.entries.any { it.seconds == durationSeconds })
        require(LiveLabel.normalize(label) == label)
    }
    companion object {
        fun from(mode: DisplayMode, idle: IdleSettings = IdleSettings()) =
            if (mode == DisplayMode.STANDARD) DisplayOptions(mode, ProbePolicy.DURATION_SECONDS, false)
            else DisplayOptions(mode, idle.duration.seconds, idle.autoResume, idle.icon, LiveLabel.normalize(idle.label) ?: "")
    }
}

enum class RunPhase { POSTED, YIELDED, ENDED }
enum class RunAction { NONE, YIELD, RESTORE, STOP }
enum class RunEnd { TIMEOUT, CONFLICT, UNAVAILABLE, RESTORE_LIMIT, REMOVED }
data class RunStep(val action: RunAction = RunAction.NONE, val end: RunEnd? = null)

/** A session starts only after a successful explicit user publication.
 *  Consume the original Decision unchanged. Never reinterpret a conflict.
 *  The original deadline is fixed, and OS/user removal is never retried.
 */
class DisplayRun(val options: DisplayOptions, private val startedAtMs: Long) {
    companion object { const val MAX_RESTORES = 3 }
    var phase = RunPhase.POSTED
        private set
    var restores = 0
        private set
    fun remainingSeconds(nowMs: Long): Int {
        val elapsed = nowMs - startedAtMs
        if (phase == RunPhase.ENDED || elapsed < 0) return 0
        return ((options.durationSeconds * 1000L - elapsed).coerceAtLeast(0) + 999L).div(1000L).toInt()
    }

    fun evaluate(decision: Decision?, nowMs: Long, freshPermission: Boolean = false): RunStep {
        if (phase == RunPhase.ENDED) return RunStep()
        if (remainingSeconds(nowMs) == 0) return end(RunEnd.TIMEOUT)
        if (decision == Decision.NATIVE_RESERVED) {
            if (!options.autoResume) return end(RunEnd.CONFLICT)
            if (phase == RunPhase.YIELDED) return RunStep()
            phase = RunPhase.YIELDED
            return RunStep(RunAction.YIELD)
        }
        if (decision != Decision.READY) return end(RunEnd.UNAVAILABLE)
        if (phase != RunPhase.YIELDED || !freshPermission) return RunStep()
        if (restores >= MAX_RESTORES) return end(RunEnd.RESTORE_LIMIT)
        restores++
        phase = RunPhase.POSTED
        return RunStep(RunAction.RESTORE)
    }

    fun removed(): RunStep = if (phase == RunPhase.POSTED) end(RunEnd.REMOVED) else RunStep()
    fun end(reason: RunEnd): RunStep {
        if (phase == RunPhase.ENDED) return RunStep()
        phase = RunPhase.ENDED
        return RunStep(RunAction.STOP, reason)
    }
}
