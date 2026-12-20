package com.perio.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Calm, emphasized ease-out curve matching cubic-bezier(0.22, 1, 0.36, 1).
 * No bounce, no overshoot.
 */
val PerioEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

object PerioMotion {
    const val FAST_MS = 250
    const val MEDIUM_MS = 350
    const val SLOW_MS = 450
    const val INTRO_MS = 950
    const val STAGGER_MS = 40

    fun <T> spec(
        durationMillis: Int = MEDIUM_MS,
        delayMillis: Int = 0,
        reducedMotion: Boolean = false,
    ): TweenSpec<T> = tween(
        durationMillis = if (reducedMotion) 0 else durationMillis,
        delayMillis = if (reducedMotion) 0 else delayMillis,
        easing = PerioEasing,
    )
}

/**
 * Respects the Android system "Remove animations" accessibility setting
 * (`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`).
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        } catch (_: Throwable) {
            1f
        }
        scale == 0f
    }
}
