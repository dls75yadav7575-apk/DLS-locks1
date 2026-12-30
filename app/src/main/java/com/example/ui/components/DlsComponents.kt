package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DlsAmber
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
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun DlsBrandWordmark(
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(DlsNeonGreenContainer)
                .border(1.dp, DlsNeonGreenBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = stringResource(R.string.brand_lock),
                tint = DlsNeonGreen,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "DLS ",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = DlsTextPrimary
                )
                Text(
                    text = "LOCK",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = DlsNeonGreen
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = DlsNavySurfaceHighest,
                    border = BorderStroke(1.dp, DlsNavyBorder)
                ) {
                    Text(
                        text = stringResource(R.string.brand_tools),
                        style = MaterialTheme.typography.labelSmall,
                        color = DlsNeonGreen,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DlsTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DlsStatusPill(
    label: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = containerColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DlsAppIcon(
    iconBitmap: ImageBitmap?,
    contentDescription: String,
    size: Dp = 44.dp,
    isLocked: Boolean = false
) {
    Box(modifier = Modifier.size(size)) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DlsNavySurfaceHigh)
                    .border(
                        width = if (isLocked) 1.5.dp else 1.dp,
                        color = if (isLocked) DlsNeonGreenBorder else DlsNavyBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DlsNavySurfaceHigh)
                    .border(1.dp, DlsNavyBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = contentDescription,
                    tint = DlsTextSecondary,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
        if (isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(DlsNeonGreen)
                    .border(1.5.dp, DlsNavySurface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = DlsOnNeon,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@Composable
fun DlsNeonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = if (testTag != null) modifier.testTag(testTag) else modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = DlsOnNeon,
            checkedTrackColor = DlsNeonGreen,
            checkedBorderColor = DlsNeonGreen,
            uncheckedThumbColor = DlsTextSecondary,
            uncheckedTrackColor = DlsNavySurfaceHighest,
            uncheckedBorderColor = DlsNavyBorder
        )
    )
}

@Composable
fun AccessibilityDisclosureDialog(
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DlsNavySurfaceHigh,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(DlsNeonGreenContainer)
                    .border(1.dp, DlsNeonGreenBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PrivacyTip,
                    contentDescription = null,
                    tint = DlsNeonGreen,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.disclosure_title),
                style = MaterialTheme.typography.titleLarge,
                color = DlsTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.disclosure_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DlsTextSecondary
                )
                DisclosureBullet(stringResource(R.string.disclosure_point_1))
                DisclosureBullet(stringResource(R.string.disclosure_point_2))
                DisclosureBullet(stringResource(R.string.disclosure_point_3))
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DlsNeonGreen,
                    contentColor = DlsOnNeon
                ),
                modifier = Modifier.testTag("disclosure_accept_button")
            ) {
                Text(stringResource(R.string.disclosure_accept))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("disclosure_cancel_button")
            ) {
                Text(stringResource(R.string.disclosure_cancel), color = DlsTextSecondary)
            }
        }
    )
}

@Composable
private fun DisclosureBullet(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = DlsNeonGreen,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = DlsTextPrimary
        )
    }
}

@Composable
fun PasswordConfirmDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    isDestructive: Boolean = false,
    errorMessage: String? = null,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DlsNavySurfaceHigh,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = DlsTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DlsTextSecondary
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.lock_password_label)) },
                    singleLine = true,
                    isError = errorMessage != null,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (visible) "Hide password" else "Show password",
                                tint = DlsTextSecondary
                            )
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DlsNeonGreen,
                        unfocusedBorderColor = DlsNavyBorder,
                        focusedLabelColor = DlsNeonGreen,
                        cursorColor = DlsNeonGreen,
                        errorBorderColor = DlsRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_dialog_password_input")
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = DlsRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(password) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) DlsRed else DlsNeonGreen,
                    contentColor = if (isDestructive) DlsTextPrimary else DlsOnNeon
                ),
                modifier = Modifier.testTag("confirm_dialog_submit_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, DlsNavyBorder)
            ) {
                Text("Cancel", color = DlsTextSecondary)
            }
        }
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = DlsTextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DlsTextSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun DefaultPasswordWarningBanner(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = DlsAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.default_password_notice),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = DlsAmber,
                modifier = Modifier.weight(1f)
            )
            if (onClick != null) {
                Text(
                    text = "CHANGE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = DlsAmber
                )
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .testTag("default_password_banner"),
            shape = RoundedCornerShape(14.dp),
            color = DlsAmber.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, DlsAmber.copy(alpha = 0.45f)),
            content = content
        )
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("default_password_banner"),
            shape = RoundedCornerShape(14.dp),
            color = DlsAmber.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, DlsAmber.copy(alpha = 0.4f)),
            content = content
        )
    }
}
