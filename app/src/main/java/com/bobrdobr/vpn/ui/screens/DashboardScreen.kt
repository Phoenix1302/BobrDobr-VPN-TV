package com.bobrdobr.vpn.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bobrdobr.vpn.R
import com.bobrdobr.vpn.subscription.SubscriptionManager
import com.bobrdobr.vpn.subscription.SubscriptionStatus
import com.bobrdobr.vpn.subscription.canConnect
import com.bobrdobr.vpn.ui.components.BeaverConnectButton
import com.bobrdobr.vpn.ui.components.CyberServerCard
import com.bobrdobr.vpn.ui.components.DamStatusBar
import com.bobrdobr.vpn.ui.components.DesktopTag
import com.bobrdobr.vpn.ui.components.HydroTelemetryBar
import com.bobrdobr.vpn.ui.components.ProtocolBadge
import com.bobrdobr.vpn.ui.components.RoutingModeTag
import com.bobrdobr.vpn.ui.components.SubscriptionAlertToast
import com.bobrdobr.vpn.ui.model.ServerProfile
import com.bobrdobr.vpn.ui.theme.BackgroundCard
import com.bobrdobr.vpn.ui.theme.BackgroundCardActive
import com.bobrdobr.vpn.ui.theme.BackgroundInput
import com.bobrdobr.vpn.ui.theme.BackgroundMain
import com.bobrdobr.vpn.ui.theme.CardBorder
import com.bobrdobr.vpn.ui.theme.NeonAmber
import com.bobrdobr.vpn.ui.theme.NeonCyan
import com.bobrdobr.vpn.ui.theme.NeonEmerald
import com.bobrdobr.vpn.ui.theme.NeonPurple
import com.bobrdobr.vpn.ui.theme.TextPrimary
import com.bobrdobr.vpn.ui.theme.TextSecondary
import com.bobrdobr.vpn.ui.tv.tvButtonFocus
import com.bobrdobr.vpn.ui.tv.tvFocusable
import com.bobrdobr.vpn.ui.tv.tvOutlinedBorder
import com.bobrdobr.vpn.ui.viewmodel.MainViewModel
import com.bobrdobr.vpn.ui.viewmodel.NavigationTab
import com.bobrdobr.vpn.update.AppUpdateManager
import com.bobrdobr.vpn.update.UpdateState
import org.bobrdobr.vpn.core.model.VpnProtocol
import org.bobrdobr.vpn.core.model.VpnState

/**
 * DashboardScreen (Android TV 16:9 2-column layout):
 * Fits cleanly on one TV screen without scrolling.
 * Left: Dam status + central connect button (auto-focused on launch).
 * Right: Selected gateway card + hydro telemetry + quick D-pad shortcuts.
 */
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onNavigateToServers: () -> Unit,
    onNavigateToSubscription: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()
    val tunnelStats by viewModel.tunnelStats.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val wsBypassEnabled by viewModel.wsBypassEnabled.collectAsStateWithLifecycle()

    val subManager = remember { SubscriptionManager.getInstance(context) }
    val subInfo by subManager.subscriptionInfo.collectAsStateWithLifecycle()
    val isBlocked = selectedServer.isFromSubscription && !subInfo.currentStatus.canConnect

    var subscriptionToastDismissed by remember { mutableStateOf(false) }
    var forceShowSubscriptionToast by remember { mutableStateOf(false) }

    val currentSubStatus = subInfo.currentStatus
    val isWarning = (currentSubStatus as? SubscriptionStatus.Active)?.isWarningPeriod == true
    val isExpiredOrBlocked = !currentSubStatus.canConnect && subInfo.hasSubscription
    val shouldShowSubscriptionToast = subInfo.hasSubscription && (isWarning || isExpiredOrBlocked)
    val toastVisible = (shouldShowSubscriptionToast && !subscriptionToastDismissed) || forceShowSubscriptionToast

    val updateManager = remember { AppUpdateManager.getInstance(context) }
    val updateState by updateManager.updateState.collectAsStateWithLifecycle()
    var showQuickSwitchDialog by remember { mutableStateOf(false) }

    val vpnPrepareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.connectDirectly(context)
        }
    }

    val connectFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            connectFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    val isConnected = vpnState is VpnState.Connected

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundMain)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT COLUMN: Dam Status + Big Connect Button
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                DamStatusBar(vpnState = vpnState)

                if (wsBypassEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonPurple.copy(alpha = 0.14f))
                            .border(1.dp, NeonPurple.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "РЕЖИМ ОБХОДА • OPENCONNECT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NeonPurple,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.6.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                BeaverConnectButton(
                    vpnState = vpnState,
                    isBlocked = isBlocked,
                    focusRequester = connectFocusRequester,
                    onToggle = {
                        if (isBlocked) {
                            forceShowSubscriptionToast = true
                            subscriptionToastDismissed = false
                        } else if (!viewModel.isTunnelActive() && (servers.isEmpty() || selectedServer.serverAddress.isBlank())) {
                            onNavigateToServers()
                        } else {
                            viewModel.toggleVpn(context) { intent ->
                                vpnPrepareLauncher.launch(intent)
                            }
                        }
                    }
                )

                if (updateState is UpdateState.UpdateAvailable) {
                    val release = (updateState as UpdateState.UpdateAvailable).release
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = onOpenUpdateDialog,
                        shape = RoundedCornerShape(10.dp),
                        border = tvOutlinedBorder(NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        modifier = Modifier.tvButtonFocus(NeonCyan)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Доступно ${release.tagName}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // RIGHT COLUMN: Active Gateway + Telemetry + Quick Actions
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "ТЕКУЩИЙ ШЛЮЗ",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                CyberServerCard(
                    server = selectedServer,
                    isConnected = isConnected,
                    onClick = {
                        if (servers.isNotEmpty()) {
                            showQuickSwitchDialog = true
                        } else {
                            onNavigateToServers()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                HydroTelemetryBar(
                    stats = tunnelStats,
                    isConnected = isConnected
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onNavigateToServers,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvButtonFocus(NeonCyan),
                        shape = RoundedCornerShape(12.dp),
                        border = tvOutlinedBorder(NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
                    ) {
                        Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Все шлюзы (${servers.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateToSubscription,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvButtonFocus(NeonPurple),
                        shape = RoundedCornerShape(12.dp),
                        border = tvOutlinedBorder(NeonPurple),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonPurple)
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (subInfo.hasSubscription) "Подписка" else "Подключить",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        SubscriptionAlertToast(
            status = currentSubStatus,
            visible = toastVisible,
            onDetailsClick = {
                subscriptionToastDismissed = true
                forceShowSubscriptionToast = false
                viewModel.setNavigationTab(NavigationTab.SUBSCRIPTION)
            },
            onDismiss = {
                subscriptionToastDismissed = true
                forceShowSubscriptionToast = false
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
        )
    }

    if (showQuickSwitchDialog) {
        QuickServerSwitchDialog(
            servers = servers,
            selectedServer = selectedServer,
            isConnected = isConnected,
            wsBypassEnabled = wsBypassEnabled,
            onSelectServer = { server ->
                viewModel.selectServer(server, context = context)
                showQuickSwitchDialog = false
            },
            onNavigateToFullList = {
                showQuickSwitchDialog = false
                onNavigateToServers()
            },
            onDismiss = { showQuickSwitchDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickServerSwitchDialog(
    servers: List<ServerProfile>,
    selectedServer: ServerProfile,
    isConnected: Boolean,
    wsBypassEnabled: Boolean,
    onSelectServer: (ServerProfile) -> Unit,
    onNavigateToFullList: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.62f)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp)),
        containerColor = BackgroundCard,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Dns, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Быстрый выбор шлюза",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (wsBypassEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonPurple.copy(alpha = 0.12f))
                            .border(0.5.dp, NeonPurple.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "В режиме обхода доступен только OpenConnect",
                            color = NeonPurple,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                servers.forEach { server ->
                    val isCurrent = server.id == selectedServer.id
                    val isAllowed = !wsBypassEnabled || server.protocol == VpnProtocol.OPENCONNECT
                    val borderColor = if (!isAllowed) CardBorder.copy(alpha = 0.4f)
                    else if (isCurrent && isConnected) NeonEmerald
                    else if (isCurrent) NeonCyan
                    else CardBorder

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (isAllowed) 1f else 0.4f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent && isAllowed) BackgroundCardActive else BackgroundInput)
                            .border(if (isCurrent && isAllowed) 1.5.dp else 0.5.dp, borderColor, RoundedCornerShape(12.dp))
                            .tvFocusable(
                                enabled = isAllowed,
                                focusColor = if (isConnected && isCurrent) NeonEmerald else NeonCyan,
                                shape = RoundedCornerShape(12.dp),
                                cornerRadius = 12.dp,
                                focusedScale = 1.015f,
                                onClick = { onSelectServer(server) }
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            val (protocolIcon, protocolColor) = when (server.protocol) {
                                VpnProtocol.AMNEZIA_WG -> Pair(R.drawable.ic_amnezia, NeonAmber)
                                VpnProtocol.WIREGUARD -> Pair(R.drawable.ic_amnezia, NeonCyan)
                                VpnProtocol.OPENCONNECT -> Pair(R.drawable.ic_openconnect, NeonCyan)
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(protocolColor.copy(alpha = 0.15f))
                                    .border(1.dp, protocolColor.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = protocolIcon),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = server.name,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ProtocolBadge(protocol = server.protocol)
                                    if (server.isFromSubscription) {
                                        DesktopTag(label = "sub", color = NeonPurple)
                                    } else if (server.isCustom) {
                                        DesktopTag(label = "custom", color = NeonAmber)
                                    }
                                    RoutingModeTag(routingMode = server.effectiveRoutingMode)
                                }
                            }
                        }

                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isConnected) NeonEmerald.copy(alpha = 0.15f) else NeonCyan.copy(alpha = 0.15f))
                                    .border(0.5.dp, if (isConnected) NeonEmerald else NeonCyan, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isConnected) "Активен" else "Выбран",
                                    color = if (isConnected) NeonEmerald else NeonCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onNavigateToFullList,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain),
                modifier = Modifier.tvButtonFocus(NeonCyan)
            ) {
                Text("Открыть весь список", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                border = tvOutlinedBorder(TextSecondary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                modifier = Modifier.tvButtonFocus(TextSecondary)
            ) {
                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Закрыть", fontSize = 14.sp)
            }
        }
    )
}
