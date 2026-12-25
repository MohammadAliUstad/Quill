package com.yugentech.quill.ui.about.moreApps.parent

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.about.moreApps.components.AppTile
import com.yugentech.quill.ui.about.moreApps.components.OtherApp
import com.yugentech.quill.ui.about.moreApps.components.OtherApps
import com.yugentech.quill.ui.about.moreApps.components.openPlayStore
import com.yugentech.quill.ui.about.moreApps.components.rememberIconPlayer
import com.yugentech.quill.ui.common.glow.GlowFeatureText
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowPage
import com.yugentech.quill.ui.common.glow.GlowPageTitle
import com.yugentech.quill.ui.common.glow.GlowRowLine
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowPanel
import com.yugentech.quill.ui.common.glow.glowStyle

/** "More from us": the four other apps' icons in a row, and the chosen one's story below them. */
@Composable
fun MoreAppsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    var chosen by rememberSaveable { mutableIntStateOf(0) }

    GlowPage(onBack = onNavigateBack) {
        GlowPageTitle(stringResource(R.string.more_more_from_us), Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTabGap),
            modifier = Modifier
                .padding(start = 20.dp, end = 20.dp, top = 24.dp)
                .selectableGroup()
        ) {
            OtherApps.forEachIndexed { i, app ->
                AppTab(app = app, chosen = i == chosen, onClick = { chosen = i }, modifier = Modifier.weight(1f))
            }
        }
        ChosenBar(
            chosen = chosen,
            count = OtherApps.size,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 18.dp)
        )
        AnimatedContent(
            targetState = chosen,
            transitionSpec = { fadeIn(tween(220, delayMillis = 80)) togetherWith fadeOut(tween(80)) },
            label = "app"
        ) { i -> AppPanel(OtherApps[i], onGet = { openPlayStore(context, OtherApps[i].packageName) }) }
    }
}

private val AppTabGap = 8.dp

@Composable
private fun ChosenBar(chosen: Int, count: Int, modifier: Modifier = Modifier) {
    val color = LocalGlow.current.text
    val position = animateFloatAsState(
        targetValue = chosen.toFloat(),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f, visibilityThreshold = 0.001f),
        label = "chosenBar"
    )
    Spacer(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .drawBehind {
                val gap = AppTabGap.toPx()
                val tab = (size.width - gap * (count - 1)) / count
                val bar = Size(20.dp.toPx(), size.height)
                val left = position.value * (tab + gap) + (tab - bar.width) / 2
                drawRoundRect(color, topLeft = Offset(left, 0f), size = bar, cornerRadius = CornerRadius(bar.height / 2))
            }
    )
}

@Composable
private fun AppTab(app: OtherApp, chosen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val player = rememberIconPlayer()
    Box(
        modifier
            .glowClickable(role = Role.Tab) {
                player.play()
                onClick()
            }
            .semantics {
                contentDescription = app.name
                selected = chosen
            }
    ) {
        AppTile(app, Modifier.fillMaxWidth().aspectRatio(1f), player)
    }
}

@Composable
private fun AppPanel(app: OtherApp, onGet: () -> Unit) {
    val glow = LocalGlow.current
    Column(
        Modifier
            .glowPanel(glow.listPanel)
            .padding(12.dp)
    ) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 16.dp)) {
            Text(
                text = app.name,
                style = glowStyle(40.sp, 44.sp, FontWeight.Light, tracking = (-0.04).em),
                color = glow.text,
                modifier = Modifier.semantics { heading() }
            )
            Text(stringResource(app.tagline), style = glowStyle(18.sp, 25.sp), color = glow.text, modifier = Modifier.padding(top = 2.dp))
            if (app.stats != null) {
                Text(
                    text = stringResource(R.string.store_stats, app.stats.rating, app.stats.reviews, app.stats.downloads),
                    style = glowStyle(15.sp, 20.sp),
                    color = glow.muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        GlowStartButton(label = stringResource(R.string.get_app, app.name), icon = GlowIcons.Out, onClick = onGet)
        Spacer(Modifier.height(8.dp))
        app.features.forEachIndexed { i, feature ->
            if (i > 0) GlowRowLine()
            GlowFeatureText(stringResource(feature.title), stringResource(feature.description), Modifier.padding(12.dp))
        }
    }
}
