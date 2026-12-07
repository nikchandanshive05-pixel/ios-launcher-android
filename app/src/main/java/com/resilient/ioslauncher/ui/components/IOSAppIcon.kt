package com.resilient.ioslauncher.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resilient.ioslauncher.model.AppInfo
import com.resilient.ioslauncher.model.IconThemeMode
import com.resilient.ioslauncher.ui.theme.IOSTokens

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IOSAppIcon(
    app: AppInfo,
    iconSize: Dp = 60.dp,
    showLabel: Boolean = true,
    isJiggling: Boolean = false,
    themeMode: IconThemeMode = IconThemeMode.DEFAULT,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(app.packageName, app.icon) {
        app.icon?.toImageBitmap(160)
    }

    val jiggleAngle = if (isJiggling) {
        val transition = rememberInfiniteTransition(label = "jiggle")
        val offsetPhase = (app.packageName.hashCode() % 2 == 0)
        transition.animateFloat(
            initialValue = if (offsetPhase) -2.2f else 2.2f,
            targetValue = if (offsetPhase) 2.2f else -2.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 130),
                repeatMode = RepeatMode.Reverse
            ),
            label = "jiggle_rot"
        ).value
    } else {
        0f
    }

    val colorFilter = remember(themeMode) {
        when (themeMode) {
            IconThemeMode.DEFAULT -> null
            IconThemeMode.DARK_TINTED -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(0.45f) }
            )
            IconThemeMode.MONO_GLASS -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(0f) }
            )
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer { rotationZ = jiggleAngle }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(vertical = 4.dp)
    ) {
        Box(contentAlignment = Alignment.TopStart) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(IOSTokens.SquircleIconShape)
                    .background(
                        if (themeMode == IconThemeMode.DARK_TINTED) Color(0xFF1C1C1E)
                        else Color(0x22FFFFFF)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = app.label,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }

            if (isJiggling) {
                Box(
                    modifier = Modifier
                        .offset(x = (-5).dp, y = (-5).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xD9D1D1D6))
                        .clickable { onRemoveClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Remove or Hide",
                        tint = Color.Black,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun Drawable.toImageBitmap(sizePx: Int): ImageBitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bmp.asImageBitmap()
}
