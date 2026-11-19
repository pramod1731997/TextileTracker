package com.example.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Honor Android's animator-duration setting in custom UI animations.
 * The standard Compose animations already observe the platform scale; this
 * guard also avoids our custom navigation movement when the user turns it off.
 */
internal fun businessMotionDuration(baseMillis: Int, systemScale: Float): Int {
    if (baseMillis <= 0 || !systemScale.isFinite() || systemScale <= 0f) return 0
    return (baseMillis * systemScale.coerceIn(0f, 4f)).toInt().coerceAtLeast(1)
}

@Composable
internal fun rememberBusinessAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: SecurityException) {
            1f
        }
        businessMotionDuration(200, scale) > 0
    }
}

internal fun businessLoomCellLabel(
    hasAssignment: Boolean,
    remaining: Int?
): String = when {
    !hasAssignment -> "Available"
    remaining == 0 -> "Cuts completed"
    else -> "Beam mounted"
}
