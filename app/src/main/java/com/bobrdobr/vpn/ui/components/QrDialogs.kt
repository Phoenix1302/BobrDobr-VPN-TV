package com.bobrdobr.vpn.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.bobrdobr.vpn.tv.ImportMode
import com.bobrdobr.vpn.tv.LanImportPayload
import com.bobrdobr.vpn.tv.LocalImportServer
import com.bobrdobr.vpn.tv.QrCodeGenerator
import com.bobrdobr.vpn.ui.theme.BackgroundCard
import com.bobrdobr.vpn.ui.theme.BackgroundInput
import com.bobrdobr.vpn.ui.theme.BackgroundMain
import com.bobrdobr.vpn.ui.theme.CardBorder
import com.bobrdobr.vpn.ui.theme.NeonAmber
import com.bobrdobr.vpn.ui.theme.NeonCyan
import com.bobrdobr.vpn.ui.theme.NeonEmerald
import com.bobrdobr.vpn.ui.theme.NeonRed
import com.bobrdobr.vpn.ui.theme.TextMuted
import com.bobrdobr.vpn.ui.theme.TextPrimary
import com.bobrdobr.vpn.ui.theme.TextSecondary
import com.bobrdobr.vpn.ui.tv.canOpenUrlOnTv
import com.bobrdobr.vpn.ui.tv.tryOpenUrlOnTv
import com.bobrdobr.vpn.ui.tv.tvButtonFocus
import com.bobrdobr.vpn.ui.tv.tvOutlinedBorder

/**
 * Displays a scannable QR code on the TV screen for any URL (Personal Cabinet, Renewal, GitHub, etc.).
 * Avoids failing Intent.ACTION_VIEW crashes on TV boxes without a browser.
 */
@Composable
fun QrLinkDialog(
    title: String,
    subtitle: String,
    url: String,
    onDismiss: () -> Unit,
    accentColor: Color = NeonCyan
) {
    val context = LocalContext.current
    val qrBitmap: Bitmap? = remember(url) { QrCodeGenerator.generate(url, sizePx = 520) }
    val hasBrowser = remember(url) { canOpenUrlOnTv(context, url) }
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            closeFocus.requestFocus()
        } catch (_: Exception) {
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.62f)
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(22.dp)),
        containerColor = BackgroundCard,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR-код ссылки",
                            modifier = Modifier.size(190.dp)
                        )
                    } else {
                        Text(
                            text = "Не удалось создать QR",
                            color = Color.Black,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BackgroundInput)
                            .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = url,
                            color = accentColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Наведите камеру телефона на QR-код, чтобы открыть ссылку",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (hasBrowser) {
                    OutlinedButton(
                        onClick = { tryOpenUrlOnTv(context, url) },
                        shape = RoundedCornerShape(12.dp),
                        border = tvOutlinedBorder(accentColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                        modifier = Modifier.tvButtonFocus(accentColor)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Открыть на ТВ", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = BackgroundMain
                    ),
                    modifier = Modifier
                        .focusRequester(closeFocus)
                        .tvButtonFocus(accentColor)
                ) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Закрыть", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

/**
 * Starts a temporary LAN HTTP server and displays a QR code so the user can send
 * a subscription URL, AmneziaWG .conf file, or OpenConnect credentials straight from their phone.
 */
@Composable
fun LanQrImportDialog(
    title: String,
    initialMode: ImportMode,
    onPayload: (LanImportPayload) -> Result<String>,
    onDismiss: () -> Unit
) {
    var statusText by remember { mutableStateOf("Ожидание отправки с телефона…") }
    var statusIsError by remember { mutableStateOf(false) }
    var statusIsSuccess by remember { mutableStateOf(false) }

    val server = remember(initialMode) {
        LocalImportServer.startImport(initialMode) { payload ->
            val result = onPayload(payload)
            result.onSuccess { msg ->
                statusText = msg
                statusIsError = false
                statusIsSuccess = true
            }.onFailure { err ->
                statusText = err.message ?: "Ошибка импорта"
                statusIsError = true
                statusIsSuccess = false
            }
            result
        }
    }

    DisposableEffect(server) {
        onDispose {
            server?.close()
        }
    }

    val accessUrl = server?.accessUrl
    val qrBitmap = remember(accessUrl) { accessUrl?.let { QrCodeGenerator.generate(it, sizePx = 540) } }
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            closeFocus.requestFocus()
        } catch (_: Exception) {
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.68f)
            .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
        containerColor = BackgroundCard,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Wifi, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
        },
        text = {
            if (accessUrl == null || qrBitmap == null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Не удалось определить локальный IP-адрес телевизора.",
                        color = NeonAmber,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Убедитесь, что ТВ подключён к той же сети Wi‑Fi / Ethernet, что и телефон, и повторите попытку.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(224.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR для импорта с телефона",
                            modifier = Modifier.size(204.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. Отсканируйте QR-код камерой телефона\n2. Вставьте ссылку подписки, .conf AmneziaWG или данные OpenConnect\n3. Нажмите «Отправить на ТВ»",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            lineHeight = 23.sp
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BackgroundInput)
                                .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = accessUrl,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val statusColor = when {
                            statusIsSuccess -> NeonEmerald
                            statusIsError -> NeonRed
                            else -> NeonAmber
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(statusColor.copy(alpha = 0.14f))
                                .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = statusText,
                                color = statusColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = "Телефон и ТВ должны быть в одной локальной сети. Доступ закрывается автоматически при закрытии этого окна.",
                            color = TextMuted,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (statusIsSuccess) NeonEmerald else NeonCyan,
                    contentColor = BackgroundMain
                ),
                modifier = Modifier
                    .focusRequester(closeFocus)
                    .tvButtonFocus(if (statusIsSuccess) NeonEmerald else NeonCyan)
            ) {
                Text(
                    text = if (statusIsSuccess) "Готово" else "Закрыть",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
