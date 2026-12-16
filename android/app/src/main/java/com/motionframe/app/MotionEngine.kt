package com.motionframe.app

import android.graphics.Matrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation

/**
 * Shared timing and camera-motion rules used by preview and export.
 * Coordinates are normalized device coordinates (-1..1).
 */
object MotionMath {
    fun smoothStep(value: Float): Float {
        val t = value.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun directionFor(index: Int, firstMovesRight: Boolean): Boolean =
        if (index % 2 == 0) firstMovesRight else !firstMovesRight

    fun horizontalTranslation(progress: Float, movesRight: Boolean): Float {
        val eased = smoothStep(progress)
        return if (movesRight) 0.5f - eased else -0.5f + eased
    }
}

/**
 * Applies a fixed 1.5x zoom and a horizontal-only pan.
 * No Y translation or rotation is ever introduced.
 */
@UnstableApi
@OptIn(UnstableApi::class)
class CinematicPanTransformation(
    private val durationUs: Long,
    private val movesRight: Boolean
) : MatrixTransformation {
    override fun getMatrix(presentationTimeUs: Long): Matrix {
        val progress = if (durationUs <= 0L) 1f
        else (presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 1f)
        val tx = MotionMath.horizontalTranslation(progress, movesRight)
        return Matrix().apply {
            setValues(
                floatArrayOf(
                    1.5f, 0f, tx,
                    0f, 1.5f, 0f,
                    0f, 0f, 1f
                )
            )
        }
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = false
}
