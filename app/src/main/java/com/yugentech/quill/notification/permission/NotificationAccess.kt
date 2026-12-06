package com.yugentech.quill.notification.permission

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/**
 * Whether the phone lets Quill post notifications. This is the device's own switch, apart from
 * the app's "Enable Notifications" setting: on Android 13+ it's the POST_NOTIFICATIONS permission,
 * and on every version it's also off when the user blocks Quill's notifications in system settings.
 */
object NotificationAccess {

    fun isAllowed(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Android 13+ and the runtime permission isn't granted, so the system prompt can be asked for. */
    fun needsRuntimePermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    /** Quill's notification page in system settings, or its app info page if a phone has none. */
    fun openSettings(context: Context) {
        val newTask = if (context is Activity) 0 else Intent.FLAG_ACTIVITY_NEW_TASK
        val notificationSettings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(newTask)
        try {
            context.startActivity(notificationSettings)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
                    .addFlags(newTask)
            )
        }
    }
}

/**
 * [NotificationAccess.isAllowed], checked again each time the screen resumes, so coming back from
 * system settings (or the permission prompt) shows what the user changed there.
 */
@Composable
fun rememberNotificationsAllowed(): MutableState<Boolean> {
    val context = LocalContext.current
    val allowed = remember { mutableStateOf(NotificationAccess.isAllowed(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        allowed.value = NotificationAccess.isAllowed(context)
    }
    return allowed
}
