package com.iraparthasarathy.telecomplugin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.ShellColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private object GoogleAvatarCache {
    private val cache = LruCache<String, Bitmap>(32)

    fun get(url: String): Bitmap? = cache.get(url)

    fun put(url: String, bitmap: Bitmap) {
        cache.put(url, bitmap)
    }
}

private val avatarPalette = listOf(
    Color(0xFF0EBB4D),
    Color(0xFF0072DE),
    Color(0xFF7C4DFF),
    Color(0xFFE65100),
    Color(0xFF00897B),
    Color(0xFFD81B60)
)

/**
 * Lightweight zero-dependency Google Account circular avatar with in-memory LRU cache
 * and clean initial monogram fallback.
 */
@Composable
fun GoogleAvatar(
    photoUrl: String?,
    displayName: String,
    colors: ShellColors,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val cleanUrl = photoUrl?.trim().orEmpty()
    var bitmap by remember(cleanUrl) {
        mutableStateOf(if (cleanUrl.isNotEmpty()) GoogleAvatarCache.get(cleanUrl) else null)
    }

    LaunchedEffect(cleanUrl) {
        if (cleanUrl.startsWith("https://") && bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                try {
                    val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 6000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (loaded != null) {
                GoogleAvatarCache.put(cleanUrl, loaded)
                bitmap = loaded
            }
        }
    }

    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val tint = avatarPalette[kotlin.math.abs(displayName.lowercase().hashCode()) % avatarPalette.size]
    val ff = LocalAppFontFamily.current

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(colors.iconBg)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (colors.isDark) 0.24f else 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = TextStyle(
                    fontFamily = ff,
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = tint
            )
        }
    }
}
