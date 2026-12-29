package com.liquidglass.clock

import android.content.SharedPreferences

data class ClockConfig(
    val imageUri: String?,
    val accent: Int,
    val position: Int,
    val blur: Int,
    val hour24: Boolean,
    val showDate: Boolean
)

object Prefs {
    const val FILE = "glass_clock"
    const val KEY_URI = "image_uri"
    const val KEY_ACCENT = "accent"
    const val KEY_POSITION = "position"
    const val KEY_BLUR = "blur"
    const val KEY_HOUR24 = "hour24"
    const val KEY_SHOW_DATE = "show_date"

    const val DEFAULT_ACCENT = 0xFF7DD3FC.toInt()

    fun load(p: SharedPreferences): ClockConfig = ClockConfig(
        imageUri = p.getString(KEY_URI, null),
        accent = p.getInt(KEY_ACCENT, DEFAULT_ACCENT),
        position = p.getInt(KEY_POSITION, 0),
        blur = p.getInt(KEY_BLUR, 60),
        hour24 = p.getBoolean(KEY_HOUR24, true),
        showDate = p.getBoolean(KEY_SHOW_DATE, true)
    )
}
