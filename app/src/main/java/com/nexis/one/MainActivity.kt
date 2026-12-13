package com.nexis.one

import com.nexis.one.animations.MotionPresets
import com.nexis.one.animations.rememberTileMotionState
import com.nexis.one.animations.TurnstileState
import com.nexis.one.animations.turnstile

import android.Manifest
import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.IntentFilter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.provider.Settings
import android.provider.ContactsContract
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.launch

private val StartBackground = Color(0xFF000000)
private val MetroAccent = Color(0xFF00ABA9)
private val LocalMetroAccent = compositionLocalOf { MetroAccent }
private val LocalAccentTilesEnabled = compositionLocalOf { true }
private val LocalUiBackground = compositionLocalOf { Color(0xFF000000) }
private val LocalPrimaryText = compositionLocalOf { Color.White }
private val LocalSecondaryText = compositionLocalOf { Color(0xFFBDBDBD) }
private val LocalUiSurface = compositionLocalOf { Color(0xFF202020) }
private val LocalTileLabelsVisible = compositionLocalOf { true }
private val LocalTileTransparency = compositionLocalOf { 0f }
private val LocalTileCornerRadiusPx = compositionLocalOf { 0f }
private val LocalTileStyle = compositionLocalOf { "metro" }
private val LocalSetTileLabelsVisible = compositionLocalOf<(Boolean) -> Unit> { {} }
private val LocalSetTileTransparency = compositionLocalOf<(Float) -> Unit> { {} }
private val LocalSetTileCornerRadius = compositionLocalOf<(Float) -> Unit> { {} }
private val LocalSetTileStyle = compositionLocalOf<(String) -> Unit> { {} }
private const val THEME_MODE_KEY = "theme_mode"
private const val TILE_STYLE_KEY = "tile_style"
private const val TILE_TRANSPARENCY_KEY = "tile_transparency"
private const val TILE_LABELS_VISIBLE_KEY = "tile_labels_visible"
private const val TILE_CORNER_RADIUS_KEY = "tile_corner_radius_px"
private const val START_WALLPAPER_KEY = "start_wallpaper_uri"
private const val START_BLUR_KEY = "start_background_blur"
private const val START_DIMMING_KEY = "start_background_dimming"
private const val START_BACKGROUND_TYPE_KEY = "start_background_type"

private fun contrastingTextColor(background: Color): Color {
    fun linearize(channel: Float): Float = if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).let { it * it * it }
    val luminance = 0.2126f * linearize(background.red) + 0.7152f * linearize(background.green) + 0.0722f * linearize(background.blue)
    val whiteContrast = 1.05f / (luminance + 0.05f)
    val darkContrast = (luminance + 0.05f) / (0.0056f + 0.05f)
    return if (darkContrast >= whiteContrast) Color(0xFF111111) else Color.White
}
private val PresetAccentColors = listOf(
    Color(0xFF00ABA9), // Teal
    Color(0xFF0078D7), // Blue
    Color(0xFF6A00FF), // Violet
    Color(0xFFE3008C), // Magenta
    Color(0xFFE74856), // Red
    Color(0xFFFF8C00), // Orange
    Color(0xFFFFC000), // Amber
    Color(0xFF107C10)  // Green
)
private const val ACCENT_COLOR_KEY = "accent_color"
private const val ACCENT_TILES_ENABLED_KEY = "accent_tiles_enabled"
private val SecondaryText = Color(0xFFBDBDBD)
private const val PREFERENCES_NAME = "nexis_one_launcher"
private const val PINNED_TILES_KEY = "pinned_tiles"

private data class LauncherApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable,
    val isContactsApp: Boolean = false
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
    private var installedLauncherApps by mutableStateOf<List<LauncherApp>>(emptyList())
    private var resumeCount by mutableIntStateOf(0)
    private var windowHasFocus by mutableStateOf(false)
    private var returnAnimationPending by mutableStateOf(false)
    private var lostFocusSinceLaunch by mutableStateOf(false)
    private var notificationAccessEnabled by mutableStateOf(false)
    private var contactsPermissionGranted by mutableStateOf(false)
    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            installedLauncherApps = loadLauncherApps()
        }
    }
    private var packageChangeReceiverRegistered = false
    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> contactsPermissionGranted = granted }

    override fun onResume() {
        super.onResume()
        resumeCount++
        notificationAccessEnabled = isNotificationListenerEnabled()
        contactsPermissionGranted = checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        val component = ComponentName(this, NexisNotificationListenerService::class.java).flattenToString()
        return enabled.split(':').contains(component)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        windowHasFocus = hasFocus

        if (returnAnimationPending && !hasFocus) {            lostFocusSinceLaunch = true
        } else if (returnAnimationPending && hasFocus && lostFocusSinceLaunch) {
        }
    }

    private fun completeReturnAnimation() {
        returnAnimationPending = false
        lostFocusSinceLaunch = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        contactsPermissionGranted = checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        installedLauncherApps = loadLauncherApps()
        val initialPinnedTiles = loadPinnedTiles(installedLauncherApps)
        registerPackageChangeReceiver()

        setContent {
            val preferences = getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            var accentColor by remember {
                mutableStateOf(
                    Color(preferences.getInt(ACCENT_COLOR_KEY, MetroAccent.toArgb()))
                )
            }
            var accentTilesEnabled by remember {
                mutableStateOf(preferences.getBoolean(ACCENT_TILES_ENABLED_KEY, true))
            }
            var themeMode by remember { mutableStateOf(preferences.getString(THEME_MODE_KEY, "system") ?: "system") }
            var tileStyle by remember { mutableStateOf(preferences.getString(TILE_STYLE_KEY, "metro") ?: "metro") }
            var tileTransparency by remember { mutableFloatStateOf(preferences.getFloat(TILE_TRANSPARENCY_KEY, 0f)) }
            var tileLabelsVisible by remember { mutableStateOf(preferences.getBoolean(TILE_LABELS_VISIBLE_KEY, true)) }
            var tileCornerRadiusPx by remember { mutableFloatStateOf(preferences.getFloat(TILE_CORNER_RADIUS_KEY, 0f)) }
            var startWallpaperUri by remember { mutableStateOf(preferences.getString(START_WALLPAPER_KEY, null)) }
            var startBackgroundBlur by remember { mutableFloatStateOf(preferences.getFloat(START_BLUR_KEY, 0f)) }
            var startBackgroundDimming by remember { mutableFloatStateOf(preferences.getFloat(START_DIMMING_KEY, 0.25f)) }
            var startBackgroundType by remember { mutableStateOf(preferences.getString(START_BACKGROUND_TYPE_KEY, "fullscreen") ?: "fullscreen") }
            val darkTheme = when (themeMode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
            val uiBackground = if (darkTheme) Color(0xFF000000) else Color(0xFFF4F4F4)
            val primaryText = if (darkTheme) Color.White else Color(0xFF171717)
            val secondaryText = if (darkTheme) Color(0xFFBDBDBD) else Color(0xFF626262)
            val uiSurface = if (darkTheme) Color(0xFF202020) else Color(0xFFE8E8E8)
            val appColorScheme = if (darkTheme) {
                darkColorScheme(primary = accentColor, background = uiBackground, surface = uiSurface, onBackground = primaryText, onSurface = primaryText)
            } else {
                lightColorScheme(primary = accentColor, background = uiBackground, surface = uiSurface, onBackground = primaryText, onSurface = primaryText)
            }
            MaterialTheme(colorScheme = appColorScheme) {
                CompositionLocalProvider(
                    LocalMetroAccent provides accentColor,
                    LocalAccentTilesEnabled provides accentTilesEnabled,
                    LocalUiBackground provides uiBackground,
                    LocalPrimaryText provides primaryText,
                    LocalSecondaryText provides secondaryText,
                    LocalUiSurface provides uiSurface,
                    LocalTileLabelsVisible provides tileLabelsVisible,
                    LocalTileTransparency provides tileTransparency,
                    LocalTileCornerRadiusPx provides tileCornerRadiusPx,
                    LocalTileStyle provides tileStyle,
                    LocalSetTileLabelsVisible provides { value ->
                        tileLabelsVisible = value
                        preferences.edit().putBoolean(TILE_LABELS_VISIBLE_KEY, value).apply()
                    },
                    LocalSetTileTransparency provides { value ->
                        tileTransparency = value
                        preferences.edit().putFloat(TILE_TRANSPARENCY_KEY, value).apply()
                    },
                    LocalSetTileCornerRadius provides { value ->
                        tileCornerRadiusPx = value
                        preferences.edit().putFloat(TILE_CORNER_RADIUS_KEY, value).apply()
                    },
                    LocalSetTileStyle provides { value ->
                        tileStyle = value
                        preferences.edit().putString(TILE_STYLE_KEY, value).apply()
                    }
                ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = uiBackground
                ) {
                    LauncherShell(
                        context = this,
                        apps = installedLauncherApps,
                        initialPinnedTiles = initialPinnedTiles,
                        activityResumeCount = resumeCount,
                        windowHasFocus = windowHasFocus,
                        returnAnimationPending = returnAnimationPending,
                        lostFocusSinceLaunch = lostFocusSinceLaunch,
                        notificationAccessEnabled = notificationAccessEnabled,
                        contactsPermissionGranted = contactsPermissionGranted,
                        onRequestContactsPermission = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                        onLaunchApp = ::launchApp,
                        onReturnAnimationFinished = ::completeReturnAnimation,
                        accentColor = accentColor,
                        onAccentColorChange = { selected ->
                            accentColor = selected
                            preferences.edit().putInt(ACCENT_COLOR_KEY, selected.toArgb()).apply()
                        },
                        accentTilesEnabled = accentTilesEnabled,
                        onAccentTilesEnabledChange = { enabled ->
                            accentTilesEnabled = enabled
                            preferences.edit().putBoolean(ACCENT_TILES_ENABLED_KEY, enabled).apply()
                        },
                        themeMode = themeMode,
                        onThemeModeChange = { mode ->
                            themeMode = mode
                            preferences.edit().putString(THEME_MODE_KEY, mode).apply()
                        },
                        wallpaperUri = startWallpaperUri,
                        onWallpaperChange = { uri ->
                            startWallpaperUri = uri
                            preferences.edit().putString(START_WALLPAPER_KEY, uri).apply()
                        },
                        backgroundBlur = startBackgroundBlur,
                        onBackgroundBlurChange = { value ->
                            startBackgroundBlur = value
                            preferences.edit().putFloat(START_BLUR_KEY, value).apply()
                        },
                        backgroundDimming = startBackgroundDimming,
                        onBackgroundDimmingChange = { value ->
                            startBackgroundDimming = value
                            preferences.edit().putFloat(START_DIMMING_KEY, value).apply()
                        },
                        backgroundType = startBackgroundType,
                        onBackgroundTypeChange = { value ->
                            startBackgroundType = value
                            preferences.edit().putString(START_BACKGROUND_TYPE_KEY, value).apply()
                        }
                    )
                }
                }
            }
        }
    }

    private fun registerPackageChangeReceiver() {
        if (packageChangeReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(packageChangeReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(packageChangeReceiver, filter)
        }
        packageChangeReceiverRegistered = true
    }

    override fun onDestroy() {
        if (packageChangeReceiverRegistered) {
            unregisterReceiver(packageChangeReceiver)
            packageChangeReceiverRegistered = false
        }
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun loadLauncherApps(): List<LauncherApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val contactsPackages = listOf(
            Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI),
            Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
        ).flatMap { intent ->
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { it.activityInfo?.packageName }
        }.toSet()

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
                    icon = preferredIcon,
                    isContactsApp = activityInfo.packageName in contactsPackages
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

    private fun launchApp(app: LauncherApp, origin: TileBounds?, animateReturn: Boolean) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(app.packageName, app.activityName)
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (animateReturn) {
            returnAnimationPending = true
            lostFocusSinceLaunch = false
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
        }.onFailure {
            if (animateReturn) completeReturnAnimation()
        }
    }
}

@Composable
private fun LauncherShell(
    context: Context,
    apps: List<LauncherApp>,
    initialPinnedTiles: List<PinnedTile>,
    activityResumeCount: Int,
    windowHasFocus: Boolean,
    returnAnimationPending: Boolean,
    lostFocusSinceLaunch: Boolean,
    notificationAccessEnabled: Boolean,
    contactsPermissionGranted: Boolean,
    onRequestContactsPermission: () -> Unit,
    onLaunchApp: (LauncherApp, TileBounds?, Boolean) -> Unit,
    onReturnAnimationFinished: () -> Unit,
    accentColor: Color,
    onAccentColorChange: (Color) -> Unit,
    accentTilesEnabled: Boolean,
    onAccentTilesEnabledChange: (Boolean) -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    wallpaperUri: String?,
    onWallpaperChange: (String?) -> Unit,
    backgroundBlur: Float,
    onBackgroundBlurChange: (Float) -> Unit,
    backgroundDimming: Float,
    onBackgroundDimmingChange: (Float) -> Unit,
    backgroundType: String,
    onBackgroundTypeChange: (String) -> Unit
) {
    var currentPage by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var startScreenEntrance by remember { mutableIntStateOf(0) }
    val turnstileState = remember { TurnstileState() }
    LaunchedEffect(activityResumeCount) {
        showSettings = false
        if (turnstileState.away) {
            currentPage = 0
        } else if (currentPage == 0) {
            startScreenEntrance++
        }
        currentPage = 0
    }
    LaunchedEffect(returnAnimationPending, lostFocusSinceLaunch, windowHasFocus) {
        if (!returnAnimationPending || !lostFocusSinceLaunch || !windowHasFocus) {
            return@LaunchedEffect
        }

        // Wait until the returning launcher has presented its first Compose frames.
        withFrameNanos { it }
        withFrameNanos { it }

        if (returnAnimationPending && lostFocusSinceLaunch && windowHasFocus) {
            turnstileState.enter(force = true)
            onReturnAnimationFinished()
        }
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

    // Request Contacts access whenever a compatible Contacts app is present on Start.
    // This also covers apps that were pinned by the initial/default tile setup.
    LaunchedEffect(pinnedTiles.toList(), contactsPermissionGranted) {
        if (!contactsPermissionGranted && pinnedTiles.any { tile ->
                appByPackage[tile.packageName]?.isContactsApp == true
            }
        ) {
            onRequestContactsPermission()
        }
    }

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

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    BackHandler(enabled = !showSettings && currentPage == 1) {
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
            val pageRotation by transition.animateFloat(                transitionSpec = { MotionPresets.pageTurnstile() },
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
                        turnstileState = turnstileState,
                        notificationAccessEnabled = notificationAccessEnabled,
                        contactsPermissionGranted = contactsPermissionGranted,
                        onRequestNotificationAccess = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                        onLaunchApp = { app, origin -> onLaunchApp(app, origin, true) },
                        onUnpinTile = ::unpinTile,
                        onResizeTile = ::resizeTile,
                        onMoveTile = ::moveTile,
                        onEditingChanged = { isTileEditing = it },
                        onOpenSettings = { showSettings = true },
                        wallpaperUri = wallpaperUri,
                        backgroundBlur = backgroundBlur,
                        backgroundDimming = backgroundDimming,
                        backgroundType = backgroundType
                    )
                } else {
                    AppListScreen(
                        apps = apps,
                        pinnedPackages = pinnedTiles.map { it.packageName }.toSet(),
                        resetKey = activityResumeCount,
                        onLaunchApp = { app, origin -> onLaunchApp(app, origin, false) },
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
                            color = if (currentPage == page) LocalMetroAccent.current else SecondaryText
                        )
                )
            }
        }

        if (showSettings) {
            LauncherSettingsScreen(
                onBack = { showSettings = false },
                onOpenNotificationAccess = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
                onRequestContactsPermission = onRequestContactsPermission,
                contactsPermissionGranted = contactsPermissionGranted,
                notificationAccessEnabled = notificationAccessEnabled,
                accentColor = accentColor,
                onAccentColorChange = onAccentColorChange,
                accentTilesEnabled = accentTilesEnabled,
                onAccentTilesEnabledChange = onAccentTilesEnabledChange,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                wallpaperUri = wallpaperUri,
                onWallpaperChange = onWallpaperChange,
                backgroundBlur = backgroundBlur,
                onBackgroundBlurChange = onBackgroundBlurChange,
                backgroundDimming = backgroundDimming,
                onBackgroundDimmingChange = onBackgroundDimmingChange,
                backgroundType = backgroundType,
                onBackgroundTypeChange = onBackgroundTypeChange
            )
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
    turnstileState: TurnstileState,
    notificationAccessEnabled: Boolean,
    contactsPermissionGranted: Boolean,
    onRequestNotificationAccess: () -> Unit,
    onLaunchApp: (LauncherApp, TileBounds?) -> Unit,
    onUnpinTile: (PinnedTile) -> Unit,
    onResizeTile: (PinnedTile) -> Unit,
    onMoveTile: (String, String) -> Unit,
    onEditingChanged: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    wallpaperUri: String?,
    backgroundBlur: Float,
    backgroundDimming: Float,
    backgroundType: String
) {
    var selectedPackage by remember { mutableStateOf<String?>(null) }
    var draggedPackage by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var lastDropTargetPackage by remember { mutableStateOf<String?>(null) }
    val isEditing = selectedPackage != null
    val visibleTiles = pinnedTiles.filter { appsByPackage.containsKey(it.packageName) }
    val contactEntries = rememberContactsTileEntries(
        context = androidx.compose.ui.platform.LocalContext.current,
        permissionGranted = contactsPermissionGranted,
        refreshKey = resetKey
    )
    val tileBands = remember(visibleTiles) { buildTileBands(visibleTiles) }
    val tilePlacements = remember(tileBands) {
        tileBands.flatMap { band ->
            band.tiles.map { placement ->
                placement.tile.packageName to (band.index * 2 + placement.row)
            }
        }.toMap()
    }
    val tileRows = tilePlacements
    val tileBounds = remember { mutableStateMapOf<String, TileBounds>() }
    val listState = rememberLazyListState()
    var isLaunchingApp by remember { mutableStateOf(false) }
    val launchScope = rememberCoroutineScope()

    fun launchWithTransition(app: LauncherApp, origin: TileBounds?) {
        if (isLaunchingApp || turnstileState.busy) return
        isLaunchingApp = true
        val tappedBounds = origin?.let {
            Rect(
                it.offset.x,
                it.offset.y,
                it.offset.x + it.size.width,
                it.offset.y + it.size.height
            )
        }
        launchScope.launch {
            turnstileState.exit(tappedBounds)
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

    Box(modifier = Modifier.fillMaxSize()) {
        val wallpaperContext = androidx.compose.ui.platform.LocalContext.current
        val wallpaperBitmap = remember(wallpaperUri) {
            wallpaperUri?.let { value -> runCatching {
                wallpaperContext.contentResolver.openInputStream(Uri.parse(value))?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull() }
        }
        if (backgroundType == "fullscreen") {
            if (wallpaperBitmap != null) Image(bitmap = wallpaperBitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(backgroundBlur.dp))
            if (backgroundDimming > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = backgroundDimming)))
        }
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
                                .turnstile(turnstileState, tile.packageName)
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
                                wallpaperBitmap = if (backgroundType == "tiles") wallpaperBitmap else null,
                                backgroundBlur = backgroundBlur,
                                backgroundDimming = backgroundDimming,
                                notificationCount = NotificationTileState.counts[tile.packageName] ?: 0,
                                notificationContent = NotificationTileState.contents[tile.packageName],
                                contactEntries = contactEntries,
                                entranceKey = entranceKey,
                                entranceStaggerMs = (tileRows[tile.packageName] ?: 0) * 32L,
                                resetKey = resetKey,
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
                                    )                                }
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
        if (!notificationAccessEnabled) {
            item {
                Text(
                    text = "Enable notification access to use live tiles",
                    color = LocalMetroAccent.current,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 10.dp).clickable(onClick = onRequestNotificationAccess)
                )
            }
        }
        item {
            Text(
                text = "Swipe to see all apps",
                color = LocalSecondaryText.current,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

        if (isEditing) {
            // Windows Phone-style bottom app bar. It overlays the tiles and
            // remains outside the LazyColumn's layout, so tile sizes/positions
            // are unchanged when the bar appears.
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(LocalUiSurface.current)
                    .padding(start = 4.dp, end = 8.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherSettingsScreen(
    onBack: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    contactsPermissionGranted: Boolean,
    notificationAccessEnabled: Boolean,
    accentColor: Color,
    onAccentColorChange: (Color) -> Unit,
    accentTilesEnabled: Boolean,
    onAccentTilesEnabledChange: (Boolean) -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    wallpaperUri: String?,
    onWallpaperChange: (String?) -> Unit,
    backgroundBlur: Float,
    onBackgroundBlurChange: (Float) -> Unit,
    backgroundDimming: Float,
    onBackgroundDimmingChange: (Float) -> Unit,
    backgroundType: String,
    onBackgroundTypeChange: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalUiBackground.current)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = if (selectedCategory == null) "Close settings" else "Back",
                tint = LocalPrimaryText.current,
                modifier = Modifier
                    .size(32.dp)
                    .clickable {
                        if (selectedCategory == null) onBack() else selectedCategory = null
                    }
                    .padding(4.dp)
            )
            Text(
                text = selectedCategory?.uppercase() ?: "SETTINGS",
                color = LocalPrimaryText.current,
                fontSize = 30.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 16.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
        when (selectedCategory) {
            null -> {
                SettingsCategoryRow(
                    title = "Theme & colors",
                    subtitle = "Appearance, accent colors, and tile colors",
                    icon = Icons.Filled.Palette,
                    onClick = { selectedCategory = "Theme & colors" }
                )
                SettingsCategoryRow(
                    title = "Background",
                    subtitle = "Wallpaper, blur, and dimming",
                    icon = Icons.Filled.Wallpaper,
                    onClick = { selectedCategory = "Background" }
                )
                SettingsCategoryRow(
                    title = "App permissions",
                    subtitle = "Manage access requested by nexis One",
                    icon = Icons.Filled.Security,
                    onClick = { selectedCategory = "App permissions" }
                )
                SettingsCategoryRow(
                    title = "About",
                    subtitle = "App version and project information",
                    icon = Icons.Filled.Info,
                    onClick = { selectedCategory = "About" }
                )
            }

            "Theme & colors" -> {
                val currentTileStyle = LocalTileStyle.current
                val setTileStyle = LocalSetTileStyle.current
                val currentTileTransparency = LocalTileTransparency.current
                val setTileTransparency = LocalSetTileTransparency.current
                val currentTileLabelsVisible = LocalTileLabelsVisible.current
                val setTileLabelsVisible = LocalSetTileLabelsVisible.current
                val currentTileCornerRadiusPx = LocalTileCornerRadiusPx.current
                val setTileCornerRadius = LocalSetTileCornerRadius.current
                SettingsSectionTitle("APP APPEARANCE")
                Text("Choose how nexis One looks.", color = LocalSecondaryText.current, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("light" to "Light", "dark" to "Dark", "system" to "System").forEach { (mode, label) ->
                        val selected = themeMode == mode
                        Box(modifier = Modifier.weight(1f).border(1.dp, if (selected) LocalMetroAccent.current else LocalSecondaryText.current.copy(alpha = 0.45f), androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).background(if (selected) LocalMetroAccent.current.copy(alpha = 0.16f) else Color.Transparent, androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).clickable { onThemeModeChange(mode) }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(label, color = if (selected) LocalMetroAccent.current else LocalPrimaryText.current, fontSize = 14.sp)
                        }
                    }
                }
                SettingsSectionTitle("TILE STYLE")
                Text("Choose the visual treatment for Start tiles.", color = LocalSecondaryText.current, fontSize = 14.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("metro" to "Metro", "flat" to "Flat", "fluent" to "Fluent").forEach { (style, label) ->
                        val selected = currentTileStyle == style
                        Box(
                            modifier = Modifier.weight(1f)
                                .border(1.dp, if (selected) LocalMetroAccent.current else LocalSecondaryText.current.copy(alpha = 0.45f))
                                .background(if (selected) LocalMetroAccent.current.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { setTileStyle(style) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (selected) LocalMetroAccent.current else LocalPrimaryText.current, fontSize = 14.sp)
                        }
                    }
                }
                SettingsSectionTitle("TILE TRANSPARENCY")
                Text("${currentTileTransparency.toInt()}% transparent", color = LocalSecondaryText.current, fontSize = 13.sp)
                Slider(
                    value = currentTileTransparency,
                    onValueChange = { setTileTransparency(it) },
                    valueRange = 0f..70f
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show tile labels", color = LocalPrimaryText.current, fontSize = 16.sp)
                        Text("Display app names beneath their tile icons.", color = LocalSecondaryText.current, fontSize = 13.sp)
                    }
                    Switch(
                        checked = currentTileLabelsVisible,
                        onCheckedChange = { setTileLabelsVisible(it) }
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                SettingsSectionTitle("CORNER ROUNDNESS")
                Text("${currentTileCornerRadiusPx.toInt()} px", color = LocalSecondaryText.current, fontSize = 13.sp)
                Slider(
                    value = currentTileCornerRadiusPx,
                    onValueChange = { setTileCornerRadius(it) },
                    valueRange = 0f..32f
                )
                Spacer(modifier = Modifier.height(24.dp))
                SettingsSectionTitle("ACCENT COLOR")
                Text(
                    text = "Choose a color for highlights and interactive elements.",
                    color = LocalSecondaryText.current,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 18.dp)
                )
                var showCustomColorPicker by remember { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        PresetAccentColors.chunked(4).forEach { colorRow ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                colorRow.forEach { preset ->
                                    Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(preset, CircleShape)
                                    .then(
                                        if (accentColor == preset) Modifier.border(2.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                                        .clickable { onAccentColorChange(preset) }
                                        .padding(4.dp)
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.clickable { showCustomColorPicker = true }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .border(1.dp, SecondaryText, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", color = LocalPrimaryText.current, fontSize = 22.sp, fontWeight = FontWeight.Light)
                        }
                        Text("Choose a custom color", color = LocalPrimaryText.current, fontSize = 15.sp)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                SettingsSectionTitle("TILE APPEARANCE")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Use accent color for tiles", color = LocalPrimaryText.current, fontSize = 16.sp)
                        Text(
                            "Adaptive icons use their foreground over your selected accent color. Tile labels automatically adjust for contrast.",
                            color = LocalSecondaryText.current,
                            fontSize = 13.sp
                        )
                    }
                    Switch(
                        checked = accentTilesEnabled,
                        onCheckedChange = onAccentTilesEnabledChange
                    )
                }
                if (showCustomColorPicker) {
                    CustomAccentColorDialog(
                        initialColor = accentColor,
                        onDismiss = { showCustomColorPicker = false },
                        onApply = {
                            onAccentColorChange(it)
                            showCustomColorPicker = false
                        }
                    )
                }
            }

            "Background" -> {
                val context = androidx.compose.ui.platform.LocalContext.current
                val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                        onWallpaperChange(uri.toString())
                    }
                }
                SettingsSectionTitle("START SCREEN")
                Text("Choose an image to use behind your Start tiles.", color = LocalSecondaryText.current, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.size(76.dp).background(LocalUiSurface.current, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                        if (wallpaperUri != null) {
                            val preview = remember(wallpaperUri) { runCatching { context.contentResolver.openInputStream(Uri.parse(wallpaperUri))?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() }
                            if (preview != null) Image(preview, contentDescription = "Selected wallpaper", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = LocalSecondaryText.current, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (wallpaperUri == null) "No wallpaper selected" else "Custom wallpaper", color = LocalPrimaryText.current, fontSize = 15.sp)
                        Text("Choose an image from your device.", color = LocalSecondaryText.current, fontSize = 12.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.background(LocalMetroAccent.current, RoundedCornerShape(3.dp)).clickable { wallpaperPicker.launch(arrayOf("image/*")) }.padding(horizontal = 16.dp, vertical = 11.dp)) {
                        Text(if (wallpaperUri == null) "Choose wallpaper" else "Change wallpaper", color = Color.White, fontSize = 14.sp)
                    }
                    if (wallpaperUri != null) TextButton(onClick = { onWallpaperChange(null) }) { Text("Remove", color = LocalPrimaryText.current) }
                }
                Spacer(modifier = Modifier.height(26.dp))
                SettingsSectionTitle("BACKGROUND TYPE")
                Text("Choose how the wallpaper appears on your Start screen.", color = LocalSecondaryText.current, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("tiles" to "Tile background", "fullscreen" to "Fullscreen").forEach { (value, label) ->
                        val selected = backgroundType == value
                        Box(
                            modifier = Modifier.weight(1f)
                                .border(1.dp, if (selected) LocalMetroAccent.current else LocalSecondaryText.current.copy(alpha = 0.45f))
                                .background(if (selected) LocalMetroAccent.current.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { onBackgroundTypeChange(value) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (selected) LocalMetroAccent.current else LocalPrimaryText.current, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                SettingsSectionTitle("BLUR")
                Text("${backgroundBlur.toInt()} dp", color = LocalSecondaryText.current, fontSize = 13.sp)
                Slider(value = backgroundBlur, onValueChange = onBackgroundBlurChange, valueRange = 0f..24f)
                Spacer(modifier = Modifier.height(20.dp))
                SettingsSectionTitle("DIMMING")
                Text("${(backgroundDimming * 100).toInt()}%", color = LocalSecondaryText.current, fontSize = 13.sp)
                Slider(value = backgroundDimming, onValueChange = onBackgroundDimmingChange, valueRange = 0f..0.8f)
            }

            "App permissions" -> {
                SettingsSectionTitle("CONTACTS")
                SettingsPermissionRow(
                    title = "Contacts access",
                    description = "Allows the People-style contacts tile to display contacts.",
                    status = if (contactsPermissionGranted) "Granted" else "Not granted",
                    actionLabel = if (contactsPermissionGranted) null else "Allow",
                    onAction = onRequestContactsPermission
                )

                Spacer(modifier = Modifier.height(18.dp))
                SettingsSectionTitle("NOTIFICATIONS")
                SettingsPermissionRow(
                    title = "Notification access",
                    description = "Allows supported tiles to display notification content.",
                    status = if (notificationAccessEnabled) "Enabled" else "Not enabled",
                    actionLabel = "Manage",
                    onAction = onOpenNotificationAccess
                )
            }

            "About" -> {
                Text(
                    text = "nexis One",
                    color = LocalPrimaryText.current,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = "A Windows Phone-inspired Android launcher.",
                    color = LocalSecondaryText.current,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 6.dp, bottom = 26.dp)
                )
                SettingsDetailRow("VERSION", "0.8.9")
                SettingsDetailRow("BUILD", "84")
                SettingsDetailRow("PACKAGE", "com.nexis.one")
                SettingsDetailRow("SOURCE", "github.com/buenanana/nexisOne")
            }
        }
        }
    }
}

@Composable
private fun CustomAccentColorDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onApply: (Color) -> Unit
) {
    var red by remember(initialColor) { mutableFloatStateOf(initialColor.red * 255f) }
    var green by remember(initialColor) { mutableFloatStateOf(initialColor.green * 255f) }
    var blue by remember(initialColor) { mutableFloatStateOf(initialColor.blue * 255f) }
    val selectedColor = Color(red / 255f, green / 255f, blue / 255f)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalUiSurface.current,
        title = { Text("Custom accent color", color = LocalPrimaryText.current) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .background(selectedColor, androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                )
                Text("Red", color = LocalPrimaryText.current, fontSize = 12.sp)
                Slider(value = red, onValueChange = { red = it }, valueRange = 0f..255f)
                Text("Green", color = LocalPrimaryText.current, fontSize = 12.sp)
                Slider(value = green, onValueChange = { green = it }, valueRange = 0f..255f)
                Text("Blue", color = LocalPrimaryText.current, fontSize = 12.sp)
                Slider(value = blue, onValueChange = { blue = it }, valueRange = 0f..255f)
                Text(
                    text = "#%02X%02X%02X".format(red.toInt(), green.toInt(), blue.toInt()),
                    color = SecondaryText,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(selectedColor) }) {
                Text("Apply", color = selectedColor)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LocalPrimaryText.current)
            }
        }
    )
}

@Composable
private fun SettingsCategoryRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LocalMetroAccent.current,
            modifier = Modifier.size(26.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 18.dp)
        ) {
            Text(title, color = LocalPrimaryText.current, fontSize = 18.sp)
            Text(
                subtitle,
                color = LocalSecondaryText.current,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
        Text("›", color = LocalSecondaryText.current, fontSize = 27.sp)
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        color = LocalMetroAccent.current,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SettingsInfoText(text: String) {
    Text(text, color = LocalSecondaryText.current, fontSize = 14.sp)
}

@Composable
private fun SettingsPermissionRow(
    title: String,
    description: String,
    status: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = LocalPrimaryText.current, fontSize = 17.sp)
                Text(status, color = LocalMetroAccent.current, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
            }
            if (actionLabel != null) {
                Text(
                    actionLabel.uppercase(),
                    color = LocalMetroAccent.current,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(onClick = onAction).padding(10.dp)
                )
            }
        }
        Text(
            description,
            color = LocalSecondaryText.current,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun SettingsDetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(label, color = LocalMetroAccent.current, fontSize = 11.sp, letterSpacing = 0.8.sp)
        Text(value, color = LocalPrimaryText.current, fontSize = 15.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: LauncherApp,
    tileSize: TileSize,
    wallpaperBitmap: ImageBitmap?,
    backgroundBlur: Float,
    backgroundDimming: Float,
    notificationCount: Int,    notificationContent: NotificationTileContent?,
    contactEntries: List<ContactTileEntry>,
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
    val accentTilesEnabled = LocalAccentTilesEnabled.current
    val accentColor = LocalMetroAccent.current
    val tileBackground = if (accentTilesEnabled) accentColor else tileIcon.tileColor
    val tileTextColor = contrastingTextColor(tileBackground)
    val tileLabelsVisible = LocalTileLabelsVisible.current
    val tileTransparency = LocalTileTransparency.current
    val tileCornerRadiusPx = LocalTileCornerRadiusPx.current
    val tileStyle = LocalTileStyle.current
    val styleCornerRadius = when (tileStyle) {
        "fluent" -> 10.dp
        "flat" -> 2.dp
        else -> 0.dp
    }
    val customCornerRadius = with(LocalDensity.current) { tileCornerRadiusPx.toDp() }
    val tileShape = RoundedCornerShape(maxOf(styleCornerRadius, customCornerRadius))
    val compact = tileSize == TileSize.SMALL
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val isLaunchTarget = app.packageName == launchTargetPackage
    val tileMotion = rememberTileMotionState(
        appKey = app.packageName,
        entranceKey = entranceKey,
        entranceStaggerMs = entranceStaggerMs,
        exitAnimationKey = exitAnimationKey,
        resetKey = resetKey,
        exitStaggerMs = exitStaggerMs,
        isLaunchTarget = isLaunchTarget,
        flipEnabled = !compact && !isEditing && notificationCount > 0 && !app.isContactsApp
    )
    val selectionScale by animateFloatAsState(
        targetValue = if (isSelected) 1.035f else 1f,
        animationSpec = tween(180),
        label = "tile-selection-scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = selectionScale * tileMotion.launchScale.value * tileMotion.pressScale.value
                scaleY = selectionScale * tileMotion.launchScale.value * tileMotion.pressScale.value
                rotationX = tileMotion.launchRotationX.value
                rotationY = tileMotion.entranceRotation.value + tileMotion.launchRotation.value + tileMotion.pressTilt.value
                rotationZ = tileMotion.entranceRotationZ.value + tileMotion.launchRotationZ.value
                transformOrigin = TransformOrigin(0f, 0.5f)
                alpha = tileMotion.entranceAlpha.value * tileMotion.launchAlpha.value
                translationX = tileMotion.entranceTranslationX.value + tileMotion.launchTranslationX.value
                translationY = tileMotion.launchTranslationY.value
                shadowElevation = tileMotion.launchTranslationZ.value
                cameraDistance = 12f * density
            }
            .clip(tileShape)
            .background(tileBackground.copy(alpha = 1f - tileTransparency / 100f))
            .then(
                when (tileStyle) {
                    "fluent" -> Modifier.border(1.dp, Color.White.copy(alpha = 0.20f), tileShape)
                    "flat" -> Modifier.border(0.5.dp, tileTextColor.copy(alpha = 0.10f), tileShape)
                    else -> Modifier
                }
            )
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
                        interactionSource = tileMotion.interactionSource,
                        indication = null,
                        onClick = {
                            if (isEditing) onExitEditMode() else onClick()
                        },
                        onLongClick = onEnterEditMode
                    )
                }
            )
    ) {
        if (wallpaperBitmap != null) {
            Image(bitmap = wallpaperBitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(backgroundBlur.dp))
            if (backgroundDimming > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = backgroundDimming)))
        }
        if (tileMotion.flipRotation.value < 90f || compact || app.isContactsApp) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationX = if (compact) 0f else tileMotion.flipRotation.value
                        cameraDistance = 18f * density
                    }
                ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (app.isContactsApp) {
                        ContactsTileFace(
                            appLabel = app.label,
                            contacts = contactEntries,
                            compact = compact,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val foregroundSize = if (tileIcon.foreground != null) maxHeight else maxHeight * 0.82f
                        Image(
                            bitmap = tileIcon.foreground ?: tileIcon.fallback,
                            contentDescription = app.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(foregroundSize)
                                .align(Alignment.Center)
                        )
                        if (tileLabelsVisible) Text(
                            text = app.label,
                            color = tileTextColor,
                            fontSize = if (compact) 9.sp else 14.sp,
                            maxLines = if (compact) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(if (compact) 6.dp else 12.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationX = tileMotion.flipRotation.value - 180f
                        cameraDistance = 18f * density
                    }
                    .padding(if (tileSize == TileSize.WIDE) 16.dp else 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (tileLabelsVisible) Text(
                    text = app.label.uppercase(),
                    color = tileTextColor,
                    fontSize = if (tileSize == TileSize.WIDE) 19.sp else 15.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = notificationContent?.title?.takeIf { it.isNotBlank() } ?: app.label,
                        color = tileTextColor,
                        fontSize = if (tileSize == TileSize.WIDE) 16.sp else 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = notificationContent?.text?.takeIf { it.isNotBlank() } ?: "Open app to view",
                        color = tileTextColor.copy(alpha = 0.9f),
                        fontSize = if (tileSize == TileSize.WIDE) 13.sp else 11.sp,
                        maxLines = if (tileSize == TileSize.WIDE) 3 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (notificationCount == 1) "1 NEW NOTIFICATION" else "$notificationCount NEW NOTIFICATIONS",
                    color = tileTextColor.copy(alpha = 0.68f),
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1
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
            delay(220L)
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
            color = LocalPrimaryText.current,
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
            placeholder = { Text("Search apps", color = LocalSecondaryText.current) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search apps",
                    tint = LocalMetroAccent.current
                )
            },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = LocalUiSurface.current,
                unfocusedContainerColor = LocalUiSurface.current,
                focusedTextColor = LocalPrimaryText.current,
                unfocusedTextColor = LocalPrimaryText.current,
                cursorColor = LocalMetroAccent.current,
                focusedIndicatorColor = LocalMetroAccent.current,
                unfocusedIndicatorColor = LocalSecondaryText.current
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
                        color = LocalSecondaryText.current,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 20.dp)
                    )
                }
            }
            groupedApps.forEach { (letter, letterApps) ->
                item(key = "header-$letter") {
                    Text(
                        text = letter,
                        color = LocalMetroAccent.current,                        fontSize = 22.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 4.dp)
                            .border(1.dp, LocalMetroAccent.current)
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
                            0L
                        } else {
                            (filteredApps.indexOf(app).coerceAtMost(8) + 1) * 18L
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
                    .background(LocalUiSurface.current.copy(alpha = 0.96f)),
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
                                            if (available) LocalMetroAccent.current.copy(alpha = 0.18f)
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
                                        color = if (available) LocalMetroAccent.current else LocalSecondaryText.current.copy(alpha = 0.35f),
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
    val exitDistanceY = with(LocalDensity.current) { 8.dp.toPx() }
    val isLaunchTarget = exitStaggerMs == 0L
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
            if (isLaunchTarget) {
                launch { launchAlpha.animateTo(0.42f, animationSpec = tween(170, easing = FastOutLinearInEasing)) }
                launch { launchScale.animateTo(1.025f, animationSpec = tween(170, easing = FastOutLinearInEasing)) }
                launchRotation.animateTo(-70f, animationSpec = tween(170, easing = FastOutLinearInEasing))
            } else {
                launch { launchAlpha.animateTo(0.08f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launch { launchScale.animateTo(0.96f, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launch { launchTranslationY.animateTo(-exitDistanceY, animationSpec = tween(duration, easing = FastOutLinearInEasing)) }
                launchRotation.animateTo(0f, animationSpec = tween(duration, easing = FastOutLinearInEasing))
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
                cameraDistance = 16f * density
            }
            .combinedClickable(
                onClick = { onClick(itemBounds) },
                onLongClick = onLongClick
            )
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(LocalMetroAccent.current),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.label,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = app.label,
            color = LocalPrimaryText.current,
            fontSize = 17.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}