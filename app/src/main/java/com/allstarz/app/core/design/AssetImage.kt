package com.allstarz.app.core.design

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private object AssetBitmapCache {
    private val cache = LruCache<String, Bitmap>(24)

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bmp: Bitmap) {
        cache.put(key, bmp)
    }
}

/**
 * Loads original bundled JPG portraits/covers from `app/src/main/assets/images/`
 * or custom `content://` URIs picked by the player, with instant in-memory LRU caching.
 */
@Composable
fun AssetOrUriImage(
    pathOrUri: String,
    contentDescription: String,
    fallbackInitials: String = "AS",
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val p = LocalStarzPalette.current

    val bitmap = remember(pathOrUri) {
        if (pathOrUri.isBlank()) return@remember null
        AssetBitmapCache.get(pathOrUri)?.let { return@remember it }

        val loaded = runCatching {
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } else {
                val assetPath = pathOrUri.removePrefix("assets/").let {
                    if (it.startsWith("images/")) it else "images/$it"
                }
                context.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        }.getOrNull()

        if (loaded != null) {
            AssetBitmapCache.put(pathOrUri, loaded)
        }
        loaded
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier.background(p.accentGradient),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fallbackInitials.take(2).uppercase(),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
