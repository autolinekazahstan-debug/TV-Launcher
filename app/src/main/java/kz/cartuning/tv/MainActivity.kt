package kz.cartuning.tv

import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class ArchiveFilm(
    val identifier: String,
    val title: String,
    val year: String,
    val creator: String
)

private suspend fun loadArchiveFilms(): List<ArchiveFilm> = withContext(Dispatchers.IO) {
    val query = "mediatype:movies AND collection:feature_films"
    val encodedQuery = java.net.URLEncoder.encode(query, "UTF-8")
    val endpoint = "https://archive.org/advancedsearch.php?q=$encodedQuery" +
        "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=year&fl%5B%5D=creator" +
        "&rows=24&page=1&output=json&sort%5B%5D=downloads+desc"
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "CAR-TUNING-KZ-TV/0.2 (Android TV launcher)")
            setRequestProperty("Accept", "application/json")
        }
        if (connection.responseCode !in 200..299) return@withContext emptyList()
        val payload = connection.inputStream.bufferedReader().use { it.readText() }
        val docs = JSONObject(payload).optJSONObject("response")?.optJSONArray("docs")
            ?: return@withContext emptyList()
        buildList {
            for (index in 0 until docs.length()) {
                val item = docs.optJSONObject(index) ?: continue
                val id = item.optString("identifier").trim()
                val title = item.optString("title").trim()
                if (id.isBlank() || title.isBlank()) continue
                add(
                    ArchiveFilm(
                        identifier = id,
                        title = title,
                        year = item.optString("year").takeUnless { it == "null" }.orEmpty(),
                        creator = item.optString("creator").takeUnless { it == "null" }.orEmpty()
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    } finally {
        connection?.disconnect()
    }
}

private data class InstalledApp(
    val label: String,
    val packageName: String,
    val icon: Bitmap
)

class MainActivity : ComponentActivity() {
    private var installedApps by mutableStateOf<List<InstalledApp>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installedApps = loadInstalledApps()
        val preferences = getSharedPreferences("launcher_state", MODE_PRIVATE)
        val recentPackages = mutableStateListOf<String>().apply {
            addAll(preferences.getString("recent_apps", "").orEmpty().split("|").filter { it.isNotBlank() })
        }
        val favoritePackages = mutableStateListOf<String>().apply {
            addAll(preferences.getString("favorite_apps", "").orEmpty().split("|").filter { it.isNotBlank() })
            if (!preferences.getBoolean("favorite_defaults_seeded", false)) {
                val cinemaApps = installedApps.filter { app ->
                    val identity = (app.label + " " + app.packageName).lowercase()
                    identity.contains("lift") || identity.contains("lyft") || identity.contains("zona")
                }.map { it.packageName }
                cinemaApps.filterNot { it in this }.forEach { add(it) }
                preferences.edit()
                    .putString("favorite_apps", joinToString("|"))
                    .putBoolean("favorite_defaults_seeded", true)
                    .apply()
            }
        }
        val customGroups = mutableStateListOf<LauncherGroup>().apply {
            addAll(LauncherCustomizationStore.loadGroups(preferences))
        }
        val customShelves = mutableStateListOf<LauncherShelf>().apply {
            val saved = LauncherCustomizationStore.loadShelves(preferences)
            if (!LauncherCustomizationStore.hasSavedShelves(preferences)) {
                add(LauncherShelf(
                    id = "shelf_default_apps",
                    title = getString(R.string.default_shelf_title),
                    packageNames = installedApps.map { it.packageName },
                    visible = true,
                    order = 0
                ))
                LauncherCustomizationStore.saveShelves(preferences, this)
            } else {
                addAll(saved)
            }
        }

        setContent {
            TvHome(
                apps = installedApps,
                customGroups = customGroups,
                customShelves = customShelves,
                onCreateShelf = { title ->
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty() && customShelves.none { it.title.equals(cleanTitle, ignoreCase = true) }) {
                        customShelves.add(LauncherShelf("shelf_" + System.currentTimeMillis().toString(), cleanTitle, emptyList(), order = customShelves.size))
                        LauncherCustomizationStore.saveShelves(preferences, customShelves)
                    }
                },
                onRenameShelf = { shelfId, title ->
                    val cleanTitle = title.trim()
                    val index = customShelves.indexOfFirst { it.id == shelfId }
                    if (index >= 0 && cleanTitle.isNotEmpty() && customShelves.none { it.id != shelfId && it.title.equals(cleanTitle, ignoreCase = true) }) {
                        customShelves[index] = customShelves[index].copy(title = cleanTitle)
                        LauncherCustomizationStore.saveShelves(preferences, customShelves)
                    }
                },
                onDeleteShelf = { shelfId ->
                    customShelves.removeAll { it.id == shelfId }
                    LauncherCustomizationStore.saveShelves(preferences, customShelves)
                },
                onToggleShelfVisibility = { shelfId ->
                    val index = customShelves.indexOfFirst { it.id == shelfId }
                    if (index >= 0) {
                        customShelves[index] = customShelves[index].copy(visible = !customShelves[index].visible)
                        LauncherCustomizationStore.saveShelves(preferences, customShelves)
                    }
                },
                onMoveShelf = { shelfId, direction ->
                    val from = customShelves.indexOfFirst { it.id == shelfId }
                    val to = from + direction
                    if (from >= 0 && to in customShelves.indices) {
                        val moved = customShelves.removeAt(from)
                        customShelves.add(to, moved)
                        LauncherCustomizationStore.saveShelves(preferences, customShelves)
                    }
                },
                onAddAppToShelf = { shelfId, packageName ->
                    val index = customShelves.indexOfFirst { it.id == shelfId }
                    if (index >= 0 && customShelves[index].packageNames.none { it == packageName }) {
                        customShelves[index] = customShelves[index].copy(packageNames = customShelves[index].packageNames + packageName)
                        LauncherCustomizationStore.saveShelves(preferences, customShelves)
                    }
                },
                onRemoveAppFromShelf = { shelfId, packageName ->
                    val index = customShelves.indexOfFirst { it.id == shelfId }
                    if (index >= 0) {
                        customShelves[index] = customShelves[index].copy(packageNames = customShelves[index].packageNames - packageName)
                        LauncherCustomizationStore.saveShelves(preferences, customShelves)
                    }
                },
                onCreateGroup = { title ->
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty() && customGroups.none { it.title.equals(cleanTitle, ignoreCase = true) }) {
                        customGroups.add(LauncherGroup("group_" + System.currentTimeMillis().toString(), cleanTitle, emptyList()))
                        LauncherCustomizationStore.saveGroups(preferences, customGroups)
                    }
                },
                onDeleteGroup = { groupId ->
                    customGroups.removeAll { it.id == groupId }
                    LauncherCustomizationStore.saveGroups(preferences, customGroups)
                },
                onAddAppToGroup = { groupId, packageName ->
                    val index = customGroups.indexOfFirst { it.id == groupId }
                    if (index >= 0) {
                        val group = customGroups[index]
                        if (packageName !in group.packageNames) {
                            customGroups[index] = group.copy(packageNames = group.packageNames + packageName)
                            LauncherCustomizationStore.saveGroups(preferences, customGroups)
                        }
                    }
                },
                onRemoveAppFromGroup = { groupId, packageName ->
                    val index = customGroups.indexOfFirst { it.id == groupId }
                    if (index >= 0) {
                        val group = customGroups[index]
                        customGroups[index] = group.copy(packageNames = group.packageNames - packageName)
                        LauncherCustomizationStore.saveGroups(preferences, customGroups)
                    }
                },
                recentPackages = recentPackages,
                favoritePackages = favoritePackages,
                onToggleFavorite = { packageName ->
                    if (favoritePackages.contains(packageName)) favoritePackages.remove(packageName)
                    else favoritePackages.add(packageName)
                    preferences.edit().putString("favorite_apps", favoritePackages.joinToString("|")).apply()
                },
                onMoveFavorite = { packageName, direction ->
                    val from = favoritePackages.indexOf(packageName)
                    val to = from + direction
                    if (from >= 0 && to in favoritePackages.indices) {
                        val moved = favoritePackages.removeAt(from)
                        favoritePackages.add(to, moved)
                        preferences.edit().putString("favorite_apps", favoritePackages.joinToString("|")).apply()
                    }
                },
                onLaunchApp = { packageName ->
                    val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                    if (launchIntent != null) {
                        val updated = (listOf(packageName) + recentPackages.filterNot { it == packageName })
                            .take(12)
                        recentPackages.clear()
                        recentPackages.addAll(updated)
                        getSharedPreferences("launcher_state", MODE_PRIVATE)
                            .edit()
                            .putString("recent_apps", updated.joinToString("|"))
                            .apply()
                        startActivity(launchIntent)
                    }
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh after returning from Settings or an app install/update.
        installedApps = loadInstalledApps()
    }

    private fun loadInstalledApps(): List<InstalledApp> {
        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val tvApps = packageManager.queryIntentActivities(leanbackIntent, 0)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val phoneApps = packageManager.queryIntentActivities(launcherIntent, 0)

        return (tvApps + phoneApps)
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull { info ->
                runCatching {
                    val appPackage = info.activityInfo.packageName
                    InstalledApp(
                        label = info.loadLabel(packageManager).toString(),
                        packageName = appPackage,
                        icon = packageManager.getApplicationIcon(appPackage).toBitmap()
                    )
                }.getOrNull()
            }
            .sortedBy { it.label.lowercase() }
    }
}

private fun Drawable.toBitmap(): Bitmap {
    val width = intrinsicWidth.coerceAtLeast(1)
    val height = intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap
}

private val Gold = Color(0xFFE1B45A)
private val Background = Color(0xFF080D14)
private val Surface = Color(0xFF151F2B)
private val Muted = Color(0xFF9BA9B9)

@Composable
private fun TvHome(
    apps: List<InstalledApp>,
    customGroups: List<LauncherGroup>,
    customShelves: List<LauncherShelf>,
    onCreateShelf: (String) -> Unit,
    onRenameShelf: (String, String) -> Unit,
    onDeleteShelf: (String) -> Unit,
    onToggleShelfVisibility: (String) -> Unit,
    onMoveShelf: (String, Int) -> Unit,
    onAddAppToShelf: (String, String) -> Unit,
    onRemoveAppFromShelf: (String, String) -> Unit,
    onCreateGroup: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onAddAppToGroup: (String, String) -> Unit,
    onRemoveAppFromGroup: (String, String) -> Unit,
    recentPackages: List<String>,
    favoritePackages: List<String>,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onLaunchApp: (String) -> Unit
) {
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val homeFocusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    var wallpaperMode by remember {
        mutableIntStateOf(context.getSharedPreferences("launcher_state", android.content.Context.MODE_PRIVATE)
            .getInt("wallpaper_mode", 0).coerceIn(0, 2))
    }
    val recentApps = recentPackages.mapNotNull { appsByPackage[it] }
    val favoriteApps = favoritePackages.mapNotNull { appsByPackage[it] }
    val favoriteSet = favoritePackages.toSet()
    var archiveFilms by remember { mutableStateOf<List<ArchiveFilm>>(emptyList()) }
    var archiveLoading by remember { mutableStateOf(true) }
    var selectedArchiveFilm by remember { mutableStateOf<ArchiveFilm?>(null) }
    LaunchedEffect(Unit) {
        archiveFilms = loadArchiveFilms()
        selectedArchiveFilm = archiveFilms.firstOrNull()
        archiveLoading = false
    }
    var searchQuery by remember { mutableStateOf("") }
    var customizationMode by remember { mutableStateOf(false) }
    var appFilter by remember { mutableStateOf("all") }
    val videoApps = apps.filter { app ->
        val key = (app.packageName + " " + app.label).lowercase()
        listOf("youtube", "netflix", "kinopoisk", "ivi", "okko", "wink", "primevideo", "plex", "rutube", "vlc").any { key.contains(it) }
    }
    val musicApps = apps.filter { app ->
        val key = (app.packageName + " " + app.label).lowercase()
        listOf("spotify", "yandex", "music", "soundcloud", "deezer", "tidal", "radio").any { key.contains(it) }
    }
    val filteredApps = apps.filter { app ->
        val queryMatches = searchQuery.isBlank() ||
            app.label.contains(searchQuery.trim(), ignoreCase = true) ||
            app.packageName.contains(searchQuery.trim(), ignoreCase = true)
        val categoryMatches = when (appFilter) {
            "video" -> videoApps.any { it.packageName == app.packageName }
            "music" -> musicApps.any { it.packageName == app.packageName }
            "favorites" -> favoriteSet.contains(app.packageName)
            else -> true
        }
        queryMatches && categoryMatches
    }
    val goTo: (Int) -> Unit = { index -> scope.launch { listState.animateScrollToItem(index) } }

    BackHandler(enabled = customizationMode || searchQuery.isNotEmpty() || listState.firstVisibleItemIndex > 0) {
        if (customizationMode) customizationMode = false
        else if (searchQuery.isNotEmpty()) searchQuery = ""
        else scope.launch { listState.animateScrollToItem(0) }
    }

    LaunchedEffect(Unit) { homeFocusRequester.requestFocus() }

    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = when (wallpaperMode) {
                            1 -> arrayOf(
                                0f to Color(0xFF173C43),
                                0.38f to Color(0xFF10232E),
                                0.72f to Color(0xFF101827),
                                1f to Background
                            )
                            2 -> arrayOf(
                                0f to Color(0xFF3B2630),
                                0.34f to Color(0xFF211F31),
                                0.70f to Color(0xFF111A28),
                                1f to Background
                            )
                            else -> arrayOf(
                                0f to Color(0xFF182635),
                                0.42f to Color(0xFF0D1520),
                                1f to Background
                            )
                        }
                    )
                )
        ) {
            selectedArchiveFilm?.let { film ->
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data("https://archive.org/services/img/" + film.identifier)
                        .crossfade(450)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.28f)
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color(0xCC08111B),
                                0.48f to Color(0xE6101824),
                                1f to Color(0xF20B1119)
                            )
                        )
                    )
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 54.dp, end = 54.dp, top = 30.dp, bottom = 52.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                stringResource(R.string.brand_name),
                                color = Gold,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.8.sp
                            )
                            Text(stringResource(R.string.header_tagline), color = Color(0xFF8190A1), fontSize = 9.sp, letterSpacing = 2.2.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            NavigationPill(stringResource(R.string.nav_home), selected = true, onClick = { goTo(0) }, modifier = Modifier.focusRequester(homeFocusRequester))
                            NavigationPill(stringResource(R.string.apps), onClick = { goTo(5) })
                            NavigationPill(stringResource(R.string.video_services), onClick = { goTo(6) })
                            NavigationPill(stringResource(R.string.music_services), onClick = { goTo(7) })
                            NavigationPill(stringResource(R.string.archive_films), onClick = { goTo(8) })
                            NavigationPill(label = stringResource(if (customizationMode) R.string.customize_done else R.string.customize_edit), selected = customizationMode, onClick = { customizationMode = !customizationMode; scope.launch { listState.animateScrollToItem(3) } })
                            NavigationPill(
                                label = when (wallpaperMode) { 1 -> "Фон: Aurora"; 2 -> "Фон: Cinema"; else -> "Фон: Midnight" },
                                selected = wallpaperMode != 0,
                                onClick = {
                                    wallpaperMode = (wallpaperMode + 1) % 3
                                    context.getSharedPreferences("launcher_state", android.content.Context.MODE_PRIVATE)
                                        .edit().putInt("wallpaper_mode", wallpaperMode).apply()
                                }
                            )
                        }
                    }
                }

                item {
                    HeroPanel(
                        appCount = apps.size,
                        featuredFilm = selectedArchiveFilm,
                        onOpenApps = { goTo(5) },
                        onOpenFilm = { film ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://archive.org/details/" + film.identifier)))
                            }
                        }
                    )
                }

                if (favoriteApps.isNotEmpty()) {
                    item {
                        SectionHeading(
                            title = stringResource(R.string.favorites),
                            subtitle = stringResource(R.string.quick_access),
                            accent = true
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            stringResource(R.string.favorite_order_hint),
                            color = Color(0xFF8292A3),
                            fontSize = 10.sp
                        )
                        Spacer(Modifier.height(9.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(15.dp),
                            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            items(favoriteApps, key = { it.packageName }) { app ->
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    AppCard(
                                        app = app,
                                        compact = false,
                                        favorite = true,
                                        onToggleFavorite = { onToggleFavorite(app.packageName) },
                                        onClick = { onLaunchApp(app.packageName) }
                                    )
                                    if (customizationMode) {
                                    Row(
                                        modifier = Modifier.width(172.dp),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        FavoriteOrderButton(
                                            label = "‹",
                                            description = stringResource(R.string.move_left),
                                            enabled = favoritePackages.indexOf(app.packageName) > 0
                                        ) { onMoveFavorite(app.packageName, -1) }
                                        FavoriteOrderButton(
                                            label = "›",
                                            description = stringResource(R.string.move_right),
                                            enabled = favoritePackages.indexOf(app.packageName) < favoritePackages.lastIndex
                                        ) { onMoveFavorite(app.packageName, 1) }
                                    }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    if (customizationMode) {
                        CustomShelvesSection(
                            shelves = customShelves,
                            apps = apps,
                            onCreateShelf = onCreateShelf,
                            onRenameShelf = onRenameShelf,
                            onDeleteShelf = onDeleteShelf,
                            onToggleVisibility = onToggleShelfVisibility,
                            onMoveShelf = onMoveShelf,
                            onAddApp = onAddAppToShelf,
                            onRemoveApp = onRemoveAppFromShelf,
                            onLaunchApp = onLaunchApp,
                            favorites = favoriteSet,
                            onToggleFavorite = onToggleFavorite
                        )
                    } else {
                        HomeShelvesSection(
                            shelves = customShelves,
                            apps = apps,
                            favorites = favoriteSet,
                            onToggleFavorite = onToggleFavorite,
                            onLaunchApp = onLaunchApp
                        )
                    }
                }

                item {
                    if (customizationMode) CustomGroupsSection(
                        groups = customGroups,
                        apps = apps,
                        onCreateGroup = onCreateGroup,
                        onDeleteGroup = onDeleteGroup,
                        onAddAppToGroup = onAddAppToGroup,
                        onRemoveAppFromGroup = onRemoveAppFromGroup,
                        onLaunchApp = onLaunchApp
                    )
                }

                item {
                    SectionHeading(
                        title = stringResource(R.string.apps),
                        subtitle = stringResource(R.string.apps_count, filteredApps.size),
                        accent = true
                    )
                    Spacer(Modifier.height(13.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        var searchFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier.weight(1f).height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF182635))
                                .border(1.dp, if (searchFocused) Gold else Color(0xFF40566A), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    color = Color.White,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(Gold),
                                modifier = Modifier.fillMaxWidth().onFocusChanged { searchFocused = it.isFocused }
                            ) { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(stringResource(R.string.search_apps), color = Color(0xFF8190A1), fontSize = 13.sp)
                                }
                                innerTextField()
                            }
                        }
                        NavigationPill(stringResource(R.string.filter_all), selected = appFilter == "all") { appFilter = "all" }
                        NavigationPill(stringResource(R.string.filter_video), selected = appFilter == "video") { appFilter = "video" }
                        NavigationPill(stringResource(R.string.filter_music), selected = appFilter == "music") { appFilter = "music" }
                        NavigationPill(stringResource(R.string.filter_favorites), selected = appFilter == "favorites") { appFilter = "favorites" }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (filteredApps.isEmpty()) {
                        EmptyAppsPanel(stringResource(R.string.no_matching_apps))
                    } else {
                        AppRow(apps = filteredApps, onLaunchApp = onLaunchApp, favorites = favoriteSet, onToggleFavorite = onToggleFavorite)
                    }
                }

                item {
                    ServiceShelf(
                        title = stringResource(R.string.video_services),
                        subtitle = "VIDEO",
                        apps = videoApps,
                        emptyMessage = stringResource(R.string.no_video_services),
                        favorites = favoriteSet,
                        onToggleFavorite = onToggleFavorite,
                        onLaunchApp = onLaunchApp
                    )
                }

                item {
                    ServiceShelf(
                        title = stringResource(R.string.music_services),
                        subtitle = "AUDIO",
                        apps = musicApps,
                        emptyMessage = stringResource(R.string.no_music_services),
                        favorites = favoriteSet,
                        onToggleFavorite = onToggleFavorite,
                        onLaunchApp = onLaunchApp
                    )
                }

                item {
                    ArchiveFilmsShelf(
                        films = archiveFilms,
                        loading = archiveLoading,
                        onFilmFocused = { selectedArchiveFilm = it }
                    )
                }

                if (recentApps.isNotEmpty()) {
                    item {
                        SectionHeading(
                            title = stringResource(R.string.recent_apps),
                            subtitle = "QUICK ACCESS"
                        )
                        Spacer(Modifier.height(13.dp))
                        AppRow(apps = recentApps, onLaunchApp = onLaunchApp, compact = true, favorites = favoriteSet, onToggleFavorite = onToggleFavorite)
                    }
                }



                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CAR TUNING KZ", color = Color(0xFF586779), fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("ANDROID TV EXPERIENCE", color = Color(0xFF465567), fontSize = 9.sp, letterSpacing = 1.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomShelvesSection(
    shelves: List<LauncherShelf>,
    apps: List<InstalledApp>,
    onCreateShelf: (String) -> Unit,
    onRenameShelf: (String, String) -> Unit,
    onDeleteShelf: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onMoveShelf: (String, Int) -> Unit,
    onAddApp: (String, String) -> Unit,
    onRemoveApp: (String, String) -> Unit,
    onLaunchApp: (String) -> Unit,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit
) {
    var newTitle by remember { mutableStateOf("") }
    var renameTitle by remember(shelves) { mutableStateOf("") }
    var selectedId by remember(shelves) { mutableStateOf(shelves.firstOrNull()?.id.orEmpty()) }
    val selected = shelves.firstOrNull { it.id == selectedId } ?: shelves.firstOrNull()
    LaunchedEffect(selected?.id) { renameTitle = selected?.title.orEmpty() }
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading(
            title = stringResource(R.string.my_shelves),
            subtitle = stringResource(R.string.shelf_customization),
            accent = true
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f).height(42.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFF182635))
                    .border(1.dp, Color(0xFF40566A), RoundedCornerShape(11.dp))
                    .padding(horizontal = 13.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Gold),
                    modifier = Modifier.fillMaxWidth()
                ) { inner ->
                    if (newTitle.isBlank()) Text(stringResource(R.string.new_shelf_name), color = Muted, fontSize = 12.sp)
                    inner()
                }
            }
            NavigationPill(stringResource(R.string.create_shelf)) {
                val title = newTitle.trim()
                if (title.isNotEmpty()) {
                    onCreateShelf(title)
                    newTitle = ""
                }
            }
        }

        if (shelves.isEmpty()) {
            Text(stringResource(R.string.no_shelves), color = Muted, fontSize = 12.sp)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shelves, key = { it.id }) { shelf ->
                    NavigationPill(shelf.title, selected = shelf.id == selected?.id) {
                        selectedId = shelf.id
                        renameTitle = shelf.title
                    }
                }
            }
            selected?.let { shelf ->
                if (renameTitle.isBlank()) renameTitle = shelf.title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f).height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF182635))
                            .border(1.dp, Color(0xFF40566A), RoundedCornerShape(10.dp))
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = renameTitle,
                            onValueChange = { renameTitle = it },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(Gold),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    NavigationPill(stringResource(R.string.rename_shelf)) { onRenameShelf(shelf.id, renameTitle) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavigationPill(stringResource(if (shelf.visible) R.string.hide_shelf else R.string.show_shelf)) {
                        onToggleVisibility(shelf.id)
                    }
                    NavigationPill(stringResource(R.string.move_shelf_up)) { onMoveShelf(shelf.id, -1) }
                    NavigationPill(stringResource(R.string.move_shelf_down)) { onMoveShelf(shelf.id, 1) }
                    NavigationPill(stringResource(R.string.delete_shelf)) { onDeleteShelf(shelf.id) }
                    Spacer(Modifier.weight(1f))
                    Text(stringResource(R.string.shelf_app_count, shelf.packageNames.size), color = Muted, fontSize = 10.sp)
                }
                val shelfApps = shelf.packageNames.mapNotNull { appsByPackage[it] }
                if (shelf.visible) {
                    SectionHeading(title = shelf.title, subtitle = stringResource(R.string.shelf_visible))
                    if (shelfApps.isEmpty()) {
                        Text(stringResource(R.string.shelf_empty), color = Muted, fontSize = 11.sp)
                    } else {
                        AppRow(
                            apps = shelfApps,
                            onLaunchApp = onLaunchApp,
                            compact = true,
                            favorites = favorites,
                            onToggleFavorite = onToggleFavorite
                        )
                    }
                } else {
                    Text(stringResource(R.string.shelf_hidden_hint), color = Muted, fontSize = 11.sp)
                }
                Text(stringResource(R.string.shelf_add_apps), color = Color(0xFFB8C5D1), fontSize = 11.sp)
                val availableApps = apps.filter { it.packageName !in shelf.packageNames }
                if (availableApps.isEmpty()) {
                    Text(stringResource(R.string.shelf_all_apps_added), color = Muted, fontSize = 11.sp)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(availableApps, key = { it.packageName }) { app ->
                            GroupAppCard(
                                app,
                                stringResource(R.string.add_app),
                                { onAddApp(shelf.id, app.packageName) },
                                { onLaunchApp(app.packageName) }
                            )
                        }
                    }
                }
                if (shelfApps.isNotEmpty()) {
                    Text(stringResource(R.string.shelf_remove_apps), color = Color(0xFFB8C5D1), fontSize = 11.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(shelfApps, key = { it.packageName }) { app ->
                            GroupAppCard(
                                app,
                                stringResource(R.string.remove_app),
                                { onRemoveApp(shelf.id, app.packageName) },
                                { onLaunchApp(app.packageName) }
                            )
                        }
                    }
                }
            }
        }

        shelves.filter { it.visible && it.id != selected?.id }.forEach { shelf ->
            val shelfApps = shelf.packageNames.mapNotNull { appsByPackage[it] }
            SectionHeading(title = shelf.title, subtitle = stringResource(R.string.shelf_visible))
            if (shelfApps.isEmpty()) {
                Text(stringResource(R.string.shelf_empty), color = Muted, fontSize = 11.sp)
            } else {
                AppRow(apps = shelfApps, onLaunchApp = onLaunchApp, compact = true, favorites = favorites, onToggleFavorite = onToggleFavorite)
            }
        }
    }
}

@Composable
private fun HomeShelvesSection(
    shelves: List<LauncherShelf>,
    apps: List<InstalledApp>,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onLaunchApp: (String) -> Unit
) {
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }
    val visibleShelves = shelves.filter { it.visible }
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        visibleShelves.forEach { shelf ->
            val shelfApps = shelf.packageNames.mapNotNull { appsByPackage[it] }
            if (shelfApps.isNotEmpty()) {
                Column {
                    SectionHeading(
                        title = shelf.title,
                        subtitle = stringResource(R.string.shelf_app_count, shelfApps.size),
                        accent = true
                    )
                    Spacer(Modifier.height(10.dp))
                    AppRow(
                        apps = shelfApps,
                        onLaunchApp = onLaunchApp,
                        compact = true,
                        favorites = favorites,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomGroupsSection(
    groups: List<LauncherGroup>,
    apps: List<InstalledApp>,
    onCreateGroup: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onAddAppToGroup: (String, String) -> Unit,
    onRemoveAppFromGroup: (String, String) -> Unit,
    onLaunchApp: (String) -> Unit
) {
    var newGroupTitle by remember { mutableStateOf("") }
    var selectedGroupId by remember(groups) { mutableStateOf(groups.firstOrNull()?.id.orEmpty()) }
    val selectedGroup = groups.firstOrNull { it.id == selectedGroupId } ?: groups.firstOrNull()
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }
    val groupApps = selectedGroup?.packageNames.orEmpty().mapNotNull { appsByPackage[it] }
    val availableApps = apps.filter { it.packageName !in selectedGroup?.packageNames.orEmpty() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading(title = stringResource(R.string.my_groups), subtitle = stringResource(R.string.customize_home), accent = true)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f).height(42.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFF182635))
                    .border(1.dp, Color(0xFF40566A), RoundedCornerShape(11.dp))
                    .padding(horizontal = 13.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = newGroupTitle,
                    onValueChange = { newGroupTitle = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Gold),
                    modifier = Modifier.fillMaxWidth()
                ) { inner ->
                    if (newGroupTitle.isBlank()) Text(stringResource(R.string.new_group_name), color = Muted, fontSize = 12.sp)
                    inner()
                }
            }
            NavigationPill(stringResource(R.string.create_group)) {
                val title = newGroupTitle.trim()
                if (title.isNotEmpty()) {
                    onCreateGroup(title)
                    newGroupTitle = ""
                }
            }
        }

        if (groups.isEmpty()) {
            Text(stringResource(R.string.create_group_hint), color = Muted, fontSize = 12.sp)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(groups, key = { it.id }) { group ->
                    NavigationPill(group.title, selected = group.id == selectedGroupId) {
                        selectedGroupId = group.id
                    }
                }
            }
            selectedGroup?.let { group ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${group.title} · ${groupApps.size} приложений", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    NavigationPill(stringResource(R.string.delete_group)) { onDeleteGroup(group.id) }
                }
                if (groupApps.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(groupApps, key = { it.packageName }) { app ->
                            GroupAppCard(app, stringResource(R.string.remove_app), { onRemoveAppFromGroup(group.id, app.packageName) }, { onLaunchApp(app.packageName) })
                        }
                    }
                } else {
                    Text(stringResource(R.string.group_empty), color = Muted, fontSize = 11.sp)
                }
                Text(stringResource(R.string.add_app), color = Color(0xFFB8C5D1), fontSize = 11.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(availableApps, key = { it.packageName }) { app ->
                        GroupAppCard(app, stringResource(R.string.add_app), { onAddAppToGroup(group.id, app.packageName) }, { onLaunchApp(app.packageName) })
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupAppCard(
    app: InstalledApp,
    actionLabel: String,
    onClick: () -> Unit,
    onLaunch: () -> Unit
) {
    var launchFocused by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(13.dp)
    Column(
        modifier = Modifier.width(132.dp).clip(cardShape)
            .background(Color(0xFF172331))
            .border(if (launchFocused) 2.dp else 1.dp, if (launchFocused) Gold else Color(0xFF344454), cardShape)
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .onFocusChanged { launchFocused = it.isFocused }
                .clickable(onClick = onLaunch).focusable(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(bitmap = app.icon.asImageBitmap(), contentDescription = app.label,
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)))
            Spacer(Modifier.width(7.dp))
            Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        NavigationPill(actionLabel, onClick = onClick)
    }
}

@Composable
private fun ArchiveFilmsShelf(
    films: List<ArchiveFilm>,
    loading: Boolean,
    onFilmFocused: (ArchiveFilm) -> Unit
) {
    val context = LocalContext.current
    Column {
        SectionHeading(
            title = stringResource(R.string.archive_films),
            subtitle = stringResource(R.string.archive_source)
        )
        Spacer(Modifier.height(13.dp))
        when {
            loading -> Text(
                stringResource(R.string.archive_loading),
                color = Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 18.dp)
            )
            films.isEmpty() -> Text(
                stringResource(R.string.archive_unavailable),
                color = Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 18.dp)
            )
            else -> LazyRow(
                horizontalArrangement = Arrangement.spacedBy(15.dp),
                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
            ) {
                items(films, key = { it.identifier }) { film ->
                    var focused by remember { mutableStateOf(false) }
                    val shape = RoundedCornerShape(13.dp)
                    Column(
                        modifier = Modifier
                            .width(154.dp)
                            .scale(if (focused) 1.045f else 1f)
                            .clip(shape)
                            .background(Color(0xFF172331))
                            .border(if (focused) 2.dp else 1.dp, if (focused) Gold else Color(0xFF344454), shape)
                            .onFocusChanged {
                                focused = it.isFocused
                                if (it.isFocused) onFilmFocused(film)
                            }
                            .clickable {
                                onFilmFocused(film)
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://archive.org/details/${film.identifier}")
                                )
                                runCatching { context.startActivity(intent) }
                            }
                            .focusable()
                            .padding(7.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data("https://archive.org/services/img/" + film.identifier)
                                .crossfade(350)
                                .build(),
                            contentDescription = film.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            film.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold
                        )
                        val detail = listOf(film.year, film.creator).filter { it.isNotBlank() }.joinToString(" · ")
                        if (detail.isNotBlank()) {
                            Text(
                                detail,
                                color = Muted,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        Text(
            stringResource(R.string.archive_disclaimer),
            color = Color(0xFF718194),
            fontSize = 9.sp,
            modifier = Modifier.padding(top = 7.dp)
        )
    }
}

@Composable
private fun HeroPanel(
    appCount: Int,
    featuredFilm: ArchiveFilm?,
    onOpenApps: () -> Unit,
    onOpenFilm: (ArchiveFilm) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(25.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(252.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to Color(0xFF263B4E),
                        0.52f to Color(0xFF192A3A),
                        1f to Color(0xFF101A27)
                    )
                )
            )
            .border(1.dp, Color(0xFF40566A), shape)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(330.dp)
                .offset(x = 72.dp, y = 18.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x334DA1B9), Color(0x003B6A82))
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 74.dp)
                .size(174.dp)
                .border(1.dp, Color(0x557D9BAE), CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 99.dp)
                .size(124.dp)
                .border(1.dp, Color(0x447D9BAE), CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 140.dp)
                .size(42.dp)
                .clip(CircleShape)
                .background(Gold),
            contentAlignment = Alignment.Center
        ) {
            Text("▶", color = Color(0xFF172331), fontSize = 17.sp, fontWeight = FontWeight.Black)
        }
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .padding(start = 32.dp, top = 25.dp, bottom = 25.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(0.78f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Gold)
            )
            Spacer(Modifier.width(22.dp))
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(
                        stringResource(R.string.hero_eyebrow),
                        color = Gold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        featuredFilm?.title ?: stringResource(R.string.hero_headline),
                        color = Color.White,
                        fontSize = if (featuredFilm == null) 30.sp else 25.sp,
                        lineHeight = if (featuredFilm == null) 35.sp else 30.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        featuredFilm?.let { film ->
                            listOf(film.year, film.creator).filter { it.isNotBlank() }.joinToString(" · ")
                                .ifBlank { "Internet Archive" }
                        } ?: stringResource(R.string.hero_description),
                        color = Color(0xFFB8C5D1),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (focused) Color(0xFFFFD47A) else Gold)
                            .border(
                                width = if (focused) 2.dp else 0.dp,
                                color = Color.White.copy(alpha = if (focused) 0.9f else 0f),
                                shape = RoundedCornerShape(11.dp)
                            )
                            .onFocusChanged { focused = it.isFocused }
                            .clickable {
                                if (featuredFilm != null) onOpenFilm(featuredFilm) else onOpenApps()
                            }
                            .focusable()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (featuredFilm != null) stringResource(R.string.archive_open_film) else stringResource(R.string.hero_action),
                            color = Color(0xFF18212B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(Modifier.width(9.dp))
                        Text("›", color = Color(0xFF18212B), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        stringResource(R.string.hero_app_count, appCount),
                        color = Color(0xFFAAB8C6),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun NavigationPill(label: String, selected: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .then(modifier)
            .clip(shape)
            .background(if (selected || focused) Color(0xFF2C3D4E) else Color.Transparent)
            .border(if (focused) 1.5.dp else if (selected) 1.dp else 0.dp, if (focused) Gold else Color(0xFF526477), shape)
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .focusable()
            .padding(horizontal = 13.dp, vertical = 9.dp)
    ) {
        Text(label, color = if (selected || focused) Color.White else Color(0xFF9BA9B9), fontSize = 11.sp, fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun ServiceShelf(
    title: String,
    subtitle: String,
    apps: List<InstalledApp>,
    emptyMessage: String,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onLaunchApp: (String) -> Unit
) {
    Column {
        SectionHeading(title = title, subtitle = subtitle)
        Spacer(Modifier.height(13.dp))
        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF1B2937), Color(0xFF121C27))))
                    .border(1.dp, Color(0xFF304252), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 15.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(emptyMessage, color = Color(0xFFB5C1CC), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(stringResource(R.string.install_compatible_app_hint), color = Color(0xFF718194), fontSize = 10.sp)
                }
            }
        } else {
            AppRow(apps = apps, onLaunchApp = onLaunchApp, compact = true, favorites = favorites, onToggleFavorite = onToggleFavorite)
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String, accent: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(if (accent) Gold else Color(0xFF66849A)))
        Spacer(Modifier.width(11.dp))
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text(subtitle.uppercase(), color = Color(0xFF77889A), fontSize = 9.sp, letterSpacing = 1.3.sp)
    }
}

@Composable
private fun AppRow(
    apps: List<InstalledApp>,
    onLaunchApp: (String) -> Unit,
    compact: Boolean = false,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(15.dp),
        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
    ) {
        items(apps, key = { it.packageName }) { app ->
            AppCard(
                app = app,
                compact = compact,
                favorite = favorites.contains(app.packageName),
                onToggleFavorite = { onToggleFavorite(app.packageName) },
                onClick = { onLaunchApp(app.packageName) }
            )
        }
    }
}

@Composable
private fun AppCard(
    app: InstalledApp,
    compact: Boolean,
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(17.dp)
    Column(
        modifier = Modifier
            .width(if (compact) 154.dp else 172.dp)
            .height(if (compact) 105.dp else 124.dp)
            .scale(if (focused) 1.045f else 1f)
            .clip(shape)
            .background(
                if (focused) Brush.verticalGradient(listOf(Color(0xFF34485B), Color(0xFF1D2B3A)))
                else Brush.verticalGradient(listOf(Color(0xFF202D3A), Surface))
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Gold else Color(0xFF344454),
                shape = shape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .focusable()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                bitmap = app.icon.asImageBitmap(),
                contentDescription = app.label,
                modifier = Modifier.size(if (compact) 37.dp else 43.dp).clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (favorite) "★" else "☆",
                color = if (favorite) Gold else Color(0xFF8292A3),
                fontSize = 20.sp,
                modifier = Modifier.clickable(onClick = onToggleFavorite).focusable()
            )
        }
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun FavoriteOrderButton(
    label: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .width(82.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused && enabled) Color(0xFF34485B) else Color(0xFF182635))
            .border(
                if (focused) 1.5.dp else 1.dp,
                if (focused) Gold else Color(0xFF344454),
                RoundedCornerShape(8.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .then(if (enabled) Modifier.clickable(onClick = onClick).focusable() else Modifier)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$label  $description",
            color = if (enabled) Color.White else Color(0xFF596777),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun EmptyAppsPanel(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().height(105.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .border(1.dp, Color(0xFF344454), RoundedCornerShape(16.dp))
            .padding(20.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(message, color = Muted, fontSize = 14.sp)
    }
}
