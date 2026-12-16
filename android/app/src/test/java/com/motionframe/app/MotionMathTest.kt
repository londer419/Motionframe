package com.motionframe.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionMathTest {
    @Test fun smoothStepHasStableEndpoints() {
        assertEquals(0f, MotionMath.smoothStep(0f), 0.0001f)
        assertEquals(1f, MotionMath.smoothStep(1f), 0.0001f)
    }

    @Test fun smoothStepIsMonotonicAndBounded() {
        val values = (0..100).map { MotionMath.smoothStep(it / 100f) }
        assertTrue(values.all { it in 0f..1f })
        assertTrue(values.zipWithNext().all { (a, b) -> b >= a })
    }

    @Test fun directionAlternatesAcrossTheSequence() {
        assertTrue(MotionMath.directionFor(0, true))
        assertFalse(MotionMath.directionFor(1, true))
        assertTrue(MotionMath.directionFor(2, true))
        assertFalse(MotionMath.directionFor(0, false))
        assertTrue(MotionMath.directionFor(1, false))
    }

    @Test fun coverScalesPreserveAspectAndCoverPortraitFrame() {
        val landscape = MotionMath.coverScales(1920, 1080)
        assertTrue(landscape.first > landscape.second)
        val portrait = MotionMath.coverScales(1080, 1920)
        assertEquals(1.5f, portrait.first, 0.0001f)
        assertEquals(1.5f, portrait.second, 0.0001f)
    }

    @Test fun horizontalTranslationNeverChangesVerticalAxis() {
        assertEquals(0.5f, MotionMath.horizontalTranslation(0f, true), 0.0001f)
        assertEquals(-0.5f, MotionMath.horizontalTranslation(1f, true), 0.0001f)
        assertEquals(2f, MotionMath.horizontalTranslation(0f, true, 2f), 0.0001f)
        assertEquals(-2f, MotionMath.horizontalTranslation(1f, true, 2f), 0.0001f)
        assertEquals(-0.5f, MotionMath.horizontalTranslation(0f, false), 0.0001f)
        assertEquals(0.5f, MotionMath.horizontalTranslation(1f, false), 0.0001f)
    }
    @Test fun itemProgressResetsForEachPhotoOnConcatenatedTimeline() {
        val duration = 2_000_000L
        assertEquals(0f, MotionMath.itemProgress(0L, 0L, duration), 0.0001f)
        assertEquals(0.5f, MotionMath.itemProgress(1_000_000L, 0L, duration), 0.0001f)
        assertEquals(1f, MotionMath.itemProgress(2_000_000L, 0L, duration), 0.0001f)
        assertEquals(0f, MotionMath.itemProgress(2_000_000L, 2_000_000L, duration), 0.0001f)
        assertEquals(0.5f, MotionMath.itemProgress(3_000_000L, 2_000_000L, duration), 0.0001f)
        assertEquals(1f, MotionMath.itemProgress(4_000_000L, 2_000_000L, duration), 0.0001f)
    }

    @Test fun itemProgressClampsOutsideItsTimeWindow() {
        assertEquals(0f, MotionMath.itemProgress(500_000L, 1_000_000L, 2_000_000L), 0.0001f)
        assertEquals(1f, MotionMath.itemProgress(4_000_000L, 1_000_000L, 2_000_000L), 0.0001f)
    }
    @Test fun outputDimensionsAreExactPortraitNineBySixteen() {
        assertEquals(1080, MotionMath.OUTPUT_WIDTH)
        assertEquals(1920, MotionMath.OUTPUT_HEIGHT)
        assertEquals(9f / 16f, MotionMath.OUTPUT_WIDTH.toFloat() / MotionMath.OUTPUT_HEIGHT, 0.0001f)
    }

    @Test fun outputFrameRateIsThirtyFramesPerSecond() {
        assertEquals(30, MotionMath.OUTPUT_FRAME_RATE)
    }
}
