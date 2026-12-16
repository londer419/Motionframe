package com.motionframe.app

import android.graphics.Matrix
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation

/**
 * Shared timing and framing rules for preview and export.
 * The returned matrix acts on normalized device coordinates (-1..1).
 */
object MotionMath {
    const val OUTPUT_WIDTH = 1080
    const val OUTPUT_HEIGHT = 1920
    const val OUTPUT_FRAME_RATE = 30
    private const val OUTPUT_ASPECT = OUTPUT_WIDTH.toFloat() / OUTPUT_HEIGHT.toFloat()

    fun smoothStep(value: Float): Float {
        val t = value.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun directionFor(index: Int, firstMovesRight: Boolean): Boolean =
        if (index % 2 == 0) firstMovesRight else !firstMovesRight

    /** Scale factors that cover the portrait output without stretching the source. */
    fun coverScales(inputWidth: Int, inputHeight: Int): Pair<Float, Float> {
        val inputAspect = inputWidth.toFloat() / inputHeight.coerceAtLeast(1)
        val coverX = maxOf(1f, inputAspect / OUTPUT_ASPECT)
        val coverY = maxOf(1f, OUTPUT_ASPECT / inputAspect)
        return Pair(coverX * 1.5f, coverY * 1.5f)
    }

    fun horizontalTranslation(progress: Float, movesRight: Boolean, maxTranslation: Float = 0.5f): Float {
        val eased = smoothStep(progress)
        return if (movesRight) maxTranslation * (1f - 2f * eased)
        else maxTranslation * (-1f + 2f * eased)
    }

    /** Converts a composition-timeline timestamp into this photo's local animation progress. */
    fun itemProgress(presentationTimeUs: Long, itemStartTimeUs: Long, durationUs: Long): Float {
        if (durationUs <= 0L) return 1f
        val localTimeUs = (presentationTimeUs - itemStartTimeUs).coerceAtLeast(0L)
        return (localTimeUs.toDouble() / durationUs.toDouble()).toFloat().coerceIn(0f, 1f)
    }
}

/**
 * Single-pass 9:16 presentation + 1.5x zoom + horizontal camera pan.
 * Combining crop and motion in one matrix prevents center-cropping a landscape
 * image before the pan, so the complete original width remains available.
 */
@UnstableApi
@OptIn(UnstableApi::class)
class CinematicPanTransformation(
    private val durationUs: Long,
    private val itemStartTimeUs: Long,
    private val movesRight: Boolean
) : MatrixTransformation {
    private var scaleX = 1.5f
    private var scaleY = 1.5f

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        val scales = MotionMath.coverScales(inputWidth, inputHeight)
        scaleX = scales.first
        scaleY = scales.second
        return Size(MotionMath.OUTPUT_WIDTH, MotionMath.OUTPUT_HEIGHT)
    }

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        val progress = MotionMath.itemProgress(presentationTimeUs, itemStartTimeUs, durationUs)
        val tx = MotionMath.horizontalTranslation(progress, movesRight, scaleX - 1f)
        return Matrix().apply {
            setValues(
                floatArrayOf(
                    scaleX, 0f, tx,
                    0f, scaleY, 0f,
                    0f, 0f, 1f
                )
            )
        }
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = false
}
