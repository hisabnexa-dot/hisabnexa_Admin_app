package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SkyBlue
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.launch

data class EditableMetricTarget(
    val key: String,
    val label: String,
    val currentDisplayValue: String,
    val initialNumericValue: Double?,
    val isCurrency: Boolean = true,
    val hasActiveOverride: Boolean = false,
    val initialCustomText: String = ""
)

private enum class MetricEditStep {
    EDIT_VALUE,
    CONFIRM_PIN
}

private enum class PinActionType {
    SAVE_EDIT,
    RESET_LIVE
}

@Composable
fun PinProtectedMetricEditDialog(
    target: EditableMetricTarget,
    isBn: Boolean,
    hasPasswordCheck: suspend () -> Boolean,
    onSetupPassword: suspend (String) -> Boolean,
    onVerifyPassword: suspend (String) -> Boolean,
    onSaveOverride: (numericValue: Double?, customText: String) -> Unit,
    onClearOverride: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = if (isDark) SkyBlue else PrimaryBlue
    val onAccent = if (PrimaryBlue.luminance() > 0.65f) Color(0xFF1C1917) else Color.White

    var step by remember { mutableStateOf(MetricEditStep.EDIT_VALUE) }
    var pendingAction by remember { mutableStateOf(PinActionType.SAVE_EDIT) }

    var inputText by remember(target.key) {
        mutableStateOf(
            if (target.isCurrency) {
                val num = target.initialNumericValue ?: 0.0
                if (num == num.toLong().toDouble()) num.toLong().toString() else String.format("%.2f", num)
            } else {
                target.initialCustomText.ifBlank { target.currentDisplayValue }
            }
        )
    }
    var editError by remember { mutableStateOf<String?>(null) }

    var hasPin by remember { mutableStateOf<Boolean?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        hasPin = hasPasswordCheck()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(PrimaryBlue.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (step == MetricEditStep.EDIT_VALUE) Icons.Rounded.Edit else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (step == MetricEditStep.EDIT_VALUE) {
                                if (isBn) "${target.label} এডিট করুন" else "Edit ${target.label}"
                            } else {
                                if (hasPin == false) {
                                    if (isBn) "নতুন পিন কোড সেট করুন" else "Set New PIN Code"
                                } else {
                                    if (isBn) "পিন কোড দিয়ে নিশ্চিত করুন" else "Confirm with PIN"
                                }
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) SkyBlue else DeepNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isBn) "বর্তমান: ${target.currentDisplayValue}" else "Current: ${target.currentDisplayValue}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (step == MetricEditStep.EDIT_VALUE) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                            editError = null
                        },
                        label = {
                            Text(
                                if (target.isCurrency) {
                                    if (isBn) "নতুন পরিমাণ (৳)" else "New Amount (৳)"
                                } else {
                                    if (isBn) "নতুন মান লিখুন" else "Enter New Value"
                                }
                            )
                        },
                        singleLine = true,
                        isError = editError != null,
                        supportingText = editError?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (target.isCurrency) KeyboardType.Decimal else KeyboardType.Text
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("metric_edit_value_input")
                    )

                    Text(
                        text = if (isBn) {
                            "সাবমিট করার সময় নিরাপত্তা পিন কোড চাইবে। পিন মিলে গেলে নতুন মান সেভ হবে।"
                        } else {
                            "Submitting will ask for your security PIN code before saving this change."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (target.hasActiveOverride) {
                        OutlinedButton(
                            onClick = {
                                pendingAction = PinActionType.RESET_LIVE
                                pinInput = ""
                                confirmPinInput = ""
                                pinError = null
                                step = MetricEditStep.CONFIRM_PIN
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("metric_reset_live_btn")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = accent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBn) "অটো হিসাবে ফিরে যান" else "Reset to Live Auto Value",
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (isBn) "বাতিল" else "Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val trimmed = inputText.trim()
                                if (target.isCurrency) {
                                    val normalized = trimmed
                                        .replace("৳", "")
                                        .replace(",", "")
                                        .replace(" ", "")
                                        .map { ch ->
                                            when (ch) {
                                                '০' -> '0'; '১' -> '1'; '২' -> '2'; '৩' -> '3'; '৪' -> '4'
                                                '৫' -> '5'; '৬' -> '6'; '৭' -> '7'; '৮' -> '8'; '৯' -> '9'
                                                else -> ch
                                            }
                                        }.joinToString("")
                                    val parsed = normalized.toDoubleOrNull()
                                    if (parsed == null || parsed < 0.0) {
                                        editError = if (isBn) "সঠিক সংখ্যা লিখুন" else "Enter a valid number"
                                        return@Button
                                    }
                                } else if (trimmed.isEmpty()) {
                                    editError = if (isBn) "মান খালি রাখা যাবে না" else "Value cannot be empty"
                                    return@Button
                                }
                                pendingAction = PinActionType.SAVE_EDIT
                                pinInput = ""
                                confirmPinInput = ""
                                pinError = null
                                step = MetricEditStep.CONFIRM_PIN
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = onAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("metric_edit_next_pin_btn")
                        ) {
                            Text(
                                text = if (isBn) "সাবমিট করুন" else "Submit",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    // PIN verification / first-time setup step
                    if (hasPin == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PrimaryBlue, modifier = Modifier.size(28.dp))
                        }
                    } else {
                        val isSetup = hasPin == false
                        Text(
                            text = if (isSetup) {
                                if (isBn) "প্রথমবার এডিট করতে কমপক্ষে ৪ সংখ্যার পিন কোড তৈরি করুন।"
                                else "Create a 4+ character PIN code for first-time protection."
                            } else {
                                if (pendingAction == PinActionType.RESET_LIVE) {
                                    if (isBn) "অটো হিসাবে ফিরে যেতে আপনার পিন কোড দিন।"
                                    else "Enter your PIN code to restore the live value."
                                } else {
                                    if (isBn) "এডিট সেভ করতে আপনার পিন কোড দিন।"
                                    else "Enter your PIN code to save this edit."
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                pinInput = it
                                pinError = null
                            },
                            label = { Text(if (isBn) "পিন কোড" else "PIN Code") },
                            singleLine = true,
                            visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            trailingIcon = {
                                IconButton(onClick = { showPin = !showPin }) {
                                    Icon(
                                        imageVector = if (showPin) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (isBn) "পিন দেখান" else "Show PIN"
                                    )
                                }
                            },
                            isError = pinError != null && !isSetup,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("metric_pin_input")
                        )

                        if (isSetup) {
                            OutlinedTextField(
                                value = confirmPinInput,
                                onValueChange = {
                                    confirmPinInput = it
                                    pinError = null
                                },
                                label = { Text(if (isBn) "পিন পুনরায় লিখুন" else "Confirm PIN Code") },
                                singleLine = true,
                                visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                isError = pinError != null,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("metric_pin_confirm_input")
                            )
                        }

                        if (pinError != null) {
                            Text(
                                text = pinError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { step = MetricEditStep.EDIT_VALUE },
                                enabled = !verifying,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(if (isBn) "পেছনে" else "Back")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val cleanPin = pinInput.trim()
                                    if (cleanPin.length < 4) {
                                        pinError = if (isBn) "পিন কোড কমপক্ষে ৪ অক্ষরের হতে হবে" else "PIN must be at least 4 characters"
                                        return@Button
                                    }
                                    if (isSetup && cleanPin != confirmPinInput.trim()) {
                                        pinError = if (isBn) "দুটি পিন কোড মেলেনি" else "PIN codes do not match"
                                        return@Button
                                    }
                                    verifying = true
                                    scope.launch {
                                        val ok = if (isSetup) {
                                            onSetupPassword(cleanPin)
                                        } else {
                                            onVerifyPassword(cleanPin)
                                        }
                                        verifying = false
                                        if (!ok) {
                                            pinError = if (isBn) "ভুল পিন কোড! আবার চেষ্টা করুন।" else "Incorrect PIN code. Try again."
                                            return@launch
                                        }
                                        if (pendingAction == PinActionType.RESET_LIVE) {
                                            onClearOverride()
                                        } else {
                                            if (target.isCurrency) {
                                                val normalized = inputText.trim()
                                                    .replace("৳", "")
                                                    .replace(",", "")
                                                    .replace(" ", "")
                                                    .map { ch ->
                                                        when (ch) {
                                                            '০' -> '0'; '১' -> '1'; '২' -> '2'; '৩' -> '3'; '৪' -> '4'
                                                            '৫' -> '5'; '৬' -> '6'; '৭' -> '7'; '৮' -> '8'; '৯' -> '9'
                                                            else -> ch
                                                        }
                                                    }.joinToString("")
                                                onSaveOverride(normalized.toDoubleOrNull() ?: 0.0, "")
                                            } else {
                                                onSaveOverride(null, inputText.trim())
                                            }
                                        }
                                        onDismiss()
                                    }
                                },
                                enabled = !verifying,
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = onAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("metric_pin_submit_btn")
                            ) {
                                if (verifying) {
                                    CircularProgressIndicator(color = onAccent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(
                                        text = if (isSetup) {
                                            if (isBn) "সেট ও সেভ করুন" else "Set & Save"
                                        } else {
                                            if (isBn) "নিশ্চিত ও সেভ করুন" else "Verify & Save"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
