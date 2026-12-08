package com.musicstyleai.app.audio

data class TrackMixerSettings(
    val volume: Float = 0.85f,
    val pan: Float = 0f,
    val muted: Boolean = false,
    val solo: Boolean = false,
    val bank: Int = 0,
    val program: Int = 0
) {
    init {
        require(volume in 0f..1f)
        require(pan in -1f..1f)
        require(bank >= 0)
        require(program in 0..127)
    }
}

object TrackMixerRouting {
    /** Devuelve el volumen efectivo respetando mute y solo global. */
    fun effectiveVolume(
        trackIndex: Int,
        settings: Map<Int, TrackMixerSettings>
    ): Float {
        val current = settings[trackIndex] ?: TrackMixerSettings()
        if (current.muted) return 0f
        val hasSolo = settings.values.any { it.solo }
        if (hasSolo && !current.solo) return 0f
        return current.volume
    }
}
