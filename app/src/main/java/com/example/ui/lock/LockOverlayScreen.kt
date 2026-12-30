package com.example.ui.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DlsAppIcon
import com.example.ui.components.DlsStatusPill
import com.example.ui.theme.DlsAmber
import com.example.ui.theme.DlsNavyBackground
import com.example.ui.theme.DlsNavyBorder
import com.example.ui.theme.DlsNavySurface
import com.example.ui.theme.DlsNavySurfaceHigh
import com.example.ui.theme.DlsNavyVoid
import com.example.ui.theme.DlsNeonGreen
import com.example.ui.theme.DlsNeonGreenBorder
import com.example.ui.theme.DlsNeonGreenContainer
import com.example.ui.theme.DlsOnNeon
import com.example.ui.theme.DlsRed
import com.example.ui.theme.DlsTextPrimary
import com.example.ui.theme.DlsTextSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun LockOverlayScreen(
    appLabel: String,
    packageName: String,
    appIcon: ImageBitmap?,
    isUsingDefaultPassword: Boolean,
    isPreview: Boolean,
    failedAttempts: Int,
    errorMessage: String?,
    onUnlockSubmit: (String) -> Unit,
    onSecondaryAction: () -> Unit,
    secondaryLabel: String
) {
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(failedAttempts) {
        if (failedAttempts > 0) {
            for (target in listOf(-24f, 24f, -16f, 16f, -8f, 0f)) {
                shakeOffset.animateTo(target, animationSpec = spring(stiffness = 1400f))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DlsNavyVoid,
                        DlsNavyBackground,
                        DlsNavySurface
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top DLS branding pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = DlsNeonGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "DLS LOCK  •  DLS TOOLS",
                    style = MaterialTheme.typography.labelMedium,
                    color = DlsNeonGreen
                )
            }

            if (isPreview) {
                Spacer(modifier = Modifier.height(10.dp))
                DlsStatusPill(
                    label = "PREVIEW MODE",
                    color = DlsAmber,
                    containerColor = DlsAmber.copy(alpha = 0.14f)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Main lock card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                shape = RoundedCornerShape(26.dp),
                color = DlsNavySurface.copy(alpha = 0.96f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (errorMessage != null) DlsRed.copy(alpha = 0.7f) else DlsNeonGreenBorder
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(DlsNeonGreenContainer.copy(alpha = 0.6f))
                                .border(1.dp, DlsNeonGreenBorder, CircleShape)
                        )
                        DlsAppIcon(
                            iconBitmap = appIcon,
                            contentDescription = appLabel,
                            size = 64.dp,
                            isLocked = true
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = DlsTextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = DlsTextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.lock_screen_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DlsTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.lock_password_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = if (errorMessage != null) DlsRed else DlsNeonGreen
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("lock_toggle_visibility")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = DlsTextSecondary
                                )
                            }
                        },
                        singleLine = true,
                        isError = errorMessage != null,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { onUnlockSubmit(password) }
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            color = DlsTextPrimary
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DlsNeonGreen,
                            unfocusedBorderColor = DlsNavyBorder,
                            focusedLabelColor = DlsNeonGreen,
                            unfocusedLabelColor = DlsTextSecondary,
                            cursorColor = DlsNeonGreen,
                            focusedContainerColor = DlsNavySurfaceHigh,
                            unfocusedContainerColor = DlsNavySurfaceHigh,
                            errorBorderColor = DlsRed,
                            errorLabelColor = DlsRed
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lock_password_input")
                    )

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = DlsRed,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (failedAttempts > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.lock_attempts_fmt, failedAttempts),
                            style = MaterialTheme.typography.labelSmall,
                            color = DlsTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { onUnlockSubmit(password) },
                        enabled = password.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DlsNeonGreen,
                            contentColor = DlsOnNeon,
                            disabledContainerColor = DlsNavySurfaceHigh,
                            disabledContentColor = DlsTextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lock_unlock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.lock_unlock_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onSecondaryAction,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, DlsNavyBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lock_secondary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = DlsTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = secondaryLabel,
                            color = DlsTextSecondary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (isUsingDefaultPassword) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DlsNavySurfaceHigh,
                    border = BorderStroke(1.dp, DlsNavyBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = DlsAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Default password: DLS TOOLS",
                            style = MaterialTheme.typography.labelSmall,
                            color = DlsTextSecondary
                        )
                    }
                }
            }
        }
    }
}
