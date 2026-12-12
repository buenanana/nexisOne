package com.nexis.one.animations

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween

/** Shared, reusable motion language for nexis One. */
object MotionPresets {
    const val tileTurnstileStartAngle = -70f
    const val tileEntranceDurationMs = 460
    const val tileRowStaggerMs = 32L

    const val tileFlipDurationMs = 760
    const val flipInitialDelayMs = 1700L
    const val flipIntervalMs = 6200L
    const val flipStaggerRangeMs = 2600L

    const val pageTurnstileDurationMs = 420
    const val tilePressScale = 0.965f
    const val tilePressTiltDegrees = 6f

    private val lumiaEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    fun tileEntrance() = tween<Float>(tileEntranceDurationMs, easing = lumiaEasing)
    fun tileTurnstileOut() = tween<Float>(170, easing = CubicBezierEasing(0.7f, 0f, 0.84f, 0f))
    fun pageTurnstile() = tween<Float>(pageTurnstileDurationMs, easing = LinearOutSlowInEasing)
    fun tileFlip() = tween<Float>(tileFlipDurationMs, easing = FastOutLinearInEasing)
    fun tileExit() = tween<Float>(420, easing = FastOutLinearInEasing)
    fun tileTargetExit() = tween<Float>(220, easing = FastOutLinearInEasing)
    fun tileSettle() = tween<Float>(260, easing = LinearOutSlowInEasing)
}
