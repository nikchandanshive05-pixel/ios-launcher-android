package com.resilient.ioslauncher.ui.screens

import android.content.Context
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resilient.ioslauncher.data.WeatherRepository
import com.resilient.ioslauncher.data.WeatherSnapshot
import com.resilient.ioslauncher.model.AppInfo
import com.resilient.ioslauncher.model.LauncherTweaks
import com.resilient.ioslauncher.ui.components.AppFolder
import com.resilient.ioslauncher.ui.components.IOSAppIcon
import com.resilient.ioslauncher.ui.components.IOSFolderIcon
import com.resilient.ioslauncher.ui.theme.IOSTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IOSHomeScreen(
    apps: List<AppInfo>,
    dockApps: List<AppInfo>,
    tweaks: LauncherTweaks,
    isJiggling: Boolean,
    onToggleJiggle: (Boolean) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onRemoveApp: (AppInfo) -> Unit,
    onOpenSpotlight: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenTweaks: () -> Unit,
    onOpenStandBy: () -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onDoubleTapLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val perPage = tweaks.gridColumns * 5
    val googleApps = remember(apps, dockApps) {
        val dockPkgs = dockApps.map { it.packageName }.toSet()
        apps.filter {
            it.packageName !in dockPkgs &&
                (it.packageName.startsWith("com.google.android") || it.packageName == "com.android.vending")
        }
    }
    val googleFolder = remember(googleApps) {
        if (googleApps.size >= 2) AppFolder("google", "Google", googleApps) else null
    }
    val homeApps = remember(apps, dockApps, googleFolder) {
        val dockPkgs = dockApps.map { it.packageName }.toSet()
        val folderPkgs = googleFolder?.apps?.map { it.packageName }?.toSet().orEmpty()
        apps.filterNot { it.packageName in dockPkgs || it.packageName in folderPkgs }
    }
    val appPages = remember(homeApps, perPage) {
        val chunks = homeApps.chunked(perPage)
        if (chunks.isEmpty()) listOf(emptyList()) else chunks
    }
    // Last page is the iOS App Library
    val totalPages = appPages.size + 1
    val pagerState = rememberPagerState(pageCount = { totalPages })

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isJiggling, tweaks.doubleTapToLock) {
                detectTapGestures(
                    onTap = {
                        if (isJiggling) onToggleJiggle(false)
                    },
                    onDoubleTap = {
                        if (tweaks.doubleTapToLock) onDoubleTapLock()
                    },
                    onLongPress = {
                        onToggleJiggle(!isJiggling)
                    }
                )
            }
            .padding(top = 56.dp, bottom = 14.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { pageIndex ->
            if (pageIndex < appPages.size) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (pageIndex == 0) {
                        IOSWidgetRow(
                            onOpenControlCenter = onOpenControlCenter,
                            onOpenTweaks = onOpenTweaks,
                            onOpenStandBy = onOpenStandBy
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(tweaks.gridColumns),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (pageIndex == 0 && googleFolder != null) {
                            item(key = "folder_google") {
                                IOSFolderIcon(
                                    folder = googleFolder,
                                    showLabel = !tweaks.hideLabels,
                                    themeMode = tweaks.iconThemeMode,
                                    onClick = { onOpenFolder(googleFolder) }
                                )
                            }
                        }
                        items(
                            items = appPages[pageIndex],
                            key = { it.packageName }
                        ) { app ->
                            IOSAppIcon(
                                app = app,
                                showLabel = !tweaks.hideLabels,
                                isJiggling = isJiggling,
                                themeMode = tweaks.iconThemeMode,
                                onClick = {
                                    if (isJiggling) onToggleJiggle(false)
                                    else onLaunchApp(app)
                                },
                                onLongPress = { onToggleJiggle(true) },
                                onRemoveClick = { onRemoveApp(app) }
                            )
                        }
                    }
                }
            } else {
                AppLibraryPage(
                    apps = apps,
                    tweaks = tweaks,
                    onLaunchApp = onLaunchApp,
                    onOpenSpotlight = onOpenSpotlight
                )
            }
        }

        // Spotlight pill + Page Dots (Hidden on App Library page)
        if (pagerState.currentPage < appPages.size) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x45FFFFFF))
                        .clickable { onOpenSpotlight() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Search",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                repeat(totalPages) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (selected) 7.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color.White else Color(0x66FFFFFF))
                    )
                }
            }

            // Frosted iOS Dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(IOSTokens.DockShape)
                    .background(IOSTokens.GlassDock)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.take(4).forEach { app ->
                        IOSAppIcon(
                            app = app,
                            iconSize = 56.dp,
                            showLabel = false,
                            isJiggling = isJiggling,
                            themeMode = tweaks.iconThemeMode,
                            onClick = {
                                if (isJiggling) onToggleJiggle(false)
                                else onLaunchApp(app)
                            },
                            onLongPress = { onToggleJiggle(true) },
                            onRemoveClick = { onRemoveApp(app) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IOSWidgetRow(
    onOpenControlCenter: () -> Unit,
    onOpenTweaks: () -> Unit,
    onOpenStandBy: () -> Unit
) {
    val context = LocalContext.current
    var weather by remember { mutableStateOf<WeatherSnapshot?>(null) }
    LaunchedEffect(Unit) {
        weather = WeatherRepository.fetchCurrentWeather()
    }
    val batteryPct = remember {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
    }
    val dayOfWeek = remember {
        SimpleDateFormat("EEE", Locale.getDefault()).format(Date()).uppercase()
    }
    val dayNumber = remember {
        SimpleDateFormat("d", Locale.getDefault()).format(Date())
    }
    val timeText = remember {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Authentic iOS Calendar Widget
        Box(
            modifier = Modifier
                .weight(1f)
                .height(126.dp)
                .clip(IOSTokens.WidgetShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xD91C1C1E), Color(0xEA000000))
                    )
                )
                .clickable { onOpenControlCenter() }
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dayOfWeek,
                    color = IOSTokens.IOSRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = dayNumber,
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = timeText,
                    color = Color(0x99FFFFFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Live iOS Weather Widget (tap for StandBy Mode)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(126.dp)
                .clip(IOSTokens.WidgetShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xD91B3A5C), Color(0xEA0B1E36))
                    )
                )
                .clickable { onOpenStandBy() }
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = weather?.locationLabel ?: "Weather",
                        color = Color(0xCCFFFFFF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Filled.WbSunny,
                        contentDescription = "Weather",
                        tint = IOSTokens.IOSOrange,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = weather?.let { "${it.temperatureC}°" } ?: "--°",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = weather?.condition ?: "StandBy",
                    color = Color(0xB3FFFFFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }

        // Authentic iOS Circular Battery Ring Widget
        Box(
            modifier = Modifier
                .weight(1f)
                .height(126.dp)
                .clip(IOSTokens.WidgetShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xB32C2C2E), Color(0xCC1C1C1E))
                    )
                )
                .clickable { onOpenTweaks() }
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 5.dp.toPx()
                        drawArc(
                            color = Color(0x33FFFFFF),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = IOSTokens.IOSGreen,
                            startAngle = -90f,
                            sweepAngle = 360f * (batteryPct.coerceIn(0, 100) / 100f),
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "Battery",
                        tint = IOSTokens.IOSGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = "$batteryPct%",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
