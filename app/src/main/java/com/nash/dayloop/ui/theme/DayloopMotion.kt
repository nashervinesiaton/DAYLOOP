package com.nash.dayloop.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * Shared DAYLOOP motion system — calm, responsive, zero excessive bounce,
 * and respectful of Android's animator duration scale (reduced motion).
 */
object DayloopMotion {
    const val FastDuration = 160
    const val MediumDuration = 240
    const val EntranceDuration = 340
    const val ProgressDuration = 520

    val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> spec(
        durationMillis: Int = MediumDuration,
        reducedMotion: Boolean = false
    ): FiniteAnimationSpec<T> = if (reducedMotion) {
        snap()
    } else {
        tween(durationMillis = durationMillis, easing = EmphasizedDecelerate)
    }

    fun <T> fastSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        spec(durationMillis = FastDuration, reducedMotion = reducedMotion)

    fun <T> entranceSpec(
        durationMillis: Int = EntranceDuration,
        delayMillis: Int = 0,
        reducedMotion: Boolean = false
    ): FiniteAnimationSpec<T> = if (reducedMotion) {
        snap()
    } else {
        tween(
            durationMillis = durationMillis,
            delayMillis = delayMillis,
            easing = EmphasizedDecelerate
        )
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    if (LocalInspectionMode.current) return false
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: SecurityException) {
            false
        }
    }
}
