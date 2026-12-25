package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowConfirmSheet
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowSecondButton
import com.yugentech.quill.ui.common.glow.GlowSheet
import com.yugentech.quill.ui.common.glow.GlowSheetWords
import com.yugentech.quill.ui.common.glow.GlowStartButton

/** Before the system's "Alarms & reminders" screen, which [onConfirm] opens. */
@Composable
internal fun AlarmPermissionSheet(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    GlowConfirmSheet(
        title = stringResource(R.string.alarm_permission_name),
        text = stringResource(R.string.alarm_permission_body),
        confirm = stringResource(R.string.go_to_settings),
        icon = GlowIcons.Out,
        onConfirm = onConfirm,
        dismiss = stringResource(R.string.not_now),
        onDismiss = onDismiss
    )
}

/**
 * Leaving guest mode deletes everything the guest added, so this says so plainly and offers to export
 * it first (the file can be imported later, including into an account). Deleting is the quiet option,
 * so it doesn't outweigh exporting.
 */
@Composable
internal fun ExitGuestSheet(onConfirm: () -> Unit, onExportAndExit: () -> Unit, onDismiss: () -> Unit) {
    GlowSheet(onDismiss = onDismiss) { close ->
        GlowSheetWords(stringResource(R.string.guest_exit_title), stringResource(R.string.guest_exit_message))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlowStartButton(
                label = stringResource(R.string.guest_export_and_exit),
                icon = GlowIcons.Share,
                onClick = { close(onExportAndExit) }
            )
            GlowSecondButton(
                label = stringResource(R.string.guest_exit_confirm),
                content = MaterialTheme.colorScheme.error,
                onClick = { close(onConfirm) }
            )
            GlowSecondButton(label = stringResource(R.string.cancel), onClick = { close(onDismiss) })
        }
    }
}

/** How an export or import went. Only an OK button: there's nothing to choose. */
@Composable
internal fun BackupResultSheet(title: String, message: String, onDismiss: () -> Unit) {
    GlowSheet(onDismiss = onDismiss) { close ->
        GlowSheetWords(title, message)
        GlowStartButton(label = stringResource(R.string.ok), icon = GlowIcons.Check, onClick = { close(onDismiss) })
    }
}
