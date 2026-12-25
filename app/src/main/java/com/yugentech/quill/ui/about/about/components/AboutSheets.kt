package com.yugentech.quill.ui.about.about.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowSecondButton
import com.yugentech.quill.ui.common.glow.GlowSheet
import com.yugentech.quill.ui.common.glow.GlowSheetWords
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowStyle

/** The ways to tip. */
@Composable
fun SupportSheet(
    onDismiss: () -> Unit,
    onCoffeeClick: () -> Unit,
    onLunchClick: () -> Unit,
    onWebClick: () -> Unit
) {
    GlowSheet(onDismiss = onDismiss) { close ->
        GlowSheetWords(title = stringResource(R.string.donate_title), text = stringResource(R.string.donate_body))
        Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
            TipRow(GlowIcons.Coffee, stringResource(R.string.donate_coffee), onClick = { close(onCoffeeClick) })
            TipRow(GlowIcons.Lunch, stringResource(R.string.donate_lunch), onClick = { close(onLunchClick) })
            TipRow(
                icon = GlowIcons.Web,
                label = "Ko-fi",
                detail = stringResource(R.string.donate_kofi_detail),
                onClick = { close(onWebClick) }
            )
        }
        GlowSecondButton(label = stringResource(R.string.maybe_later), onClick = { close(onDismiss) })
    }
}

/** After a tip has gone through. */
@Composable
fun ThankYouSheet(onDismiss: () -> Unit) {
    GlowSheet(onDismiss = onDismiss) { close ->
        GlowSheetWords(title = stringResource(R.string.thanks_title), text = stringResource(R.string.thanks_body))
        GlowStartButton(
            label = stringResource(R.string.thanks_button),
            icon = GlowIcons.Check,
            onClick = { close(onDismiss) }
        )
    }
}

@Composable
private fun TipRow(icon: ImageVector, label: String, onClick: () -> Unit, detail: String? = null) {
    val glow = LocalGlow.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .glowClickable(pressedScale = 0.98f, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp).background(glow.tile, CircleShape)) {
            Icon(icon, contentDescription = null, tint = glow.text, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = glowStyle(18.sp, 24.sp, FontWeight.Medium), color = glow.text)
            if (detail != null) Text(detail, style = glowStyle(14.sp, 20.sp), color = glow.muted)
        }
        Icon(GlowIcons.Forward, contentDescription = null, tint = glow.muted, modifier = Modifier.size(20.dp))
    }
}
