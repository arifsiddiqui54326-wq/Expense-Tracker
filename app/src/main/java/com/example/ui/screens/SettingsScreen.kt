package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.preferences.ThemeMode
import com.example.ui.viewmodel.SettingsViewModel
import com.example.util.BiometricAuthHelper
import com.example.util.BiometricAvailability
import com.example.util.DateTimeUtils
import com.example.util.SupportedCurrencies
import com.example.worker.NotificationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var budgetInput by remember(settings.monthlyBudgetLimit) {
        mutableStateOf(
            if (settings.monthlyBudgetLimit % 1.0 == 0.0) {
                settings.monthlyBudgetLimit.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", settings.monthlyBudgetLimit)
            }
        )
    }
    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var showTimePicker by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val biometricAvailability = remember(context) {
        BiometricAuthHelper.checkAvailability(context)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || NotificationHelper.hasNotificationPermission(context)
        if (granted) {
            onShowMessage("Notifications enabled for reminders and budget alerts")
        }
    }

    val pdfSuccessMsg = stringResource(R.string.pdf_export_success)
    val pdfErrorMsg = stringResource(R.string.pdf_export_error)
    val shareChooserTitle = stringResource(R.string.pdf_share_chooser)
    val budgetSavedMsg = stringResource(R.string.settings_budget_saved)
    val budgetInvalidMsg = stringResource(R.string.settings_budget_invalid)
    val biometricEnableTitle = stringResource(R.string.biometric_enable_title)
    val biometricEnableSubtitle = stringResource(R.string.biometric_enable_subtitle)
    val biometricCancelText = stringResource(R.string.biometric_prompt_negative)
    val pinSavedMsg = stringResource(R.string.pin_saved_snackbar)
    val pinRemovedMsg = stringResource(R.string.pin_removed_snackbar)

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = viewModel.exportCurrentMonthPdfToUri(context, uri)
                onShowMessage(if (ok) pdfSuccessMsg else pdfErrorMsg)
            }
        }
    }

    LaunchedEffect(Unit) {
        hasNotifPermission = NotificationHelper.hasNotificationPermission(context)
    }

    val currencySymbol = remember(settings.currencyCode) {
        SupportedCurrencies.byCode(settings.currencyCode).symbol
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Monthly Budget Card
            item(key = "budget_card") {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_budget_section),
                    icon = Icons.Rounded.AccountBalanceWallet
                ) {
                    Text(
                        text = stringResource(R.string.settings_budget_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = budgetInput,
                            onValueChange = { raw ->
                                budgetInput = raw.filter { it.isDigit() || it == '.' }
                            },
                            label = { Text(stringResource(R.string.settings_budget_label)) },
                            prefix = { Text("$currencySymbol ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("budget_limit_input")
                        )
                        Button(
                            onClick = {
                                val parsed = budgetInput.toDoubleOrNull()
                                if (parsed != null && parsed >= 0.0) {
                                    viewModel.saveMonthlyBudget(parsed)
                                    onShowMessage(budgetSavedMsg)
                                } else {
                                    onShowMessage(budgetInvalidMsg)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("save_budget_button")
                        ) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(500.0, 1000.0, 1500.0, 2500.0).forEach { preset ->
                            AssistChip(
                                onClick = {
                                    budgetInput = preset.toLong().toString()
                                    viewModel.saveMonthlyBudget(preset)
                                    onShowMessage(budgetSavedMsg)
                                },
                                label = { Text("$currencySymbol${preset.toInt()}") },
                                modifier = Modifier.testTag("budget_preset_${preset.toInt()}")
                            )
                        }
                    }
                }
            }

            // Security & Biometric Authentication Card
            item(key = "security_card") {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_security_section),
                    icon = Icons.Rounded.Fingerprint
                ) {
                    val statusText = when (biometricAvailability) {
                        BiometricAvailability.BIOMETRIC_READY ->
                            stringResource(R.string.settings_biometric_status_ready)
                        BiometricAvailability.DEVICE_CREDENTIAL_ONLY ->
                            stringResource(R.string.settings_biometric_status_device_only)
                        BiometricAvailability.UNAVAILABLE ->
                            stringResource(R.string.settings_biometric_status_pin_only)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Biometric Lock Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_biometric_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_biometric_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.biometricLockEnabled,
                            onCheckedChange = { shouldEnable ->
                                if (!shouldEnable) {
                                    viewModel.setBiometricLockEnabled(false)
                                    onShowMessage("App Lock turned off")
                                } else {
                                    val canUseSystemAuth =
                                        biometricAvailability == BiometricAvailability.BIOMETRIC_READY ||
                                            (biometricAvailability == BiometricAvailability.DEVICE_CREDENTIAL_ONLY &&
                                                settings.allowDeviceCredentialFallback)
                                    if (canUseSystemAuth && activity != null) {
                                        BiometricAuthHelper.authenticate(
                                            activity = activity,
                                            title = biometricEnableTitle,
                                            subtitle = biometricEnableSubtitle,
                                            negativeButtonText = biometricCancelText,
                                            allowDeviceCredentialFallback = settings.allowDeviceCredentialFallback,
                                            onSuccess = {
                                                viewModel.setBiometricLockEnabled(true)
                                                onShowMessage("Biometric App Lock enabled")
                                            },
                                            onError = { err ->
                                                onShowMessage(err)
                                            }
                                        )
                                    } else if (settings.hasFallbackPin) {
                                        viewModel.setBiometricLockEnabled(true)
                                        onShowMessage("App Lock enabled with Fallback PIN")
                                    } else {
                                        showPinDialog = true
                                        onShowMessage("Set a 4-digit fallback PIN to enable App Lock on this device")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("biometric_lock_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Device Credential Fallback Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_biometric_fallback_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_biometric_fallback_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.allowDeviceCredentialFallback,
                            onCheckedChange = viewModel::setAllowDeviceCredentialFallback,
                            modifier = Modifier.testTag("device_credential_fallback_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Fallback App PIN
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Password,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_fallback_pin_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(
                                    if (settings.hasFallbackPin) {
                                        R.string.settings_fallback_pin_desc_set
                                    } else {
                                        R.string.settings_fallback_pin_desc_unset
                                    }
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showPinDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("set_fallback_pin_button")
                        ) {
                            Text(
                                text = stringResource(
                                    if (settings.hasFallbackPin) {
                                        R.string.settings_fallback_pin_change
                                    } else {
                                        R.string.settings_fallback_pin_set
                                    }
                                )
                            )
                        }
                        if (settings.hasFallbackPin) {
                            TextButton(
                                onClick = {
                                    viewModel.clearFallbackPin()
                                    if (biometricAvailability == BiometricAvailability.UNAVAILABLE) {
                                        viewModel.setBiometricLockEnabled(false)
                                    }
                                    onShowMessage(pinRemovedMsg)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("remove_fallback_pin_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_fallback_pin_clear),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Smart Reminders Card
            item(key = "reminders_card") {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_reminders_section),
                    icon = Icons.Rounded.NotificationsActive
                ) {
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.settings_notifications_permission_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.settings_notifications_permission_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("enable_notifications_button")
                                ) {
                                    Text(stringResource(R.string.settings_notifications_enable))
                                }
                            }
                        }
                    }

                    // Daily Reminder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_daily_reminder_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_daily_reminder_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.dailyReminderEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setDailyReminderEnabled(enabled)
                                if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.testTag("daily_reminder_switch")
                        )
                    }

                    if (settings.dailyReminderEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showTimePicker = true }
                                .minimumInteractiveComponentSize()
                                .testTag("daily_reminder_time_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessTime,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.settings_daily_time_label),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Text(
                                    text = DateTimeUtils.formatTime12Hour(
                                        settings.dailyReminderHour,
                                        settings.dailyReminderMinute
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

                    // Monthly Review Reminder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_monthly_reminder_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_monthly_reminder_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.monthlyReminderEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setMonthlyReminderEnabled(enabled)
                                if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.testTag("monthly_reminder_switch")
                        )
                    }

                    if (settings.monthlyReminderEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${stringResource(R.string.settings_monthly_day_label)}: ${
                                DateTimeUtils.formatOrdinalDay(settings.monthlyReminderDay)
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 15, 25, 28).forEach { day ->
                                FilterChip(
                                    selected = settings.monthlyReminderDay == day,
                                    onClick = { viewModel.setMonthlyReminderDay(day) },
                                    label = {
                                        Text(
                                            when (day) {
                                                1 -> "1st"
                                                else -> "${day}th"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("monthly_day_$day")
                                )
                            }
                        }
                    }
                }
            }

            // Appearance & Currency Card
            item(key = "appearance_card") {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_appearance_section),
                    icon = Icons.Rounded.DarkMode
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val themeOptions = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                        ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        themeOptions.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = themeOptions.size
                                ),
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            ) {
                                Text(label)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.settings_currency_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SupportedCurrencies.all.forEach { option ->
                            FilterChip(
                                selected = settings.currencyCode == option.code,
                                onClick = { viewModel.setCurrencyCode(option.code) },
                                label = { Text(option.label) },
                                modifier = Modifier.testTag("currency_${option.code.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Export PDF Card
            item(key = "export_card") {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_export_section),
                    icon = Icons.Rounded.PictureAsPdf
                ) {
                    Text(
                        text = stringResource(R.string.settings_export_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { createPdfLauncher.launch(viewModel.currentMonthPdfFileName()) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_export_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.summary_export_pdf))
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val uri = viewModel.createCurrentMonthShareablePdfUri(context)
                                    if (uri != null) {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(
                                                Intent.EXTRA_SUBJECT,
                                                "PocketLedger Monthly Expense Report"
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, shareChooserTitle)
                                        )
                                    } else {
                                        onShowMessage(pdfErrorMsg)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_share_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.summary_share_pdf))
                        }
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = settings.dailyReminderHour,
            initialMinute = settings.dailyReminderMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.settings_daily_time_label)) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setDailyReminderTime(
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        showTimePicker = false
                    },
                    modifier = Modifier.testTag("confirm_reminder_time_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showPinDialog) {
        SetFallbackPinDialog(
            onDismiss = { showPinDialog = false },
            onSavePin = { pin ->
                viewModel.setFallbackPin(pin)
                showPinDialog = false
                onShowMessage(pinSavedMsg)
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SetFallbackPinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val lengthErr = stringResource(R.string.pin_dialog_length)
    val mismatchErr = stringResource(R.string.pin_dialog_mismatch)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pin_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(4)
                        errorText = null
                    },
                    label = { Text(stringResource(R.string.pin_dialog_hint)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fallback_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        confirmPin = raw.filter { it.isDigit() }.take(4)
                        errorText = null
                    },
                    label = { Text(stringResource(R.string.pin_dialog_confirm_hint)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fallback_pin_confirm_input")
                )
                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        pin.length != 4 -> errorText = lengthErr
                        pin != confirmPin -> errorText = mismatchErr
                        else -> onSavePin(pin)
                    }
                },
                modifier = Modifier.testTag("save_fallback_pin_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
