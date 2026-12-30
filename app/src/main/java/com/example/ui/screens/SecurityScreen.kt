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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SecurityEvent
import com.example.data.model.SecurityEventType
import com.example.data.security.PasswordHasher
import com.example.ui.DashboardUiState
import com.example.ui.components.DefaultPasswordWarningBanner
import com.example.ui.components.DlsBrandWordmark
import com.example.ui.components.DlsNeonSwitch
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DlsAmber
import com.example.ui.theme.DlsCyan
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecurityScreen(
    uiState: DashboardUiState,
    onChangePassword: suspend (current: String, new: String, confirm: String) -> Result<String>,
    onToggleRelockOnExit: (Boolean) -> Unit,
    onToggleRelockOnScreenOff: (Boolean) -> Unit,
    onToggleVibrateOnError: (Boolean) -> Unit,
    onToggleProtectSelf: (Boolean) -> Unit,
    onClearActivityLog: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val scope = rememberCoroutineScope()

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isStatusError by remember { mutableStateOf(false) }
    var isUpdating by remember { mutableStateOf(false) }

    val strength = remember(newPassword) { PasswordHasher.evaluateStrength(newPassword) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("security_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DlsBrandWordmark(subtitle = stringResource(R.string.security_header))
        }

        // Security counters summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecurityStatCard(
                    label = "BLOCKED",
                    value = prefs.totalBlockedAttempts.toString(),
                    color = DlsAmber,
                    modifier = Modifier.weight(1f)
                )
                SecurityStatCard(
                    label = "UNLOCKS",
                    value = prefs.totalSuccessfulUnlocks.toString(),
                    color = DlsNeonGreen,
                    modifier = Modifier.weight(1f)
                )
                SecurityStatCard(
                    label = "HASH",
                    value = "PBKDF2",
                    color = DlsCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (prefs.isUsingDefaultPassword) {
            item { DefaultPasswordWarningBanner() }
        }

        // Change Password Card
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
                        title = stringResource(R.string.change_password_title),
                        subtitle = if (prefs.isUsingDefaultPassword) {
                            "Currently using default DLS TOOLS password"
                        } else {
                            stringResource(R.string.custom_password_notice)
                        },
                        trailing = {
                            IconButton(
                                onClick = { showPasswords = !showPasswords },
                                modifier = Modifier.testTag("toggle_password_fields_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showPasswords) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPasswords) "Hide passwords" else "Show passwords",
                                    tint = DlsTextSecondary
                                )
                            }
                        }
                    )

                    val transformation = if (showPasswords) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    }

                    DlsPasswordField(
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            statusMessage = null
                        },
                        label = stringResource(R.string.current_password_label),
                        visualTransformation = transformation,
                        testTag = "current_password_input"
                    )

                    DlsPasswordField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            statusMessage = null
                        },
                        label = stringResource(R.string.new_password_label),
                        visualTransformation = transformation,
                        testTag = "new_password_input"
                    )

                    // 4-segment password strength indicator
                    if (newPassword.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val barColor = when (strength) {
                                    1 -> DlsRed
                                    2 -> DlsAmber
                                    3 -> DlsCyan
                                    else -> DlsNeonGreen
                                }
                                repeat(4) { index ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (index < strength) barColor else DlsNavySurfaceHighest)
                                    )
                                }
                            }
                            Text(
                                text = when (strength) {
                                    1 -> "Strength: Weak"
                                    2 -> "Strength: Fair"
                                    3 -> "Strength: Strong"
                                    else -> "Strength: Fortified"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = DlsTextSecondary
                            )
                        }
                    }

                    DlsPasswordField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            statusMessage = null
                        },
                        label = stringResource(R.string.confirm_password_label),
                        visualTransformation = transformation,
                        testTag = "confirm_password_input"
                    )

                    if (statusMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isStatusError) DlsRed.copy(alpha = 0.14f) else DlsNeonGreenContainer,
                            border = BorderStroke(
                                1.dp,
                                if (isStatusError) DlsRed.copy(alpha = 0.5f) else DlsNeonGreenBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isStatusError) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isStatusError) DlsRed else DlsNeonGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = statusMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isStatusError) DlsRed else DlsNeonGreen
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            isUpdating = true
                            scope.launch {
                                val result = onChangePassword(currentPassword, newPassword, confirmPassword)
                                isUpdating = false
                                result.onSuccess { msg ->
                                    statusMessage = msg
                                    isStatusError = false
                                    currentPassword = ""
                                    newPassword = ""
                                    confirmPassword = ""
                                }.onFailure { err ->
                                    statusMessage = err.message ?: "Unable to update password."
                                    isStatusError = true
                                }
                            }
                        },
                        enabled = !isUpdating,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DlsNeonGreen,
                            contentColor = DlsOnNeon
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_password_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Password,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isUpdating) "Hashing & Saving..." else stringResource(R.string.save_password_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Protection Behavior Toggles
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DlsNavySurface,
                border = BorderStroke(1.dp, DlsNavyBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SectionHeader(
                        title = "Lock Behavior",
                        subtitle = "Choose when unlocked sessions expire"
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    BehaviorToggleRow(
                        icon = Icons.Rounded.Lock,
                        title = "Re-lock on app exit",
                        subtitle = "Immediately lock an app again once you leave it",
                        checked = prefs.relockOnExit,
                        onCheckedChange = onToggleRelockOnExit,
                        testTag = "toggle_relock_exit"
                    )
                    HorizontalDivider(color = DlsNavyBorder, modifier = Modifier.padding(vertical = 8.dp))
                    BehaviorToggleRow(
                        icon = Icons.Rounded.Shield,
                        title = "Re-lock on screen off",
                        subtitle = "Clear all unlocked sessions when the display sleeps",
                        checked = prefs.relockOnScreenOff,
                        onCheckedChange = onToggleRelockOnScreenOff,
                        testTag = "toggle_relock_screen_off"
                    )
                    HorizontalDivider(color = DlsNavyBorder, modifier = Modifier.padding(vertical = 8.dp))
                    BehaviorToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Haptic feedback on error",
                        subtitle = "Vibrate gently when an incorrect password is entered",
                        checked = prefs.vibrateOnError,
                        onCheckedChange = onToggleVibrateOnError,
                        testTag = "toggle_vibrate_error"
                    )
                    HorizontalDivider(color = DlsNavyBorder, modifier = Modifier.padding(vertical = 8.dp))
                    BehaviorToggleRow(
                        icon = Icons.Rounded.Key,
                        title = "Lock DLS Lock on open",
                        subtitle = "Require your password before entering this dashboard",
                        checked = prefs.protectSelfOnOpen,
                        onCheckedChange = onToggleProtectSelf,
                        testTag = "toggle_protect_self"
                    )
                }
            }
        }

        // Local Security Activity Log Header
        item {
            SectionHeader(
                title = "Recent Activity",
                subtitle = "Stored locally on this device only",
                trailing = {
                    if (prefs.securityEvents.isNotEmpty()) {
                        TextButton(
                            onClick = onClearActivityLog,
                            modifier = Modifier.testTag("clear_log_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = DlsTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.clear_activity_log),
                                style = MaterialTheme.typography.labelSmall,
                                color = DlsTextSecondary
                            )
                        }
                    }
                }
            )
        }

        if (prefs.securityEvents.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DlsNavySurface,
                    border = BorderStroke(1.dp, DlsNavyBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No security events recorded yet. Lock toggles, unlocks, and password changes will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DlsTextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(
                items = prefs.securityEvents.take(15),
                key = { it.id }
            ) { event ->
                SecurityEventRow(
                    event = event,
                    onClick = { onNotify("${event.title}: ${event.detail}") }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SecurityStatCard(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DlsNavySurface,
        border = BorderStroke(1.dp, DlsNavyBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = DlsTextTertiary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DlsPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visualTransformation: VisualTransformation,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = visualTransformation,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = JetBrainsMonoFamily,
            color = DlsTextPrimary
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DlsNeonGreen,
            unfocusedBorderColor = DlsNavyBorder,
            focusedLabelColor = DlsNeonGreen,
            unfocusedLabelColor = DlsTextSecondary,
            focusedContainerColor = DlsNavySurfaceHigh,
            unfocusedContainerColor = DlsNavySurfaceHigh,
            cursorColor = DlsNeonGreen
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun BehaviorToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(DlsNavySurfaceHigh)
                .border(1.dp, DlsNavyBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) DlsNeonGreen else DlsTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = DlsTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DlsTextSecondary
            )
        }
        DlsNeonSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            testTag = testTag
        )
    }
}

@Composable
private fun SecurityEventRow(
    event: SecurityEvent,
    onClick: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val (icon, tint) = when (event.type) {
        SecurityEventType.LOCKED_APP_BLOCKED -> Icons.Rounded.Block to DlsAmber
        SecurityEventType.WRONG_PASSWORD -> Icons.Rounded.WarningAmber to DlsRed
        SecurityEventType.APP_UNLOCKED -> Icons.Rounded.LockOpen to DlsNeonGreen
        SecurityEventType.PASSWORD_CHANGED -> Icons.Rounded.Key to DlsCyan
        SecurityEventType.PROTECTION_TOGGLED -> Icons.Rounded.Shield to DlsNeonGreen
        SecurityEventType.APP_LOCK_CHANGED -> Icons.Rounded.Lock to DlsNeonGreen
        SecurityEventType.SERVICE_ENABLED -> Icons.Rounded.CheckCircle to DlsNeonGreen
        SecurityEventType.PREFERENCES_RESET -> Icons.Rounded.DeleteOutline to DlsAmber
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("security_event_${event.id}"),
        shape = RoundedCornerShape(14.dp),
        color = DlsNavySurface,
        border = BorderStroke(1.dp, DlsNavyBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = DlsTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = DlsTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = formatter.format(Date(event.timestampMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = DlsTextTertiary
            )
        }
    }
}
