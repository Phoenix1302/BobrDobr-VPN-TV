package com.bobrdobr.vpn.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bobrdobr.vpn.BuildConfig
import com.bobrdobr.vpn.R
import com.bobrdobr.vpn.network.BypassOfferReason
import com.bobrdobr.vpn.ui.components.UpdateDialog
import com.bobrdobr.vpn.ui.components.UpdateNotificationBanner
import com.bobrdobr.vpn.ui.screens.DashboardScreen
import com.bobrdobr.vpn.ui.screens.DiagnosticsScreen
import com.bobrdobr.vpn.ui.screens.ServerListScreen
import com.bobrdobr.vpn.ui.screens.SettingsScreen
import com.bobrdobr.vpn.ui.screens.SplitTunnelScreen
import com.bobrdobr.vpn.ui.screens.SubscriptionScreen
import com.bobrdobr.vpn.ui.theme.BackgroundCard
import com.bobrdobr.vpn.ui.theme.BackgroundCardActive
import com.bobrdobr.vpn.ui.theme.BackgroundMain
import com.bobrdobr.vpn.ui.theme.BackgroundSurface
import com.bobrdobr.vpn.ui.theme.CardBorder
import com.bobrdobr.vpn.ui.theme.NeonAmber
import com.bobrdobr.vpn.ui.theme.NeonCyan
import com.bobrdobr.vpn.ui.theme.NeonEmerald
import com.bobrdobr.vpn.ui.theme.NeonPurple
import com.bobrdobr.vpn.ui.theme.NeonRed
import com.bobrdobr.vpn.ui.theme.TextMuted
import com.bobrdobr.vpn.ui.theme.TextPrimary
import com.bobrdobr.vpn.ui.theme.TextSecondary
import com.bobrdobr.vpn.ui.tv.TvDefaults
import com.bobrdobr.vpn.ui.tv.tvButtonFocus
import com.bobrdobr.vpn.ui.tv.tvFocusable
import com.bobrdobr.vpn.ui.viewmodel.MainViewModel
import com.bobrdobr.vpn.ui.viewmodel.NavigationTab
import com.bobrdobr.vpn.update.AppUpdateManager
import com.bobrdobr.vpn.update.UpdateState
import kotlinx.coroutines.delay
import org.bobrdobr.vpn.core.model.VpnState

/**
 * BobrDobrMainApp (Android TV / Google TV edition):
 * 16:9 landscape shell with a left D-pad NavigationRail and overscan-safe content stage.
 */
@Composable
fun BobrDobrMainApp(
    viewModel: MainViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val updateManager = remember { AppUpdateManager.getInstance(context) }
    val updateState by updateManager.updateState.collectAsStateWithLifecycle()
    var showUpdateDialog by remember { mutableStateOf(false) }
    var bannerDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.initRepository(context)
        delay(2500)
        updateManager.check(isManual = false)
    }

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()
    val bypassOfferReason by viewModel.bypassOfferDialog.collectAsStateWithLifecycle()
    val noInternetDialog by viewModel.noInternetDialog.collectAsStateWithLifecycle()
    val activity = context as? Activity

    val bypassVpnPrepareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.connectDirectly(context)
        } else {
            viewModel.onBypassVpnPrepareCancelled()
        }
    }

    BackHandler {
        when (currentTab) {
            NavigationTab.SPLIT_TUNNEL -> viewModel.setNavigationTab(NavigationTab.SETTINGS)
            NavigationTab.DIAGNOSTICS -> viewModel.setNavigationTab(NavigationTab.SETTINGS)
            NavigationTab.SERVERS -> viewModel.setNavigationTab(NavigationTab.DASHBOARD)
            NavigationTab.SETTINGS -> viewModel.setNavigationTab(NavigationTab.DASHBOARD)
            NavigationTab.SUBSCRIPTION -> viewModel.setNavigationTab(NavigationTab.DASHBOARD)
            NavigationTab.DASHBOARD -> activity?.moveTaskToBack(true)
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundMain)
    ) {
        // Left D-pad Navigation Sidebar
        TvNavigationRail(
            currentTab = currentTab,
            vpnState = vpnState,
            onTabSelected = { viewModel.setNavigationTab(it) }
        )

        // Subtle vertical divider
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(CardBorder.copy(alpha = 0.6f))
        )

        // Main 16:9 Content Stage with Overscan Safe Margins
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(
                    horizontal = TvDefaults.OverscanHorizontal,
                    vertical = TvDefaults.OverscanVertical
                )
        ) {
            when (currentTab) {
                NavigationTab.DASHBOARD -> DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToServers = { viewModel.setNavigationTab(NavigationTab.SERVERS) },
                    onNavigateToSubscription = { viewModel.setNavigationTab(NavigationTab.SUBSCRIPTION) },
                    onOpenUpdateDialog = { showUpdateDialog = true }
                )
                NavigationTab.SERVERS -> ServerListScreen(
                    viewModel = viewModel,
                    onBack = { viewModel.setNavigationTab(NavigationTab.DASHBOARD) },
                    onNavigateToSubscription = { viewModel.setNavigationTab(NavigationTab.SUBSCRIPTION) }
                )
                NavigationTab.SUBSCRIPTION -> SubscriptionScreen(
                    viewModel = viewModel
                )
                NavigationTab.SETTINGS -> SettingsScreen(
                    viewModel = viewModel
                )
                NavigationTab.SPLIT_TUNNEL -> SplitTunnelScreen(
                    viewModel = viewModel,
                    onBack = { viewModel.setNavigationTab(NavigationTab.SETTINGS) }
                )
                NavigationTab.DIAGNOSTICS -> DiagnosticsScreen(
                    onBack = { viewModel.setNavigationTab(NavigationTab.SETTINGS) }
                )
            }

            val availableRelease = (updateState as? UpdateState.UpdateAvailable)?.release
                ?: (updateState as? UpdateState.Downloading)?.release
                ?: (updateState as? UpdateState.ReadyToInstall)?.release

            UpdateNotificationBanner(
                release = (updateState as? UpdateState.UpdateAvailable)?.release,
                visible = (updateState is UpdateState.UpdateAvailable) && !bannerDismissed,
                onOpenDialog = { showUpdateDialog = true },
                onDismiss = { bannerDismissed = true },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            if (showUpdateDialog && availableRelease != null) {
                UpdateDialog(
                    release = availableRelease,
                    updateState = updateState,
                    onDismiss = { showUpdateDialog = false },
                    onDownloadAndInstall = { rel ->
                        updateManager.downloadAndInstall(rel)
                    }
                )
            }

            bypassOfferReason?.let { reason ->
                val message = when (reason) {
                    BypassOfferReason.PRECHECK ->
                        "Сервер может быть недоступен напрямую в этой сети."
                    BypassOfferReason.AFTER_FAILURE ->
                        "Не удалось подключиться к серверу напрямую."
                }
                val dismissLabel = if (reason == BypassOfferReason.PRECHECK) "Напрямую" else "Отмена"
                val onDecline: () -> Unit = {
                    viewModel.declineBypassOffer(context) { intent ->
                        bypassVpnPrepareLauncher.launch(intent)
                    }
                }

                AlertDialog(
                    onDismissRequest = onDecline,
                    shape = RoundedCornerShape(20.dp),
                    containerColor = BackgroundCard,
                    titleContentColor = TextPrimary,
                    textContentColor = TextSecondary,
                    title = {
                        Text(
                            text = "Подключиться через обход?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp
                        )
                    },
                    text = {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 15.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.acceptBypassOffer(context) { intent ->
                                    bypassVpnPrepareLauncher.launch(intent)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonPurple,
                                contentColor = BackgroundMain
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.tvButtonFocus(NeonPurple)
                        ) {
                            Text("Через обход", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = onDecline,
                            modifier = Modifier.tvButtonFocus(NeonCyan)
                        ) {
                            Text(dismissLabel, color = TextSecondary, fontSize = 14.sp)
                        }
                    }
                )
            }

            if (noInternetDialog) {
                AlertDialog(
                    onDismissRequest = { viewModel.dismissNoInternetDialog() },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = BackgroundCard,
                    titleContentColor = TextPrimary,
                    textContentColor = TextSecondary,
                    title = {
                        Text(
                            text = "Нет подключения к интернету",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp
                        )
                    },
                    text = {
                        Text(
                            text = "Проверьте подключение к Wi‑Fi или Ethernet и попробуйте снова.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 15.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { viewModel.dismissNoInternetDialog() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = BackgroundMain
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.tvButtonFocus(NeonCyan)
                        ) {
                            Text("ОК", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TvNavigationRail(
    currentTab: NavigationTab,
    vpnState: VpnState,
    onTabSelected: (NavigationTab) -> Unit
) {
    Column(
        modifier = Modifier
            .width(TvDefaults.SidebarWidth)
            .fillMaxHeight()
            .background(BackgroundSurface)
            .padding(horizontal = 14.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Brand Header (exact mobile client style: beaver mascot with NO circle border + "БобрДобр VPN")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_beaver),
                    contentDescription = "БобрДобр VPN",
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "БобрДобр",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            color = Color(0xFFFFA000),
                            lineHeight = 19.sp,
                            shadow = Shadow(
                                color = Color(0xFFB45309),
                                offset = Offset(0f, 2f),
                                blurRadius = 1f
                            )
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "VPN",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFA000),
                            letterSpacing = 1.sp,
                            shadow = Shadow(
                                color = Color(0xFFB45309),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 1f
                            )
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            TvNavItem(
                label = "Главная",
                selected = currentTab == NavigationTab.DASHBOARD,
                icon = { tint ->
                    Icon(Icons.Default.Security, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                },
                onClick = { onTabSelected(NavigationTab.DASHBOARD) }
            )

            TvNavItem(
                label = "Серверы",
                selected = currentTab == NavigationTab.SERVERS,
                icon = { tint ->
                    Icon(Icons.Default.Dns, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                },
                onClick = { onTabSelected(NavigationTab.SERVERS) }
            )

            TvNavItem(
                label = "Подписка",
                selected = currentTab == NavigationTab.SUBSCRIPTION,
                icon = { _ ->
                    Image(
                        painter = painterResource(id = R.drawable.ic_subscription),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                },
                onClick = { onTabSelected(NavigationTab.SUBSCRIPTION) }
            )

            TvNavItem(
                label = "Настройки",
                selected = currentTab == NavigationTab.SETTINGS ||
                    currentTab == NavigationTab.SPLIT_TUNNEL ||
                    currentTab == NavigationTab.DIAGNOSTICS,
                icon = { tint ->
                    Icon(Icons.Default.Settings, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                },
                onClick = { onTabSelected(NavigationTab.SETTINGS) }
            )
        }

        // Bottom live VPN state indicator
        val (dotColor, stateLabel) = when (vpnState) {
            is VpnState.Connected -> NeonEmerald to "Защищено"
            is VpnState.Connecting, is VpnState.Reconnecting -> NeonAmber to "Подключение…"
            is VpnState.Disconnecting -> NeonAmber to "Отключение…"
            is VpnState.Error -> NeonRed to "Ошибка"
            VpnState.Disconnected -> TextMuted to "Отключено"
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(BackgroundCard)
                .border(1.dp, dotColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stateLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = dotColor
                )
            }
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                fontSize = 11.sp,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun TvNavItem(
    label: String,
    selected: Boolean,
    icon: @Composable (Color) -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused && selected -> NeonCyan.copy(alpha = 0.22f)
        isFocused -> BackgroundCardActive
        selected -> NeonCyan.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val contentColor = when {
        isFocused -> TextPrimary
        selected -> NeonCyan
        else -> TextSecondary
    }
    val borderColor = when {
        selected -> NeonCyan.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .tvFocusable(
                focusColor = NeonCyan,
                shape = RoundedCornerShape(12.dp),
                cornerRadius = 12.dp,
                borderWidth = 2.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon(if (selected) NeonCyan else contentColor)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}
