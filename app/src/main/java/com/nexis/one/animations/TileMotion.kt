package com.nexis.one.animations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.State
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/**
 * Owns the animated values and lifecycle for a single Start-screen tile.
 * Kept separate from the tile's visual composable so motion can be tuned centrally.
 */
class TileMotionState internal constructor(
    val entranceRotation: Animatable<Float, *>,
    val entranceAlpha: Animatable<Float, *>,
    val launchRotation: Animatable<Float, *>,
    val launchAlpha: Animatable<Float, *>,
    val launchScale: Animatable<Float, *>,
    val launchTranslationY: Animatable<Float, *>,
    val flipRotation: State<Float>,
    val pressScale: State<Float>,
    val pressTilt: State<Float>,
    val interactionSource: MutableInteractionSource
)

@Composable
fun rememberTileMotionState(
    appKey: String,
    entranceKey: Int,
    entranceStaggerMs: Long,
    exitAnimationKey: Int,
    resetKey: Int,
    exitStaggerMs: Long,
    isLaunchTarget: Boolean,
    flipEnabled: Boolean
): TileMotionState {
    val entranceRotation = remember(appKey) { Animatable(MotionPresets.tileEntranceStartAngle) }
    val entranceAlpha = remember(appKey) { Animatable(0f) }
    val launchRotation = remember(appKey) { Animatable(0f) }
    val launchAlpha = remember(appKey) { Animatable(1f) }
    val launchScale = remember(appKey) { Animatable(1f) }
    val launchTranslationY = remember(appKey) { Animatable(0f) }
    val interactionSource = remember(appKey) { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale = animateFloatAsState(
        targetValue = if (pressed) MotionPresets.tilePressScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tile-press-scale"
    )
    val pressTilt = animateFloatAsState(
        targetValue = if (pressed) MotionPresets.tilePressTiltDegrees else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tile-press-tilt"
    )
    val exitDistanceY = with(LocalDensity.current) { 24.dp.toPx() }
    val exitDirection = if (appKey.hashCode() % 2 == 0) 1f else -1f
    val exitTilt = if (appKey.hashCode() % 3 == 0) 1f else -1f

    LaunchedEffect(resetKey) {
        if (exitAnimationKey > 0) {
            delay(exitStaggerMs)
            launch { launchAlpha.animateTo(1f, MotionPresets.tileSettle()) }
            launch { launchScale.animateTo(1f, MotionPresets.tileSettle()) }
            launch { launchTranslationY.animateTo(0f, MotionPresets.tileSettle()) }
            launchRotation.animateTo(0f, MotionPresets.tileSettle())
        } else {
            launchRotation.snapTo(0f)
            launchAlpha.snapTo(1f)
            launchScale.snapTo(1f)
            launchTranslationY.snapTo(0f)
        }
    }

    LaunchedEffect(exitAnimationKey) {
        if (exitAnimationKey > 0) {
            launchRotation.snapTo(0f)
            launchAlpha.snapTo(1f)
            launchScale.snapTo(1f)
            launchTranslationY.snapTo(0f)
            delay(exitStaggerMs)
            launch { launchAlpha.animateTo(0f, MotionPresets.tileExit()) }
            if (isLaunchTarget) {
                launch { launchScale.animateTo(1.28f, MotionPresets.tileExit()) }
                launch { launchTranslationY.animateTo(-exitDistanceY * 0.55f, MotionPresets.tileExit()) }
                launchRotation.animateTo(-12f, MotionPresets.tileExit())
            } else {
                launch { launchScale.animateTo(0.78f, MotionPresets.tileExit()) }
                launch { launchTranslationY.animateTo(exitDistanceY * exitTilt, MotionPresets.tileExit()) }
                launchRotation.animateTo(96f * exitDirection, MotionPresets.tileExit())
            }
        }
    }

    LaunchedEffect(entranceKey, appKey, entranceStaggerMs) {
        entranceRotation.snapTo(MotionPresets.tileEntranceStartAngle)
        entranceAlpha.snapTo(0f)
        delay(entranceStaggerMs)
        launch { entranceAlpha.animateTo(1f, MotionPresets.tileEntrance()) }
        entranceRotation.animateTo(0f, MotionPresets.tileEntrance())
    }

    val flipStagger = appKey.hashCode().toLong().absoluteValue % MotionPresets.flipStaggerRangeMs
    val showingBack = remember(appKey) { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(appKey, flipEnabled) {
        if (!flipEnabled) {
            showingBack.value = false
        } else {
            delay(MotionPresets.flipInitialDelayMs + flipStagger)
            while (true) {
                showingBack.value = !showingBack.value
                delay(MotionPresets.flipIntervalMs + flipStagger / 2L)
            }
        }
    }
    val flipRotation = animateFloatAsState(
        targetValue = if (showingBack.value) 180f else 0f,
        animationSpec = MotionPresets.tileFlip(),
        label = "tile-3d-flip"
    )

    return TileMotionState(
        entranceRotation, entranceAlpha, launchRotation, launchAlpha, launchScale,
        launchTranslationY, flipRotation, pressScale, pressTilt, interactionSource
    )
}
