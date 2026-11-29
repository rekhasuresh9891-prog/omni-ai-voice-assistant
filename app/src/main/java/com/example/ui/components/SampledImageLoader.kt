package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private object SampledDrawableCache {
    private val cache = ConcurrentHashMap<Long, ImageBitmap>()

    private fun cacheKey(resId: Int, bucketPx: Int): Long {
        return (resId.toLong() shl 32) or (bucketPx.toLong() and 0xFFFFFFFFL)
    }

    fun bucketSize(targetMaxPx: Int): Int {
        return when {
            targetMaxPx <= 128 -> 128
            targetMaxPx <= 256 -> 256
            else -> 384
        }
    }

    fun get(resId: Int, bucketPx: Int): ImageBitmap? = cache[cacheKey(resId, bucketPx)]

    fun decodeAndPut(context: Context, @DrawableRes resId: Int, bucketPx: Int): ImageBitmap? {
        val key = cacheKey(resId, bucketPx)
        cache[key]?.let { return it }

        val decoded = runCatching {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@runCatching null
            }

            var inSampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / (inSampleSize * 2) >= bucketPx) {
                inSampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                this.inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
        }.getOrNull()

        if (decoded != null) {
            cache.putIfAbsent(key, decoded)
        }
        return decoded
    }
}

suspend fun prewarmAvatarDrawables(context: Context) = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    SampledDrawableCache.decodeAndPut(appCtx, R.drawable.img_avatar_female, 256)
    SampledDrawableCache.decodeAndPut(appCtx, R.drawable.img_avatar_male, 256)
    SampledDrawableCache.decodeAndPut(appCtx, R.drawable.img_avatar_female_scene, 256)
    SampledDrawableCache.decodeAndPut(appCtx, R.drawable.img_avatar_male_scene, 256)
}

@Composable
fun rememberSampledDrawablePainter(
    @DrawableRes resId: Int,
    targetMaxPx: Int = 256
): Painter {
    val context = LocalContext.current
    val bucketPx = SampledDrawableCache.bucketSize(targetMaxPx)
    var bitmap by remember(resId, bucketPx) {
        mutableStateOf(SampledDrawableCache.get(resId, bucketPx))
    }
    var decodeFailed by remember(resId, bucketPx) { mutableStateOf(false) }

    LaunchedEffect(resId, bucketPx) {
        if (bitmap == null && !decodeFailed) {
            val loaded = withContext(Dispatchers.IO) {
                SampledDrawableCache.decodeAndPut(context.applicationContext, resId, bucketPx)
            }
            if (loaded != null) {
                bitmap = loaded
            } else {
                decodeFailed = true
            }
        }
    }

    val currentBitmap = bitmap
    if (currentBitmap != null) {
        return remember(currentBitmap) { BitmapPainter(currentBitmap) }
    }
    if (decodeFailed) {
        return painterResource(id = resId)
    }
    return remember { ColorPainter(Color(0xFF101B2E)) }
}
