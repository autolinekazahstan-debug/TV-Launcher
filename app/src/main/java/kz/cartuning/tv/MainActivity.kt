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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch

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

private val Gold = Color(0xFFE1B45A)
private val Background = Color(0xFF080D14)
private val Surface = Color(0xFF151F2B)
private val Muted = Color(0xFF9BA9B9)

@Composable
private fun TvHome(
    apps: List<InstalledApp>,
    recentPackages: List<String>,
    onLaunchApp: (String) -> Unit
) {
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val recentApps = recentPackages.mapNotNull { appsByPackage[it] }

    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color(0xFF182635),
                            0.42f to Color(0xFF0D1520),
                            1f to Background
                        )
                    )
                )
        ) {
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
                            Text("SMART ENTERTAINMENT", color = Color(0xFF8190A1), fontSize = 9.sp, letterSpacing = 2.5.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF202C39))
                                .border(1.dp, Color(0xFF344455), CircleShape)
                                .padding(horizontal = 17.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Gold))
                            Spacer(Modifier.width(9.dp))
                            Text(stringResource(R.string.top_navigation).substringBefore("     "), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                item {
                    HeroPanel(
                        appCount = apps.size,
                        onOpenApps = { scope.launch { listState.animateScrollToItem(2) } }
                    )
                }

                item {
                    SectionHeading(
                        title = stringResource(R.string.apps),
                        subtitle = if (apps.isEmpty()) stringResource(R.string.no_apps) else "${apps.size} apps ready",
                        accent = true
                    )
                    Spacer(Modifier.height(13.dp))
                    if (apps.isEmpty()) {
                        EmptyAppsPanel(stringResource(R.string.no_apps))
                    } else {
                        AppRow(apps = apps, onLaunchApp = onLaunchApp)
                    }
                }

                if (recentApps.isNotEmpty()) {
                    item {
                        SectionHeading(
                            title = stringResource(R.string.recent_apps),
                            subtitle = "QUICK ACCESS"
                        )
                        Spacer(Modifier.height(13.dp))
                        AppRow(apps = recentApps, onLaunchApp = onLaunchApp, compact = true)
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
private fun HeroPanel(appCount: Int, onOpenApps: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(25.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF263B4E), Color(0xFF172737), Color(0xFF101B28))
                )
            )
            .border(1.dp, Color(0xFF40566A), shape)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(300.dp)
                .offset(x = 35.dp, y = 35.dp)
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
                .padding(end = 65.dp)
                .size(154.dp)
                .border(1.dp, Color(0x557D9BAE), CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 88.dp)
                .size(108.dp)
                .border(1.dp, Color(0x447D9BAE), CircleShape)
        )
        Column(
            modifier = Modifier.fillMaxHeight().padding(start = 34.dp, top = 27.dp, bottom = 27.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("ВАШ ЭКРАН. ВАШИ ПРАВИЛА.", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(
                    "Развлечения\nв одном месте",
                    color = Color.White,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Любимые приложения всегда под рукой",
                    color = Color(0xFFB8C5D1),
                    fontSize = 14.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (focused) Color(0xFFFFD47A) else Gold)
                        .onFocusChanged { focused = it.isFocused }
                        .clickable(onClick = onOpenApps)
                        .focusable()
                        .padding(horizontal = 19.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ОТКРЫТЬ ПРИЛОЖЕНИЯ", color = Color(0xFF18212B), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                    Spacer(Modifier.width(9.dp))
                    Text("›", color = Color(0xFF18212B), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
                Text("$appCount приложений", color = Color(0xFFAAB8C6), fontSize = 12.sp)
            }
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
    compact: Boolean = false
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(15.dp),
        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
    ) {
        items(apps, key = { it.packageName }) { app ->
            AppCard(app = app, compact = compact, onClick = { onLaunchApp(app.packageName) })
        }
    }
}

@Composable
private fun AppCard(app: InstalledApp, compact: Boolean, onClick: () -> Unit) {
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
            if (focused) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Gold))
            }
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
