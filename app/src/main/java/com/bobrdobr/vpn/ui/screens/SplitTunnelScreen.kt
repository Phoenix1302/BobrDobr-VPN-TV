package com.bobrdobr.vpn.ui.screens

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bobrdobr.vpn.split.AppInfo
import com.bobrdobr.vpn.split.SplitTunnelManager
import com.bobrdobr.vpn.split.SplitTunnelMode
import com.bobrdobr.vpn.ui.theme.BackgroundCard
import com.bobrdobr.vpn.ui.theme.BackgroundCardActive
import com.bobrdobr.vpn.ui.theme.BackgroundMain
import com.bobrdobr.vpn.ui.theme.CardBorder
import com.bobrdobr.vpn.ui.theme.NeonAmber
import com.bobrdobr.vpn.ui.theme.NeonCyan
import com.bobrdobr.vpn.ui.theme.NeonEmerald
import com.bobrdobr.vpn.ui.theme.TextMuted
import com.bobrdobr.vpn.ui.theme.TextPrimary
import com.bobrdobr.vpn.ui.theme.TextSecondary
import com.bobrdobr.vpn.ui.tv.tvButtonFocus
import com.bobrdobr.vpn.ui.tv.tvFocusable
import com.bobrdobr.vpn.ui.tv.tvOutlinedBorder
import com.bobrdobr.vpn.ui.viewmodel.MainViewModel

/**
 * SplitTunnelScreen (Android TV edition):
 * Prioritizes Leanback TV apps in a 2-column D-pad grid with clear focus indicators.
 */
@Composable
fun SplitTunnelScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MainViewModel? = null
) {
    val context = LocalContext.current
    val splitManager = remember { SplitTunnelManager.getInstance(context) }

    val isEnabled by splitManager.isEnabled.collectAsStateWithLifecycle()
    val mode by splitManager.mode.collectAsStateWithLifecycle()
    val selectedApps by splitManager.selectedApps.collectAsStateWithLifecycle()

    val initialEnabled = remember { isEnabled }
    val initialMode = remember { mode }
    val initialApps = remember { selectedApps }

    DisposableEffect(Unit) {
        onDispose {
            if (viewModel?.isTunnelActive() == true) {
                val changed = splitManager.isEnabled.value != initialEnabled ||
                    splitManager.mode.value != initialMode ||
                    splitManager.selectedApps.value != initialApps
                if (changed) {
                    viewModel.restartTunnelIfActive(context)
                }
            }
        }
    }

    var rawApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    // 0 = ТВ-приложения, 1 = Все, 2 = Системные
    var selectedFilterTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        isLoading = true
        rawApps = splitManager.loadInstalledApps()
        if (rawApps.none { it.isTvApp }) {
            selectedFilterTab = 1
        }
        isLoading = false
    }

    val filteredApps = remember(rawApps, searchQuery, selectedFilterTab, selectedApps) {
        rawApps.filter { app ->
            val matchesSearch = searchQuery.isBlank() ||
                app.name.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            val matchesTab = when (selectedFilterTab) {
                0 -> app.isTvApp || selectedApps.contains(app.packageName)
                2 -> app.isSystem
                else -> true
            }
            matchesSearch && matchesTab
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundMain)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Раздельное туннелирование", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("Выберите приложения для работы через VPN или напрямую", color = NeonCyan, fontSize = 12.5.sp)
                }
            }

            // Master Switch Pill
            Row(
                modifier = Modifier
                    .tvFocusable(
                        focusColor = NeonEmerald,
                        shape = RoundedCornerShape(12.dp),
                        cornerRadius = 12.dp,
                        focusedScale = 1.03f,
                        onClick = {
                            splitManager.setEnabled(!isEnabled)
                            if (viewModel?.isTunnelActive() == true) {
                                viewModel.restartTunnelIfActive(context)
                            }
                        }
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(BackgroundCard)
                    .border(1.dp, if (isEnabled) NeonEmerald.copy(alpha = 0.6f) else CardBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnabled) "Активно" else "Выключено",
                    color = if (isEnabled) NeonEmerald else TextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = isEnabled,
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

        Spacer(modifier = Modifier.height(12.dp))

        // Controls Row: Mode + Filter + Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEnabled) {
                ModeChip(
                    title = "Whitelist",
                    subtitle = "Только выбранные",
                    isSelected = mode == SplitTunnelMode.WHITELIST,
                    activeColor = NeonEmerald,
                    onClick = {
                        splitManager.setMode(SplitTunnelMode.WHITELIST)
                        if (viewModel?.isTunnelActive() == true) viewModel.restartTunnelIfActive(context)
                    }
                )
                ModeChip(
                    title = "Blacklist",
                    subtitle = "Кроме выбранных",
                    isSelected = mode == SplitTunnelMode.BLACKLIST,
                    activeColor = NeonAmber,
                    onClick = {
                        splitManager.setMode(SplitTunnelMode.BLACKLIST)
                        if (viewModel?.isTunnelActive() == true) viewModel.restartTunnelIfActive(context)
                    }
                )
            }

            // Filter Segmented Bar
            val tvCount = remember(rawApps) { rawApps.count { it.isTvApp } }
            val sysCount = remember(rawApps) { rawApps.count { it.isSystem } }
            Row(
                modifier = Modifier
                    .weight(1.2f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BackgroundCard)
                    .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    0 to "ТВ ($tvCount)",
                    1 to "Все (${rawApps.size})",
                    2 to "Сист. ($sysCount)"
                ).forEach { (idx, label) ->
                    val selected = selectedFilterTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .tvFocusable(
                                focusColor = NeonCyan,
                                shape = RoundedCornerShape(8.dp),
                                cornerRadius = 8.dp,
                                focusedScale = 1.02f,
                                onClick = { selectedFilterTab = idx }
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) NeonCyan.copy(alpha = 0.24f) else Color.Transparent)
                            .then(
                                if (selected) Modifier.border(1.dp, NeonCyan.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (selected) NeonCyan else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск…", color = TextMuted, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = NeonCyan, modifier = Modifier.size(18.dp)) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .tvFocusable(focusColor = NeonCyan, shape = CircleShape, cornerRadius = 14.dp, onClick = { searchQuery = "" }),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, "Очистить", tint = TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BackgroundCard,
                    unfocusedContainerColor = BackgroundCard,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = CardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.weight(0.75f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Выбрано приложений: ${selectedApps.size}",
                color = if (selectedApps.isNotEmpty()) NeonEmerald else TextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { splitManager.selectAll(filteredApps.map { it.packageName }) },
                    shape = RoundedCornerShape(8.dp),
                    border = tvOutlinedBorder(NeonCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp).tvButtonFocus(NeonCyan, RoundedCornerShape(8.dp), 8.dp)
                ) {
                    Text("Выбрать все", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { splitManager.clearAll() },
                    shape = RoundedCornerShape(8.dp),
                    border = tvOutlinedBorder(NeonAmber),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp).tvButtonFocus(NeonAmber, RoundedCornerShape(8.dp), 8.dp)
                ) {
                    Text("Очистить", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(38.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Загрузка приложений ТВ…", color = TextSecondary, fontSize = 14.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isChecked = selectedApps.contains(app.packageName)
                    AppItemRow(
                        app = app,
                        isSelected = isChecked,
                        onToggle = { splitManager.toggleApp(app.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .tvFocusable(
                focusColor = activeColor,
                shape = RoundedCornerShape(10.dp),
                cornerRadius = 10.dp,
                focusedScale = 1.03f,
                onClick = onClick
            )
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) activeColor.copy(alpha = 0.14f) else BackgroundCard)
            .border(1.dp, if (isSelected) activeColor else CardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(title, color = if (isSelected) activeColor else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        Text(subtitle, color = TextSecondary, fontSize = 10.5.sp)
    }
}

@Composable
private fun AppItemRow(
    app: AppInfo,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(
                focusColor = if (isSelected) NeonEmerald else NeonCyan,
                shape = RoundedCornerShape(12.dp),
                cornerRadius = 12.dp,
                focusedScale = 1.02f,
                onClick = onToggle
            )
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) BackgroundCardActive else BackgroundCard)
            .border(
                1.dp,
                if (isSelected) NeonEmerald.copy(alpha = 0.5f) else CardBorder.copy(alpha = 0.5f),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconImage(drawable = app.icon, modifier = Modifier.size(38.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    app.name,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (app.isTvApp) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "TV",
                        color = NeonCyan,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeonCyan.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                } else if (app.isSystem) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "SYS",
                        color = TextMuted,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(CardBorder)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                app.packageName,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Checkbox(
            checked = isSelected,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = NeonEmerald,
                uncheckedColor = TextMuted,
                checkmarkColor = BackgroundMain
            )
        )
    }
}

@Composable
private fun AppIconImage(drawable: Drawable?, modifier: Modifier = Modifier) {
    val bitmap = remember(drawable) {
        if (drawable == null) null
        else try {
            if (drawable is BitmapDrawable) {
                drawable.bitmap.asImageBitmap()
            } else {
                val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.coerceIn(48, 192) else 96
                val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.coerceIn(48, 192) else 96
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bmp)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bmp.asImageBitmap()
            }
        } catch (_: Exception) {
            null
        }
    }

    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier.clip(RoundedCornerShape(8.dp)))
    } else {
        Box(
            modifier = modifier.clip(CircleShape).background(BackgroundCardActive),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Apps, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
        }
    }
}
