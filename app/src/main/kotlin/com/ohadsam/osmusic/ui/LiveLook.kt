package com.ohadsam.osmusic.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Look settings that must change the whole screen at once, as soon as Settings flips them (the preferences write here; the backdrop reads here). */
object LiveLook {
    var backdrop by mutableStateOf("violet")
    var holidays by mutableStateOf(true)
    var timeGlow by mutableStateOf(false)
    var textScale by mutableStateOf(1f)
    var contrast by mutableStateOf(false)
    var easy by mutableStateOf(false)
}
