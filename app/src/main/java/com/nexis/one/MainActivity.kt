package com.nexis.one

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

class MainActivity : ComponentActivity() {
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
                LauncherApp(
                    label = resolveInfo.loadLabel(packageManager).toString(),
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    icon = resolveInfo.loadIcon(packageManager)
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

    private fun launchApp(app: LauncherApp) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(app.packageName, app.activityName)
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }
}

@Composable
private fun LauncherShell(
    context: Context,
    apps: List<LauncherApp>,
    initialPinnedTiles: List<PinnedTile>,
    onLaunchApp: (LauncherApp) -> Unit
) {
    var currentPage by remember { mutableIntStateOf(0) }
    var horizontalDrag by remember { mutableFloatStateOf(0f) }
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

    fun resizeTile(tile: PinnedTile, size: TileSize) {
        val index = pinnedTiles.indexOfFirst { it.packageName == tile.packageName }
        if (index >= 0) pinnedTiles[index] = pinnedTiles[index].copy(size = size)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(currentPage) {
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
    ) {
        if (currentPage == 0) {
            StartScreen(
                pinnedTiles = pinnedTiles,
                appsByPackage = appByPackage,
                onLaunchApp = onLaunchApp,
                onUnpinTile = ::unpinTile,
                onResizeTile = ::resizeTile
            )
        } else {
            AppListScreen(
                apps = apps,
                pinnedPackages = pinnedTiles.map { it.packageName }.toSet(),
                onLaunchApp = onLaunchApp,
                onPinApp = ::pinApp
            )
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
    onLaunchApp: (LauncherApp) -> Unit,
    onUnpinTile: (PinnedTile) -> Unit,
    onResizeTile: (PinnedTile, TileSize) -> Unit
) {
    var selectedTile by remember { mutableStateOf<PinnedTile?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 28.dp, bottom = 52.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(span = { GridItemSpan(4) }) {
            Column {
                Text(
                    text = "START",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        gridItems(
            items = pinnedTiles.filter { appsByPackage.containsKey(it.packageName) },
            key = { it.packageName },
            span = { tile -> GridItemSpan(tile.size.columns) }
        ) { tile ->
            val app = appsByPackage[tile.packageName] ?: return@gridItems
            AppTile(
                app = app,
                tileSize = tile.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (tile.size == TileSize.WIDE) 2f else 1f),
                onClick = { onLaunchApp(app) },
                onLongClick = { selectedTile = tile }
            )
        }

        if (pinnedTiles.isEmpty()) {
            item(span = { GridItemSpan(4) }) {
                Text(
                    text = "Your Start screen is empty. Open the App list and press and hold an app to pin it here.",
                    color = SecondaryText,
                    fontSize = 15.sp
                )
            }
        }

        item(span = { GridItemSpan(4) }) {
            Text(
                text = "Swipe to see all apps",
                color = SecondaryText,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    selectedTile?.let { tile ->
        val app = appsByPackage[tile.packageName]
        AlertDialog(
            onDismissRequest = { selectedTile = null },
            title = { Text(app?.label ?: "Tile options") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Resize tile")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TileSize.entries.forEach { size ->
                            TextButton(
                                onClick = {
                                    onResizeTile(tile, size)
                                    selectedTile = null
                                }
                            ) {
                                Text(
                                    text = size.name.lowercase()
                                        .replaceFirstChar { it.uppercase() }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUnpinTile(tile)
                        selectedTile = null
                    }
                ) {
                    Text("Unpin from Start")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedTile = null }) {
                    Text("Done")
                }
            }
        )
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    app: LauncherApp,
    tileSize: TileSize,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val iconBitmap = remember(app.packageName) {
        app.icon.toBitmap(width = 96, height = 96).asImageBitmap()
    }
    val compact = tileSize == TileSize.SMALL

    Column(
        modifier = modifier
            .background(MetroAccent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(if (compact) 6.dp else 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Image(
            bitmap = iconBitmap,
            contentDescription = app.label,
            modifier = Modifier.size(if (compact) 24.dp else 38.dp)
        )
        Text(
            text = app.label,
            color = Color.White,
            fontSize = if (compact) 9.sp else 14.sp,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppListScreen(
    apps: List<LauncherApp>,
    pinnedPackages: Set<String>,
    onLaunchApp: (LauncherApp) -> Unit,
    onPinApp: (LauncherApp) -> Unit
) {
    var selectedApp by remember { mutableStateOf<LauncherApp?>(null) }
    var showLetterPicker by remember { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val groupedApps = remember(apps) {
        apps.groupBy { app ->
            app.label.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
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
    val alphabet = ('A'..'Z').map { it.toString() } + "#"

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

        Box(modifier = Modifier.weight(1f)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 56.dp)
        ) {
            groupedApps.forEach { (letter, letterApps) ->
                item(key = "header-$letter") {
                    Text(
                        text = letter,
                        color = MetroAccent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 4.dp)
                            .clickable { showLetterPicker = true }
                    )
                }
                items(letterApps, key = { it.packageName }) { app ->
                    AppListItem(
                        app = app,
                        onClick = { onLaunchApp(app) },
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
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val iconBitmap = remember(app.packageName) {
        app.icon.toBitmap(width = 96, height = 96).asImageBitmap()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .combinedClickable(
                onClick = onClick,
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
