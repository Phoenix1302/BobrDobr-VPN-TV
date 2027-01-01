package com.bobrdobr.vpn.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bobrdobr.vpn.R
import com.bobrdobr.vpn.config.ConfigValidator
import com.bobrdobr.vpn.config.ValidationResult
import com.bobrdobr.vpn.tv.ImportMode
import com.bobrdobr.vpn.tv.LanImportHandler
import com.bobrdobr.vpn.ui.components.DesktopTag
import com.bobrdobr.vpn.ui.components.LanQrImportDialog
import com.bobrdobr.vpn.ui.components.ProtocolBadge
import com.bobrdobr.vpn.ui.components.RoutingModeTag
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
import com.bobrdobr.vpn.ui.theme.NeonRed
import com.bobrdobr.vpn.ui.theme.TextMuted
import com.bobrdobr.vpn.ui.theme.TextPrimary
import com.bobrdobr.vpn.ui.theme.TextSecondary
import com.bobrdobr.vpn.ui.theme.neonGlow
import com.bobrdobr.vpn.ui.tv.tvButtonFocus
import com.bobrdobr.vpn.ui.tv.tvFocusable
import com.bobrdobr.vpn.ui.tv.tvOutlinedBorder
import com.bobrdobr.vpn.ui.viewmodel.MainViewModel
import org.bobrdobr.vpn.core.model.VpnProtocol
import org.bobrdobr.vpn.core.model.VpnState
import org.bobrdobr.vpn.core.service.VpnTunnelService
import org.json.JSONObject

/**
 * ServerListScreen (Android TV 16:9 2-column grid):
 * Replaces phone camera/file-picker import with LAN QR import from a phone browser.
 */
@Composable
fun ServerListScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToSubscription: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()
    val wsBypassEnabled by viewModel.wsBypassEnabled.collectAsStateWithLifecycle()
    val isVpnConnected = vpnState is VpnState.Connected

    val vpnPrepareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.connectDirectly(context)
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    val filterTabs = listOf("Все", "AmneziaWG", "OpenConnect")

    var showQrImportDialog by remember { mutableStateOf(false) }
    var showAddServerDialog by remember { mutableStateOf(false) }
    var inspectingServer by remember { mutableStateOf<ServerProfile?>(null) }

    val filteredServers = servers.filter { server ->
        val matchesQuery = searchQuery.isBlank() ||
            server.name.contains(searchQuery, ignoreCase = true) ||
            server.location.contains(searchQuery, ignoreCase = true) ||
            server.serverAddress.contains(searchQuery, ignoreCase = true)
        val matchesProtocol = when (selectedFilterIndex) {
            1 -> server.protocol == VpnProtocol.AMNEZIA_WG
            2 -> server.protocol == VpnProtocol.OPENCONNECT
            else -> true
        }
        matchesQuery && matchesProtocol
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundMain)
    ) {
        // Header Row (balanced weights so subtitle NEVER collides with right buttons!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .tvFocusable(
                            focusColor = NeonCyan,
                            shape = CircleShape,
                            cornerRadius = 22.dp,
                            focusedScale = 1.06f,
                            onClick = onBack
                        )
                        .clip(CircleShape)
                        .background(BackgroundCard)
                        .border(1.dp, CardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Шлюзы плотины",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 22.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Выберите шлюз или добавьте по QR / вручную",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = TextSecondary,
                            fontSize = 13.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { showQrImportDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier.height(44.dp).tvButtonFocus(NeonCyan)
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(7.dp))
                    Text("Импорт по QR", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { showAddServerDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    border = tvOutlinedBorder(NeonAmber),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier.height(44.dp).tvButtonFocus(NeonAmber)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Вручную", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, softWrap = false)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Filter & Search row side by side (matched 48dp height)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BackgroundCard)
                    .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                filterTabs.forEachIndexed { index, title ->
                    val isSelected = selectedFilterIndex == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .tvFocusable(
                                focusColor = NeonCyan,
                                shape = RoundedCornerShape(8.dp),
                                cornerRadius = 8.dp,
                                focusedScale = 1.02f,
                                onClick = { selectedFilterIndex = index }
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) NeonCyan.copy(alpha = 0.24f) else Color.Transparent)
                            .then(
                                if (isSelected) Modifier.border(1.dp, NeonCyan.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            maxLines = 1,
                            softWrap = false,
                            color = if (isSelected) NeonCyan else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск по имени или IP…", color = TextMuted, fontSize = 13.sp, maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(19.dp)) },
                singleLine = true,
                colors = outlinedColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.85f).heightIn(min = 50.dp)
            )
        }

        if (wsBypassEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonPurple.copy(alpha = 0.12f))
                    .border(1.dp, NeonPurple.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Режим обхода активен: доступен только протокол OpenConnect.",
                    color = NeonPurple,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            servers.isEmpty() -> EmptyServersState(
                onQrImportClick = { showQrImportDialog = true },
                onAddServerClick = { showAddServerDialog = true },
                onAddSubscriptionClick = onNavigateToSubscription
            )
            filteredServers.isEmpty() -> FilteredEmptyState(
                onResetFilters = {
                    searchQuery = ""
                    selectedFilterIndex = 0
                }
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredServers, key = { it.id }) { server ->
                    val isSelected = server.id == selectedServer.id
                    val isCurrentServerActive = isSelected && isVpnConnected
                    val isAllowed = !wsBypassEnabled || server.protocol == VpnProtocol.OPENCONNECT

                    TvServerCard(
                        server = server,
                        isSelected = isSelected,
                        isActiveConnected = isCurrentServerActive,
                        isEnabled = isAllowed,
                        onConnectClick = {
                            viewModel.connectToServer(context, server) { intent ->
                                vpnPrepareLauncher.launch(intent)
                            }
                        },
                        onDisconnectClick = { VpnTunnelService.stop(context) },
                        onSelectClick = {
                            viewModel.selectServer(server, context = context)
                            onBack()
                        },
                        onInspectClick = { inspectingServer = server }
                    )
                }
            }
        }
    }

    if (showQrImportDialog) {
        LanQrImportDialog(
            title = "Импорт конфигурации с телефона",
            initialMode = ImportMode.AMNEZIA_WG,
            onPayload = { payload -> LanImportHandler.handle(context, viewModel, payload) },
            onDismiss = { showQrImportDialog = false }
        )
    }

    if (showAddServerDialog) {
        AddServerDialog(
            onDismiss = { showAddServerDialog = false },
            onOpenQrImport = {
                showAddServerDialog = false
                showQrImportDialog = true
            },
            onAddServer = { newServer ->
                viewModel.addCustomServer(context, newServer)
                showAddServerDialog = false
                Toast.makeText(context, "Шлюз «${newServer.name}» добавлен", Toast.LENGTH_SHORT).show()
            }
        )
    }

    inspectingServer?.let { server ->
        ServerDetailsDialog(
            server = server,
            onDismiss = { inspectingServer = null },
            onDeleteCustom = if (server.isCustom) {
                {
                    viewModel.removeServer(context, server.id)
                    inspectingServer = null
                    Toast.makeText(context, "Шлюз «${server.name}» удалён", Toast.LENGTH_SHORT).show()
                }
            } else null
        )
    }
}

@Composable
private fun EmptyServersState(
    onQrImportClick: () -> Unit,
    onAddServerClick: () -> Unit,
    onAddSubscriptionClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(BackgroundCard)
                    .border(1.dp, CardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Dns, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(32.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text("Нет добавленных шлюзов", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Проще всего отсканировать QR-код телефоном и передать подписку или .conf файл",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = onQrImportClick,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp).tvButtonFocus(NeonCyan),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain)
                ) {
                    Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(7.dp))
                    Text("Импорт по QR", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onAddSubscriptionClick,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp).tvButtonFocus(NeonPurple),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = BackgroundMain)
                ) {
                    Icon(Icons.Default.Link, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(7.dp))
                    Text("Подписка", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onAddServerClick,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp).tvButtonFocus(NeonAmber),
                    shape = RoundedCornerShape(12.dp),
                    border = tvOutlinedBorder(NeonAmber),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(7.dp))
                    Text("Вручную", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun FilteredEmptyState(onResetFilters: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Шлюзы не найдены", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onResetFilters,
                shape = RoundedCornerShape(10.dp),
                border = tvOutlinedBorder(NeonCyan),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                modifier = Modifier.tvButtonFocus(NeonCyan)
            ) {
                Text("Сбросить фильтры", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvServerCard(
    server: ServerProfile,
    isSelected: Boolean,
    isActiveConnected: Boolean,
    isEnabled: Boolean,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onSelectClick: () -> Unit,
    onInspectClick: () -> Unit
) {
    val protocolBaseColor = when (server.protocol) {
        VpnProtocol.AMNEZIA_WG -> NeonAmber
        VpnProtocol.OPENCONNECT -> NeonCyan
        VpnProtocol.WIREGUARD -> NeonCyan
    }
    val cardBorderColor = if (isSelected || isActiveConnected) protocolBaseColor else protocolBaseColor.copy(alpha = 0.4f)
    val pingColor = when {
        server.pingMs < 45 -> NeonEmerald
        server.pingMs < 100 -> NeonAmber
        else -> NeonRed
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isEnabled) 1f else 0.4f)
            .then(
                if (isEnabled && isActiveConnected) Modifier.neonGlow(color = protocolBaseColor, radius = 8.dp, alpha = 0.25f)
                else Modifier
            )
            .clip(RoundedCornerShape(14.dp))
            .background(if (isEnabled && (isActiveConnected || isSelected)) BackgroundCardActive else BackgroundCard)
            .border(
                width = if (isEnabled && (isActiveConnected || isSelected)) 2.dp else 1.dp,
                color = if (isEnabled) cardBorderColor else CardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .tvFocusable(
                            enabled = isEnabled,
                            focusColor = protocolBaseColor,
                            shape = RoundedCornerShape(10.dp),
                            cornerRadius = 10.dp,
                            focusedScale = 1.02f,
                            onClick = onSelectClick
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .padding(4.dp)
                ) {
                    val (protocolIcon, protocolColor) = when (server.protocol) {
                        VpnProtocol.AMNEZIA_WG -> Pair(R.drawable.ic_amnezia, NeonAmber)
                        VpnProtocol.WIREGUARD -> Pair(R.drawable.ic_amnezia, NeonCyan)
                        VpnProtocol.OPENCONNECT -> Pair(R.drawable.ic_openconnect, NeonCyan)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(protocolColor.copy(alpha = 0.12f))
                            .border(1.dp, protocolColor.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(painterResource(id = protocolIcon), contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = server.name,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${server.serverAddress}:${server.serverPort}",
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (server.pingMs > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${server.pingMs} мс",
                        color = pingColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pingColor.copy(alpha = 0.12f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isActiveConnected) {
                    Button(
                        onClick = onDisconnectClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonRed.copy(alpha = 0.18f),
                            contentColor = NeonRed
                        ),
                        border = BorderStroke(1.dp, NeonRed),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(36.dp).tvButtonFocus(NeonRed, RoundedCornerShape(8.dp), 8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Text("Отключить", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onConnectClick,
                        enabled = isEnabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald.copy(alpha = 0.18f),
                            contentColor = NeonEmerald,
                            disabledContainerColor = BackgroundCardActive.copy(alpha = 0.5f),
                            disabledContentColor = TextMuted
                        ),
                        border = BorderStroke(1.dp, if (isEnabled) NeonEmerald else CardBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(36.dp).tvButtonFocus(NeonEmerald, RoundedCornerShape(8.dp), 8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Text(if (isEnabled) "Подключить" else "Недоступно", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .tvFocusable(
                            focusColor = protocolBaseColor,
                            shape = CircleShape,
                            cornerRadius = 18.dp,
                            focusedScale = 1.08f,
                            onClick = onInspectClick
                        )
                        .clip(CircleShape)
                        .background(protocolBaseColor.copy(alpha = 0.12f))
                        .border(1.dp, protocolBaseColor.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Параметры", tint = protocolBaseColor, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServerDetailsDialog(
    server: ServerProfile,
    onDismiss: () -> Unit,
    onDeleteCustom: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.68f)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp)),
        containerColor = BackgroundCard,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = server.name,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProtocolBadge(protocol = server.protocol)
                        if (server.isFromSubscription) DesktopTag(label = "подписка", color = NeonPurple)
                        else if (server.isCustom) DesktopTag(label = "пользовательский", color = NeonAmber)
                        RoutingModeTag(routingMode = server.effectiveRoutingMode)
                    }
                }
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BackgroundInput)
                        .border(0.5.dp, CardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    ServerInfoRow("Протокол", server.protocol.displayName)
                    ServerInfoRow("Адрес", "${server.serverAddress}:${server.serverPort}")
                    val dnsText = if (server.dnsServers.isNotEmpty()) server.dnsServers.joinToString(", ") else "1.1.1.1, 1.0.0.1"
                    ServerInfoRow("DNS", dnsText)
                    server.effectiveRoutingMode?.let { mode ->
                        ServerInfoRow("Маршрутизация", if (mode == "full") "Full (весь трафик)" else "Split (раздельная)")
                    }
                    if (server.protocol == VpnProtocol.OPENCONNECT) {
                        if (!server.username.isNullOrBlank()) ServerInfoRow("Логин", server.username)
                        if (!server.group.isNullOrBlank()) ServerInfoRow("Группа", server.group)
                    }
                }

                val config = server.configText
                if (!config.isNullOrBlank()) {
                    Text("Конфигурация", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF070B0E))
                            .border(0.5.dp, CardBorder, RoundedCornerShape(10.dp))
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Text(config, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = TextPrimary, softWrap = false)
                    }
                }

                if (server.isFromSubscription) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeonPurple.copy(alpha = 0.08f))
                            .border(0.5.dp, NeonPurple.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Параметры управляются активной подпиской (только чтение).",
                            color = NeonPurple.copy(alpha = 0.9f),
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (server.isCustom && onDeleteCustom != null) {
                    OutlinedButton(
                        onClick = onDeleteCustom,
                        border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.tvButtonFocus(NeonRed)
                    ) {
                        Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Удалить", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.tvButtonFocus(NeonCyan)
                ) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Закрыть", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }
        }
    )
}

@Composable
private fun ServerInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(0.35f))
        Text(
            value,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.65f)
        )
    }
}

@Composable
private fun AddServerDialog(
    onDismiss: () -> Unit,
    onOpenQrImport: () -> Unit,
    onAddServer: (ServerProfile) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var awgName by remember { mutableStateOf("") }
    var awgConfigText by remember { mutableStateOf("") }
    val awgValidation = remember(awgConfigText) { ConfigValidator.validateAwg(awgConfigText) }

    var ocName by remember { mutableStateOf("") }
    var ocHost by remember { mutableStateOf("") }
    var ocPort by remember { mutableStateOf("443") }
    var ocSecret by remember { mutableStateOf("") }
    var ocUsername by remember { mutableStateOf("") }
    var ocPassword by remember { mutableStateOf("") }
    val ocValidation = remember(ocHost, ocPort, ocUsername, ocPassword, ocSecret) {
        ConfigValidator.validateOcserv(
            host = ocHost,
            port = ocPort.toIntOrNull() ?: 443,
            username = ocUsername,
            password = ocPassword,
            group = ocSecret.ifBlank { "split" }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.7f)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp)),
        containerColor = BackgroundCard,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Добавить шлюз вручную", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Button(
                    onClick = onOpenQrImport,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain),
                    modifier = Modifier.tvButtonFocus(NeonCyan)
                ) {
                    Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Проще по QR с телефона", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 370.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BackgroundInput)
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("AmneziaWG" to NeonAmber, "OpenConnect" to NeonCyan).forEachIndexed { idx, (label, accent) ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusable(
                                    focusColor = accent,
                                    shape = RoundedCornerShape(8.dp),
                                    cornerRadius = 8.dp,
                                    focusedScale = 1.02f,
                                    onClick = { selectedTab = idx }
                                )
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) accent.copy(alpha = 0.22f) else Color.Transparent)
                                .then(if (active) Modifier.border(1.dp, accent, RoundedCornerShape(8.dp)) else Modifier)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (active) accent else TextSecondary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                }

                if (selectedTab == 0) {
                    OutlinedTextField(
                        value = awgName,
                        onValueChange = { awgName = it },
                        label = { Text("Название шлюза") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = outlinedColors()
                    )
                    OutlinedTextField(
                        value = awgConfigText,
                        onValueChange = { awgConfigText = it },
                        label = { Text("Текст конфигурации WireGuard / AWG") },
                        modifier = Modifier.fillMaxWidth().height(130.dp),
                        colors = outlinedColors()
                    )
                    ValidationIndicator(awgValidation)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ocName,
                            onValueChange = { ocName = it },
                            label = { Text("Название") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = outlinedColors()
                        )
                        OutlinedTextField(
                            value = ocHost,
                            onValueChange = { ocHost = it },
                            label = { Text("Сервер / IP") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f),
                            colors = outlinedColors()
                        )
                        OutlinedTextField(
                            value = ocPort,
                            onValueChange = { ocPort = it },
                            label = { Text("Порт") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f),
                            colors = outlinedColors()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ocUsername,
                            onValueChange = { ocUsername = it },
                            label = { Text("Логин") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = outlinedColors()
                        )
                        OutlinedTextField(
                            value = ocPassword,
                            onValueChange = { ocPassword = it },
                            label = { Text("Пароль") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = outlinedColors()
                        )
                        OutlinedTextField(
                            value = ocSecret,
                            onValueChange = { ocSecret = it },
                            label = { Text("Секрет (?secret)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f),
                            colors = outlinedColors()
                        )
                    }
                    ValidationIndicator(ocValidation)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedTab == 0 && awgValidation is ValidationResult.SuccessAwg) {
                        val v = awgValidation
                        onAddServer(
                            ServerProfile(
                                id = "custom-awg-${System.currentTimeMillis()}",
                                name = awgName.trim().ifBlank { "AmneziaWG TV" },
                                location = "Пользовательский",
                                countryCode = "DE",
                                flagEmoji = "⚡",
                                protocol = VpnProtocol.AMNEZIA_WG,
                                serverAddress = v.serverAddress,
                                serverPort = v.serverPort,
                                dnsServers = v.dnsServers,
                                configText = awgConfigText,
                                isCustom = true,
                                rawConfigJson = JSONObject().apply {
                                    put("protocol", "AMNEZIA_WG")
                                    put("server", v.serverAddress)
                                    put("port", v.serverPort)
                                    put("config_text", awgConfigText)
                                    v.obfuscationParams.forEach { (k, valNum) -> put(k.lowercase(), valNum) }
                                }.toString()
                            )
                        )
                    } else if (selectedTab == 1 && ocValidation is ValidationResult.SuccessOcserv) {
                        val v = ocValidation
                        val secretVal = ocSecret.ifBlank { "split" }
                        onAddServer(
                            ServerProfile(
                                id = "custom-oc-${System.currentTimeMillis()}",
                                name = ocName.trim().ifBlank { v.username.ifBlank { v.host } },
                                location = "Пользовательский",
                                countryCode = "NL",
                                flagEmoji = "🛡",
                                protocol = VpnProtocol.OPENCONNECT,
                                serverAddress = v.host,
                                serverPort = v.port,
                                username = v.username,
                                password = ocPassword,
                                group = secretVal,
                                secret = secretVal,
                                isCustom = true,
                                rawConfigJson = JSONObject().apply {
                                    put("protocol", "OPENCONNECT")
                                    put("server", v.host)
                                    put("port", v.port)
                                    put("username", v.username)
                                    put("password", ocPassword)
                                    put("group", secretVal)
                                    put("secret", secretVal)
                                }.toString()
                            )
                        )
                    }
                },
                enabled = (selectedTab == 0 && awgValidation is ValidationResult.SuccessAwg) ||
                    (selectedTab == 1 && ocValidation is ValidationResult.SuccessOcserv),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.tvButtonFocus(NeonCyan)
            ) {
                Text("Сохранить шлюз", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.tvButtonFocus(TextSecondary)) {
                Text("Отмена", color = TextSecondary, fontSize = 13.5.sp)
            }
        }
    )
}

@Composable
private fun ValidationIndicator(result: ValidationResult) {
    val (borderColor, bgColor, textColor) = when (result) {
        is ValidationResult.SuccessAwg, is ValidationResult.SuccessOcserv ->
            Triple(NeonEmerald, NeonEmerald.copy(alpha = 0.12f), NeonEmerald)
        is ValidationResult.Error ->
            Triple(NeonRed, NeonRed.copy(alpha = 0.12f), NeonRed)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        when (result) {
            is ValidationResult.SuccessAwg -> Column {
                Text("✓ Конфигурация AmneziaWG валидна", color = textColor, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Text("Шлюз: ${result.endpoint} (${result.clientAddress})", color = TextSecondary, fontSize = 11.5.sp)
            }
            is ValidationResult.SuccessOcserv -> Column {
                Text("✓ Параметры OpenConnect корректны", color = textColor, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Text("Сервер: ${result.host}:${result.port} • ${result.username}", color = TextSecondary, fontSize = 11.5.sp)
            }
            is ValidationResult.Error -> Text("✕ ${result.message}", color = textColor, fontSize = 12.sp)
        }
    }
}

@Composable
private fun outlinedColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = BackgroundInput,
    unfocusedContainerColor = BackgroundInput,
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = CardBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = NeonCyan,
    unfocusedLabelColor = TextSecondary,
    focusedPlaceholderColor = TextMuted,
    unfocusedPlaceholderColor = TextMuted
)
