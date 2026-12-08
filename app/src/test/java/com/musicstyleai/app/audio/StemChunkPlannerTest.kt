package com.musicstyleai.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StemChunkPlannerTest {
    @Test fun usesFixedDemucsWindowAndQuarterOverlap() {
        assertEquals(343_980, StemChunkPlanner.CHUNK_FRAMES)
        assertEquals(257_985, StemChunkPlanner.STRIDE_FRAMES)
        assertEquals(85_995, StemChunkPlanner.OVERLAP_FRAMES)
    }

    @Test fun oneShortSongUsesOnePaddedWindow() {
        val plan = StemChunkPlanner.plan(100_000)
        assertEquals(1, plan.size)
        assertTrue(plan.single().isFirst)
        assertTrue(plan.single().isLast)
        assertEquals(100_000, plan.single().validInputFrames)
    }

    @Test fun longerSongSegmentsCoverEveryStartWithoutGaps() {
        val frames = 44_100 * 281
        val plan = StemChunkPlanner.plan(frames)
        assertTrue(plan.size > 1)
        assertEquals(0, plan.first().startFrame)
        assertEquals(frames, plan.last().startFrame + plan.last().validInputFrames)
        plan.zipWithNext().forEach { (a, b) ->
            assertEquals(StemChunkPlanner.STRIDE_FRAMES, b.startFrame - a.startFrame)
        }
    }
}
