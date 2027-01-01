package com.bobrdobr.vpn.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobrdobr.vpn.ui.theme.BackgroundCard
import com.bobrdobr.vpn.ui.theme.BackgroundCardActive
import com.bobrdobr.vpn.ui.theme.BackgroundMain
import com.bobrdobr.vpn.ui.theme.CardBorder
import com.bobrdobr.vpn.ui.theme.NeonAmber
import com.bobrdobr.vpn.ui.theme.NeonAmberGlow
import com.bobrdobr.vpn.ui.theme.NeonCyan
import com.bobrdobr.vpn.ui.theme.NeonEmerald
import com.bobrdobr.vpn.ui.theme.NeonRed
import com.bobrdobr.vpn.ui.theme.TextPrimary
import com.bobrdobr.vpn.ui.theme.TextSecondary
import com.bobrdobr.vpn.ui.theme.circularNeonGlow
import org.bobrdobr.vpn.core.model.VpnState

/**
 * BeaverConnectButton (Android TV edition):
 * Large circular connection control with unmistakable D-pad focus ring, scale, and glow.
 */
@Composable
fun BeaverConnectButton(
    vpnState: VpnState,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    isBlocked: Boolean = false,
    focusRequester: FocusRequester? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isFocused by remember { mutableStateOf(false) }

    val targetScale = when {
        isPressed -> 0.95f
        isFocused -> 1.07f
        else -> 1.0f
    }

    val buttonScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "tv_connect_scale"
    )

    val isConnected = vpnState is VpnState.Connected
    val isConnecting = vpnState is VpnState.Connecting ||
        vpnState is VpnState.Reconnecting ||
        vpnState is VpnState.Disconnecting

    val infiniteTransition = rememberInfiniteTransition(label = "comet_transition")

    val cometRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "comet_angle"
    )

    val auraScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isConnected) 1.14f else if (isConnecting) 1.17f else 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isConnecting) 800 else 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_scale"
    )

    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = if (isConnected) 0.35f else if (isConnecting) 0.45f else if (isFocused) 0.22f else 0f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isConnecting) 800 else 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )

    val FrostCyan = Color(0xFF70D6FF)
    val FrostIce = Color(0xFFA5E5FF)
    val FrostDark = Color(0xFF0C1F2D)
    val FrostBg = Color(0xFF07121C)

    val glowColor = when {
        isConnected -> NeonEmerald
        isConnecting -> NeonAmber
        isBlocked -> FrostCyan
        vpnState is VpnState.Error -> NeonRed
        isFocused -> NeonCyan
        else -> Color.Transparent
    }

    val focusRingColor = when {
        isConnected -> NeonEmerald
        isConnecting -> NeonAmber
        isBlocked -> FrostIce
        else -> NeonCyan
    }

    val animatedGlowColor by animateColorAsState(
        targetValue = glowColor,
        animationSpec = tween(300),
        label = "glow_color"
    )

    Box(
        modifier = modifier
            .size(260.dp)
            .scale(buttonScale),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Ambient breathing aura
        if (isConnected || isConnecting || isFocused) {
            Box(
                modifier = Modifier
                    .size(236.dp)
                    .scale(auraScale)
                    .clip(CircleShape)
                    .background(animatedGlowColor.copy(alpha = auraAlpha))
            )
        }

        // Layer 2: Circular neon glow
        Box(
            modifier = Modifier
                .size(214.dp)
                .circularNeonGlow(
                    color = animatedGlowColor,
                    radius = when {
                        isFocused -> 26.dp
                        isConnected -> 22.dp
                        isConnecting -> 18.dp
                        isBlocked -> 16.dp
                        else -> 0.dp
                    },
                    alpha = when {
                        isFocused -> 0.55f
                        isConnected -> 0.45f
                        isConnecting -> 0.4f
                        isBlocked -> 0.35f
                        else -> 0f
                    }
                )
        )

        // Layer 3: Perimeter Border / Beam
        when {
            isConnecting -> {
                Canvas(modifier = Modifier.size(212.dp)) {
                    drawCircle(
                        color = CardBorder,
                        radius = (size.minDimension - 2.dp.toPx()) / 2f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                Canvas(
                    modifier = Modifier
                        .size(212.dp)
                        .rotate(cometRotation)
                ) {
                    val strokeWidth = 5.dp.toPx()
                    val sweep = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        0.75f to NeonAmber.copy(alpha = 0.3f),
                        0.92f to NeonAmber,
                        1.0f to NeonAmberGlow
                    )
                    drawCircle(
                        brush = sweep,
                        radius = (size.minDimension - strokeWidth) / 2f,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
            isConnected -> {
                Canvas(modifier = Modifier.size(212.dp)) {
                    val strokeWidth = if (isFocused) 5.dp.toPx() else 3.5.dp.toPx()
                    drawCircle(
                        color = NeonEmerald,
                        radius = (size.minDimension - strokeWidth) / 2f,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
            isBlocked -> {
                Canvas(modifier = Modifier.size(212.dp)) {
                    val strokeWidth = 3.dp.toPx()
                    val sweep = Brush.sweepGradient(
                        0.0f to FrostCyan.copy(alpha = 0.35f),
                        0.25f to FrostIce,
                        0.5f to FrostCyan.copy(alpha = 0.35f),
                        0.75f to FrostIce,
                        1.0f to FrostCyan.copy(alpha = 0.35f)
                    )
                    drawCircle(
                        brush = sweep,
                        radius = (size.minDimension - strokeWidth) / 2f,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
            else -> {
                Canvas(modifier = Modifier.size(212.dp)) {
                    val strokeWidth = if (isFocused) 4.dp.toPx() else 2.dp.toPx()
                    drawCircle(
                        color = if (isFocused) NeonCyan else CardBorder,
                        radius = (size.minDimension - strokeWidth) / 2f,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
        }

        // Layer 4: Inner Clickable & D-pad Focusable Surface
        val focusMod = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
        Box(
            modifier = focusMod
                .size(196.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = when {
                            isConnected -> listOf(BackgroundCardActive, BackgroundMain)
                            isBlocked -> listOf(FrostDark, FrostBg)
                            isFocused -> listOf(Color(0xFF172B35), BackgroundMain)
                            else -> listOf(BackgroundCard, BackgroundMain)
                        }
                    )
                )
                .border(
                    width = if (isFocused) 3.dp else 1.dp,
                    color = when {
                        isFocused -> focusRingColor
                        isConnected -> NeonEmerald.copy(alpha = 0.5f)
                        isBlocked -> FrostIce.copy(alpha = 0.55f)
                        else -> CardBorder.copy(alpha = 0.6f)
                    },
                    shape = CircleShape
                )
                .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onToggle
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                when {
                    isConnecting -> {
                        Text(
                            text = "ПОДКЛЮЧЕНИЕ…",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = NeonAmber,
                                fontSize = 16.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "УСТАНОВЛЕНИЕ СВЯЗИ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NeonAmber.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    isConnected -> {
                        Text(
                            text = "ПОДКЛЮЧЕНО",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = NeonEmerald,
                                fontSize = 18.sp,
                                letterSpacing = 0.6.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isFocused) "OK — ОТКЛЮЧИТЬ" else "ЗАЩИЩЕНО",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NeonEmerald.copy(alpha = 0.9f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    isBlocked -> {
                        Text(
                            text = "ЗАМОРОЖЕНО",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = FrostIce,
                                fontSize = 17.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "ПОДПИСКА ИСТЕКЛА",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = FrostCyan.copy(alpha = 0.9f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    else -> {
                        Text(
                            text = "ПОДКЛЮЧИТЬ",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isFocused) NeonCyan else TextPrimary,
                                fontSize = 18.sp,
                                letterSpacing = 0.6.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isFocused) "НАЖМИТЕ OK" else "ДЛЯ ЗАЩИТЫ ТВ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isFocused) TextPrimary else TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
