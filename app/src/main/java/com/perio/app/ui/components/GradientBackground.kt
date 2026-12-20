package com.perio.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import com.perio.app.ui.theme.PerioThemeTokens
import kotlin.random.Random

private object GrainCache {
    // Tiny 96x96 monochrome noise tile generated once per process (~36 KB).
    val brush: ShaderBrush by lazy {
        val size = 96
        val pixels = IntArray(size * size)
        val rng = Random(4207)
        for (i in pixels.indices) {
            val v = rng.nextInt(256)
            // Subtle white/black micro-grain at ~7 alpha out of 255 (~2.7%)
            pixels[i] = (0x08 shl 24) or (v shl 16) or (v shl 8) or v
        }
        val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        ShaderBrush(
            ImageShader(
                image = bitmap.asImageBitmap(),
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated,
            ),
        )
    }
}

/**
 * Full-bleed signature Perio vertical gradient with an ultra-lightweight cached noise grain overlay.
 */
@Composable
fun GradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = PerioThemeTokens.colors
    val gradientBrush = remember(colors.gradientTop, colors.gradientMid, colors.gradientBottom) {
        Brush.verticalGradient(
            0.0f to colors.gradientTop,
            0.48f to colors.gradientMid,
            1.0f to colors.gradientBottom,
        )
    }
    val grainBrush = remember { GrainCache.brush }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = gradientBrush)
            drawRect(brush = grainBrush)
        }
        content()
    }
}
