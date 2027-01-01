package com.bobrdobr.vpn.ui.tv

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bobrdobr.vpn.ui.theme.NeonCyan

/**
 * Overscan-safe margins and sizing guidelines for 10-foot Android TV / Google TV layouts.
 */
object TvDefaults {
    val OverscanHorizontal: Dp = 28.dp
    val OverscanVertical: Dp = 20.dp
    val SidebarWidth: Dp = 196.dp
    val SidebarCompactWidth: Dp = 76.dp
    val CardPadding = PaddingValues(16.dp)
}

/**
 * Clean Android TV focus modifier for cards, nav items, tabs, and rows.
 *
 * Strictly confined inside the element's own bounds (no scaling overflow, no outer halo bleed,
 * no filled wash over text or icons). Uses a crisp border and optional subtle tint.
 */
fun Modifier.tvFocusable(
    enabled: Boolean = true,
    focusColor: Color = NeonCyan,
    shape: Shape = RoundedCornerShape(14.dp),
    borderWidth: Dp = 2.dp,
    cornerRadius: Dp = 14.dp,
    focusedScale: Float = 1.0f,
    glowRadius: Dp = 0.dp,
    glowAlpha: Float = 0f,
    focusedOverlayColor: Color = Color.Transparent,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    this
        .clip(shape)
        .onFocusChanged { state ->
            val focusedNow = state.isFocused || state.hasFocus
            if (focusedNow != isFocused) {
                isFocused = focusedNow
                onFocusChange?.invoke(focusedNow)
            }
        }
        .then(
            if (isFocused && enabled && focusedOverlayColor != Color.Transparent) {
                Modifier.background(focusedOverlayColor, shape)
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
 * Crisp D-pad focus border for Material Buttons / OutlinedButtons / TextButtons.
 * Strictly follows the button's exact shape with zero overflow and high contrast (white ring).
 */
fun Modifier.tvButtonFocus(
    focusColor: Color = NeonCyan,
    shape: Shape = RoundedCornerShape(12.dp),
    cornerRadius: Dp = 12.dp,
    focusedScale: Float = 1.0f
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }

    this
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .then(
            if (isFocused) {
                Modifier.border(width = 2.5.dp, color = Color.White, shape = shape)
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
