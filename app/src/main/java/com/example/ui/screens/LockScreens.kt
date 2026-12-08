package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.PinSecurityManager
import com.example.ui.theme.*

@Composable
fun SetupPinScreen(
    companyName: String,
    pinError: String?,
    onSetupPin: (String, String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showDigits by remember { mutableStateOf(false) }

    val localValidation = remember(pin, confirmPin) {
        when {
            pin.isEmpty() -> null
            PinSecurityManager.validatePinFormat(pin) != null -> PinSecurityManager.validatePinFormat(pin)
            confirmPin.isNotEmpty() && pin != confirmPin -> "PIN entries do not match."
            else -> null
        }
    }
    val canSubmit = pin.length in 4..8 &&
        PinSecurityManager.validatePinFormat(pin) == null &&
        pin == confirmPin

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.premam_launcher_icon_1796715729022),
                    contentDescription = "Premam Endeavor Logo",
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Text(
                    text = companyName.ifBlank { "PREMAM ENDEAVOR" },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = NavyPrimary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = TealContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = TealAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "CREATE SECURITY PIN",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OnTealContainer
                        )
                    }
                }
                Text(
                    text = "Protect client, accounting, and financial records with a 4–8 digit PIN. Stored as a salted PBKDF2 hash alongside AES-GCM encrypted local storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(8)
                        pin = digits
                    },
                    label = { Text("Enter New PIN (4–8 digits)") },
                    singleLine = true,
                    visualTransformation = if (showDigits) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = {
                        IconButton(onClick = { showDigits = !showDigits }) {
                            Icon(
                                imageVector = if (showDigits) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showDigits) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_pin_input")
                )

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        confirmPin = raw.filter { it.isDigit() }.take(8)
                    },
                    label = { Text("Confirm PIN") },
                    singleLine = true,
                    visualTransformation = if (showDigits) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_pin_confirm_input")
                )

                val displayError = pinError ?: localValidation
                if (displayError != null) {
                    Text(
                        text = displayError,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseDanger,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = { onSetupPin(pin, confirmPin) },
                    enabled = canSubmit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("setup_pin_submit_button")
                ) {
                    Text("Enable Vault & Continue", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun PinUnlockScreen(
    companyName: String,
    pinError: String?,
    lockoutSeconds: Int,
    biometricAvailable: Boolean,
    biometricEnabled: Boolean,
    onSubmitPin: (String) -> Unit,
    onRequestBiometric: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var showDigits by remember { mutableStateOf(false) }

    val isLockedOut = lockoutSeconds > 0

    // Auto-trigger biometric prompt once when entering lock screen if enabled & not locked out
    LaunchedEffect(biometricAvailable, biometricEnabled, isLockedOut) {
        if (biometricAvailable && biometricEnabled && !isLockedOut) {
            onRequestBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(NavyPrimary.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "App Locked",
                        tint = NavyPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = companyName.ifBlank { "PREMAM ENDEAVOR" },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = NavyPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Financial & Client Vault Locked",
                    style = MaterialTheme.typography.bodySmall,
                    color = TealAccent,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(8)
                    },
                    enabled = !isLockedOut,
                    label = { Text("Enter Security PIN") },
                    singleLine = true,
                    visualTransformation = if (showDigits) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = {
                        IconButton(onClick = { showDigits = !showDigits }) {
                            Icon(
                                imageVector = if (showDigits) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showDigits) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_pin_input")
                )

                if (isLockedOut) {
                    Surface(
                        color = RoseSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Too many incorrect attempts. Unlock disabled for ${lockoutSeconds}s.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoseDanger,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (pinError != null) {
                    Text(
                        text = pinError,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseDanger,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        val attempt = pin
                        pin = ""
                        onSubmitPin(attempt)
                    },
                    enabled = !isLockedOut && pin.length >= 4,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("unlock_pin_button")
                ) {
                    Text("Unlock BMS", style = MaterialTheme.typography.labelLarge)
                }

                if (biometricAvailable && biometricEnabled) {
                    OutlinedButton(
                        onClick = onRequestBiometric,
                        border = BorderStroke(1.dp, TealAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TealAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("unlock_biometric_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Unlock with Fingerprint",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock with Fingerprint", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
