package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.DashboardUiState
import com.example.ui.components.DlsBrandWordmark
import com.example.ui.components.DlsNeonSwitch
import com.example.ui.components.DlsStatusPill
import com.example.ui.components.PasswordConfirmDialog
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DlsAmber
import com.example.ui.theme.DlsAmberContainer
import com.example.ui.theme.DlsNavyBorder
import com.example.ui.theme.DlsNavySurface
import com.example.ui.theme.DlsNavySurfaceHigh
import com.example.ui.theme.DlsNeonGreen
import com.example.ui.theme.DlsNeonGreenBorder
import com.example.ui.theme.DlsNeonGreenContainer
import com.example.ui.theme.DlsOnNeon
import com.example.ui.theme.DlsRed
import com.example.ui.theme.DlsTextPrimary
import com.example.ui.theme.DlsTextSecondary
import com.example.ui.theme.DlsTextTertiary
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    uiState: DashboardUiState,
    onOpenAccessibilitySettings: () -> Unit,
    onShowDisclosure: () -> Unit,
    onPreviewLockScreen: () -> Unit,
    onToggleShowSystemApps: (Boolean) -> Unit,
    onVerifyPassword: suspend (String) -> Boolean,
    onResetPreferences: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var showResetDialog by remember { mutableStateOf(false) }
    var resetError by remember { mutableStateOf<String?>(null) }

    if (showResetDialog) {
        PasswordConfirmDialog(
            title = "Reset Local Preferences?",
            subtitle = "This clears your locked app list, activity log, and restores the default password (DLS TOOLS). Enter your current password to confirm.",
            confirmLabel = "Reset Data",
            isDestructive = true,
            errorMessage = resetError,
            onConfirm = { candidate ->
                scope.launch {
                    if (onVerifyPassword(candidate)) {
                        showResetDialog = false
                        resetError = null
                        onResetPreferences()
                    } else {
                        resetError = "Incorrect password."
                    }
                }
            },
            onDismiss = {
                showResetDialog = false
                resetError = null
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DlsBrandWordmark(subtitle = stringResource(R.string.settings_header))
        }

        // Accessibility Service Diagnostics Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_accessibility_card"),
                shape = RoundedCornerShape(20.dp),
                color = DlsNavySurface,
                border = BorderStroke(
                    1.dp,
                    if (uiState.isAccessibilityEnabled) DlsNeonGreenBorder else DlsAmber.copy(alpha = 0.45f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenAccessibilitySettings)
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = "Accessibility Service",
                            subtitle = "Core Android app-lock engine",
                            modifier = Modifier.weight(1f)
                        )
                        DlsStatusPill(
                            label = if (uiState.isAccessibilityEnabled) "ENABLED" else "OFF",
                            color = if (uiState.isAccessibilityEnabled) DlsNeonGreen else DlsAmber,
                            containerColor = if (uiState.isAccessibilityEnabled) DlsNeonGreenContainer else DlsAmberContainer
                        )
                    }

                    DiagnosticRow(
                        label = "OS Setting",
                        value = if (uiState.isAccessibilityEnabled) "Granted" else "Not granted",
                        positive = uiState.isAccessibilityEnabled
                    )
                    DiagnosticRow(
                        label = "Service Binding",
                        value = if (uiState.isServiceConnectedLive) "Connected" else "Waiting for OS",
                        positive = uiState.isServiceConnectedLive
                    )
                    DiagnosticRow(
                        label = "Window Content Access",
                        value = "Disabled (Least Privilege)",
                        positive = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenAccessibilitySettings,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DlsNeonGreen,
                                contentColor = DlsOnNeon
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_accessibility_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessibilityNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_open_settings),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onPreviewLockScreen,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DlsNeonGreenBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("preview_lock_screen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = DlsNeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.preview_lock_screen),
                            color = DlsNeonGreen,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = onShowDisclosure,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("view_disclosure_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = DlsTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "View Accessibility Permission Disclosure",
                            style = MaterialTheme.typography.bodySmall,
                            color = DlsTextSecondary
                        )
                    }
                }
            }
        }

        // Display Preferences Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_system_apps_card"),
                shape = RoundedCornerShape(20.dp),
                color = DlsNavySurface,
                border = BorderStroke(1.dp, DlsNavyBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onToggleShowSystemApps(!uiState.preferences.showSystemApps) }
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DlsNavySurfaceHigh)
                            .border(1.dp, DlsNavyBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = DlsNeonGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show system apps",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = DlsTextPrimary
                        )
                        Text(
                            text = "Include launcher-visible OS tools in Dashboard",
                            style = MaterialTheme.typography.bodySmall,
                            color = DlsTextSecondary
                        )
                    }
                    DlsNeonSwitch(
                        checked = uiState.preferences.showSystemApps,
                        onCheckedChange = onToggleShowSystemApps,
                        testTag = "toggle_show_system_apps"
                    )
                }
            }
        }

        // On-Device Privacy Guarantee Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DlsNavySurface,
                border = BorderStroke(1.dp, DlsNavyBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = stringResource(R.string.privacy_guarantee_title),
                        subtitle = "Designed for local, transparent security"
                    )
                    PrivacyRow(
                        icon = Icons.Rounded.CloudOff,
                        title = "Zero Internet Access",
                        body = "DLS Lock does not declare android.permission.INTERNET. Nothing ever leaves your phone."
                    )
                    HorizontalDivider(color = DlsNavyBorder)
                    PrivacyRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "No Content Inspection",
                        body = "AccessibilityService sets canRetrieveWindowContent=\"false\" and only checks foreground package names."
                    )
                    HorizontalDivider(color = DlsNavyBorder)
                    PrivacyRow(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "Salted Local Hashing",
                        body = "Your password is stored in Jetpack DataStore exclusively as a random-salted PBKDF2WithHmacSHA256 hash."
                    )
                    HorizontalDivider(color = DlsNavyBorder)
                    PrivacyRow(
                        icon = Icons.Rounded.Shield,
                        title = "Scoped App Discovery",
                        body = "Uses the <queries> launcher intent filter with PackageManager instead of restricted QUERY_ALL_PACKAGES."
                    )
                }
            }
        }

        // About & Reset Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DlsNavySurface,
                border = BorderStroke(1.dp, DlsNavyBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DLS LOCK  •  DLS TOOLS",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = DlsNeonGreen
                            )
                            Text(
                                text = BuildConfig.APPLICATION_ID,
                                style = MaterialTheme.typography.labelSmall,
                                color = DlsTextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DlsNavySurfaceHigh,
                            border = BorderStroke(1.dp, DlsNavyBorder)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DlsTextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = DlsNavyBorder)

                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DlsRed.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_preferences_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = DlsRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.reset_preferences),
                            color = DlsRed,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    positive: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = DlsTextSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (positive) DlsNeonGreen else DlsTextTertiary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = if (positive) DlsNeonGreen else DlsTextSecondary
            )
        }
    }
}

@Composable
private fun PrivacyRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DlsNeonGreen,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = DlsTextPrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = DlsTextSecondary
            )
        }
    }
}
