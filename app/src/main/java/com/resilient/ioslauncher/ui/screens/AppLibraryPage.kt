package com.resilient.ioslauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resilient.ioslauncher.model.AppCategory
import com.resilient.ioslauncher.model.AppInfo
import com.resilient.ioslauncher.model.LauncherTweaks
import com.resilient.ioslauncher.ui.components.IOSAppIcon

@Composable
fun AppLibraryPage(
    apps: List<AppInfo>,
    tweaks: LauncherTweaks,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenSpotlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = remember(apps) {
        apps.groupBy { it.category }.toList().sortedBy { it.first.ordinal }
    }
    var expandedCategory by remember { mutableStateOf<AppCategory?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // iOS App Library Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x661C1C1E))
                .clickable { onOpenSpotlight() }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "App Library Search",
                tint = Color(0xAAFFFFFF),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "App Library",
                color = Color(0xAAFFFFFF),
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (expandedCategory != null) {
            val catApps = apps.filter { it.category == expandedCategory }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = expandedCategory!!.title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Back",
                    color = Color(0xFF0A84FF),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { expandedCategory = null }
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(catApps, key = { it.packageName }) { app ->
                    IOSAppIcon(
                        app = app,
                        showLabel = true,
                        themeMode = tweaks.iconThemeMode,
                        onClick = { onLaunchApp(app) },
                        onLongPress = {},
                        onRemoveClick = {}
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(grouped, key = { it.first.name }) { (category, catApps) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(156.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0x662C2C2E))
                                .clickable { expandedCategory = category }
                                .padding(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                val topRow = catApps.take(2)
                                val bottomRow = catApps.drop(2).take(2)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    topRow.forEach { app ->
                                        IOSAppIcon(
                                            app = app,
                                            iconSize = 52.dp,
                                            showLabel = false,
                                            themeMode = tweaks.iconThemeMode,
                                            onClick = { onLaunchApp(app) },
                                            onLongPress = {},
                                            onRemoveClick = {}
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    bottomRow.forEach { app ->
                                        IOSAppIcon(
                                            app = app,
                                            iconSize = 52.dp,
                                            showLabel = false,
                                            themeMode = tweaks.iconThemeMode,
                                            onClick = { onLaunchApp(app) },
                                            onLongPress = {},
                                            onRemoveClick = {}
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = category.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
