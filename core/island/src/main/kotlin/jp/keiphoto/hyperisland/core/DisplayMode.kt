package jp.keiphoto.hyperisland.core

/** M1 changes display duration only. The original conflict decision remains authoritative. */
enum class DisplayMode(val seconds: Int) {
    STANDARD(ProbePolicy.DURATION_SECONDS),
    ALWAYS_ON(600);

    fun canContinue(decision: Decision, elapsedMs: Long, userStopped: Boolean): Boolean =
        if (this == STANDARD) ProbePolicy.canContinue(decision, elapsedMs, userStopped)
        else ProbePolicy.canContinue(decision, 0L, userStopped) && elapsedMs in 0 until seconds * 1000L
}
