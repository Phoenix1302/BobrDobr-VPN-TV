package com.bobrdobr.vpn.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bobrdobr.vpn.R
import com.bobrdobr.vpn.subscription.SubscriptionInfo
import com.bobrdobr.vpn.subscription.SubscriptionManager
import com.bobrdobr.vpn.subscription.SubscriptionStatus
import com.bobrdobr.vpn.tv.ImportMode
import com.bobrdobr.vpn.tv.LanImportHandler
import com.bobrdobr.vpn.ui.components.LanQrImportDialog
import com.bobrdobr.vpn.ui.components.QrLinkDialog
import com.bobrdobr.vpn.ui.theme.BackgroundCard
import com.bobrdobr.vpn.ui.theme.BackgroundCardActive
import com.bobrdobr.vpn.ui.theme.BackgroundMain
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
import com.bobrdobr.vpn.ui.viewmodel.MainViewModel

/**
 * SubscriptionScreen (Android TV edition):
 * Primary workflow uses LAN QR code import from a phone browser instead of typing URLs with a remote.
 * Personal cabinet / renewal links display as scannable QR codes instead of failing without a TV browser.
 */
@Composable
fun SubscriptionScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val subManager = remember { SubscriptionManager.getInstance(context) }
    val subInfo by subManager.subscriptionInfo.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val isSubscribing by viewModel.isSubscribing.collectAsStateWithLifecycle()
    val subscriptionMessage by viewModel.subscriptionMessage.collectAsStateWithLifecycle()

    var inputUrl by remember { mutableStateOf("") }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var showQrImportDialog by remember { mutableStateOf(false) }
    var cabinetQrUrl by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundMain)
            .verticalScroll(rememberScrollState())
    ) {
        // Header (balanced weights so subtitle never collides with button)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(NeonCyan.copy(alpha = 0.15f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_subscription),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Подписка БобрДобр",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 22.sp
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "Передайте ссылку с телефона по QR или введите вручную",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = TextSecondary,
                            fontSize = 13.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            Button(
                onClick = { showQrImportDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                modifier = Modifier.height(46.dp).tvButtonFocus(NeonCyan)
            ) {
                Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Передать по QR", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        if (subInfo.hasSubscription) {
            val subServersCount = remember(subInfo.profiles, servers) {
                if (subInfo.profiles.isNotEmpty()) subInfo.profiles.size
                else servers.count { it.isFromSubscription }
            }

            ActiveSubscriptionCard(
                subInfo = subInfo,
                subServersCount = subServersCount,
                onOpenCabinet = {
                    val target = subInfo.getRenewalUrl()
                    if (target.isNotBlank()) {
                        cabinetQrUrl = target
                    } else {
                        Toast.makeText(context, "Ссылка на личный кабинет недоступна", Toast.LENGTH_SHORT).show()
                    }
                },
                onRefresh = { viewModel.refreshSubscription(context) },
                onDisconnect = { showDisconnectDialog = true },
                isSubscribing = isSubscribing,
                statusMessage = subscriptionMessage
            )
        } else {
            NoSubscriptionTvLayout(
                inputUrl = inputUrl,
                onUrlChange = { inputUrl = it },
                onQrImport = { showQrImportDialog = true },
                onConnect = {
                    if (inputUrl.isNotBlank()) {
                        viewModel.refreshSubscription(context, inputUrl)
                    } else {
                        Toast.makeText(context, "Вставьте ссылку на подписку", Toast.LENGTH_SHORT).show()
                    }
                },
                isSubscribing = isSubscribing,
                statusMessage = subscriptionMessage
            )
        }
    }

    if (showQrImportDialog) {
        LanQrImportDialog(
            title = "Подключение подписки с телефона",
            initialMode = ImportMode.SUBSCRIPTION,
            onPayload = { payload -> LanImportHandler.handle(context, viewModel, payload) },
            onDismiss = { showQrImportDialog = false }
        )
    }

    cabinetQrUrl?.let { url ->
        QrLinkDialog(
            title = "Личный кабинет",
            subtitle = "Отсканируйте QR-код телефоном, чтобы открыть личный кабинет или продлить подписку.",
            url = url,
            accentColor = NeonCyan,
            onDismiss = { cabinetQrUrl = null }
        )
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            containerColor = BackgroundCard,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Отключить подписку?", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 19.sp) },
            text = {
                Text(
                    "Шлюзы подписки будут удалены из списка серверов. Вы сможете подключить её снова по ссылке или QR.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearSubscription(context)
                        showDisconnectDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRed, contentColor = BackgroundMain),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.tvButtonFocus(NeonRed)
                ) {
                    Text("Отключить", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }, modifier = Modifier.tvButtonFocus(TextSecondary)) {
                    Text("Отмена", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ActiveSubscriptionCard(
    subInfo: SubscriptionInfo,
    subServersCount: Int,
    onOpenCabinet: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    isSubscribing: Boolean,
    statusMessage: String
) {
    val currentStatus = subInfo.currentStatus
    val (badgeBorder, badgeText, badgeColor) = when (currentStatus) {
        is SubscriptionStatus.Active -> {
            if (currentStatus.isWarningPeriod) Triple(NeonAmber.copy(alpha = 0.6f), "ИСТЕКАЕТ СКОРО", NeonAmber)
            else Triple(NeonEmerald.copy(alpha = 0.6f), "АКТИВНА", NeonEmerald)
        }
        is SubscriptionStatus.Expired -> Triple(NeonRed.copy(alpha = 0.7f), "ИСТЕКЛА", NeonRed)
        is SubscriptionStatus.BlockedByAdmin -> Triple(NeonRed.copy(alpha = 0.7f), "ЗАБЛОКИРОВАН", NeonRed)
        is SubscriptionStatus.InvalidToken -> Triple(NeonAmber.copy(alpha = 0.7f), "ОТОЗВАН", NeonAmber)
        is SubscriptionStatus.RateLimited -> Triple(NeonAmber.copy(alpha = 0.6f), "ЛИМИТ", NeonAmber)
        is SubscriptionStatus.NetworkError -> Triple(CardBorder, "СБОЙ", TextSecondary)
        is SubscriptionStatus.None -> Triple(CardBorder, "НЕТ ПОДПИСКИ", TextSecondary)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .neonGlow(color = NeonCyan, radius = 12.dp, alpha = 0.22f)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(colors = listOf(BackgroundCardActive, BackgroundCard)))
            .border(1.dp, Brush.horizontalGradient(listOf(NeonCyan, NeonEmerald.copy(alpha = 0.5f))), RoundedCornerShape(20.dp))
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Account Info
            Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ЛИЧНЫЙ КАБИНЕТ",
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = subInfo.username.ifEmpty { "Пользователь" },
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.15f))
                            .border(1.dp, badgeBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(badgeText, color = badgeColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (subInfo.serverHost.isNotBlank()) {
                    SubscriptionDetailRow("Сервер подписки:", subInfo.serverHost)
                }
                SubscriptionDetailRow("Действует до:", subInfo.formattedExpirationDate)
                SubscriptionDetailRow("Остаток срока:", subInfo.formattedDaysLeft)
                SubscriptionDetailRow("Шлюзов в подписке:", "$subServersCount (AWG + OpenConnect)")

                if (statusMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(statusMessage, color = NeonCyan, fontSize = 13.sp)
                }
            }

            // Right: Actions
            Column(modifier = Modifier.weight(0.75f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val isUrgent = currentStatus is SubscriptionStatus.Expired ||
                    (currentStatus as? SubscriptionStatus.Active)?.isWarningPeriod == true

                Button(
                    onClick = onOpenCabinet,
                    modifier = Modifier.fillMaxWidth().height(50.dp).tvButtonFocus(if (isUrgent) NeonAmber else NeonCyan),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isUrgent) NeonAmber else NeonCyan,
                        contentColor = BackgroundMain
                    )
                ) {
                    Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUrgent) "Продлить (QR)" else "Личный кабинет (QR)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                }

                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isSubscribing,
                    modifier = Modifier.fillMaxWidth().height(48.dp).tvButtonFocus(NeonEmerald),
                    shape = RoundedCornerShape(12.dp),
                    border = tvOutlinedBorder(NeonEmerald),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald)
                ) {
                    if (isSubscribing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonEmerald, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Обновить сейчас", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.fillMaxWidth().height(48.dp).tvButtonFocus(NeonRed),
                    shape = RoundedCornerShape(12.dp),
                    border = tvOutlinedBorder(NeonRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed)
                ) {
                    Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Отключить подписку", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun NoSubscriptionTvLayout(
    inputUrl: String,
    onUrlChange: (String) -> Unit,
    onQrImport: () -> Unit,
    onConnect: () -> Unit,
    isSubscribing: Boolean,
    statusMessage: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Recommended TV Option: QR from phone
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(BackgroundCardActive)
                .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.QrCode2, null, tint = NeonCyan, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Способ 1 (рекомендуется)", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Text(
                text = "Отсканируйте QR-код телефоном и вставьте ссылку подписки прямо в браузере смартфона — без утомительного ввода пультом.",
                color = TextPrimary,
                fontSize = 14.5.sp,
                lineHeight = 21.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onQrImport,
                modifier = Modifier.fillMaxWidth().height(50.dp).tvButtonFocus(NeonCyan),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain)
            ) {
                Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Открыть QR-код для телефона", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            }
        }

        // Manual Fallback
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(BackgroundCard)
                .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Link, null, tint = TextSecondary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Способ 2 — вручную", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            OutlinedTextField(
                value = inputUrl,
                onValueChange = onUrlChange,
                placeholder = { Text("https://sub.domain.com/api/v1/sub/…", color = TextMuted, fontSize = 13.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = false,
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BackgroundCardActive,
                    unfocusedContainerColor = BackgroundCardActive,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = CardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            if (statusMessage.isNotBlank()) {
                Text(
                    text = statusMessage,
                    color = if (statusMessage.contains("Ошибка")) NeonRed else NeonCyan,
                    fontSize = 12.5.sp
                )
            }
            Button(
                onClick = onConnect,
                enabled = !isSubscribing,
                modifier = Modifier.fillMaxWidth().height(48.dp).tvButtonFocus(NeonEmerald),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = BackgroundMain)
            ) {
                if (isSubscribing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = BackgroundMain, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Подключить подписку", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun SubscriptionDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextSecondary, fontSize = 14.sp)
        Text(value, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
