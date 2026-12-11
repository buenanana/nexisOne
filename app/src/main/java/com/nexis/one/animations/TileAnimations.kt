package com.nexis.one.animations

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween

/** Reusable tile animation specifications; composables own their Animatable state. */
object TileAnimations {
    fun entrance(): FiniteAnimationSpec<Float> = MotionPresets.tileEntrance()

    fun exit(durationMillis: Int = 220): FiniteAnimationSpec<Float> = tween(
        durationMillis = durationMillis,
        easing = FastOutLinearInEasing
    )

    fun settle(durationMillis: Int = 220): FiniteAnimationSpec<Float> = tween(
        durationMillis = durationMillis,
        easing = LinearOutSlowInEasing
    )

    fun staggerForRow(row: Int): Long =
        row.coerceAtLeast(0) * MotionPresets.tileRowStaggerMs
}
