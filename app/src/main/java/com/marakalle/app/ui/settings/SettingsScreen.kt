package com.marakalle.app.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marakalle.app.BuildConfig
import com.marakalle.app.data.backup.BackupManager
import com.marakalle.app.core.designsystem.MarakalleBrandLockup
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoBadge
import com.marakalle.app.core.designsystem.NeoButton
import com.marakalle.app.core.designsystem.NeoCard
import com.marakalle.app.core.designsystem.NeoFilterPill
import com.marakalle.app.core.designsystem.NeoSwitch
import com.marakalle.app.core.designsystem.SettingsCardGroup
import com.marakalle.app.core.designsystem.SettingsRow
import com.marakalle.app.core.designsystem.categoryColor
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.domain.ThemeMode
import com.marakalle.app.notifications.AlarmScheduler
import com.marakalle.app.notifications.NotificationHelper
import com.marakalle.app.notifications.SoundHelper
import com.marakalle.app.notifications.SoundPreviewPlayer
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarakalleTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var refreshTick by remember { mutableIntStateOf(0) }
    var isPreviewing by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val previewPlayer = remember(context) { SoundPreviewPlayer(context) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    // Re-check permissions & sound file readability when returning from system Settings
    DisposableEffect(lifecycleOwner, previewPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
                viewModel.refreshSoundAccessibility()
            } else if (event == Lifecycle.Event.ON_STOP) {
                previewPlayer.stop()
                isPreviewing = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            previewPlayer.release()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSoundAccessibility()
    }

    val notifGranted = remember(refreshTick) { NotificationHelper.hasNotificationPermission(context) }
    val exactAlarmGranted = remember(refreshTick) { AlarmScheduler.canScheduleExact(context) }
    val batteryUnrestricted = remember(refreshTick) { NotificationHelper.isIgnoringBatteryOptimizations(context) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        refreshTick++
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Notifications enabled." else "Notifications denied. Enable them in Android Settings.",
            )
        }
    }

    val soundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            SoundHelper.takePersistentReadPermission(context, uri)
            val result = SoundHelper.validateAndDescribe(context, uri)
            result.onSuccess { picked ->
                previewPlayer.stop()
                isPreviewing = false
                viewModel.applyCustomSound(picked.uriString, picked.displayName) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Sound updated to \"${picked.displayName}\". Channel refreshed.")
                    }
                }
            }.onFailure { err ->
                scope.launch {
                    snackbarHostState.showSnackbar(err.message ?: "Unsupported or unreadable audio file.")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 16.dp,
            bottom = 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item("header") {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.ink,
                )
                Text(
                    text = "Appearance, sounds & alert reliability",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
        }

        // Appearance
        item("appearance") {
            SettingsCardGroup(title = "Appearance") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            NeoFilterPill(
                                label = when (mode) {
                                    ThemeMode.SYSTEM -> "System"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                },
                                selected = state.settings.themeMode == mode,
                                selectedColor = colors.marigold,
                                leadingIcon = when (mode) {
                                    ThemeMode.SYSTEM -> MarakalleIcons.Palette
                                    ThemeMode.LIGHT -> MarakalleIcons.Sun
                                    ThemeMode.DARK -> MarakalleIcons.Moon
                                },
                                onClick = { viewModel.setThemeMode(mode) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.divider)
                SettingsRow(
                    dotColor = colors.cobalt,
                    title = "24-hour time format",
                    subtitle = if (state.settings.use24HourClock) "Example: 18:30" else "Example: 06:30 PM",
                    showDivider = false,
                    trailing = {
                        NeoSwitch(
                            checked = state.settings.use24HourClock,
                            onCheckedChange = viewModel::setUse24HourClock,
                            activeTrackColor = colors.teal,
                        )
                    },
                )
            }
        }

        // Custom Notification Sound
        item("sound") {
            SettingsCardGroup(title = "Notification Sound") {
                SettingsRow(
                    dotColor = colors.marigold,
                    title = state.settings.notificationSoundLabel,
                    subtitle = when {
                        state.settings.notificationSoundUri == null -> "Built-in Android notification tone"
                        !state.customSoundAccessible -> "Audio file missing or inaccessible — using default fallback"
                        else -> "Custom audio · Channel v${state.settings.soundChannelVersion}"
                    },
                    showDivider = true,
                    trailing = {
                        if (state.settings.notificationSoundUri != null && !state.customSoundAccessible) {
                            NeoBadge(text = "MISSING", backgroundColor = colors.berry, contentColor = colors.onBerry)
                        }
                    },
                )
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeoButton(
                            text = "Choose Audio",
                            onClick = { soundPickerLauncher.launch(arrayOf("audio/*")) },
                            containerColor = colors.marigold,
                            contentColor = colors.onMarigold,
                            leadingIcon = MarakalleIcons.Music,
                            minHeight = 44.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier.weight(1f),
                        )
                        NeoButton(
                            text = if (isPreviewing) "Stop" else "Preview",
                            onClick = {
                                if (isPreviewing) {
                                    previewPlayer.stop()
                                    isPreviewing = false
                                } else {
                                    isPreviewing = true
                                    previewPlayer.play(
                                        uriString = state.settings.notificationSoundUri,
                                        onCompleted = { isPreviewing = false },
                                        onError = { msg ->
                                            isPreviewing = false
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )
                                }
                            },
                            containerColor = colors.surface,
                            contentColor = colors.ink,
                            leadingIcon = if (isPreviewing) MarakalleIcons.Stop else MarakalleIcons.Play,
                            minHeight = 44.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (state.settings.notificationSoundUri != null) {
                        NeoButton(
                            text = "Restore Default Sound",
                            onClick = {
                                previewPlayer.stop()
                                isPreviewing = false
                                viewModel.restoreDefaultSound {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Restored default notification sound.")
                                    }
                                }
                            },
                            containerColor = colors.surfaceMuted,
                            contentColor = colors.ink,
                            leadingIcon = MarakalleIcons.Refresh,
                            minHeight = 42.dp,
                            shadowOffset = 0.dp,
                        )
                    }
                    Text(
                        text = "Supports MP3, WAV, OGG, M4A, AAC, and FLAC. Changing your sound automatically refreshes Marakalle's Android notification channel so the new tone takes effect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                    )
                }
            }
        }

        // Notifications & Reliability
        item("notifications") {
            SettingsCardGroup(title = "Notifications & Reliability") {
                SettingsRow(
                    dotColor = if (notifGranted) colors.teal else colors.berry,
                    title = "Notification permission",
                    subtitle = if (notifGranted) "Allowed to deliver reminder alerts" else "Required to show reminders",
                    trailing = {
                        NeoBadge(
                            text = if (notifGranted) "ON" else "OFF",
                            backgroundColor = if (notifGranted) colors.teal else colors.berry,
                            contentColor = if (notifGranted) colors.onTeal else colors.onBerry,
                        )
                    },
                    onClick = {
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    },
                )
                SettingsRow(
                    dotColor = if (exactAlarmGranted) colors.teal else colors.marigold,
                    title = "Exact alarm scheduling",
                    subtitle = if (exactAlarmGranted) {
                        "Triggers close to the exact scheduled minute"
                    } else {
                        "Using battery-friendly fallback timing — tap to allow exact alarms"
                    },
                    trailing = {
                        NeoBadge(
                            text = if (exactAlarmGranted) "EXACT" else "APPROX",
                            backgroundColor = if (exactAlarmGranted) colors.teal else colors.marigold,
                            contentColor = colors.ink,
                        )
                    },
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    },
                )
                SettingsRow(
                    dotColor = if (batteryUnrestricted) colors.teal else colors.vermilion,
                    title = "Battery optimization",
                    subtitle = if (batteryUnrestricted) {
                        "Unrestricted — better reliability while idle"
                    } else {
                        "Some manufacturers delay alarms when battery saver restricts background wakeups."
                    },
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    },
                )
                SettingsRow(
                    dotColor = colors.cobalt,
                    title = "Vibration",
                    subtitle = "Vibrate when reminders fire",
                    trailing = {
                        NeoSwitch(
                            checked = state.settings.vibrationEnabled,
                            onCheckedChange = viewModel::setVibrationEnabled,
                            activeTrackColor = colors.teal,
                        )
                    },
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "Snooze duration",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { mins ->
                            NeoFilterPill(
                                label = "${mins}m",
                                selected = state.settings.defaultSnoozeMinutes == mins,
                                selectedColor = colors.marigold,
                                onClick = { viewModel.setSnoozeMinutes(mins) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    NeoButton(
                        text = "Send Test Notification",
                        onClick = {
                            val ok = NotificationHelper.showTestNotification(context, state.settings)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (ok) "Test notification sent!" else "Enable notification permission first.",
                                )
                            }
                        },
                        containerColor = colors.ctaDark,
                        contentColor = colors.onCtaDark,
                        leadingIcon = MarakalleIcons.Bell,
                        minHeight = 46.dp,
                    )
                }
            }
        }

        // Default Reminder Preferences
        item("defaults") {
            SettingsCardGroup(title = "Default Preferences") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column {
                        Text("Default priority", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Priority.entries.forEach { p ->
                                NeoFilterPill(
                                    label = p.label,
                                    selected = state.settings.defaultPriority == p,
                                    selectedColor = when (p) {
                                        Priority.LOW -> colors.teal
                                        Priority.MEDIUM -> colors.marigold
                                        Priority.HIGH -> colors.berry
                                    },
                                    onClick = { viewModel.setDefaultPriority(p) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    Column {
                        Text("Default repeat", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(RepeatType.ONCE, RepeatType.DAILY, RepeatType.WEEKLY, RepeatType.MONTHLY).forEach { rt ->
                                NeoFilterPill(
                                    label = rt.label,
                                    selected = state.settings.defaultRepeatType == rt,
                                    selectedColor = colors.marigold,
                                    onClick = { viewModel.setDefaultRepeat(rt) },
                                )
                            }
                        }
                    }
                    Column {
                        Text("Default category", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            state.categories.forEach { cat ->
                                NeoFilterPill(
                                    label = cat.name,
                                    selected = state.settings.defaultCategoryId == cat.id,
                                    selectedColor = categoryColor(cat.colorHex),
                                    onClick = { viewModel.setDefaultCategory(cat.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Backup & Restore (Offline JSON)
        item("backup") {
            SettingsCardGroup(title = "Backup & Restore") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Export all reminders, schedules, adherence logs, tasks, money records, and preferences into one offline JSON file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeoButton(
                            text = if (state.backupBusy) "Working..." else "Export JSON",
                            onClick = { exportBackupLauncher.launch(BackupManager.defaultFileName()) },
                            enabled = !state.backupBusy,
                            containerColor = colors.marigold,
                            contentColor = colors.onMarigold,
                            leadingIcon = MarakalleIcons.Download,
                            minHeight = 44.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier.weight(1f),
                        )
                        NeoButton(
                            text = "Restore JSON",
                            onClick = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            enabled = !state.backupBusy,
                            containerColor = colors.surface,
                            contentColor = colors.ink,
                            leadingIcon = MarakalleIcons.Upload,
                            minHeight = 44.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = "Note: custom audio files stay on each device — re-select them after restoring on a new phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSubtle,
                    )
                }
            }
        }

        // About Marakalle
        item("about") {
            NeoCard(
                backgroundColor = colors.surfaceButter,
                borderColor = colors.borderStrong,
                shadowOffset = 2.5.dp,
                contentPadding = PaddingValues(18.dp),
            ) {
                MarakalleBrandLockup(compact = false, showTagline = true)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "A calm, reliable, local-first reminder, task & simple expense companion built to never let important moments slip away.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeoBadge(
                        text = "v${BuildConfig.VERSION_NAME}",
                        backgroundColor = colors.surface,
                        contentColor = colors.ink,
                    )
                    NeoBadge(
                        text = "100% OFFLINE",
                        backgroundColor = colors.teal,
                        contentColor = colors.onTeal,
                    )
                    NeoBadge(
                        text = "NO ACCOUNT",
                        backgroundColor = colors.marigold,
                        contentColor = colors.onMarigold,
                    )
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = colors.border.copy(alpha = 0.25f))
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Made with ",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.ink,
                    )
                    Icon(
                        painter = painterResource(MarakalleIcons.Heart),
                        contentDescription = "love",
                        tint = colors.berry,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = " by Midhun",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.ink,
                    )
                }
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            containerColor = colors.surface,
            title = { Text("Restore backup?", color = colors.ink) },
            text = {
                Text(
                    "This replaces your current reminders, tasks, adherence logs, and money records with the selected backup file. Consider exporting a backup first.",
                    color = colors.inkMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        viewModel.importBackup(uri) { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    },
                ) {
                    Text("Restore", color = colors.vermilionDeep, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Cancel", color = colors.inkMuted)
                }
            },
        )
    }
}
