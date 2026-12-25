package com.yugentech.quill.ui.tabs.settingsScreen.parent

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.quill.R
import com.yugentech.quill.auth.guest.GuestBackupViewModel
import com.yugentech.quill.database.model.UserData
import com.yugentech.quill.insights.viewmodel.InsightsViewModel
import com.yugentech.quill.notification.permission.NotificationAccess
import com.yugentech.quill.notification.permission.rememberNotificationsAllowed
import com.yugentech.quill.notification.viewmodel.NotificationViewModel
import com.yugentech.quill.theme.viewmodel.ThemeViewModel
import com.yugentech.quill.ui.about.moreApps.components.MoreFromUsSheet
import com.yugentech.quill.ui.common.components.NotificationPermissionSheet
import com.yugentech.quill.ui.common.glow.GlowBackdrop
import com.yugentech.quill.ui.common.glow.GlowPanelInset
import com.yugentech.quill.ui.common.glow.GlowTheme
import com.yugentech.quill.ui.common.glow.GlowTwoLists
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowTabSides
import com.yugentech.quill.ui.common.glow.rememberScrolledFromTop
import com.yugentech.quill.ui.tabs.settingsScreen.components.AboutSettings
import com.yugentech.quill.ui.tabs.settingsScreen.components.AlarmPermissionSheet
import com.yugentech.quill.ui.tabs.settingsScreen.components.BackupResultSheet
import com.yugentech.quill.ui.tabs.settingsScreen.components.BackupSettings
import com.yugentech.quill.ui.tabs.settingsScreen.components.ExitGuestSheet
import com.yugentech.quill.ui.tabs.settingsScreen.components.LibrarySettings
import com.yugentech.quill.ui.tabs.settingsScreen.components.LookPill
import com.yugentech.quill.ui.tabs.settingsScreen.components.MainSettings
import com.yugentech.quill.ui.tabs.settingsScreen.components.MyBooks
import com.yugentech.quill.ui.tabs.settingsScreen.components.ProfileHeader
import com.yugentech.quill.ui.tabs.settingsScreen.components.ProfileSheet
import com.yugentech.quill.ui.tabs.settingsScreen.components.ReminderSettings
import com.yugentech.quill.ui.tabs.settingsScreen.components.ReminderTimeSheet
import com.yugentech.quill.ui.tabs.settingsScreen.components.WaysOut
import com.yugentech.quill.ui.tabs.settingsScreen.viewmodel.SettingsViewModel
import com.yugentech.theme.LocalThemeReveal
import com.yugentech.theme.SLOW_FADE_MS
import com.yugentech.theme.layout.isLandscape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

/**
 * The Settings tab, laid out as Hajime's Me: the reader's profile and numbers (these as in Mynt), how
 * many books they have, how the app looks, then settings, reminders, about and the ways out.
 */
@Composable
fun SettingsScreen(
    contentPadding: PaddingValues = PaddingValues(0.dp),
    userData: UserData,
    streakCount: Int,
    isIndexingActive: Boolean,
    onSignOut: () -> Unit,
    onExit: () -> Unit,
    onUpdateProfile: (name: String?, avatarId: Int) -> Unit,
    themeViewModel: ThemeViewModel,
    onAbout: () -> Unit,
    onManageCategories: () -> Unit,
    onManageStorage: () -> Unit,
    onAboutAira: () -> Unit,
    onSubscriptions: () -> Unit,
    onViewIndexingQueue: () -> Unit,
    onWhatsNew: () -> Unit,
    onMoreApps: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onLanguage: () -> Unit,
    onOpenInsights: () -> Unit,
    isGuest: Boolean = false,
    onExitGuest: () -> Unit = {},
    notificationViewModel: NotificationViewModel = koinViewModel(),
    settingsViewModel: SettingsViewModel = koinViewModel(),
    guestBackupViewModel: GuestBackupViewModel = koinViewModel(),
    // The Insights tab's own, so its numbers are already worked out
    insightsViewModel: InsightsViewModel = koinViewModel()
) {
    val haptic = LocalHapticFeedback.current
    val notificationConfig by notificationViewModel.notificationConfig.collectAsState()
    val showPermissionDialog by notificationViewModel.showExactAlarmDialog.collectAsStateWithLifecycle()
    val insights by insightsViewModel.uiState.collectAsStateWithLifecycle()
    val hapticsEnabled by settingsViewModel.hapticsEnabled.collectAsState(initial = true)

    fun toggleHaptic(on: Boolean) =
        haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    var showTimeSheet by remember { mutableStateOf(false) }
    var showMoreApps by rememberSaveable { mutableStateOf(false) }
    // The name and avatar are edited in a sheet right here (there's no Edit Profile screen)
    var showProfileSheet by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    // Returning from the exact-alarm settings screen with the permission granted picks up
    // where the user left off (opens the time picker) instead of needing another tap.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (notificationViewModel.onReturnedFromSettings()) {
            showTimeSheet = true
        }
    }

    // The toggle shows notifications as on only when both Quill's own setting is on and the phone
    // allows them, so a declined permission or notifications blocked in system settings show as off
    var notificationsAllowed by rememberNotificationsAllowed()
    val notificationsOn = notificationConfig.notificationsEnabled && notificationsAllowed
    // Turning the toggle on while the phone blocks notifications sends the user to the permission
    // prompt or to system settings; this finishes turning them on once they come back allowed.
    var enableWhenAllowed by rememberSaveable { mutableStateOf(false) }
    var showNotificationSheet by remember { mutableStateOf(false) }
    val activity = LocalActivity.current

    LaunchedEffect(notificationsAllowed, enableWhenAllowed) {
        if (notificationsAllowed && enableWhenAllowed) {
            enableWhenAllowed = false
            notificationViewModel.setNotificationsEnabled(true)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        notificationsAllowed = NotificationAccess.isAllowed(context)
        if (!isGranted) {
            // Declined just now, Android can still ask next time: leave it. Android won't show its
            // prompt any more (declined twice, or "don't ask again"): only system settings can help.
            val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true
            if (canAskAgain) enableWhenAllowed = false else showNotificationSheet = true
        }
    }

    // A guest's backup file: saved where they choose, and read back from any file they pick
    // (file managers don't all call .json files JSON, hence the wider list)
    val backupState by guestBackupViewModel.state.collectAsStateWithLifecycle()
    // Set by "Export and exit" in the exit-guest sheet: once the file is saved, guest mode ends.
    // Cancelling the save or a failed export keeps them in guest mode. Plain remember, not
    // rememberSaveable: the tabs restore saved state, so leaving Settings mid-export would bring
    // this back later and sign them out by surprise. Dropping it there just shows "Backup saved".
    var exitAfterExport by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) guestBackupViewModel.export(uri) else exitAfterExport = false
    }
    LaunchedEffect(backupState.result, exitAfterExport) {
        if (!exitAfterExport) return@LaunchedEffect
        when (backupState.result) {
            GuestBackupViewModel.Result.Exported -> {
                exitAfterExport = false
                guestBackupViewModel.dismissResult()
                onExitGuest()
            }
            GuestBackupViewModel.Result.ExportFailed -> exitAfterExport = false
            else -> {}
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(guestBackupViewModel::import) }
    fun launchExport() {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        exportLauncher.launch("quill-backup-$date.json")
    }
    fun launchImport() {
        importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
    }
    var showExitGuestSheet by remember { mutableStateOf(false) }

    // A guest has no name until they pick one, so they're shown as "Guest"
    val guestName = stringResource(R.string.guest_name)
    val shownUser = if (isGuest && userData.name.isNullOrBlank()) userData.copy(name = guestName) else userData

    val themeConfiguration by themeViewModel.themeConfiguration.collectAsStateWithLifecycle()
    val themeReveal = LocalThemeReveal.current

    GlowTheme {
        val glow = LocalGlow.current
        val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val listState = rememberLazyListState()
        val settingsState = rememberLazyListState()
        val scrolled = rememberScrolledFromTop(listState)
        BoxWithConstraints(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize().background(glow.page).clipToBounds()
        ) {
            val landscape = isLandscape()
            val sides = glowTabSides(maxWidth, contentPadding)
            GlowBackdrop(topInset = statusBar, scrolled = if (landscape) { { 0f } } else scrolled)
            val mine: LazyListScope.() -> Unit = {
                item(key = "profile") {
                    ProfileHeader(
                        userData = shownUser,
                        streak = streakCount,
                        finishedBooks = insights.report.finishedBooks,
                        highlights = insights.report.highlights.total,
                        onEditClick = { showProfileSheet = true }
                    )
                }
                item(key = "books") {
                    MyBooks(insights = insights, onOpenInsights = onOpenInsights)
                }
            }
            val settings: LazyListScope.() -> Unit = {
                item(key = "look") {
                    LookPill(
                        config = themeConfiguration,
                        onChange = { config ->
                            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            val change = { themeViewModel.updateTheme(config) }
                            themeReveal?.fade(change, SLOW_FADE_MS) ?: change()
                        },
                        modifier = Modifier.padding(start = GlowPanelInset, end = GlowPanelInset, top = 8.dp, bottom = 10.dp)
                    )
                }
                item(key = "settings") {
                    MainSettings(
                        isGuest = isGuest,
                        isIndexing = isIndexingActive,
                        onAiraClick = onAboutAira,
                        onSubscriptionsClick = onSubscriptions,
                        onIndexingClick = onViewIndexingQueue,
                        onLanguageClick = onLanguage
                    )
                }
                item(key = "library") {
                    LibrarySettings(onCategoriesClick = onManageCategories, onStorageClick = onManageStorage)
                }
                item(key = "reminders") {
                    ReminderSettings(
                        config = notificationConfig,
                        allowedByPhone = notificationsAllowed,
                        notificationsOn = notificationsOn,
                        reminderTime = notificationViewModel.formatReminderTime(),
                        hapticsEnabled = hapticsEnabled,
                        onNotificationsChange = { enabled ->
                            when {
                                !enabled -> notificationViewModel.setNotificationsEnabled(false)
                                notificationsAllowed -> notificationViewModel.setNotificationsEnabled(true)
                                else -> {
                                    enableWhenAllowed = true
                                    if (NotificationAccess.needsRuntimePermission(context)) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        showNotificationSheet = true
                                    }
                                }
                            }
                            toggleHaptic(enabled)
                        },
                        onDailyReminderChange = { enabled ->
                            if (enabled) {
                                if (notificationViewModel.canEnableReminders()) showTimeSheet = true
                            } else {
                                notificationViewModel.setDailyReminderEnabled(false)
                                toggleHaptic(false)
                            }
                        },
                        onPickTime = { if (notificationViewModel.canEnableReminders()) showTimeSheet = true },
                        onPlayfulChange = {
                            notificationViewModel.setPlayfulRemindersEnabled(it)
                            toggleHaptic(it)
                        },
                        onHapticsChange = {
                            settingsViewModel.setHapticsEnabled(it)
                            toggleHaptic(it)
                        }
                    )
                }
                item(key = "backup") {
                    BackupSettings(
                        isGuest = isGuest,
                        onExportClick = { if (!backupState.busy) launchExport() },
                        onImportClick = { if (!backupState.busy) launchImport() }
                    )
                }
                item(key = "about") {
                    AboutSettings(
                        onAboutClick = onAbout,
                        onWhatsNewClick = onWhatsNew,
                        onReplayOnboardingClick = onReplayOnboarding,
                        onMoreFromUsClick = { showMoreApps = true }
                    )
                }
                item(key = "session") {
                    WaysOut(
                        isGuest = isGuest,
                        onExitClick = onExit,
                        onSignOutClick = { if (isGuest) showExitGuestSheet = true else onSignOut() }
                    )
                }
            }

            val top = statusBar + if (landscape) 12.dp else 20.dp
            val bottom = contentPadding.calculateBottomPadding() + 16.dp
            if (landscape) {
                GlowTwoLists(
                    startState = listState,
                    endState = settingsState,
                    sides = sides,
                    top = top - 8.dp,
                    bottom = bottom,
                    start = mine,
                    end = settings
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = sides.start, end = sides.end, top = top, bottom = bottom)
                ) {
                    mine()
                    settings()
                }
            }
        }

        if (showTimeSheet) {
            ReminderTimeSheet(
                initialHour = notificationConfig.reminderHour,
                initialMinute = notificationConfig.reminderMinute,
                onTimeSelected = { hour, minute ->
                    notificationViewModel.setReminderTime(hour, minute)
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    showTimeSheet = false
                },
                onDismiss = { showTimeSheet = false }
            )
        }

        if (showProfileSheet && userData.userId.isNotEmpty()) {
            ProfileSheet(
                name = userData.name.orEmpty(),
                avatarId = userData.avatarId,
                onSave = { name, avatarId ->
                    onUpdateProfile(name, avatarId)
                    showProfileSheet = false
                },
                onDismiss = { showProfileSheet = false }
            )
        }

        if (showExitGuestSheet) {
            ExitGuestSheet(
                onConfirm = {
                    showExitGuestSheet = false
                    onExitGuest()
                },
                onExportAndExit = {
                    showExitGuestSheet = false
                    if (!backupState.busy) {
                        exitAfterExport = true
                        launchExport()
                    }
                },
                onDismiss = { showExitGuestSheet = false }
            )
        }

        // After "Export and exit" a successful save leads straight out, so no "Backup saved" first
        backupState.result?.takeUnless { exitAfterExport && it == GuestBackupViewModel.Result.Exported }?.let { result ->
            val dismiss = { guestBackupViewModel.dismissResult() }
            when (result) {
                GuestBackupViewModel.Result.Exported -> BackupResultSheet(
                    title = stringResource(R.string.guest_export_done_title),
                    message = stringResource(R.string.guest_export_done_message),
                    onDismiss = dismiss
                )
                GuestBackupViewModel.Result.ExportFailed -> BackupResultSheet(
                    title = stringResource(R.string.guest_export_failed_title),
                    message = stringResource(R.string.guest_export_failed_message),
                    onDismiss = dismiss
                )
                is GuestBackupViewModel.Result.Imported -> BackupResultSheet(
                    title = stringResource(R.string.guest_import_done_title),
                    message = stringResource(R.string.guest_import_done_message, result.books, result.highlights),
                    onDismiss = dismiss
                )
                GuestBackupViewModel.Result.ImportFailed -> BackupResultSheet(
                    title = stringResource(R.string.guest_import_failed_title),
                    message = stringResource(R.string.guest_import_failed_message),
                    onDismiss = dismiss
                )
            }
        }

        if (showMoreApps) {
            MoreFromUsSheet(
                onDismiss = { showMoreApps = false },
                onSeeAll = onMoreApps
            )
        }

        if (showNotificationSheet) {
            NotificationPermissionSheet(
                onDismiss = {
                    showNotificationSheet = false
                    enableWhenAllowed = false
                },
                onOpenSettings = { showNotificationSheet = false }
            )
        }

        if (showPermissionDialog) {
            AlarmPermissionSheet(
                onConfirm = {
                    notificationViewModel.dismissPermissionDialog()
                    openExactAlarmSettings(context)
                },
                onDismiss = { notificationViewModel.cancelPermissionRequest() }
            )
        }
    }
}

/** The system's "Alarms & reminders" page for Quill, or its general one before there was one. */
private fun openExactAlarmSettings(context: Context) {
    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
    else Settings.ACTION_APPLICATION_DETAILS_SETTINGS
    runCatching { context.startActivity(Intent(action, "package:${context.packageName}".toUri())) }
}
