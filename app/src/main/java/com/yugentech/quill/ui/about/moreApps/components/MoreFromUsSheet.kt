package com.yugentech.quill.ui.about.moreApps.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowCircleButton
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowRowLine
import com.yugentech.quill.ui.common.glow.GlowRowText
import com.yugentech.quill.ui.common.glow.GlowSheet
import com.yugentech.quill.ui.common.glow.GlowSheetWords
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.glowClickable

/**
 * The short version of the More from us screen, opened from Settings: each app's icon, name
 * and tagline with a button to the Play Store, then a way to the full screen.
 */
@Composable
fun MoreFromUsSheet(onDismiss: () -> Unit, onSeeAll: () -> Unit) {
    val context = LocalContext.current
    GlowSheet(onDismiss = onDismiss) { close ->
        GlowSheetWords(stringResource(R.string.more_more_from_us), stringResource(R.string.more_apps_sheet_subtitle))
        Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp)) {
            OtherApps.forEachIndexed { i, app ->
                if (i > 0) GlowRowLine()
                SheetAppRow(app, onGet = { openPlayStore(context, app.packageName) })
            }
        }
        GlowStartButton(
            label = stringResource(R.string.see_all_features),
            onClick = {
                close {
                    onDismiss()
                    onSeeAll()
                }
            }
        )
    }
}

@Composable
private fun SheetAppRow(app: OtherApp, onGet: () -> Unit) {
    val player = rememberIconPlayer()
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 12.dp)) {
        AppTile(
            app = app,
            modifier = Modifier
                .glowClickable(onClickLabel = stringResource(R.string.play_animation)) { player.play() }
                .semantics { contentDescription = app.name }
                .size(56.dp),
            player = player
        )
        Spacer(Modifier.width(16.dp))
        GlowRowText(app.name, stringResource(app.tagline), Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        GlowCircleButton(
            icon = GlowIcons.Out,
            contentDescription = stringResource(R.string.get_app_on_play, app.name),
            onClick = onGet
        )
    }
}
