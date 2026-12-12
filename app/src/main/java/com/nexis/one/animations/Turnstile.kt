package com.nexis.one.animations

/*
 * Turnstile animation adapted from Metro Launcher:
 * https://github.com/danielphingston/metro-launcher
 *
 * Copyright (c) 2026 Daniel Phingston
 * Licensed under the MIT License. See THIRD_PARTY_NOTICES.md.
 */

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Immutable
data class TurnstilePose(
    val rotationY: Float = 0f,
    val alpha: Float = 1f
)

internal enum class TurnstilePhase { IDLE, OUT, IN }

/**
 * Windows Phone-style turnstile timing and geometry.
 * Tiles farther right and lower begin later; the tapped tile always goes last.
 */
private object TurnstileMotion {
    const val STEP_MS = 20
    const val MAX_STAGGER_MS = 120
    const val TAPPED_DELAY_MS = 140
    const val SWING_MS = 140
    const val TOTAL_MS = TAPPED_DELAY_MS + SWING_MS
    const val EXIT_TIMEOUT_MS = 350L
    const val MAX_DEGREES = 80f

    fun startDelay(left: Float, top: Float, unit: Float, tapped: Boolean): Int =
        if (tapped) TAPPED_DELAY_MS
        else ((left / unit + top / unit / 2f).roundToInt() * STEP_MS)
            .coerceIn(0, MAX_STAGGER_MS)

    fun isTapped(bounds: Rect, tapped: Rect?): Boolean =
        tapped != null &&
            (bounds.center - tapped.center).getDistance() < min(tapped.width, tapped.height) / 4f

    fun away(progress: Float, leaving: Boolean): Float =
        if (leaving) FastOutLinearInEasing.transform(progress)
        else 1f - LinearOutSlowInEasing.transform(progress)

    fun pose(progress: Float, leaving: Boolean): TurnstilePose {
        val amount = away(progress, leaving)
        val direction = if (leaving) -MAX_DEGREES else MAX_DEGREES
        return TurnstilePose(rotationY = direction * amount, alpha = 1f - amount)
    }

    fun returnStart(delay: Int): Int = TAPPED_DELAY_MS - delay
}

/**
 * A single frame clock shared by every Start tile. The exit runs once on app launch;
 * the same timeline is played backwards when the launcher resumes.
 */
@Stable
class TurnstileState(
    private val systemAnimatorScale: () -> Float = { 1f }
) {
    internal var phase by mutableStateOf(TurnstilePhase.IDLE)
        private set
    internal var clockMs by mutableFloatStateOf(0f)
        private set
    internal var run by mutableIntStateOf(0)
        private set
    internal var tappedBounds: Rect? = null
        private set

    var away by mutableStateOf(false)
        private set

    val busy: Boolean
        get() = phase != TurnstilePhase.IDLE || away

    suspend fun exit(tapped: Rect?): Boolean {
        if (busy) return false
        val scale = systemAnimatorScale().coerceAtLeast(0f)
        if (scale == 0f) return false

        val id = begin(TurnstilePhase.OUT, tapped)
        try {
            withTimeoutOrNull((TurnstileMotion.EXIT_TIMEOUT_MS * max(1f, scale)).toLong()) {
                tick(id, scale)
            }
        } catch (error: CancellationException) {
            if (run == id) reset()
            throw error
        }

        if (run != id) return false
        clockMs = TurnstileMotion.TOTAL_MS.toFloat()
        away = true
        return true
    }

    suspend fun enter(animate: Boolean = true, force: Boolean = false) {
        if (!away && !force) return
        val scale = systemAnimatorScale().coerceAtLeast(0f)
        if (!animate || scale == 0f) return reset()

        val id = begin(TurnstilePhase.IN, tappedBounds)
        try {
            tick(id, scale)
        } finally {
            if (run == id) reset()
        }
    }

    fun reset() {
        run++
        phase = TurnstilePhase.IDLE
        clockMs = 0f
        away = false
        tappedBounds = null
    }

    private fun begin(next: TurnstilePhase, tapped: Rect?): Int {
        run++
        tappedBounds = tapped
        clockMs = 0f
        phase = next
        return run
    }

    private suspend fun tick(id: Int, scale: Float) {
        val start = withFrameNanos { it }
        while (run == id) {
            val elapsed = (withFrameNanos { it } - start) / 1_000_000f / scale.coerceAtLeast(0.01f)
            clockMs = elapsed.coerceAtMost(TurnstileMotion.TOTAL_MS.toFloat())
            if (elapsed >= TurnstileMotion.TOTAL_MS) return
        }
    }
}

/** Tracks layout coordinates without polling them on every animation frame. */
private class TileBoundsTracker {
    private var coordinates: LayoutCoordinates? = null

    fun update(layout: LayoutCoordinates) {
        coordinates = layout
    }

    fun bounds(): Rect? = coordinates?.takeIf { it.isAttached }?.boundsInRoot()
}

private fun Modifier.trackTurnstileBounds(tracker: TileBoundsTracker): Modifier =
    onGloballyPositioned { tracker.update(it) }

private class TurnstileSlot {
    var run = -1
    var onScreen = false
    var delay = 0
    var pivotX = 0f
    var pivotY = 0f

    fun prepare(state: TurnstileState, viewWidth: Int, viewHeight: Int, bounds: () -> Rect?) {
        if (run == state.run) return
        val rect = bounds() ?: run {
            onScreen = false
            return
        }

        run = state.run
        onScreen = rect.right > 0f && rect.left < viewWidth &&
            rect.bottom > 0f && rect.top < viewHeight
        if (!onScreen) return

        delay = TurnstileMotion.startDelay(
            rect.left,
            rect.top,
            viewWidth / 4f,
            TurnstileMotion.isTapped(rect, state.tappedBounds)
        )
        // Every tile hinges on the same vertical line at the left edge of the screen.
        pivotX = -rect.left
        pivotY = viewHeight / 2f - rect.top
    }
}

/** Applies the shared turnstile pose to one tile, using bounds captured once per run. */
fun Modifier.turnstile(
    state: TurnstileState,
    key: Any,
    boundsProvider: () -> Rect?
): Modifier = composed {
    val view = LocalView.current
    val slot = remember(state, key) { TurnstileSlot() }
    val currentBounds by rememberUpdatedState(boundsProvider)

    graphicsLayer {
        val currentPhase = state.phase
        if (currentPhase == TurnstilePhase.IDLE) return@graphicsLayer

        slot.prepare(state, view.width, view.height) { currentBounds() }
        if (!slot.onScreen) return@graphicsLayer

        val leaving = currentPhase == TurnstilePhase.OUT
        val start = if (leaving) slot.delay else TurnstileMotion.returnStart(slot.delay)
        val progress = ((state.clockMs - start) / TurnstileMotion.SWING_MS).coerceIn(0f, 1f)
        val pose = TurnstileMotion.pose(progress, leaving)

        rotationY = pose.rotationY
        alpha = pose.alpha
        if (size.width > 0f && size.height > 0f) {
            transformOrigin = TransformOrigin(slot.pivotX / size.width, slot.pivotY / size.height)
        }
        cameraDistance = 24f * density
    }
}

/** Convenience overload that tracks this modifier's own layout bounds. */
fun Modifier.turnstile(state: TurnstileState, key: Any): Modifier = composed {
    val tracker = remember { TileBoundsTracker() }
    trackTurnstileBounds(tracker).turnstile(state, key) { tracker.bounds() }
}
