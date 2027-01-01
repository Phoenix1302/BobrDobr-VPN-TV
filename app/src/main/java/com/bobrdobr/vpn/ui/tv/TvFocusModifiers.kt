package com.bobrdobr.vpn.ui.tv

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bobrdobr.vpn.ui.theme.NeonCyan
import com.bobrdobr.vpn.ui.theme.neonGlow

/**
 * Overscan-safe margins and sizing guidelines for 10-foot Android TV / Google TV layouts.
 */
object TvDefaults {
    val OverscanHorizontal: Dp = 28.dp
    val OverscanVertical: Dp = 20.dp
    val SidebarWidth: Dp = 200.dp
    val SidebarCompactWidth: Dp = 76.dp
    val CardPadding = PaddingValues(16.dp)
}

/**
 * Makes any Compose container clearly interactive with a D-pad / TV remote:
 * - Scales up slightly on focus
 * - Draws a crisp neon border + subtle ambient glow when focused
 * - Supports click/OK/Enter natively via Compose clickable (without hiding focus!)
 */
fun Modifier.tvFocusable(
    enabled: Boolean = true,
    focusColor: Color = NeonCyan,
    shape: Shape = RoundedCornerShape(14.dp),
    borderWidth: Dp = 2.5.dp,
    cornerRadius: Dp = 14.dp,
    focusedScale: Float = 1.03f,
    glowRadius: Dp = 10.dp,
    glowAlpha: Float = 0.42f,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) focusedScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "tv_focus_scale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    this
        .scale(scale)
        .then(
            if (isFocused && enabled && glowRadius > 0.dp) {
                Modifier.neonGlow(
                    color = focusColor,
                    radius = glowRadius,
                    cornerRadius = cornerRadius,
                    alpha = glowAlpha
                )
            } else {
                Modifier
            }
        )
        .then(
            if (isFocused && enabled) {
                Modifier.border(borderWidth, focusColor, shape)
            } else {
                Modifier
            }
        )
        .onFocusChanged { state ->
            val focusedNow = state.isFocused || state.hasFocus
            if (focusedNow != isFocused) {
                isFocused = focusedNow
                onFocusChange?.invoke(focusedNow)
            }
        }
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else {
                Modifier.focusable(enabled = enabled, interactionSource = interactionSource)
            }
        )
}

/**
 * Helper to highlight focus ring on a standard Material Button / OutlinedButton / TextButton
 * so D-pad selection is unmistakable from 2-3 meters away.
 */
fun Modifier.tvButtonFocus(
    focusColor: Color = NeonCyan,
    shape: Shape = RoundedCornerShape(12.dp),
    cornerRadius: Dp = 12.dp,
    focusedScale: Float = 1.04f
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "tv_btn_scale"
    )

    this
        .scale(scale)
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .then(
            if (isFocused) {
                Modifier
                    .neonGlow(color = focusColor, radius = 10.dp, cornerRadius = cornerRadius, alpha = 0.45f)
                    .border(2.5.dp, focusColor, shape)
            } else {
                Modifier
            }
        )
}

/**
 * Checks whether the TV device has an activity capable of opening an HTTP/HTTPS URL.
 */
fun canOpenUrlOnTv(context: Context, url: String): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.resolveActivity(context.packageManager) != null
    } catch (_: Exception) {
        false
    }
}

/**
 * Attempts to open a URL on the TV device. Returns false if no browser/handler exists.
 */
fun tryOpenUrlOnTv(context: Context, url: String): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            true
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }
}

@Composable
fun tvOutlinedBorder(color: Color = NeonCyan): BorderStroke =
    BorderStroke(1.dp, color.copy(alpha = 0.65f))
