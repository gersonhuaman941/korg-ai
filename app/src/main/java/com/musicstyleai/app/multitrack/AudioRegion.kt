package com.musicstyleai.app.multitrack

import java.util.UUID

data class AudioRegion(
    val id: String = UUID.randomUUID().toString(),
    val sourcePath: String,
    val sourceOffsetFrames: Long = 0,
    val timelineStartFrames: Long = 0,
    val lengthFrames: Long,
    val gain: Float = 1f,
    val fadeInFrames: Long = 0,
    val fadeOutFrames: Long = 0
) {
    init {
        require(sourcePath.isNotBlank())
        require(sourceOffsetFrames >= 0 && timelineStartFrames >= 0 && lengthFrames > 0)
        require(gain in 0f..4f)
        require(fadeInFrames >= 0 && fadeOutFrames >= 0)
        require(fadeInFrames + fadeOutFrames <= lengthFrames)
    }
    val endFrames: Long get() = timelineStartFrames + lengthFrames
}

object RegionEditor {
    fun move(region: AudioRegion, newStartFrames: Long) =
        region.copy(timelineStartFrames=newStartFrames.coerceAtLeast(0))

    fun trimStart(region: AudioRegion, newLengthFrames: Long): AudioRegion {
        require(newLengthFrames in 1..region.lengthFrames)
        val removed=region.lengthFrames-newLengthFrames
        return region.copy(sourceOffsetFrames=region.sourceOffsetFrames+removed,
            timelineStartFrames=region.timelineStartFrames+removed,
            lengthFrames=newLengthFrames,fadeInFrames=0,
            fadeOutFrames=region.fadeOutFrames.coerceAtMost(newLengthFrames))
    }

    fun trimEnd(region: AudioRegion, newLengthFrames: Long): AudioRegion {
        require(newLengthFrames in 1..region.lengthFrames)
        return region.copy(lengthFrames=newLengthFrames,
            fadeInFrames=region.fadeInFrames.coerceAtMost(newLengthFrames),
            fadeOutFrames=region.fadeOutFrames.coerceAtMost(newLengthFrames))
    }

    fun split(region: AudioRegion, atTimelineFrame: Long): Pair<AudioRegion,AudioRegion> {
        require(atTimelineFrame>region.timelineStartFrames && atTimelineFrame<region.endFrames)
        val leftLength=atTimelineFrame-region.timelineStartFrames
        val rightLength=region.lengthFrames-leftLength
        val left=region.copy(lengthFrames=leftLength,
            fadeInFrames=region.fadeInFrames.coerceAtMost(leftLength),fadeOutFrames=0)
        val right=region.copy(id=UUID.randomUUID().toString(),
            sourceOffsetFrames=region.sourceOffsetFrames+leftLength,
            timelineStartFrames=atTimelineFrame,lengthFrames=rightLength,
            fadeInFrames=0,fadeOutFrames=region.fadeOutFrames.coerceAtMost(rightLength))
        return left to right
    }

    fun duplicate(region: AudioRegion, newStartFrames: Long) =
        region.copy(id=UUID.randomUUID().toString(),timelineStartFrames=newStartFrames.coerceAtLeast(0))

    fun fadeGain(region: AudioRegion, frameInRegion: Long): Float {
        if(frameInRegion !in 0 until region.lengthFrames) return 0f
        var g=region.gain
        if(region.fadeInFrames>0 && frameInRegion<region.fadeInFrames)
            g*=frameInRegion.toFloat()/region.fadeInFrames
        val remaining=region.lengthFrames-1-frameInRegion
        if(region.fadeOutFrames>0 && remaining<region.fadeOutFrames)
            g*=remaining.toFloat()/region.fadeOutFrames
        return g.coerceAtLeast(0f)
    }
}
