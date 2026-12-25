package com.yugentech.quill.ui.common.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.yugentech.quill.R
import com.yugentech.quill.notification.permission.NotificationAccess
import com.yugentech.quill.ui.common.glow.GlowConfirmSheet
import com.yugentech.quill.ui.common.glow.GlowIcons

/**
 * Notifications are blocked for Quill on this phone: says what they're for and sends the user to
 * Quill's notification page in system settings, the only place they can be turned back on once
 * the permission prompt has been declined.
 */
@Composable
fun NotificationPermissionSheet(onDismiss: () -> Unit, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    GlowConfirmSheet(
        title = stringResource(R.string.notification_permission_title),
        text = stringResource(R.string.notification_permission_body),
        confirm = stringResource(R.string.go_to_settings),
        icon = GlowIcons.Out,
        onConfirm = {
            onOpenSettings()
            NotificationAccess.openSettings(context)
        },
        dismiss = stringResource(R.string.not_now),
        onDismiss = onDismiss
    )
}
