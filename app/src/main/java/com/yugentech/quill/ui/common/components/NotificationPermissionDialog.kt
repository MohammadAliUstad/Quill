package com.yugentech.quill.ui.common.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.yugentech.quill.R
import com.yugentech.quill.notification.permission.NotificationAccess

/**
 * Notifications are blocked for Quill on this phone: says what they're for and sends the user to
 * Quill's notification page in system settings, the only place they can be turned back on once
 * the permission prompt has been declined.
 */
@Composable
fun NotificationPermissionDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    QuillDialog(
        icon = Icons.Default.NotificationsOff,
        title = stringResource(R.string.notification_permission_title),
        message = stringResource(R.string.notification_permission_body),
        primaryLabel = stringResource(R.string.go_to_settings),
        onPrimary = {
            onOpenSettings()
            NotificationAccess.openSettings(context)
        },
        onDismiss = onDismiss,
        secondaryActions = listOf(
            DialogAction(label = stringResource(R.string.not_now), onClick = onDismiss)
        )
    )
}
