package jp.keiphoto.hyperisland.island

import jp.keiphoto.hyperisland.R
import jp.keiphoto.hyperisland.core.IdleIcon

/** Shared resource for settings previews and actual Focus notification pictures. */
fun IdleIcon.drawableId(): Int = when (this) {
    IdleIcon.CLASSIC -> R.drawable.ic_island
    IdleIcon.ORBIT -> R.drawable.ic_idle_orbit
    IdleIcon.PULSE -> R.drawable.ic_idle_pulse
    IdleIcon.SPARK -> R.drawable.ic_idle_spark
}
fun IdleIcon.label(): String = when (this) {
    IdleIcon.CLASSIC -> "Classic"
    IdleIcon.ORBIT -> "Orbit"
    IdleIcon.PULSE -> "Pulse"
    IdleIcon.SPARK -> "Spark"
}
