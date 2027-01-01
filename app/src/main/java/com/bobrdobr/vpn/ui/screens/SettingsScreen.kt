package com.bobrdobr.vpn.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bobrdobr.vpn.BuildConfig
import com.bobrdobr.vpn.network.BypassMode
import com.bobrdobr.vpn.network.NetworkEnvState
import com.bobrdobr.vpn.split.SplitTunnelManager
import com.bobrdobr.vpn.ui.components.QrLinkDialog
import com.bobrdobr.vpn.ui.components.UpdateDialog
import com.bobrdobr.vpn.ui.theme.BackgroundCard
import com.bobrdobr.vpn.ui.theme.BackgroundCardActive
import com.bobrdobr.vpn.ui.theme.BackgroundMain
import com.bobrdobr.vpn.ui.theme.CardBorder
import com.bobrdobr.vpn.ui.theme.NeonAmber
import com.bobrdobr.vpn.ui.theme.NeonCyan
import com.bobrdobr.vpn.ui.theme.NeonEmerald
import com.bobrdobr.vpn.ui.theme.NeonPurple
import com.bobrdobr.vpn.ui.theme.NeonRed
import com.bobrdobr.vpn.ui.theme.TextMuted
import com.bobrdobr.vpn.ui.theme.TextPrimary
import com.bobrdobr.vpn.ui.theme.TextSecondary
import com.bobrdobr.vpn.ui.tv.tvButtonFocus
import com.bobrdobr.vpn.ui.tv.tvFocusable
import com.bobrdobr.vpn.ui.tv.tvOutlinedBorder
import com.bobrdobr.vpn.ui.viewmodel.MainViewModel
import com.bobrdobr.vpn.ui.viewmodel.NavigationTab
import com.bobrdobr.vpn.update.AppUpdateManager
import com.bobrdobr.vpn.update.UpdateState
import org.bobrdobr.vpn.core.model.VpnState

/**
 * SettingsScreen (Android TV edition):
 * 2-column 16:9 layout where every toggle and action row is cleanly D-pad focusable.
 * External links open via QR dialog so TV boxes without a browser never fail.
 */
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val killSwitchEnabled by viewModel.killSwitchEnabled.collectAsStateWithLifecycle()
    val autoConnectEnabled by viewModel.autoConnectEnabled.collectAsStateWithLifecycle()
    val bypassEnabled by viewModel.bypassEnabled.collectAsStateWithLifecycle()
    val bypassSubnets by viewModel.bypassSubnets.collectAsStateWithLifecycle()
    val splitManager = remember { SplitTunnelManager.getInstance(context) }
    val splitEnabled by splitManager.isEnabled.collectAsStateWithLifecycle()
    val selectedApps by splitManager.selectedApps.collectAsStateWithLifecycle()

    val updateManager = remember { AppUpdateManager.getInstance(context) }
    val updateState by updateManager.updateState.collectAsStateWithLifecycle()
    val selectedDns by viewModel.selectedDns.collectAsStateWithLifecycle()

    var showUpdateDialog by remember { mutableStateOf(false) }
    var showBypassDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }
    var qrDialogState by remember { mutableStateOf<Pair<String, String>?>(null) }

    val hasVpnSettingsActivity = remember {
        try {
            Intent(android.provider.Settings.ACTION_VPN_SETTINGS).resolveActivity(context.packageManager) != null
        } catch (_: Exception) {
            false
        }
    }

    LaunchedEffect(Unit) {
        updateManager.manualCheckEvent.collect { result ->
            when (result) {
                is AppUpdateManager.ManualCheckResult.UpToDate ->
                    Toast.makeText(context, "Установлена последняя версия (v${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                is AppUpdateManager.ManualCheckResult.Available -> showUpdateDialog = true
                is AppUpdateManager.ManualCheckResult.Failed ->
                    Toast.makeText(context, "Не удалось проверить обновления: ${result.error}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundMain)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Параметры гидроузла",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 22.sp
            )
        )
        Text(
            text = "Безопасность, маршрутизация, автоподключение и обновления",
            color = TextSecondary,
            fontSize = 13.5.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Top
        ) {
            // LEFT COLUMN: Security & Bypass
            Column(modifier = Modifier.weight(1f)) {
                SettingsSectionHeader("БЕЗОПАСНОСТЬ И ПОДКЛЮЧЕНИЕ")
                SettingsCard {
                    SettingsToggleItem(
                        icon = Icons.Default.Shield,
                        title = "Kill Switch",
                        description = "Блокировать трафик при падении VPN",
                        checked = killSwitchEnabled,
                        onCheckedChange = { viewModel.toggleKillSwitch(it, context) },
                        iconColor = NeonEmerald
                    )

                    if (killSwitchEnabled && hasVpnSettingsActivity) {
                        SettingsDivider()
                        SettingsActionItem(
                            icon = Icons.Default.Security,
                            title = "Always-On VPN (система)",
                            description = "Открыть системные настройки VPN Android TV",
                            iconColor = NeonEmerald,
                            badge = "OS",
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(android.provider.Settings.ACTION_VPN_SETTINGS).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        }
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Системные настройки VPN недоступны на этом ТВ", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    SettingsDivider()

                    WsBypassModeSetting(viewModel)

                    SettingsDivider()

                    SettingsToggleItem(
                        icon = Icons.Default.PowerSettingsNew,
                        title = "Автоподключение при включении ТВ",
                        description = "Подключать VPN после загрузки системы",
                        checked = autoConnectEnabled,
                        onCheckedChange = { viewModel.toggleAutoConnect(it) },
                        iconColor = NeonCyan
                    )

                    SettingsDivider()

                    SettingsActionItem(
                        icon = Icons.Default.Apps,
                        title = "Раздельное туннелирование",
                        description = "Выбрать ТВ-приложения для обхода VPN",
                        iconColor = NeonAmber,
                        badge = if (splitEnabled && selectedApps.isNotEmpty()) "ВКЛ (${selectedApps.size})" else if (splitEnabled) "ВКЛ" else null,
                        onClick = { viewModel.setNavigationTab(NavigationTab.SPLIT_TUNNEL) }
                    )
                }
            }

            // RIGHT COLUMN: Routing & About
            Column(modifier = Modifier.weight(1f)) {
                SettingsSectionHeader("МАРШРУТИЗАЦИЯ И DNS")
                SettingsCard {
                    val subnetsCount = remember(bypassSubnets) {
                        bypassSubnets.split(',', ';', '\n', ' ')
                            .map { it.trim() }
                            .count { it.isNotEmpty() && !it.startsWith("#") }
                    }

                    SettingsToggleItem(
                        icon = Icons.Default.Security,
                        title = "Обход локальных подсетей (Bypass)",
                        description = if (bypassEnabled) "Исключено подсетей: $subnetsCount" else "Трафик к указанным подсетям идёт напрямую",
                        checked = bypassEnabled,
                        onCheckedChange = { viewModel.toggleBypass(it, context) },
                        iconColor = NeonCyan
                    )

                    SettingsDivider()

                    SettingsActionItem(
                        icon = Icons.Default.Tune,
                        title = "Настроить подсети Bypass",
                        description = "Указать CIDR-адреса для прямого доступа",
                        iconColor = NeonCyan,
                        badge = if (subnetsCount > 0) "$subnetsCount" else null,
                        onClick = { showBypassDialog = true }
                    )

                    SettingsDivider()

                    SettingsActionItem(
                        icon = Icons.Default.Security,
                        title = "DNS-серверы",
                        description = selectedDns,
                        iconColor = NeonCyan,
                        badge = if (selectedDns.contains("по умолчанию")) "AUTO" else "CUSTOM",
                        onClick = { showDnsDialog = true }
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                SettingsSectionHeader("О ПРИЛОЖЕНИИ")
                SettingsCard {
                    SettingsActionItem(
                        icon = Icons.Default.Info,
                        title = "БобрДобр VPN TV",
                        description = "v${BuildConfig.VERSION_NAME} (сборка ${BuildConfig.VERSION_CODE}) • Диагностика",
                        iconColor = NeonCyan,
                        badge = "v${BuildConfig.VERSION_NAME.removeSuffix("-prerelease")}",
                        onClick = { viewModel.setNavigationTab(NavigationTab.DIAGNOSTICS) }
                    )

                    SettingsDivider()

                    SettingsUpdateItem(
                        isChecking = updateState is UpdateState.Checking,
                        isAvailable = updateState is UpdateState.UpdateAvailable,
                        onClick = {
                            if (updateState is UpdateState.UpdateAvailable) showUpdateDialog = true
                            else updateManager.check(isManual = true)
                        }
                    )

                    SettingsDivider()

                    SettingsActionItem(
                        icon = Icons.Default.Person,
                        title = "Автор и разработчик",
                        description = "Phoenix1302 (Egor)",
                        iconColor = NeonPurple,
                        badge = "QR",
                        onClick = { qrDialogState = "Профиль автора" to AppUpdateManager.AUTHOR_PROFILE_URL }
                    )

                    SettingsDivider()

                    SettingsActionItem(
                        icon = Icons.Default.Code,
                        title = "Исходный код (GitHub)",
                        description = "Phoenix1302/BobrDobr-VPN-TV",
                        iconColor = NeonCyan,
                        badge = "QR",
                        onClick = { qrDialogState = "GitHub: BobrDobr-VPN-TV" to AppUpdateManager.GITHUB_REPO_URL }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    val availableRelease = (updateState as? UpdateState.UpdateAvailable)?.release
        ?: (updateState as? UpdateState.Downloading)?.release
        ?: (updateState as? UpdateState.ReadyToInstall)?.release

    if (showUpdateDialog && availableRelease != null) {
        UpdateDialog(
            release = availableRelease,
            updateState = updateState,
            onDismiss = { showUpdateDialog = false },
            onDownloadAndInstall = { rel -> updateManager.downloadAndInstall(rel) }
        )
    }

    if (showBypassDialog) {
        BypassSubnetsDialog(
            initialSubnets = bypassSubnets,
            onDismiss = { showBypassDialog = false },
            onSave = { newSubnets ->
                viewModel.setBypassSubnets(newSubnets, context)
                showBypassDialog = false
            }
        )
    }

    if (showDnsDialog) {
        DnsSelectionDialog(
            currentDns = selectedDns,
            onDismiss = { showDnsDialog = false },
            onSelect = { newDns ->
                viewModel.setDns(newDns, context)
                showDnsDialog = false
            }
        )
    }

    qrDialogState?.let { (title, url) ->
        QrLinkDialog(
            title = title,
            subtitle = "Отсканируйте QR-код телефоном, чтобы открыть страницу в браузере.",
            url = url,
            accentColor = NeonCyan,
            onDismiss = { qrDialogState = null }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            color = TextMuted,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            fontSize = 11.5.sp
        ),
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BackgroundCard)
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = CardBorder.copy(alpha = 0.5f),
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun SettingsToggleItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    iconColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .tvFocusable(
                focusColor = iconColor,
                shape = RoundedCornerShape(12.dp),
                cornerRadius = 12.dp,
                focusedScale = 1.012f,
                glowRadius = 6.dp,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Text(description, color = TextSecondary, fontSize = 12.5.sp)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BackgroundMain,
                checkedTrackColor = NeonEmerald,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = BackgroundCardActive
            )
        )
    }
}

@Composable
private fun SettingsActionItem(
    icon: ImageVector,
    title: String,
    description: String,
    iconColor: Color,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .tvFocusable(
                focusColor = iconColor,
                shape = RoundedCornerShape(12.dp),
                cornerRadius = 12.dp,
                focusedScale = 1.012f,
                glowRadius = 6.dp,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Text(description, color = TextSecondary, fontSize = 12.5.sp)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(iconColor.copy(alpha = 0.15f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(badge, color = iconColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SettingsUpdateItem(
    isChecking: Boolean,
    isAvailable: Boolean,
    onClick: () -> Unit
) {
    val accent = if (isAvailable) NeonEmerald else NeonCyan
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .tvFocusable(
                enabled = !isChecking,
                focusColor = accent,
                shape = RoundedCornerShape(12.dp),
                cornerRadius = 12.dp,
                focusedScale = 1.012f,
                glowRadius = 6.dp,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (isChecking) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonCyan, strokeWidth = 2.dp)
                } else {
                    Icon(
                        if (isAvailable) Icons.Default.SystemUpdate else Icons.Default.Refresh,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    if (isAvailable) "Доступно обновление!" else "Проверить обновления",
                    color = if (isAvailable) NeonEmerald else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
                Text(
                    when {
                        isChecking -> "Проверка GitHub Releases…"
                        isAvailable -> "Нажмите OK для установки"
                        else -> "Релизы BobrDobr-VPN-TV"
                    },
                    color = TextSecondary,
                    fontSize = 12.5.sp
                )
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun WsBypassModeSetting(viewModel: MainViewModel) {
    val context = LocalContext.current
    val wsBypassEnabled by viewModel.wsBypassEnabled.collectAsStateWithLifecycle()
    val isWsBypassAvailable by viewModel.isWsBypassAvailable.collectAsStateWithLifecycle()
    val wsBypassConfigError by viewModel.wsBypassConfigError.collectAsStateWithLifecycle()
    val bypassMode by viewModel.bypassMode.collectAsStateWithLifecycle()
    val networkEnvState by viewModel.networkEnvState.collectAsStateWithLifecycle()
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()
    val isTunnelActive = vpnState is VpnState.Connected ||
        vpnState is VpnState.Connecting ||
        vpnState is VpnState.Reconnecting

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text(
            text = "Режим обхода ограничений",
            color = if (bypassMode != BypassMode.OFF) TextPrimary else TextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = when {
                !isWsBypassAvailable && !wsBypassConfigError.isNullOrBlank() -> "Недоступен: $wsBypassConfigError"
                !isWsBypassAvailable -> "Недоступен для текущей подписки."
                bypassMode == BypassMode.AUTO -> "Автоматически определяет ограничения сети."
                bypassMode == BypassMode.ON -> "Всегда резервный канал (только OpenConnect)."
                else -> "Отключён. Все подключения напрямую."
            },
            color = when {
                !isWsBypassAvailable && !wsBypassConfigError.isNullOrBlank() -> NeonAmber
                !isWsBypassAvailable -> TextMuted
                bypassMode != BypassMode.OFF -> NeonPurple
                else -> TextMuted
            },
            fontSize = 12.5.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BackgroundCardActive)
                .border(1.dp, CardBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                .selectableGroup()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BypassMode.entries.forEach { mode ->
                val selected = bypassMode == mode
                val enabled = isWsBypassAvailable || mode != BypassMode.ON
                val accent = when (mode) {
                    BypassMode.AUTO -> NeonCyan
                    BypassMode.ON -> NeonPurple
                    BypassMode.OFF -> TextSecondary
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
                        .then(if (selected) Modifier.border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp)) else Modifier)
                        .tvFocusable(
                            enabled = enabled,
                            focusColor = accent,
                            shape = RoundedCornerShape(8.dp),
                            cornerRadius = 8.dp,
                            focusedScale = 1.03f,
                            glowRadius = 6.dp,
                            onClick = { if (!selected) viewModel.setBypassMode(mode, context) }
                        )
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { if (!selected) viewModel.setBypassMode(mode, context) }
                        )
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) accent else TextMuted.copy(alpha = if (enabled) 1f else 0.45f),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (isWsBypassAvailable && bypassMode == BypassMode.AUTO) {
            Spacer(modifier = Modifier.height(10.dp))
            val (envText, envColor) = when (networkEnvState) {
                NetworkEnvState.CHECKING -> "Сеть: проверка…" to NeonCyan
                NetworkEnvState.NORMAL -> "Сеть: прямое подключение доступно" to NeonEmerald
                NetworkEnvState.RESTRICTED -> "Сеть: обнаружены ограничения" to NeonAmber
                NetworkEnvState.OFFLINE -> "Сеть: нет связи" to NeonRed
                NetworkEnvState.UNKNOWN -> "Сеть: не проверялась" to TextMuted
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(envColor.copy(alpha = 0.1f))
                    .border(0.5.dp, envColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(envText, color = envColor, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (!isTunnelActive && networkEnvState != NetworkEnvState.CHECKING) {
                    TextButton(
                        onClick = { viewModel.recheckNetworkEnvironment(context) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.tvButtonFocus(NeonCyan, RoundedCornerShape(6.dp), 6.dp)
                    ) {
                        Text("Проверить", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (wsBypassEnabled) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Резервный канал активен • Только OpenConnect",
                color = NeonPurple,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BypassSubnetsDialog(
    initialSubnets: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var subnetsText by remember { mutableStateOf(initialSubnets) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.58f)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp)),
        containerColor = BackgroundCard,
        shape = RoundedCornerShape(18.dp),
        title = { Text("Подсети Bypass (CIDR)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 19.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Укажите IP-адреса и подсети CIDR (через запятую или с новой строки) для обхода VPN:",
                    color = TextSecondary,
                    fontSize = 13.5.sp
                )
                OutlinedTextField(
                    value = subnetsText,
                    onValueChange = { subnetsText = it },
                    placeholder = { Text("192.168.1.0/24\n10.8.0.0/16", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = BackgroundCardActive,
                        unfocusedContainerColor = BackgroundCardActive,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(subnetsText) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.tvButtonFocus(NeonCyan)
            ) {
                Text("Сохранить", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { subnetsText = "" },
                    enabled = subnetsText.isNotBlank(),
                    border = tvOutlinedBorder(NeonRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.tvButtonFocus(NeonRed)
                ) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Очистить")
                }
                TextButton(onClick = onDismiss, modifier = Modifier.tvButtonFocus(TextSecondary)) {
                    Text("Отмена", color = TextSecondary)
                }
            }
        }
    )
}

@Composable
private fun DnsSelectionDialog(
    currentDns: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val dnsOptions = listOf(
        "DNS из конфигурации туннеля (по умолчанию)",
        "Cloudflare (1.1.1.1, 1.0.0.1)",
        "Google (8.8.8.8, 8.8.4.4)",
        "AdGuard (блокировка рекламы)",
        "Quad9 (защищенный)"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.55f)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp)),
        containerColor = BackgroundCard,
        shape = RoundedCornerShape(18.dp),
        title = { Text("Выбор DNS-серверов", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 19.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                dnsOptions.forEach { option ->
                    val isSelected = currentDns == option || (option.startsWith("Cloudflare") && currentDns.contains("Cloudflare"))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) NeonCyan.copy(alpha = 0.12f) else Color.Transparent)
                            .tvFocusable(
                                focusColor = NeonCyan,
                                shape = RoundedCornerShape(10.dp),
                                cornerRadius = 10.dp,
                                focusedScale = 1.02f,
                                onClick = { onSelect(option) }
                            )
                            .padding(vertical = 8.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = NeonCyan)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(option, color = TextPrimary, fontSize = 14.5.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.tvButtonFocus(NeonCyan)) {
                Text("Закрыть", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}
