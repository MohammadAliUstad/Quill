package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.BuildConfig
import com.yugentech.quill.R
import com.yugentech.quill.insights.state.InsightsUiState
import com.yugentech.quill.localization.AppLocale
import com.yugentech.quill.notification.model.NotificationConfig
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowPanelInset
import com.yugentech.quill.ui.common.glow.GlowRow
import com.yugentech.quill.ui.common.glow.GlowRowLine
import com.yugentech.quill.ui.common.glow.GlowSection
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.GlowSwitchRow
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowPanel
import com.yugentech.quill.ui.common.glow.glowStyle

/** How many books they have, and the way to the rest of their numbers. */
@Composable
internal fun MyBooks(insights: InsightsUiState, onOpenInsights: () -> Unit) {
    val glow = LocalGlow.current
    Column(
        Modifier
            .glowPanel(glow.listPanel, top = 8.dp)
            .padding(12.dp)
    ) {
        LibraryCount(
            library = insights.report.library,
            // Holds its place until the library is read, rather than flashing a 0
            modifier = Modifier
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 20.dp)
                .alpha(if (insights.isLoading) 0f else 1f)
        )
        GlowStartButton(
            label = stringResource(R.string.open_insights),
            icon = GlowIcons.Chart,
            onClick = onOpenInsights
        )
    }
}

@Composable
internal fun MainSettings(
    isGuest: Boolean,
    isIndexing: Boolean,
    onAiraClick: () -> Unit,
    onSubscriptionsClick: () -> Unit,
    onIndexingClick: () -> Unit,
    onLanguageClick: () -> Unit
) {
    val context = LocalContext.current
    GlowSection(stringResource(R.string.settings_title)) {
        // Aira needs an account, so for a guest this opens her introduction in place of the
        // subscription screen, which says what an account brings
        GlowRow(
            title = stringResource(R.string.more_meet_aira),
            subtitle = stringResource(R.string.more_meet_aira_subtitle),
            onClick = if (isGuest) onSubscriptionsClick else onAiraClick
        )
        GlowRowLine()
        if (!isGuest) {
            GlowRow(
                title = stringResource(R.string.more_subscriptions),
                subtitle = stringResource(R.string.more_subscriptions_subtitle),
                onClick = onSubscriptionsClick
            )
            GlowRowLine()
            if (isIndexing) {
                GlowRow(
                    title = stringResource(R.string.more_indexing),
                    subtitle = stringResource(R.string.more_indexing_subtitle),
                    onClick = onIndexingClick
                )
                GlowRowLine()
            }
        }
        GlowRow(
            title = stringResource(R.string.language_title),
            subtitle = AppLocale.current(context)?.nativeName ?: stringResource(R.string.language_system_default),
            onClick = onLanguageClick
        )
    }
}

@Composable
internal fun LibrarySettings(onCategoriesClick: () -> Unit, onStorageClick: () -> Unit) {
    GlowSection(stringResource(R.string.more_section_library)) {
        GlowRow(
            title = stringResource(R.string.more_manage_categories),
            subtitle = stringResource(R.string.more_manage_categories_subtitle),
            onClick = onCategoriesClick
        )
        GlowRowLine()
        GlowRow(
            title = stringResource(R.string.more_manage_storage),
            subtitle = stringResource(R.string.more_manage_storage_subtitle),
            onClick = onStorageClick
        )
    }
}

@Composable
internal fun ReminderSettings(
    config: NotificationConfig,
    /** Whether the phone lets Quill send any, and whether they're on, which takes both. */
    allowedByPhone: Boolean,
    notificationsOn: Boolean,
    reminderTime: String,
    hapticsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit,
    onDailyReminderChange: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    onPlayfulChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit
) {
    GlowSection(stringResource(R.string.more_section_notifications)) {
        GlowSwitchRow(
            title = stringResource(R.string.more_enable_notifications),
            // Says why it's off when the phone is what's blocking them
            subtitle = stringResource(
                if (allowedByPhone) R.string.more_enable_notifications_subtitle
                else R.string.more_enable_notifications_blocked
            ),
            checked = notificationsOn,
            onCheckedChange = onNotificationsChange
        )
        GlowRowLine()
        GlowSwitchRow(
            title = stringResource(R.string.more_daily_reminder),
            subtitle = reminderTime,
            checked = config.dailyReminderEnabled,
            enabled = notificationsOn,
            onCheckedChange = onDailyReminderChange,
            // The row itself changes the time
            onClick = onPickTime
        )
        GlowRowLine()
        GlowSwitchRow(
            title = stringResource(R.string.more_playful_reminders),
            subtitle = stringResource(R.string.more_playful_reminders_subtitle),
            checked = config.playfulRemindersEnabled,
            enabled = notificationsOn,
            onCheckedChange = onPlayfulChange
        )
        GlowRowLine()
        GlowSwitchRow(
            title = stringResource(R.string.more_haptics),
            subtitle = stringResource(R.string.more_haptics_subtitle),
            checked = hapticsEnabled,
            onCheckedChange = onHapticsChange
        )
    }
}

/**
 * A library saved to a file and brought back. A guest's lives only on this phone, so it's their way to
 * keep it; a signed-in user's file also holds what the cloud copy doesn't (highlights, reading time),
 * and what they import syncs to their account.
 */
@Composable
internal fun BackupSettings(isGuest: Boolean, onExportClick: () -> Unit, onImportClick: () -> Unit) {
    GlowSection(stringResource(R.string.guest_backup_section)) {
        GlowRow(
            title = stringResource(R.string.guest_export_title),
            subtitle = stringResource(if (isGuest) R.string.guest_export_subtitle else R.string.account_export_subtitle),
            onClick = onExportClick
        )
        GlowRowLine()
        GlowRow(
            title = stringResource(R.string.guest_import_title),
            subtitle = stringResource(if (isGuest) R.string.guest_import_subtitle else R.string.account_import_subtitle),
            onClick = onImportClick
        )
    }
}

@Composable
internal fun AboutSettings(
    onAboutClick: () -> Unit,
    onWhatsNewClick: () -> Unit,
    onReplayOnboardingClick: () -> Unit,
    onMoreFromUsClick: () -> Unit
) {
    GlowSection(stringResource(R.string.more_section_about)) {
        GlowRow(
            title = stringResource(R.string.more_about_quill),
            subtitle = stringResource(R.string.more_version, BuildConfig.VERSION_NAME),
            onClick = onAboutClick
        )
        GlowRowLine()
        GlowRow(
            title = stringResource(R.string.more_whats_new),
            subtitle = stringResource(R.string.more_whats_new_subtitle),
            onClick = onWhatsNewClick
        )
        GlowRowLine()
        GlowRow(
            title = stringResource(R.string.more_replay_onboarding),
            subtitle = stringResource(R.string.more_replay_onboarding_subtitle),
            onClick = onReplayOnboardingClick
        )
        GlowRowLine()
        GlowRow(
            title = stringResource(R.string.more_more_from_us),
            subtitle = stringResource(R.string.more_more_from_us_subtitle),
            onClick = onMoreFromUsClick
        )
    }
}

/** The two ways out, side by side. For a guest, signing out becomes leaving guest mode. */
@Composable
internal fun WaysOut(isGuest: Boolean, onExitClick: () -> Unit, onSignOutClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(start = GlowPanelInset, end = GlowPanelInset, top = 8.dp)
            .height(IntrinsicSize.Min)
    ) {
        EndButton(stringResource(R.string.more_exit), Modifier.weight(1f), onExitClick)
        EndButton(
            label = stringResource(if (isGuest) R.string.guest_exit_title else R.string.more_sign_out),
            modifier = Modifier.weight(1f),
            onClick = onSignOutClick
        )
    }
}

@Composable
private fun EndButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val glow = LocalGlow.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .glowClickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .background(glow.listPanel, CircleShape)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = glowStyle(17.sp, 22.sp, FontWeight.Medium),
            color = glow.text,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
