package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.SyncStatus
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.AppTab
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun formatRupiah(amount: Long, showPlusSign: Boolean = false): String {
    val formatter = NumberFormat.getNumberInstance(Locale("in", "ID"))
    val absFormatted = formatter.format(abs(amount))
    return when {
        amount < 0L -> "-Rp $absFormatted"
        amount > 0L && showPlusSign -> "+Rp $absFormatted"
        amount == 0L && showPlusSign -> "+Rp 0"
        else -> "Rp $absFormatted"
    }
}

fun formatCompactRupiah(amount: Long): String {
    val absAmt = abs(amount)
    val prefix = if (amount < 0) "-Rp " else "Rp "
    return when {
        absAmt >= 1_000_000_000L -> "${prefix}${String.format(Locale("in", "ID"), "%.1fM", absAmt / 1_000_000_000.0)}"
        absAmt >= 1_000_000L -> "${prefix}${String.format(Locale("in", "ID"), "%.1fJt", absAmt / 1_000_000.0)}"
        absAmt >= 1_000L -> "${prefix}${absAmt / 1_000}rb"
        else -> "${prefix}$absAmt"
    }
}

fun formatTimeHHmm(timestamp: Long): String {
    return SimpleDateFormat("HH:mm", Locale.US).format(Date(timestamp))
}

fun formatShortDate(timestamp: Long): String {
    return SimpleDateFormat("dd MMM yyyy", Locale("in", "ID")).format(Date(timestamp))
}

@Composable
fun RoseCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalExtendedColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, ext.cardBorder),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun ArusKasTopBar(
    title: String,
    subtitleChip: String?,
    isOnline: Boolean,
    isSyncing: Boolean,
    isSheetsConfigured: Boolean,
    pendingSyncCount: Int,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSyncSettings: () -> Unit
) {
    val ext = LocalExtendedColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ext.topBarBg,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitleChip != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ext.badgeBg)
                                    .border(0.5.dp, ext.cardBorder, CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = ext.badgeText,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = subtitleChip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.badgeText
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Live Sync & Offline Status Pill
                    val (pillBg, pillText, pillLabel) = when {
                        isSyncing -> Triple(ext.badgeBg, ext.badgeText, "Sync...")
                        !isOnline -> Triple(ext.warningBg, ext.warningText, if (pendingSyncCount > 0) "Offline ($pendingSyncCount)" else "Offline")
                        isSheetsConfigured && pendingSyncCount == 0 -> Triple(ext.positiveBg, ext.positiveText, "Sheet")
                        isSheetsConfigured && pendingSyncCount > 0 -> Triple(ext.warningBg, ext.warningText, "Antre $pendingSyncCount")
                        else -> Triple(ext.badgeBg, ext.badgeText, "Backup")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .testTag("sync_status_button")
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(pillBg)
                            .border(1.dp, ext.cardBorder.copy(alpha = 0.7f), CircleShape)
                            .clickable(onClick = onOpenSyncSettings)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = pillText
                            )
                        } else {
                            Icon(
                                imageVector = when {
                                    !isOnline -> Icons.Filled.CloudOff
                                    isSheetsConfigured && pendingSyncCount == 0 -> Icons.Filled.CloudDone
                                    isSheetsConfigured -> Icons.Filled.CloudSync
                                    else -> Icons.Filled.CloudQueue
                                },
                                contentDescription = stringResource(R.string.cd_sync_settings),
                                tint = pillText,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = pillText,
                            maxLines = 1
                        )
                    }

                    // 1-Tap Dark Mode Toggle for Night Comfort
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .testTag("dark_mode_toggle_button")
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .border(1.dp, ext.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ext.cardBorder.copy(alpha = 0.6f))
            )
        }
    }
}

@Composable
fun ArusKasBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val ext = LocalExtendedColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ext.navBarBg,
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ext.cardBorder.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val icon = tabIcon(tab, isSelected)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .testTag("nav_tab_${tab.name.lowercase()}")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isSelected) ext.navActivePill else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArusKasNavigationRail(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val ext = LocalExtendedColors.current
    NavigationRail(
        containerColor = ext.navBarBg,
        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        AppTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, isSelected),
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = ext.navActivePill,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
            )
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.BERANDA -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    AppTab.AUTO_SPLIT -> if (selected) Icons.Filled.CallSplit else Icons.Outlined.CallSplit
    AppTab.MUTASI -> if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
    AppTab.CICILAN -> if (selected) Icons.Filled.EventRepeat else Icons.Outlined.EventRepeat
}

@Composable
fun SyncBadgeIcon(
    syncStatus: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val (icon, tint, desc) = when (syncStatus) {
        SyncStatus.SYNCED.name -> Triple(Icons.Filled.CloudDone, ext.positiveText, "Tersinkron ke Google Sheets")
        SyncStatus.FAILED.name -> Triple(Icons.Outlined.SyncProblem, MaterialTheme.colorScheme.error, "Gagal sinkron, menunggu coba ulang")
        else -> Triple(Icons.Filled.CloudOff, ext.warningText, "Tersimpan lokal, antre sinkronisasi")
    }
    Icon(
        imageVector = icon,
        contentDescription = desc,
        tint = tint,
        modifier = modifier.size(14.dp)
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    actionTestTag: String,
    onAction: () -> Unit
) {
    val ext = LocalExtendedColors.current
    RoseCard(contentPadding = PaddingValues(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ext.badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .testTag(actionTestTag)
                    .height(48.dp)
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
