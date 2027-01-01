package com.bobrdobr.vpn.ui.screens

import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bobrdobr.vpn.BuildConfig
import com.bobrdobr.vpn.tv.LocalImportServer
import com.bobrdobr.vpn.ui.components.QrLinkDialog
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
import com.bobrdobr.vpn.update.AppUpdateManager
import com.bobrdobr.vpn.update.UpdateState
import kotlinx.coroutines.launch
import org.bobrdobr.vpn.core.logger.DebugLogger
import org.bobrdobr.vpn.core.logger.DiagnosticDumpManager
import org.bobrdobr.vpn.core.logger.LogEntry
import org.bobrdobr.vpn.core.logger.LogLevel

/**
 * DiagnosticsScreen (Android TV 16:9 2-column layout):
 * - Left: accurate build specs, debug toggle, update channel, and LAN QR dump download.
 * - Right: real-time terminal log viewer with D-pad scroll controls.
 */
@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDebugMode by DebugLogger.isDebugModeEnabled.collectAsStateWithLifecycle()
    val logs by DebugLogger.logsFlow.collectAsStateWithLifecycle()

    val updateManager = remember { AppUpdateManager.getInstance(context) }
    val includePrereleases by updateManager.includePrereleases.collectAsStateWithLifecycle()
    val updateState by updateManager.updateState.collectAsStateWithLifecycle()

    var dumpServer by remember { mutableStateOf<LocalImportServer?>(null) }
    var dumpUrl by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { dumpServer?.close() }
    }

    LaunchedEffect(Unit) {
        updateManager.manualCheckEvent.collect { result ->
            when (result) {
                is AppUpdateManager.ManualCheckResult.UpToDate ->
                    Toast.makeText(context, "Установлена последняя версия (${AppUpdateManager.CURRENT_VERSION_NAME})", Toast.LENGTH_SHORT).show()
                is AppUpdateManager.ManualCheckResult.Available ->
                    Toast.makeText(context, "Доступно обновление: ${result.release.version}", Toast.LENGTH_SHORT).show()
                is AppUpdateManager.ManualCheckResult.Failed ->
                    Toast.makeText(context, "Сбой проверки обновлений: ${result.error}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundMain)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BackgroundCard)
                    .border(1.dp, CardBorder, CircleShape)
                    .tvFocusable(
                        focusColor = NeonCyan,
                        shape = CircleShape,
                        cornerRadius = 22.dp,
                        focusedScale = 1.08f,
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = NeonCyan)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("ОТЛАДКА И ДИАГНОСТИКА", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 19.sp, letterSpacing = 0.8.sp)
                Text("Инженерная консоль и телеметрия ядра", color = NeonCyan, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // LEFT: Controls & Specs
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DiagnosticsCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        ComponentSpecRow("Клиент", "BobrDobr VPN TV v${BuildConfig.VERSION_NAME} (сборка ${BuildConfig.VERSION_CODE})", NeonCyan)
                        SpecDivider()
                        ComponentSpecRow("Платформа", "compileSdk/targetSdk 34 • minSdk 26", TextPrimary)
                        SpecDivider()
                        ComponentSpecRow("UI & Kotlin", "Compose BOM 2024.05.00 • Kotlin 2.0.0", TextPrimary)
                        SpecDivider()
                        ComponentSpecRow("NDK", "Android NDK 26.2.11394342 • 16 KB ELF", NeonEmerald)
                        SpecDivider()
                        ComponentSpecRow("ABI устройства", Build.SUPPORTED_ABIS.joinToString(", "), TextSecondary)
                        SpecDivider()
                        ComponentSpecRow("ТВ", "${Build.MANUFACTURER} ${Build.MODEL}", TextSecondary)
                    }
                }

                DiagnosticsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .tvFocusable(
                                focusColor = NeonAmber,
                                shape = RoundedCornerShape(16.dp),
                                cornerRadius = 16.dp,
                                focusedScale = 1.015f,
                                onClick = { DebugLogger.setDebugMode(!isDebugMode) }
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.BugReport, null, tint = if (isDebugMode) NeonAmber else TextMuted, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Расширенная отладка", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(if (isDebugMode) "Логирование активно" else "Отключено", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                        Switch(
                            checked = isDebugMode,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BackgroundMain,
                                checkedTrackColor = NeonAmber,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = BackgroundCardActive
                            )
                        )
                    }
                }

                DiagnosticsCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .tvFocusable(
                                    focusColor = NeonPurple,
                                    shape = RoundedCornerShape(10.dp),
                                    cornerRadius = 10.dp,
                                    focusedScale = 1.015f,
                                    onClick = { updateManager.setIncludePrereleases(!includePrereleases) }
                                )
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.CloudSync, null, tint = if (includePrereleases) NeonPurple else NeonEmerald, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Получать pre-release", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(if (includePrereleases) "Канал: Beta & Pre-release" else "Канал: Stable", color = TextSecondary, fontSize = 11.5.sp)
                                }
                            }
                            Switch(checked = includePrereleases, onCheckedChange = null)
                        }

                        val isChecking = updateState is UpdateState.Checking
                        Button(
                            onClick = { updateManager.check(isManual = true) },
                            enabled = !isChecking,
                            modifier = Modifier.fillMaxWidth().height(42.dp).tvButtonFocus(NeonCyan),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BackgroundMain)
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = BackgroundMain, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Проверить обновления", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        dumpServer?.close()
                        val content = DiagnosticDumpManager.generateDumpContent(context)
                        val fileName = "BobrDobr_TV_Dump_${System.currentTimeMillis()}.txt"
                        val srv = LocalImportServer.startDownload(fileName, content)
                        if (srv?.accessUrl != null) {
                            dumpServer = srv
                            dumpUrl = srv.accessUrl
                        } else {
                            srv?.close()
                            Toast.makeText(context, "Не удалось поднять локальную ссылку (проверьте Wi‑Fi/Ethernet)", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp).tvButtonFocus(NeonEmerald),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = BackgroundMain)
                ) {
                    Icon(Icons.Default.QrCode2, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Скачать дамп на телефон (QR)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }

            // RIGHT: Terminal Logs
            val listState = rememberLazyListState()
            LaunchedEffect(logs.size) {
                if (logs.isNotEmpty() && (!listState.canScrollForward || logs.size <= 5)) {
                    listState.scrollToItem(logs.size - 1)
                }
            }

            Column(modifier = Modifier.weight(1.05f).fillMaxHeight()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ТЕРМИНАЛ ЛОГОВ (${logs.size})", color = TextMuted, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.8.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val target = (listState.firstVisibleItemIndex - 8).coerceAtLeast(0)
                                    listState.animateScrollToItem(target)
                                }
                            },
                            enabled = logs.isNotEmpty(),
                            border = tvOutlinedBorder(NeonCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(34.dp).tvButtonFocus(NeonCyan, RoundedCornerShape(8.dp), 8.dp)
                        ) { Text("▲", fontSize = 11.sp) }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    if (logs.isNotEmpty()) {
                                        val target = (listState.firstVisibleItemIndex + 8).coerceAtMost(logs.lastIndex)
                                        listState.animateScrollToItem(target)
                                    }
                                }
                            },
                            enabled = logs.isNotEmpty(),
                            border = tvOutlinedBorder(NeonCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(34.dp).tvButtonFocus(NeonCyan, RoundedCornerShape(8.dp), 8.dp)
                        ) { Text("▼", fontSize = 11.sp) }

                        OutlinedButton(
                            onClick = {
                                DebugLogger.clearLogs()
                                Toast.makeText(context, "Логи очищены", Toast.LENGTH_SHORT).show()
                            },
                            enabled = logs.isNotEmpty(),
                            border = tvOutlinedBorder(NeonRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(34.dp).tvButtonFocus(NeonRed, RoundedCornerShape(8.dp), 8.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(15.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDebugMode) Color(0xFF050811) else Color(0xFF020408))
                        .border(1.dp, if (isDebugMode) CardBorder else CardBorder.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    if (!isDebugMode) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Terminal, null, tint = TextMuted.copy(alpha = 0.4f), modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("ТЕРМИНАЛ НЕАКТИВЕН", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextMuted)
                                Text("Включите «Расширенная отладка» слева", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted.copy(alpha = 0.6f))
                            }
                        }
                    } else if (logs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Ожидание сетевых событий…", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextMuted)
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            items(logs, key = { it.id }) { log ->
                                TerminalLogLine(log)
                            }
                        }
                    }
                }
            }
        }
    }

    dumpUrl?.let { url ->
        QrLinkDialog(
            title = "Скачать диагностический дамп",
            subtitle = "Отсканируйте QR-код телефоном в той же локальной сети, чтобы сохранить файл логов (.txt).",
            url = url,
            accentColor = NeonEmerald,
            onDismiss = {
                dumpUrl = null
                dumpServer?.close()
                dumpServer = null
            }
        )
    }
}

@Composable
private fun DiagnosticsCard(content: @Composable () -> Unit) {
    Box(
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
private fun ComponentSpecRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Text(value, color = valueColor, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp)
    }
}

@Composable
private fun SpecDivider() {
    HorizontalDivider(color = CardBorder.copy(alpha = 0.35f), thickness = 1.dp, modifier = Modifier.padding(vertical = 2.dp))
}

@Composable
private fun TerminalLogLine(log: LogEntry) {
    val levelColor = when (log.level) {
        LogLevel.INFO -> NeonEmerald
        LogLevel.DEBUG, LogLevel.VERBOSE -> NeonCyan
        LogLevel.WARN -> NeonAmber
        LogLevel.ERROR -> NeonRed
    }
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)) {
                append("${log.formattedTime} ")
            }
            withStyle(SpanStyle(color = levelColor, fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)) {
                append("${log.level.tag} ")
            }
            withStyle(SpanStyle(color = NeonPurple, fontSize = 11.sp, fontFamily = FontFamily.Monospace)) {
                append("[${log.tag}] ")
            }
            withStyle(SpanStyle(color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)) {
                append(log.message)
            }
        },
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)
    )
}
