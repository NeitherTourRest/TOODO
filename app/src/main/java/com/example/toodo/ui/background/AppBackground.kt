package com.example.toodo.ui.background

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Single global app background.
 *
 * The default is painted from theme colors, so no bitmap ships in the APK.
 * A user-picked photo is decoded off the main thread at a bounded size and
 * drawn behind every screen.
 */
@Composable
fun AppBackground(
    state: BackgroundUiState,
    modifier: Modifier = Modifier
) {
    val base = MaterialTheme.colorScheme.background
    val effectiveMode = if (state.mode == BackgroundMode.CUSTOM && !state.hasCustomImage) {
        BackgroundMode.WATERCOLOR
    } else {
        state.mode
    }

    Box(modifier = modifier.fillMaxSize().background(base)) {
        Crossfade(
            targetState = effectiveMode,
            animationSpec = tween(durationMillis = 520),
            label = "backgroundMode"
        ) { mode ->
            when (mode) {
                BackgroundMode.PLAIN -> Box(Modifier.fillMaxSize())
                BackgroundMode.WATERCOLOR -> WatercolorBackdrop()
                BackgroundMode.CUSTOM -> CustomPhotoBackdrop(state)
            }
        }

        // A constant scrim keeps text readable over photos. It is intentionally
        // light on the default backdrop so the watercolor still shows through.
        val scrimAlpha = when (effectiveMode) {
            BackgroundMode.CUSTOM -> state.dim
            BackgroundMode.WATERCOLOR -> (state.dim * 0.55f).coerceIn(0f, 0.35f)
            BackgroundMode.PLAIN -> 0f
        }
        if (scrimAlpha > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(base.copy(alpha = scrimAlpha))
            )
        }
    }
}

@Composable
private fun CustomPhotoBackdrop(state: BackgroundUiState) {
    val file = state.imageFile
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        file?.path,
        file?.lastModified()
    ) {
        value = null
        if (file != null && file.exists()) {
            value = withContext(Dispatchers.IO) { decodeSampled(file, maxDimension = 2048) }
        }
    }

    Crossfade(
        targetState = bitmap,
        animationSpec = tween(durationMillis = 420),
        label = "backgroundImage"
    ) { image ->
        if (image == null) {
            Box(Modifier.fillMaxSize())
        } else {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (state.blur > 0) Modifier.blur(state.blur.dp) else Modifier),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun WatercolorBackdrop() {
    val background = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    surface,
                    background,
                    background
                )
            )
        )

        // Soft washes, positioned like watercolor blooms on paper.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.18f),
                radius = size.minDimension * 0.72f
            ),
            radius = size.minDimension * 0.72f,
            center = Offset(size.width * 0.12f, size.height * 0.18f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.92f, size.height * 0.38f),
                radius = size.minDimension * 0.66f
            ),
            radius = size.minDimension * 0.66f,
            center = Offset(size.width * 0.92f, size.height * 0.38f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.94f),
                radius = size.minDimension * 0.78f
            ),
            radius = size.minDimension * 0.78f,
            center = Offset(size.width * 0.25f, size.height * 0.94f)
        )
    }
}

private fun decodeSampled(file: File, maxDimension: Int): Bitmap? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        decodeWithImageDecoder(file, maxDimension)
    } else {
        decodeWithBitmapFactory(file, maxDimension)
    }

@RequiresApi(Build.VERSION_CODES.P)
private fun decodeWithImageDecoder(file: File, maxDimension: Int): Bitmap? {
    return runCatching {
        val source = ImageDecoder.createSource(file)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            var sample = 1
            while (width / sample > maxDimension || height / sample > maxDimension) {
                sample *= 2
            }
            decoder.setTargetSampleSize(sample)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
        }
    }.getOrNull()
}

private fun decodeWithBitmapFactory(file: File, maxDimension: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
        sample *= 2
    }

    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return runCatching { BitmapFactory.decodeFile(file.absolutePath, options) }.getOrNull()
}
