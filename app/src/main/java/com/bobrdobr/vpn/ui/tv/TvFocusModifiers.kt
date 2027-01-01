package com.bobrdobr.vpn.ui.tv

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * IMPORTANT: Draws a crisp outer focus ring via [drawBehind] expanded outside the element bounds
 * so it NEVER paints an opaque glow over backgrounds, text, or icons!
 */
fun Modifier.tvFocusable(
    enabled: Boolean = true,
    focusColor: Color = NeonCyan,
    shape: Shape = RoundedCornerShape(14.dp),
    borderWidth: Dp = 2.dp,
    cornerRadius: Dp = 14.dp,
    focusedScale: Float = 1.025f,
    glowRadius: Dp = 0.dp,
    glowAlpha: Float = 0f,
    focusedOverlayColor: Color = Color.Transparent,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) focusedScale else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 520f),
        label = "tv_focus_scale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    this
        .scale(scale)
        .onFocusChanged { state ->
            val focusedNow = state.isFocused || state.hasFocus
            if (focusedNow != isFocused) {
                isFocused = focusedNow
                onFocusChange?.invoke(focusedNow)
            }
        }
        .drawBehind {
            if (isFocused && enabled) {
                val expand = 3.dp.toPx()
                val cr = cornerRadius.toPx() + expand
                // Subtle outer halo (very light, never harsh)
                drawRoundRect(
                    color = focusColor.copy(alpha = 0.16f),
                    topLeft = Offset(-expand - 3.dp.toPx(), -expand - 3.dp.toPx()),
                    size = Size(size.width + (expand + 3.dp.toPx()) * 2, size.height + (expand + 3.dp.toPx()) * 2),
                    cornerRadius = CornerRadius(cr + 3.dp.toPx(), cr + 3.dp.toPx())
                )
                // Crisp outer focus stroke
                drawRoundRect(
                    color = focusColor,
                    topLeft = Offset(-expand, -expand),
                    size = Size(size.width + expand * 2, size.height + expand * 2),
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(width = borderWidth.toPx())
                )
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
 * Clean outer D-pad focus ring for Material Buttons / OutlinedButtons / TextButtons.
 * Leaves the button fill and label completely untouched and high-contrast.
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
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 520f),
        label = "tv_btn_scale"
    )

    this
        .scale(scale)
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .drawBehind {
            if (isFocused) {
                val gap = 3.5.dp.toPx()
                val cr = cornerRadius.toPx() + gap
                // Soft outer aura
                drawRoundRect(
                    color = focusColor.copy(alpha = 0.18f),
                    topLeft = Offset(-gap - 3.dp.toPx(), -gap - 3.dp.toPx()),
                    size = Size(size.width + (gap + 3.dp.toPx()) * 2, size.height + (gap + 3.dp.toPx()) * 2),
                    cornerRadius = CornerRadius(cr + 3.dp.toPx(), cr + 3.dp.toPx())
                )
                // Crisp outer ring
                drawRoundRect(
                    color = focusColor,
                    topLeft = Offset(-gap, -gap),
                    size = Size(size.width + gap * 2, size.height + gap * 2),
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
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
