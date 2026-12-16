package kz.cartuning.tv

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource

private data class InstalledApp(
    val label: String,
    val packageName: String,
    val icon: Bitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val apps = loadInstalledApps()
        val recentPackages = mutableStateListOf<String>().apply {
            addAll(
                getSharedPreferences("launcher_state", MODE_PRIVATE)
                    .getString("recent_apps", "")
                    .orEmpty()
                    .split("|")
                    .filter { it.isNotBlank() }
            )
        }

        setContent {
            TvHome(
                apps = apps,
                recentPackages = recentPackages,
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

private val Gold = Color(0xFFD7A84B)
private val Background = Color(0xFF090D13)
private val Card = Color(0xFF202A36)

@Composable
private fun TvHome(
    apps: List<InstalledApp>,
    recentPackages: List<String>,
    onLaunchApp: (String) -> Unit
) {
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }

    MaterialTheme {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF182331), Background))),
            contentPadding = PaddingValues(horizontal = 42.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.brand_name), color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text(stringResource(R.string.top_navigation), color = Color.LightGray, fontSize = 13.sp)
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(174.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF263747), Color(0xFF17212D), Color(0xFF111923))
                            )
                        )
                        .padding(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.hero_kicker), color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.hero_title), color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.hero_subtitle), color = Color(0xFFB8C2CE), fontSize = 14.sp)
                    }
                    Text("▶", color = Gold, fontSize = 48.sp, modifier = Modifier.padding(horizontal = 28.dp))
                }
            }

            item {
                if (apps.isEmpty()) {
                    ContentRow(stringResource(R.string.apps), listOf(stringResource(R.string.no_apps)))
                } else {
                    AppRow(title = stringResource(R.string.apps), apps = apps, onLaunchApp = onLaunchApp)
                }
            }

            item {
                val recentApps = recentPackages.mapNotNull { appsByPackage[it] }
                if (recentApps.isNotEmpty()) {
                    AppRow(
                        title = stringResource(R.string.recent_apps),
                        apps = recentApps,
                        onLaunchApp = onLaunchApp
                    )
                }
            }

            item {
                ContentRow(
                    stringResource(R.string.continue_watching),
                    listOf(stringResource(R.string.history_placeholder))
                )
            }

            item {
                ContentRow(
                    stringResource(R.string.recommendations),
                    listOf(stringResource(R.string.recommendations_placeholder))
                )
            }
        }
    }
}

@Composable
private fun AppRow(
    title: String,
    apps: List<InstalledApp>,
    onLaunchApp: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(apps, key = { it.packageName }) { app ->
                AppCard(app = app, onClick = { onLaunchApp(app.packageName) })
            }
        }
    }
}

@Composable
private fun AppCard(app: InstalledApp, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .width(150.dp)
            .height(104.dp)
            .clip(shape)
            .background(if (focused) Color(0xFF35485B) else Card)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Gold else Color(0xFF354252),
                shape = shape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .focusable()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Image(
            bitmap = app.icon.asImageBitmap(),
            contentDescription = app.label,
            modifier = Modifier.size(42.dp)
        )
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun ContentRow(title: String, entries: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(entries) { entry ->
                Box(
                    modifier = Modifier
                        .width(250.dp)
                        .height(68.dp)
                        .background(Card, RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF354252), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(entry, color = Color(0xFFB8C2CE), fontSize = 12.sp)
                }
            }
        }
    }
}
