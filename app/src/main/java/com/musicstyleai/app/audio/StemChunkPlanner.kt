package com.musicstyleai.app.audio

/** Planificador puro de segmentos HT-Demucs: ventana fija y salto del 75%. */
object StemChunkPlanner {
    const val SAMPLE_RATE = 44_100
    const val CHUNK_FRAMES = 343_980
    const val STRIDE_FRAMES = 257_985
    const val OVERLAP_FRAMES = CHUNK_FRAMES - STRIDE_FRAMES

    data class Chunk(
        val index: Int,
        val startFrame: Int,
        val validInputFrames: Int,
        val isFirst: Boolean,
        val isLast: Boolean
    )

    fun plan(totalFrames: Int): List<Chunk> {
        require(totalFrames > 0) { "El audio debe contener muestras." }
        val count = (totalFrames + STRIDE_FRAMES - 1) / STRIDE_FRAMES
        return List(count) { index ->
            val start = index * STRIDE_FRAMES
            Chunk(
                index = index,
                startFrame = start,
                validInputFrames = minOf(CHUNK_FRAMES, totalFrames - start).coerceAtLeast(0),
                isFirst = index == 0,
                isLast = index == count - 1
            )
        }
    }
}
