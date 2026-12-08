package com.musicstyleai.app.audio

/** JNI de bajo nivel. FluidSynth se carga dinámicamente desde libfluidsynth.so. */
internal class FluidSynthNative {
    external fun nativeCreate(sampleRate: Int, gain: Float): Long
    external fun nativeLastError(handle: Long): String
    external fun nativeLoadSoundFont(handle: Long, absolutePath: String): Int
    external fun nativeProgramSelect(handle: Long, channel: Int, bank: Int, program: Int): Int
    external fun nativeNoteOn(handle: Long, channel: Int, key: Int, velocity: Int): Int
    external fun nativeNoteOff(handle: Long, channel: Int, key: Int): Int
    external fun nativeControlChange(handle: Long, channel: Int, controller: Int, value: Int): Int
    external fun nativeRender(handle: Long, frames: Int): FloatArray?
    external fun nativeReset(handle: Long)
    external fun nativeDestroy(handle: Long)

    companion object {
        val loadError: String? = runCatching {
            System.loadLibrary("musicstyleaudio")
            null
        }.getOrElse { it.message ?: it.javaClass.simpleName }

        val available: Boolean get() = loadError == null
    }
}
