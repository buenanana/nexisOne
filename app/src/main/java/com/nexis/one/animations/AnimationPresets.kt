package com.nexis.one.animations

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween

/** Shared, reusable motion language for nexis One. */
object MotionPresets {
    const val tileEntranceStartAngle = 18f
    const val tileEntranceDurationMs = 380
    const val tileRowStaggerMs = 32L

    const val tileFlipDurationMs = 760
    const val flipInitialDelayMs = 1700L
    const val flipIntervalMs = 6200L
    const val flipStaggerRangeMs = 2600L

    const val pageTurnstileDurationMs = 420
    const val tilePressScale = 0.965f
    const val tilePressTiltDegrees = 6f

    fun tileEntrance() = tween<Float>(tileEntranceDurationMs, easing = LinearOutSlowInEasing)
    fun pageTurnstile() = tween<Float>(pageTurnstileDurationMs, easing = LinearOutSlowInEasing)
    fun tileFlip() = tween<Float>(tileFlipDurationMs, easing = FastOutLinearInEasing)
    fun tileExit() = tween<Float>(280, easing = FastOutLinearInEasing)
    fun tileSettle() = tween<Float>(260, easing = LinearOutSlowInEasing)
}
