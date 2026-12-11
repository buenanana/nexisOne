package com.nexis.one.animations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/**
 * Motion state for one Start tile. Visual transforms stay in AppTile;
 * animation timing and choreography live here.
 */
class TileMotionState internal constructor(
    val entranceRotation: Animatable<Float, *>,
    val entranceRotationZ: Animatable<Float, *>,
    val entranceTranslationX: Animatable<Float, *>,
    val entranceAlpha: Animatable<Float, *>,
    val launchRotation: Animatable<Float, *>,
    val launchRotationX: Animatable<Float, *>,
    val launchRotationZ: Animatable<Float, *>,
    val launchAlpha: Animatable<Float, *>,
    val launchScale: Animatable<Float, *>,
    val launchTranslationX: Animatable<Float, *>,
    val launchTranslationY: Animatable<Float, *>,
    val launchTranslationZ: Animatable<Float, *>,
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
    val density = LocalDensity.current
    val entranceDistanceX = with(density) { 44.dp.toPx() }
    val exitDistanceX = with(density) { 46.dp.toPx() }
    val exitDistanceY = with(density) { 22.dp.toPx() }
    val depthDistance = with(density) { 96.dp.toPx() }

    val entranceRotation = remember(appKey) { Animatable(MotionPresets.tileEntranceStartAngle) }
    val entranceRotationZ = remember(appKey) { Animatable(-9f) }
    val entranceTranslationX = remember(appKey) { Animatable(-entranceDistanceX) }
    val entranceAlpha = remember(appKey) { Animatable(0f) }

    val launchRotation = remember(appKey) { Animatable(0f) }
    val launchRotationX = remember(appKey) { Animatable(0f) }
    val launchRotationZ = remember(appKey) { Animatable(0f) }
    val launchAlpha = remember(appKey) { Animatable(1f) }
    val launchScale = remember(appKey) { Animatable(1f) }
    val launchTranslationX = remember(appKey) { Animatable(0f) }
    val launchTranslationY = remember(appKey) { Animatable(0f) }
    val launchTranslationZ = remember(appKey) { Animatable(0f) }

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

    val exitDirection = if (appKey.hashCode() % 2 == 0) 1f else -1f
    val exitTilt = if (appKey.hashCode() % 3 == 0) 1f else -1f

    LaunchedEffect(resetKey) {
        if (exitAnimationKey > 0) {
            delay(exitStaggerMs)
            launch { launchAlpha.animateTo(1f, MotionPresets.tileSettle()) }
            launch { launchScale.animateTo(1f, MotionPresets.tileSettle()) }
            launch { launchTranslationX.animateTo(0f, MotionPresets.tileSettle()) }
            launch { launchTranslationY.animateTo(0f, MotionPresets.tileSettle()) }
            launch { launchTranslationZ.animateTo(0f, MotionPresets.tileSettle()) }
            launch { launchRotationX.animateTo(0f, MotionPresets.tileSettle()) }
            launch { launchRotationZ.animateTo(0f, MotionPresets.tileSettle()) }
            launchRotation.animateTo(0f, MotionPresets.tileSettle())
        } else {
            launchRotation.snapTo(0f)
            launchRotationX.snapTo(0f)
            launchRotationZ.snapTo(0f)
            launchAlpha.snapTo(1f)
            launchScale.snapTo(1f)
            launchTranslationX.snapTo(0f)
            launchTranslationY.snapTo(0f)
            launchTranslationZ.snapTo(0f)
        }
    }

    LaunchedEffect(exitAnimationKey) {
        if (exitAnimationKey > 0) {
            launchRotation.snapTo(0f)
            launchRotationX.snapTo(0f)
            launchRotationZ.snapTo(0f)
            launchAlpha.snapTo(1f)
            launchScale.snapTo(1f)
            launchTranslationX.snapTo(0f)
            launchTranslationY.snapTo(0f)
            launchTranslationZ.snapTo(0f)
            delay(exitStaggerMs)
            if (isLaunchTarget) {
                launch { launchAlpha.animateTo(0.18f, MotionPresets.tileExit()) }
                launch { launchScale.animateTo(1.42f, MotionPresets.tileExit()) }
                launch { launchTranslationZ.animateTo(depthDistance, MotionPresets.tileExit()) }
                launch { launchRotationX.animateTo(-7f, MotionPresets.tileExit()) }
                launchRotation.animateTo(-22f, MotionPresets.tileExit())
            } else {
                launch { launchAlpha.animateTo(0f, MotionPresets.tileExit()) }
                launch { launchScale.animateTo(0.68f, MotionPresets.tileExit()) }
                launch { launchTranslationX.animateTo(exitDistanceX * exitDirection, MotionPresets.tileExit()) }
                launch { launchTranslationY.animateTo(exitDistanceY * exitTilt, MotionPresets.tileExit()) }
                launch { launchTranslationZ.animateTo(-depthDistance, MotionPresets.tileExit()) }
                launch { launchRotationX.animateTo(10f * exitTilt, MotionPresets.tileExit()) }
                launch { launchRotationZ.animateTo(11f * exitDirection, MotionPresets.tileExit()) }
                launchRotation.animateTo(84f * exitDirection, MotionPresets.tileExit())
            }
        }
    }

    LaunchedEffect(entranceKey, appKey, entranceStaggerMs) {
        entranceRotation.snapTo(MotionPresets.tileEntranceStartAngle)
        entranceRotationZ.snapTo(-9f)
        entranceTranslationX.snapTo(-entranceDistanceX)
        entranceAlpha.snapTo(0f)
        delay(entranceStaggerMs)
        launch { entranceAlpha.animateTo(1f, MotionPresets.tileEntrance()) }
        launch { entranceTranslationX.animateTo(0f, MotionPresets.tileEntrance()) }
        launch { entranceRotationZ.animateTo(0f, MotionPresets.tileEntrance()) }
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
        entranceRotation, entranceRotationZ, entranceTranslationX, entranceAlpha,
        launchRotation, launchRotationX, launchRotationZ, launchAlpha, launchScale,
        launchTranslationX, launchTranslationY, launchTranslationZ,
        flipRotation, pressScale, pressTilt, interactionSource
    )
}
