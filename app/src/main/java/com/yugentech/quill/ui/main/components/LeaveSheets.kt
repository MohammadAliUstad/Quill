package com.yugentech.quill.ui.main.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowConfirmSheet
import com.yugentech.quill.ui.common.glow.GlowIcons

@Composable
fun ExitSheet(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    GlowConfirmSheet(
        title = stringResource(R.string.exit_app_title),
        text = stringResource(R.string.exit_app_confirm),
        confirm = stringResource(R.string.exit_app_button),
        icon = GlowIcons.Leave,
        onConfirm = onConfirm,
        dismiss = stringResource(R.string.exit_app_stay),
        onDismiss = onDismiss
    )
}

@Composable
fun SignOutSheet(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    GlowConfirmSheet(
        title = stringResource(R.string.more_sign_out),
        text = stringResource(R.string.sign_out_confirm),
        confirm = stringResource(R.string.more_sign_out),
        icon = GlowIcons.Leave,
        onConfirm = onConfirm,
        dismiss = stringResource(R.string.stay_signed_in),
        onDismiss = onDismiss
    )
}
