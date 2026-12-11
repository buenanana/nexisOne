package com.nexis.one

import com.nexis.one.animations.MotionPresets

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.launch

private val StartBackground = Color(0xFF101010)
private val MetroAccent = Color(0xFF00ABA9)
private val SecondaryText = Color(0xFFBDBDBD)
private const val PREFERENCES_NAME = "nexis_one_launcher"
private const val PINNED_TILES_KEY = "pinned_tiles"

private data class LauncherApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable
)

private enum class TileSize(val columns: Int) {
    SMALL(1),
    MEDIUM(2),
    WIDE(4)
}

private data class PinnedTile(
    val packageName: String,
    val size: TileSize = TileSize.MEDIUM
)

private data class TilePlacement(
    val tile: PinnedTile,
    val column: Int,
    val row: Int
)

private data class TileBand(
    val index: Int,
    val tiles: List<TilePlacement>
)

private data class TileBounds(
    val offset: Offset,
    val size: IntSize
)

private data class TileIconLayers(
    val tileColor: Color,
    val foreground: ImageBitmap?,
    val fallback: ImageBitmap
)

private fun dominantColor(bitmap: Bitmap?): Color {
    if (bitmap == null) return MetroAccent

    val sampleStep = maxOf(1, maxOf(bitmap.width, bitmap.height) / 256)
    val counts = IntArray(32 * 32 * 32)
    val redSums = IntArray(counts.size)
    val greenSums = IntArray(counts.size)
    val blueSums = IntArray(counts.size)

    for (y in 0 until bitmap.height step sampleStep) {
        for (x in 0 until bitmap.width step sampleStep) {
            val pixel = bitmap.getPixel(x, y)
            val alpha = android.graphics.Color.alpha(pixel)
            if (alpha < 128) continue

            val red = android.graphics.Color.red(pixel)
            val green = android.graphics.Color.green(pixel)
            val blue = android.graphics.Color.blue(pixel)
            val bucket = ((red shr 3) shl 10) or ((green shr 3) shl 5) or (blue shr 3)

            counts[bucket]++
            redSums[bucket] += red
            greenSums[bucket] += green
            blueSums[bucket] += blue
        }
    }

    val dominantBucket = counts.indices.maxByOrNull { counts[it] } ?: return MetroAccent
    val count = counts[dominantBucket]
    if (count == 0) return MetroAccent

    return Color(
        red = redSums[dominantBucket].toFloat() / count / 255f,
        green = greenSums[dominantBucket].toFloat() / count / 255f,
        blue = blueSums[dominantBucket].toFloat() / count / 255f
    )
}

private fun adaptiveLayerBitmap(
    adaptiveIcon: AdaptiveIconDrawable,
    foreground: Boolean
): Bitmap? {
    val drawable = (adaptiveIcon.constantState?.newDrawable()?.mutate() as? AdaptiveIconDrawable)
        ?: adaptiveIcon
    val bitmapSize = 512
    drawable.setBounds(0, 0, bitmapSize, bitmapSize)
    val layer = (if (foreground) drawable.foreground else drawable.background) ?: return null
    layer.setBounds(0, 0, bitmapSize, bitmapSize)
    val bitmap = Bitmap.createBitmap(bitmapSize, bitmapSize, Bitmap.Config.ARGB_8888)
    layer.draw(Canvas(bitmap))
    return bitmap
}

private fun buildTileBands(tiles: List<PinnedTile>): List<TileBand> {
    val bands = mutableListOf<MutableList<TilePlacement>>()
    var occupied = Array(2) { BooleanArray(4) }
    var current = mutableListOf<TilePlacement>()
    for (tile in tiles) {
        val width = tile.size.columns
        val height = if (tile.size == TileSize.SMALL) 1 else 2
        var position: Pair<Int, Int>? = null
        val candidates = if (tile.size == TileSize.SMALL) {
            (0..3).flatMap { column -> (0..1).map { row -> column to row } }
        } else {
            (0..(2 - height)).flatMap { row ->
                (0..(4 - width)).map { column -> column to row }
            }
        }
        for ((column, row) in candidates) {
            val fits = (row until row + height).all { y ->
                (column until column + width).all { x -> !occupied[y][x] }
            }
            if (fits) {
                position = column to row
                break
            }
        }
        if (position == null) {
            if (current.isNotEmpty()) bands += current
            current = mutableListOf()
            occupied = Array(2) { BooleanArray(4) }
            position = 0 to 0
        }
        val (column, row) = position
        current += TilePlacement(tile, column, row)
        for (y in row until row + height) {
            for (x in column until column + width) occupied[y][x] = true
        }
    }
    if (current.isNotEmpty()) bands += current
    return bands.mapIndexed { index, placements -> TileBand(index, placements) }
}

class MainActivity : ComponentActivity() {
    private var resumeCount by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        resumeCount++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val launcherApps = loadLauncherApps()
        val initialPinnedTiles = loadPinnedTiles(launcherApps)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = StartBackground
                ) {
                    LauncherShell(
                        context = this,
                        apps = launcherApps,
                        initialPinnedTiles = initialPinnedTiles,
                        activityResumeCount = resumeCount,
                        onLaunchApp = ::launchApp
                    )
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadLauncherApps(): List<LauncherApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        return packageManager.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
            .mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                val appResources = runCatching {
                    packageManager.getResourcesForApplication(activityInfo.applicationInfo)
                }.getOrNull()
                fun loadDeclaredIcon(resourceId: Int): Drawable? {
                    if (resourceId == 0 || appResources == null) return null
                    return runCatching { appResources.getDrawable(resourceId, null) }.getOrNull()
                }
                val activityIcon = loadDeclaredIcon(activityInfo.icon)
                val applicationIcon = loadDeclaredIcon(activityInfo.applicationInfo.icon)
                val preferredIcon = activityIcon?.takeIf { it is AdaptiveIconDrawable }
                    ?: applicationIcon?.takeIf { it is AdaptiveIconDrawable }
                    ?: activityIcon
                    ?: applicationIcon
                    ?: resolveInfo.loadIcon(packageManager)
                LauncherApp(
                    label = resolveInfo.loadLabel(packageManager).toString(),
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    icon = preferredIcon
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun loadPinnedTiles(apps: List<LauncherApp>): List<PinnedTile> {
        val preferences = getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val savedTiles = preferences.getString(PINNED_TILES_KEY, null)
            ?: return apps.take(8).map { PinnedTile(it.packageName) }

        return runCatching {
            val saved = JSONArray(savedTiles)
            val installedPackages = apps.map { it.packageName }.toSet()
            buildList<PinnedTile> {
                for (index in 0 until saved.length()) {
                    val item = saved.optJSONObject(index) ?: continue
                    val packageName = item.optString("package")
                    if (packageName !in installedPackages) continue
                    val size = runCatching {
                        TileSize.valueOf(item.optString("size", TileSize.MEDIUM.name))
                    }.getOrDefault(TileSize.MEDIUM)
                    if (none { it.packageName == packageName }) {
                        add(PinnedTile(packageName, size))
                    }
                }
            }
        }.getOrDefault(apps.take(8).map { PinnedTile(it.packageName) })
    }

    private fun launchApp(app: LauncherApp, origin: TileBounds?) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(app.packageName, app.activityName)
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            val contentView = window.decorView.findViewById<View>(android.R.id.content)
            val options = if (origin != null) {
                ActivityOptions.makeScaleUpAnimation(
                    contentView,
                    origin.offset.x.toInt(),
                    origin.offset.y.toInt(),
                    origin.size.width.coerceAtLeast(1),
                    origin.size.height.coerceAtLeast(1)
                ).toBundle()
            } else null
            startActivity(intent, options)
        }
    }
}

@Composable
private fun LauncherShell(
    context: Context,
    apps: List<LauncherApp>,
    initialPinnedTiles: List<PinnedTile>,
    activityResumeCount: Int,
    onLaunchApp: (LauncherApp, TileBounds?) -> Unit
) {
    var currentPage by remember { mutableIntStateOf(0) }
    var startScreenEntrance by remember { mutableIntStateOf(0) }
    LaunchedEffect(activityResumeCount) {
        if (currentPage == 0) startScreenEntrance++
        currentPage = 0
    }
    LaunchedEffect(currentPage) {
        if (currentPage == 0) startScreenEntrance++
    }
    var horizontalDrag by remember { mutableFloatStateOf(0f) }
    var isTileEditing by remember { mutableStateOf(false) }
    val pinnedTiles = remember {
        mutableStateListOf<PinnedTile>().apply { addAll(initialPinnedTiles) }
    }
    val appByPackage = remember(apps) { apps.associateBy { it.packageName } }

    LaunchedEffect(pinnedTiles.toList()) {
        val saved = JSONArray()
        pinnedTiles.forEach { tile ->
            saved.put(
                JSONObject()
                    .put("package", tile.packageName)
                    .put("size", tile.size.name)
            )
        }
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PINNED_TILES_KEY, saved.toString())
            .apply()
    }

    fun pinApp(app: LauncherApp) {
        if (pinnedTiles.none { it.packageName == app.packageName }) {
            pinnedTiles.add(PinnedTile(app.packageName))
        }
    }

    fun unpinTile(tile: PinnedTile) {
        pinnedTiles.removeAll { it.packageName == tile.packageName }
    }

    fun resizeTile(tile: PinnedTile) {
        val index = pinnedTiles.indexOfFirst { it.packageName == tile.packageName }
        if (index < 0) return
        val nextSize = when (pinnedTiles[index].size) {
            TileSize.SMALL -> TileSize.MEDIUM
            TileSize.MEDIUM -> TileSize.WIDE
            TileSize.WIDE -> TileSize.SMALL
        }
        pinnedTiles[index] = pinnedTiles[index].copy(size = nextSize)
    }

    fun moveTile(fromPackage: String, targetPackage: String) {
        val fromIndex = pinnedTiles.indexOfFirst { it.packageName == fromPackage }
        val targetIndex = pinnedTiles.indexOfFirst { it.packageName == targetPackage }
        if (fromIndex < 0 || targetIndex < 0 || fromIndex == targetIndex) return
        val moved = pinnedTiles.removeAt(fromIndex)
        pinnedTiles.add(targetIndex.coerceIn(0, pinnedTiles.size), moved)
    }

    BackHandler(enabled = currentPage == 1) {
        currentPage = 0
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (!isTileEditing) {
                    Modifier.pointerInput(currentPage) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, amount -> horizontalDrag += amount },
                            onDragEnd = {
                                if (horizontalDrag < -72f) currentPage = 1
                                if (horizontalDrag > 72f) currentPage = 0
                                horizontalDrag = 0f
                            },
                            onDragCancel = { horizontalDrag = 0f }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInHorizontally(tween(420)) { width ->
                    if (targetState == 1) width / 8 else -width / 8
                }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally(tween(420)) { width ->
                        if (targetState == 1) -width / 10 else width / 10
                    })
            },
            label = "start-app-list-transition"
        ) { page ->
            val pageRotation by transition.animateFloat(
                transitionSpec = { MotionPresets.pageTurnstile() },
                label = "page-turnstile"
            ) { state ->
                when (state) {
                    EnterExitState.PreEnter -> if (page == 0) -70f else 70f
                    EnterExitState.Visible -> 0f
                    EnterExitState.PostExit -> if (page == 0) -70f else 70f
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = pageRotation
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        cameraDistance = 24f * density
                    }
            ) {
                if (page == 0) {
                    StartScreen(
                        pinnedTiles = pinnedTiles,
                        appsByPackage = appByPackage,
                        entranceKey = startScreenEntrance,
                        resetKey = activityResumeCount,
                        onLaunchApp = onLaunchApp,
                        onUnpinTile = ::unpinTile,
                        onResizeTile = ::resizeTile,
                        onMoveTile = ::moveTile,
                        onEditingChanged = { isTileEditing = it }
                    )
                } else {
                    AppListScreen(
                        apps = apps,
                        pinnedPackages = pinnedTiles.map { it.packageName }.toSet(),
                        resetKey = activityResumeCount,
                        onLaunchApp = onLaunchApp,
                        onPinApp = ::pinApp
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) { page ->
                Box(
                    modifier = Modifier
                        .size(width = if (currentPage == page) 22.dp else 6.dp, height = 6.dp)
                        .background(
                            color = if (currentPage == page) MetroAccent else SecondaryText
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StartScreen(
    pinnedTiles: List<PinnedTile>,
    appsByPackage: Map<String, LauncherApp>,
    entranceKey: Int,
    resetKey: Int,
    onLaunchApp: (LauncherApp, TileBounds?) -> Unit,
    onUnpinTile: (PinnedTile) -> Unit,
    onResizeTile: (PinnedTile) -> Unit,
    onMoveTile: (String, String) -> Unit,
    onEditingChanged: (Boolean) -> Unit
) {
    var selectedPackage by remember { mutableStateOf<String?>(null) }
    var draggedPackage by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var lastDropTargetPackage by remember { mutableStateOf<String?>(null) }
    val isEditing = selectedPackage != null
    val visibleTiles = pinnedTiles.filter { appsByPackage.containsKey(it.packageName) }
    val tileBands = remember(visibleTiles) { buildTileBands(visibleTiles) }
    val tilePlacements = remember(tileBands) {
        tileBands.flatMap { band ->
            band.tiles.map { placement ->
                placement.tile.packageName to (band.index * 2 + placement.row)
            }
        }.toMap()
    }
    val tileRows = tilePlacements
    val lastTileRow = tileRows.values.maxOrNull() ?: 0
    val tileBounds = remember { mutableStateMapOf<String, TileBounds>() }
    val listState = rememberLazyListState()
    var launchAnimationKey by remember { mutableIntStateOf(0) }
    var launchTargetPackage by remember { mutableStateOf<String?>(null) }
    var isLaunchingApp by remember { mutableStateOf(false) }
    val launchScope = rememberCoroutineScope()

    fun launchWithTransition(app: LauncherApp, origin: TileBounds?) {
        if (isLaunchingApp) return
        isLaunchingApp = true
        launchTargetPackage = app.packageName
        launchAnimationKey++
        launchScope.launch {
            delay(lastTileRow * 28L + 350L)
            onLaunchApp(app, origin)
            isLaunchingApp = false
        }
    }

    fun exitEditing() {
        selectedPackage = null
        draggedPackage = null
        dragOffset = Offset.Zero
        lastDropTargetPackage = null
        onEditingChanged(false)
    }

    BackHandler(enabled = isEditing, onBack = ::exitEditing)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .clickable(enabled = isEditing) { exitEditing() },
        contentPadding = PaddingValues(top = 34.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(tileBands, key = { "tile-band-${it.index}" }) { band ->
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cellSize = (maxWidth - 18.dp) / 4
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cellSize * 2 + 6.dp)
                ) {
                    band.tiles.forEach { placement ->
                        val tile = placement.tile
                        val app = appsByPackage[tile.packageName] ?: return@forEach
                        val isSelected = selectedPackage == tile.packageName
                        val tileWidth = cellSize * tile.size.columns + 6.dp * (tile.size.columns - 1)
                        val tileHeight = cellSize * (if (tile.size == TileSize.SMALL) 1 else 2) +
                            6.dp * (if (tile.size == TileSize.SMALL) 0 else 1)
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = cellSize * placement.column + 6.dp * placement.column,
                                    y = cellSize * placement.row + 6.dp * placement.row
                                )
                                .width(tileWidth)
                                .height(tileHeight)
                                .onGloballyPositioned { coordinates ->
                                    val position = coordinates.positionInRoot()
                                    tileBounds[tile.packageName] = TileBounds(
                                        Offset(position.x, position.y),
                                        coordinates.size
                                    )
                                }
                        ) {
                            AppTile(
                                app = app,
                                tileSize = tile.size,
                                entranceKey = entranceKey,
                                entranceStaggerMs = (tileRows[tile.packageName] ?: 0) * 32L,
                                exitAnimationKey = launchAnimationKey,
                                launchTargetPackage = launchTargetPackage,
                                resetKey = resetKey,
                                exitStaggerMs = if (tile.packageName == launchTargetPackage) {
                                    lastTileRow * 28L + 90L
                                } else {
                                    (lastTileRow - (tileRows[tile.packageName] ?: 0)).coerceAtLeast(0) * 28L +
                                        (tile.packageName.hashCode().toLong().absoluteValue % 18L)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = if (draggedPackage == tile.packageName) dragOffset.x else 0f
                                        translationY = if (draggedPackage == tile.packageName) dragOffset.y else 0f
                                        alpha = if (draggedPackage == tile.packageName) 0.82f else 1f
                                    },
                                isEditing = isEditing,
                                isSelected = isSelected,
                                onDragStart = {
                                    draggedPackage = tile.packageName
                                    dragOffset = Offset.Zero
                                    lastDropTargetPackage = null
                                },
                                onDrag = { amount ->
                                    val draggedBounds = tileBounds[tile.packageName]
                                    if (draggedBounds != null) {
                                        val nextDragOffset = dragOffset + amount
                                        dragOffset = nextDragOffset
                                        val draggedCenter = draggedBounds.offset + nextDragOffset + Offset(
                                            draggedBounds.size.width / 2f,
                                            draggedBounds.size.height / 2f
                                        )
                                        val threshold = maxOf(
                                            draggedBounds.size.width,
                                            draggedBounds.size.height
                                        ) * 0.75f
                                        val thresholdSquared = threshold * threshold
                                        val targetPackage = tileBounds.entries
                                            .asSequence()
                                            .filter { it.key != tile.packageName && pinnedTiles.any { pin -> pin.packageName == it.key } }
                                            .mapNotNull { entry ->
                                                val centerX = entry.value.offset.x + entry.value.size.width / 2f
                                                val centerY = entry.value.offset.y + entry.value.size.height / 2f
                                                val dx = draggedCenter.x - centerX
                                                val dy = draggedCenter.y - centerY
                                                val distanceSquared = dx * dx + dy * dy
                                                if (distanceSquared <= thresholdSquared) entry.key to distanceSquared else null
                                            }
                                            .minByOrNull { it.second }
                                            ?.first
                                        if (targetPackage != lastDropTargetPackage) {
                                            if (targetPackage != null) onMoveTile(tile.packageName, targetPackage)
                                            lastDropTargetPackage = targetPackage
                                        }
                                    } else {
                                        dragOffset += amount
                                    }
                                },
                                onDragEnd = {
                                    draggedPackage = null
                                    dragOffset = Offset.Zero
                                    lastDropTargetPackage = null
                                },
                                onEnterEditMode = {
                                    selectedPackage = tile.packageName
                                    onEditingChanged(true)
                                },
                                onExitEditMode = ::exitEditing,
                                onClick = { launchWithTransition(app, tileBounds[tile.packageName]) }
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 12.dp, y = (-12).dp)
                                        .size(34.dp)
                                        .background(Color.White, CircleShape)
                                        .clickable {
                                            onUnpinTile(tile)
                                            exitEditing()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Unpin ${app.label}",
                                        tint = Color.Black,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 12.dp, y = 12.dp)
                                        .size(34.dp)
                                        .background(Color.White, CircleShape)
                                        .clickable { onResizeTile(tile) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (tile.size == TileSize.WIDE) Icons.Filled.NorthWest else Icons.Filled.SouthEast,
                                        contentDescription = when (tile.size) {
                                            TileSize.WIDE -> "Resize ${app.label} to small"
                                            else -> "Resize ${app.label} larger"
                                        },
                                        tint = Color.Black,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (pinnedTiles.isEmpty()) {
            item {
                Text(
                    text = "Your Start screen is empty. Open the App list and press and hold an app to pin it here.",
                    color = SecondaryText,
                    fontSize = 15.sp
                )
            }
        }
        item {
            Text(
                text = "Swipe to see all apps",
                color = SecondaryText,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: LauncherApp,
    tileSize: TileSize,
    entranceKey: Int,
    entranceStaggerMs: Long = 0L,
    exitAnimationKey: Int = 0,
    launchTargetPackage: String? = null,
    resetKey: Int = 0,
    exitStaggerMs: Long = 0L,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    isSelected: Boolean = false,
    onDragStart: (Offset) -> Unit = {},
    onDrag: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onClick: () -> Unit
) {
    val tileIcon = remember(app.packageName) {
        val fallbackBitmap = app.icon.toBitmap(width = 96, height = 96)
        val adaptiveIcon = app.icon as? AdaptiveIconDrawable
        if (adaptiveIcon != null) {
            val backgroundBitmap = adaptiveLayerBitmap(adaptiveIcon, foreground = false)
            val foregroundBitmap = adaptiveLayerBitmap(adaptiveIcon, foreground = true)
            TileIconLayers(
                tileColor = dominantColor(backgroundBitmap),
                foreground = foregroundBitmap?.asImageBitmap(),
                fallback = fallbackBitmap.asImageBitmap()
            )
        } else {
            TileIconLayers(
                tileColor = dominantColor(fallbackBitmap),
                foreground = null,
                fallback = fallbackBitmap.asImageBitmap()
            )
        }
    }
    val compact = tileSize == TileSize.SMALL
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val entranceRotation = remember(app.packageName) { Animatable(24f) }
    val entranceAlpha = remember(app.packageName) { Animatable(0f) }
    val launchRotation = remember(app.packageName) { Animatable(0f) }
    val launchAlpha = remember(app.packageName) { Animatable(1f) }
    val launchScale = remember(app.packageName) { Animatable(1f) }
    val launchTranslationX = remember(app.packageName) { Animatable(0f) }
    val launchTranslationY = remember(app.packageName) { Animatable(0f) }
    val exitDistanceX = with(LocalDensity.current) { 28.dp.toPx() }
    val exitDistanceY = with(LocalDensity.current) { 24.dp.toPx() }
    val exitDirection = if (app.packageName.hashCode() % 2 == 0) 1f else -1f
    val exitTilt = if (app.packageName.hashCode() % 3 == 0) 1f else -1f
    val isLaunchTarget = app.packageName == launchTargetPackage
    LaunchedEffect(resetKey) {
        if (exitAnimationKey > 0) {
            delay(exitStaggerMs)
            launch { launchAlpha.animateTo(1f, animationSpec = tween(220, easing = LinearOutSlowInEasing)) }
            launch { launchScale.animateTo(1f, animationSpec = tween(220, easing = LinearOutSlowInEasing)) }
            launch { launchTranslationX.animateTo(0f, animationSpec = tween(220, easing = LinearOutSlowInEasing)) }
            launch { launchTranslationY.animateTo(0f, animationSpec = tween(220, easing = LinearOutSlowInEasing)) }
            launchRotation.animateTo(0f, animationSpec = tween(220, easing = LinearOutSlowInEasing))
        } else {
            launchRotation.snapTo(0f)
            launchAlpha.snapTo(1f)
            launchScale.snapTo(1f)
            launchTranslationX.snapTo(0f)
            launchTranslationY.snapTo(0f)
        }
    }
    LaunchedEffect(exitAnimationKey) {
        if (exitAnimationKey > 0) {
            launchRotation.snapTo(0f)
            launchAlpha.snapTo(1f)
            launchScale.snapTo(1f)
            launchTranslationX.snapTo(0f)
            launchTranslationY.snapTo(0f)
            delay(exitStaggerMs)
            val duration = 220
            launch { launchAlpha.animateTo(0f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
            if (isLaunchTarget) {
                launch { launchScale.animateTo(1.28f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launch { launchTranslationY.animateTo(-exitDistanceY * 0.55f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launchRotation.animateTo(-12f, animationSpec = tween(duration, easing = FastOutLinearInEasing))
            } else {
                launch { launchScale.animateTo(0.78f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launch { launchTranslationX.animateTo(exitDistanceX * exitDirection, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launch { launchTranslationY.animateTo(exitDistanceY * exitTilt, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launchRotation.animateTo(96f * exitDirection, animationSpec = tween(duration, easing = FastOutLinearInEasing))
            }
        }
    }
    LaunchedEffect(entranceKey, app.packageName, entranceStaggerMs) {
        entranceRotation.snapTo(MotionPresets.tileEntranceStartAngle)
        entranceAlpha.snapTo(0f)
        delay(entranceStaggerMs)
        launch {
            entranceAlpha.animateTo(
                1f,
                animationSpec = MotionPresets.pageTurnstile()
            )
        }
        entranceRotation.animateTo(
            0f,
            animationSpec = MotionPresets.pageTurnstile()
        )
    }
    val selectionScale by animateFloatAsState(
        targetValue = if (isSelected) 1.035f else 1f,
        animationSpec = tween(180),
        label = "tile-selection-scale"
    )
    var showingBack by remember(app.packageName) { mutableStateOf(false) }
    val flipEnabled = !compact && !isEditing

    LaunchedEffect(app.packageName, tileSize, isEditing) {
        if (!flipEnabled) {
            showingBack = false
        } else {
            val stagger = app.packageName.hashCode().toLong().absoluteValue % MotionPresets.flipStaggerRangeMs
            delay(MotionPresets.flipInitialDelayMs + stagger)
            while (true) {
                showingBack = !showingBack
                delay(MotionPresets.flipIntervalMs + stagger / 2L)
            }
        }
    }

    val flipRotation by animateFloatAsState(
        targetValue = if (showingBack) 180f else 0f,
        animationSpec = MotionPresets.tileFlip(),
        label = "tile-3d-flip"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = selectionScale * launchScale.value
                scaleY = selectionScale * launchScale.value
                rotationY = entranceRotation.value + launchRotation.value
                transformOrigin = TransformOrigin(0f, 0.5f)
                alpha = entranceAlpha.value * launchAlpha.value
                translationY = launchTranslationY.value
                cameraDistance = 24f * density
            }
            .background(tileIcon.tileColor)
            .then(
                if (isSelected) {
                    Modifier.pointerInput(app.packageName) {
                        detectDragGestures(
                            onDragStart = { currentOnDragStart(it) },
                            onDrag = { change, amount ->
                                change.consume()
                                currentOnDrag(amount)
                            },
                            onDragEnd = { currentOnDragEnd() },
                            onDragCancel = { currentOnDragEnd() }
                        )
                    }
                } else {
                    Modifier.combinedClickable(
                        onClick = {
                            if (isEditing) onExitEditMode() else onClick()
                        },
                        onLongClick = onEnterEditMode
                    )
                }
            )
    ) {
        if (flipRotation < 90f || compact) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationX = if (compact) 0f else flipRotation
                        cameraDistance = 18f * density
                    }
                ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val foregroundSize = maxHeight * 0.82f
                    Image(
                        bitmap = tileIcon.foreground ?: tileIcon.fallback,
                        contentDescription = app.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(foregroundSize)
                            .align(Alignment.Center)
                    )
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = if (compact) 9.sp else 14.sp,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(if (compact) 6.dp else 12.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationX = flipRotation - 180f
                        cameraDistance = 18f * density
                    }
                    .padding(if (tileSize == TileSize.WIDE) 16.dp else 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = app.label.uppercase(),
                    color = Color.White,
                    fontSize = if (tileSize == TileSize.WIDE) 19.sp else 15.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "TAP TO OPEN",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppListScreen(
    apps: List<LauncherApp>,
    pinnedPackages: Set<String>,
    resetKey: Int,
    onLaunchApp: (LauncherApp, TileBounds?) -> Unit,
    onPinApp: (LauncherApp) -> Unit
) {
    var selectedApp by remember { mutableStateOf<LauncherApp?>(null) }
    var launchAnimationKey by remember { mutableIntStateOf(0) }
    var launchTargetPackage by remember { mutableStateOf<String?>(null) }
    var isLaunchingApp by remember { mutableStateOf(false) }
    val launchScope = rememberCoroutineScope()
    fun launchWithTransition(app: LauncherApp, origin: TileBounds?) {
        if (isLaunchingApp) return
        isLaunchingApp = true
        launchTargetPackage = app.packageName
        launchAnimationKey++
        launchScope.launch {
            delay(500L)
            onLaunchApp(app, origin)
            isLaunchingApp = false
        }
    }
    var showLetterPicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }
    val groupedApps = remember(filteredApps) {
        filteredApps.groupBy { app ->
            val first = app.label.firstOrNull()
            if (first?.isLetter() == true) first.lowercaseChar().toString() else "#"
        }.toSortedMap()
    }
    val sectionIndices = remember(groupedApps) {
        buildMap {
            var index = 0
            groupedApps.forEach { (letter, letterApps) ->
                put(letter, index)
                index += 1 + letterApps.size
            }
        }
    }
    val alphabet = ('a'..'z').map { it.toString() } + "#"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp)
    ) {
        Text(
            text = "APPS",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 28.dp, bottom = 12.dp)
        )

        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            placeholder = { Text("Search apps", color = SecondaryText) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search apps",
                    tint = MetroAccent
                )
            },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF202020),
                unfocusedContainerColor = Color(0xFF202020),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = MetroAccent,
                focusedIndicatorColor = MetroAccent,
                unfocusedIndicatorColor = SecondaryText
            )
        )

        Box(modifier = Modifier.weight(1f)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 56.dp)
        ) {
            if (groupedApps.isEmpty()) {
                item {
                    Text(
                        text = if (searchQuery.isBlank()) "No apps available" else "No apps found",
                        color = SecondaryText,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 20.dp)
                    )
                }
            }
            groupedApps.forEach { (letter, letterApps) ->
                item(key = "header-$letter") {
                    Text(
                        text = letter,
                        color = MetroAccent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 4.dp)
                            .border(1.dp, MetroAccent)
                            .clickable { showLetterPicker = true }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                items(letterApps, key = { it.packageName }) { app ->
                    AppListItem(
                        app = app,
                        exitAnimationKey = launchAnimationKey,
                        resetKey = resetKey,
                        exitStaggerMs = if (app.packageName == launchTargetPackage) {
                            250L
                        } else {
                            (8 - filteredApps.indexOf(app).coerceAtMost(8)) * 22L
                        },
                        onClick = { origin -> launchWithTransition(app, origin) },
                        onLongClick = { selectedApp = app }
                    )
                }
            }
        }
        if (showLetterPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    alphabet.chunked(4).forEach { rowLetters ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowLetters.forEach { letter ->
                                val available = letter in sectionIndices
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(
                                            if (available) MetroAccent.copy(alpha = 0.18f)
                                            else Color.White.copy(alpha = 0.035f)
                                        )
                                        .clickable(enabled = available) {
                                            showLetterPicker = false
                                            sectionIndices[letter]?.let { target ->
                                                coroutineScope.launch {
                                                    listState.animateScrollToItem(target)
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = letter,
                                        color = if (available) MetroAccent else SecondaryText.copy(alpha = 0.35f),
                                        fontSize = 25.sp,
                                        fontWeight = FontWeight.Light
                                    )
                                }
                            }
                            repeat(4 - rowLetters.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        }
    }

    selectedApp?.let { app ->
        val isPinned = app.packageName in pinnedPackages
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text(app.label) },
            text = {
                Text(
                    if (isPinned) "This app is already pinned to Start."
                    else "Add this app to your Start screen?"
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isPinned,
                    onClick = {
                        onPinApp(app)
                        selectedApp = null
                    }
                ) {
                    Text(if (isPinned) "Already pinned" else "Pin to Start")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedApp = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppListItem(
    app: LauncherApp,
    exitAnimationKey: Int = 0,
    resetKey: Int = 0,
    exitStaggerMs: Long = 0L,
    onClick: (TileBounds?) -> Unit,
    onLongClick: () -> Unit
) {
    var itemBounds by remember(app.packageName) { mutableStateOf<TileBounds?>(null) }
    val iconBitmap = remember(app.packageName) {
        app.icon.toBitmap(width = 96, height = 96).asImageBitmap()
    }

    val launchRotation = remember(app.packageName) { Animatable(0f) }
    val launchAlpha = remember(app.packageName) { Animatable(1f) }
    val launchScale = remember(app.packageName) { Animatable(1f) }
    val launchTranslationX = remember(app.packageName) { Animatable(0f) }
    val launchTranslationY = remember(app.packageName) { Animatable(0f) }
    val exitDistanceX = with(LocalDensity.current) { 22.dp.toPx() }
    val exitDistanceY = with(LocalDensity.current) { 14.dp.toPx() }
    val exitDirection = if (app.packageName.hashCode() % 2 == 0) 1f else -1f
    val isLaunchTarget = exitStaggerMs == 250L
    LaunchedEffect(resetKey) {
        if (exitAnimationKey > 0) {
            delay(exitStaggerMs)
            launch { launchAlpha.animateTo(1f, animationSpec = tween(210, easing = LinearOutSlowInEasing)) }
            launch { launchScale.animateTo(1f, animationSpec = tween(210, easing = LinearOutSlowInEasing)) }
            launch { launchTranslationX.animateTo(0f, animationSpec = tween(210, easing = LinearOutSlowInEasing)) }
            launch { launchTranslationY.animateTo(0f, animationSpec = tween(210, easing = LinearOutSlowInEasing)) }
            launchRotation.animateTo(0f, animationSpec = tween(210, easing = LinearOutSlowInEasing))
        } else {
            launchRotation.snapTo(0f)
            launchAlpha.snapTo(1f)
            launchScale.snapTo(1f)
            launchTranslationX.snapTo(0f)
            launchTranslationY.snapTo(0f)
        }
    }
    LaunchedEffect(exitAnimationKey) {
        if (exitAnimationKey > 0) {
            launchRotation.snapTo(0f)
            launchAlpha.snapTo(1f)
            launchScale.snapTo(1f)
            launchTranslationX.snapTo(0f)
            launchTranslationY.snapTo(0f)
            delay(exitStaggerMs)
            val duration = 210
            launch { launchAlpha.animateTo(0f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
            if (isLaunchTarget) {
                launch { launchScale.animateTo(1.24f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launchRotation.animateTo(-10f, animationSpec = tween(duration, easing = FastOutLinearInEasing))
            } else {
                launch { launchScale.animateTo(0.84f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launch { launchTranslationX.animateTo(exitDistanceX * exitDirection, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launch { launchTranslationY.animateTo(exitDistanceY, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launchRotation.animateTo(92f * exitDirection, animationSpec = tween(duration, easing = FastOutLinearInEasing))
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                itemBounds = TileBounds(position, coordinates.size)
            }
            .graphicsLayer {
                rotationY = launchRotation.value
                scaleX = launchScale.value
                scaleY = launchScale.value
                alpha = launchAlpha.value
                translationY = launchTranslationY.value
                transformOrigin = TransformOrigin(0f, 0.5f)
                cameraDistance = 24f * density
            }
            .combinedClickable(
                onClick = { onClick(itemBounds) },
                onLongClick = onLongClick
            )
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            bitmap = iconBitmap,
            contentDescription = app.label,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 17.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
