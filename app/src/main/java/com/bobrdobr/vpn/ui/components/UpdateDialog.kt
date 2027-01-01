package com.bobrdobr.vpn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.bobrdobr.vpn.ui.theme.BackgroundInput
import com.bobrdobr.vpn.ui.theme.BackgroundMain
import com.bobrdobr.vpn.ui.theme.BackgroundSurface
import com.bobrdobr.vpn.ui.theme.CardBorder
import com.bobrdobr.vpn.ui.theme.NeonAmber
import com.bobrdobr.vpn.ui.theme.NeonCyan
import com.bobrdobr.vpn.ui.theme.NeonEmerald
import com.bobrdobr.vpn.ui.theme.NeonRed
import com.bobrdobr.vpn.ui.theme.TextMuted
import com.bobrdobr.vpn.ui.theme.TextPrimary
import com.bobrdobr.vpn.ui.theme.TextSecondary
import com.bobrdobr.vpn.ui.theme.neonGlow
import com.bobrdobr.vpn.ui.tv.tvButtonFocus
import com.bobrdobr.vpn.ui.tv.tvOutlinedBorder
import com.bobrdobr.vpn.update.GitHubRelease
import com.bobrdobr.vpn.update.UpdateState

/**
 * UpdateDialog (Android TV edition):
 * Wide dialog with D-pad focus highlights and QR handoff for GitHub release notes.
 */
@Composable
fun UpdateDialog(
    release: GitHubRelease,
    updateState: UpdateState,
    onDismiss: () -> Unit,
    onDownloadAndInstall: (GitHubRelease) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDownloading = updateState is UpdateState.Downloading
    val isReadyToInstall = updateState is UpdateState.ReadyToInstall
    val errorMsg = (updateState as? UpdateState.Error)?.message
    var showQrRelease by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = modifier
            .fillMaxWidth(0.66f)
            .neonGlow(color = NeonCyan, radius = 10.dp, alpha = 0.25f)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp)),
        confirmButton = {},
        title = null,
        containerColor = BackgroundSurface,
        shape = RoundedCornerShape(20.dp),
        text = {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(NeonCyan.copy(alpha = 0.15f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.RocketLaunch, null, tint = NeonCyan, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Доступно обновление",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 19.sp
                                )
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(NeonEmerald.copy(alpha = 0.15f))
                                        .border(1.dp, NeonEmerald.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = release.tagName,
                                        color = NeonEmerald,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                if (release.apkSize > 0) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "• ${release.apkSize / (1024 * 1024)} МБ",
                                        color = TextMuted,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                        }
                    }

                    if (!isDownloading) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            border = tvOutlinedBorder(TextSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                            modifier = Modifier.tvButtonFocus(TextSecondary)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Закрыть", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Позже", fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = release.title,
                    color = NeonCyan,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp, max = 210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BackgroundInput)
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = release.changelog.ifBlank { "Улучшения производительности и стабильности туннелей." },
                            color = TextSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = errorMsg, color = NeonRed, fontSize = 13.sp)
                }

                if (isDownloading) {
                    val dlState = updateState as UpdateState.Downloading
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Загрузка обновления…", color = NeonAmber, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text("${dlState.progressPercent}%", color = NeonAmber, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { dlState.progressPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = NeonAmber,
                        trackColor = BackgroundInput
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showQrRelease = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvButtonFocus(NeonCyan),
                        shape = RoundedCornerShape(12.dp),
                        border = tvOutlinedBorder(NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
                    ) {
                        Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Релиз на GitHub (QR)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { onDownloadAndInstall(release) },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .tvButtonFocus(NeonEmerald),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald,
                            contentColor = BackgroundMain
                        )
                    ) {
                        Icon(
                            imageVector = if (isReadyToInstall) Icons.Default.SystemUpdate else Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isReadyToInstall) "Установить" else "Скачать и обновить",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    )

    if (showQrRelease) {
        QrLinkDialog(
            title = "Релиз ${release.tagName} на GitHub",
            subtitle = "Отсканируйте QR-код телефоном, чтобы открыть страницу релиза и скачать APK вручную.",
            url = release.htmlUrl,
            accentColor = NeonCyan,
            onDismiss = { showQrRelease = false }
        )
    }
}
