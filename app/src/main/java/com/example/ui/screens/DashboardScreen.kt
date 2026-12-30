package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppFilter
import com.example.data.model.AppsLoadState
import com.example.data.model.InstalledAppItem
import com.example.ui.DashboardUiState
import com.example.ui.components.DefaultPasswordWarningBanner
import com.example.ui.components.DlsAppIcon
import com.example.ui.components.DlsBrandWordmark
import com.example.ui.components.DlsNeonSwitch
import com.example.ui.components.DlsStatusPill
import com.example.ui.theme.DlsAmber
import com.example.ui.theme.DlsAmberContainer
import com.example.ui.theme.DlsNavyBackground
import com.example.ui.theme.DlsNavyBorder
import com.example.ui.theme.DlsNavySurface
import com.example.ui.theme.DlsNavySurfaceHigh
import com.example.ui.theme.DlsNavySurfaceHighest
import com.example.ui.theme.DlsNeonGreen
import com.example.ui.theme.DlsNeonGreenBorder
import com.example.ui.theme.DlsNeonGreenContainer
import com.example.ui.theme.DlsOnNeon
import com.example.ui.theme.DlsRed
import com.example.ui.theme.DlsTextPrimary
import com.example.ui.theme.DlsTextSecondary
import com.example.ui.theme.DlsTextTertiary
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onToggleAppLock: (InstalledAppItem, Boolean) -> Unit,
    onToggleMasterProtection: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onGoToSecurity: () -> Unit,
    onOpenApp: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onLockAllVisible: () -> Unit,
    onUnlockAllVisible: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DlsBrandWordmark(
                    subtitle = stringResource(R.string.brand_tagline)
                )
                IconButton(
                    onClick = onRefreshApps,
                    modifier = Modifier.testTag("refresh_apps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh installed apps",
                        tint = DlsTextSecondary
                    )
                }
            }
        }

        // Hero Shield Status Banner
        item {
            ProtectionHeroCard(
                isServiceEnabled = uiState.isAccessibilityEnabled,
                isMasterEnabled = uiState.preferences.isMasterProtectionEnabled,
                lockedCount = uiState.lockedCount,
                totalCount = uiState.totalCount,
                onToggleMaster = onToggleMasterProtection,
                onEnableService = onOpenAccessibilitySettings
            )
        }

        // Default password reminder (tappable to open Security tab)
        if (uiState.preferences.isUsingDefaultPassword) {
            item {
                DefaultPasswordWarningBanner(onClick = onGoToSecurity)
            }
        }

        // Live AccessibilityService Permission Callout when not granted
        item {
            AnimatedVisibility(visible = !uiState.isAccessibilityEnabled) {
                AccessibilityPermissionCard(onEnableClick = onOpenAccessibilitySettings)
            }
        }

        // Tactical 3-Column Interactive Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = stringResource(R.string.stat_total),
                    value = uiState.totalCount.toString(),
                    accentColor = DlsTextPrimary,
                    isSelected = uiState.selectedFilter == AppFilter.ALL,
                    onClick = { onFilterChange(AppFilter.ALL) },
                    testTag = "metric_total_card",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = stringResource(R.string.stat_locked),
                    value = uiState.lockedCount.toString(),
                    accentColor = DlsNeonGreen,
                    isSelected = uiState.selectedFilter == AppFilter.LOCKED,
                    highlightBorder = uiState.lockedCount > 0,
                    onClick = { onFilterChange(AppFilter.LOCKED) },
                    testTag = "metric_locked_card",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = stringResource(R.string.stat_open),
                    value = uiState.openCount.toString(),
                    accentColor = DlsTextSecondary,
                    isSelected = uiState.selectedFilter == AppFilter.OPEN,
                    onClick = { onFilterChange(AppFilter.OPEN) },
                    testTag = "metric_open_card",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Search Field
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_apps_hint),
                        color = DlsTextTertiary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (uiState.searchQuery.isNotEmpty()) DlsNeonGreen else DlsTextSecondary
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = DlsTextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DlsNeonGreen,
                    unfocusedBorderColor = DlsNavyBorder,
                    focusedContainerColor = DlsNavySurface,
                    unfocusedContainerColor = DlsNavySurface,
                    cursorColor = DlsNeonGreen,
                    focusedTextColor = DlsTextPrimary,
                    unfocusedTextColor = DlsTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_apps_input")
            )
        }

        // Filter Chips + Bulk Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChipItem(
                        label = "${stringResource(R.string.filter_all)} (${uiState.totalCount})",
                        selected = uiState.selectedFilter == AppFilter.ALL,
                        onClick = { onFilterChange(AppFilter.ALL) },
                        testTag = "filter_all_chip"
                    )
                    FilterChipItem(
                        label = "${stringResource(R.string.filter_locked)} (${uiState.lockedCount})",
                        selected = uiState.selectedFilter == AppFilter.LOCKED,
                        onClick = { onFilterChange(AppFilter.LOCKED) },
                        testTag = "filter_locked_chip"
                    )
                    FilterChipItem(
                        label = "${stringResource(R.string.filter_open)} (${uiState.openCount})",
                        selected = uiState.selectedFilter == AppFilter.OPEN,
                        onClick = { onFilterChange(AppFilter.OPEN) },
                        testTag = "filter_open_chip"
                    )
                }

                if (uiState.filteredApps.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${uiState.filteredApps.size} installed apps",
                            style = MaterialTheme.typography.labelSmall,
                            color = DlsTextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = onLockAllVisible,
                                enabled = uiState.hasUnlockedVisible,
                                modifier = Modifier.testTag("lock_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (uiState.hasUnlockedVisible) DlsNeonGreen else DlsTextTertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_lock_all),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (uiState.hasUnlockedVisible) DlsNeonGreen else DlsTextTertiary
                                )
                            }
                            TextButton(
                                onClick = onUnlockAllVisible,
                                enabled = uiState.hasLockedVisible,
                                modifier = Modifier.testTag("unlock_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = if (uiState.hasLockedVisible) DlsTextPrimary else DlsTextTertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_unlock_all),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (uiState.hasLockedVisible) DlsTextPrimary else DlsTextTertiary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Real Installed Apps List
        when (uiState.appsState) {
            is AppsLoadState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = DlsNeonGreen)
                            Text(
                                text = "Scanning installed apps via PackageManager...",
                                style = MaterialTheme.typography.bodySmall,
                                color = DlsTextSecondary
                            )
                        }
                    }
                }
            }

            is AppsLoadState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DlsNavySurface,
                        border = BorderStroke(1.dp, DlsRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = DlsRed,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = uiState.appsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DlsTextPrimary
                            )
                            OutlinedButton(
                                onClick = onRefreshApps,
                                border = BorderStroke(1.dp, DlsNeonGreen)
                            ) {
                                Text("Retry Scan", color = DlsNeonGreen)
                            }
                        }
                    }
                }
            }

            is AppsLoadState.Success -> {
                if (uiState.filteredApps.isEmpty()) {
                    item {
                        EmptyAppsCard(
                            isLockedFilter = uiState.selectedFilter == AppFilter.LOCKED &&
                                uiState.searchQuery.isBlank()
                        )
                    }
                } else {
                    items(
                        items = uiState.filteredApps,
                        key = { it.packageName }
                    ) { app ->
                        val isLocked = uiState.preferences.lockedPackages.contains(app.packageName)
                        InstalledAppLockRow(
                            app = app,
                            isLocked = isLocked,
                            onToggle = { locked -> onToggleAppLock(app, locked) },
                            onLongPress = { onOpenApp(app.packageName) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ProtectionHeroCard(
    isServiceEnabled: Boolean,
    isMasterEnabled: Boolean,
    lockedCount: Int,
    totalCount: Int,
    onToggleMaster: (Boolean) -> Unit,
    onEnableService: () -> Unit
) {
    val (pillLabel, pillColor, pillBg) = when {
        !isServiceEnabled -> Triple(
            stringResource(R.string.status_permission_needed),
            DlsAmber,
            DlsAmberContainer
        )
        !isMasterEnabled -> Triple(
            stringResource(R.string.status_paused),
            DlsTextSecondary,
            DlsNavySurfaceHighest
        )
        else -> Triple(
            stringResource(R.string.status_active),
            DlsNeonGreen,
            DlsNeonGreenContainer
        )
    }

    val borderColor = when {
        isServiceEnabled && isMasterEnabled -> DlsNeonGreenBorder
        !isServiceEnabled -> DlsAmber.copy(alpha = 0.45f)
        else -> DlsNavyBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("protection_hero_card"),
        shape = RoundedCornerShape(22.dp),
        color = DlsNavySurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_shield_banner_1797743524969),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(22.dp))
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                DlsNavyBackground.copy(alpha = 0.94f),
                                DlsNavyBackground.copy(alpha = 0.78f),
                                DlsNavyBackground.copy(alpha = 0.35f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DlsStatusPill(
                        label = pillLabel,
                        color = pillColor,
                        containerColor = pillBg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                if (!isServiceEnabled) onEnableService() else onToggleMaster(!isMasterEnabled)
                            }
                    )
                    DlsNeonSwitch(
                        checked = isMasterEnabled,
                        onCheckedChange = onToggleMaster,
                        testTag = "master_protection_switch"
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (!isServiceEnabled) onEnableService() else onToggleMaster(!isMasterEnabled)
                        },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isServiceEnabled && isMasterEnabled) {
                            "$lockedCount of $totalCount apps guarded"
                        } else if (!isServiceEnabled) {
                            "Enable real-time protection"
                        } else {
                            "Shield monitoring paused"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = DlsTextPrimary
                    )
                    Text(
                        text = if (isServiceEnabled && isMasterEnabled) {
                            "AccessibilityService is guarding locked launches on-device."
                        } else if (!isServiceEnabled) {
                            "Grant Accessibility permission to enforce app locks across Android."
                        } else {
                            "Turn the master switch back ON to enforce locks again."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DlsTextSecondary
                    )
                }

                if (!isServiceEnabled) {
                    Button(
                        onClick = onEnableService,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DlsNeonGreen,
                            contentColor = DlsOnNeon
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_enable_service_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_enable_service),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessibilityPermissionCard(
    onEnableClick: () -> Unit
) {
    Surface(
        onClick = onEnableClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accessibility_warning_card"),
        shape = RoundedCornerShape(16.dp),
        color = DlsNavySurfaceHigh,
        border = BorderStroke(1.dp, DlsAmber.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(DlsAmberContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = DlsAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Accessibility Service Off",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = DlsTextPrimary
                )
                Text(
                    text = "Required for real-time app protection. Tap to open Android Accessibility Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DlsTextSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open Android Accessibility Settings",
                tint = DlsAmber,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accentColor: Color,
    isSelected: Boolean = false,
    highlightBorder: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val activeBorder = when {
        isSelected -> DlsNeonGreen
        highlightBorder -> DlsNeonGreenBorder
        else -> DlsNavyBorder
    }

    Surface(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) DlsNavySurfaceHigh else DlsNavySurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = activeBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) DlsNeonGreen else DlsTextTertiary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor
            )
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = DlsNavySurface,
            labelColor = DlsTextSecondary,
            selectedContainerColor = DlsNeonGreenContainer,
            selectedLabelColor = DlsNeonGreen
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = DlsNavyBorder,
            selectedBorderColor = DlsNeonGreenBorder
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InstalledAppLockRow(
    app: InstalledAppItem,
    isLocked: Boolean,
    onToggle: (Boolean) -> Unit,
    onLongPress: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = { onToggle(!isLocked) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                },
                onClickLabel = if (isLocked) "Unlock ${app.label}" else "Lock ${app.label}",
                onLongClickLabel = "Launch ${app.label}"
            )
            .testTag("app_row_${app.packageName}"),
        shape = shape,
        color = if (isLocked) DlsNavySurfaceHigh else DlsNavySurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLocked) DlsNeonGreenBorder.copy(alpha = 0.85f) else DlsNavyBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DlsAppIcon(
                iconBitmap = app.iconBitmap,
                contentDescription = "${app.label} icon",
                size = 46.dp,
                isLocked = isLocked
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = DlsTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isSystemApp) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(DlsNavySurfaceHighest)
                                .border(1.dp, DlsNavyBorder, RoundedCornerShape(5.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "SYS",
                                style = MaterialTheme.typography.labelSmall,
                                color = DlsTextTertiary
                            )
                        }
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = DlsTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "v${app.versionName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DlsTextTertiary
                    )
                    Text(
                        text = if (isLocked) "• LOCKED" else "• OPEN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isLocked) DlsNeonGreen else DlsTextTertiary
                    )
                }
            }

            DlsNeonSwitch(
                checked = isLocked,
                onCheckedChange = onToggle,
                testTag = "lock_switch_${app.packageName}"
            )
        }
    }
}

@Composable
private fun EmptyAppsCard(isLockedFilter: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = DlsNavySurface,
        border = BorderStroke(1.dp, DlsNavyBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(DlsNavySurfaceHigh)
                    .border(1.dp, DlsNavyBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLockedFilter) Icons.Rounded.LockOpen else Icons.Rounded.Search,
                    contentDescription = null,
                    tint = DlsNeonGreen,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(
                    if (isLockedFilter) R.string.empty_locked_title else R.string.empty_apps_title
                ),
                style = MaterialTheme.typography.titleMedium,
                color = DlsTextPrimary
            )
            Text(
                text = stringResource(
                    if (isLockedFilter) R.string.empty_locked_subtitle else R.string.empty_apps_subtitle
                ),
                style = MaterialTheme.typography.bodySmall,
                color = DlsTextSecondary
            )
        }
    }
}
