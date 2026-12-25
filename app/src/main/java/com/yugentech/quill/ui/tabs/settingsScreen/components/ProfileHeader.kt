package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.database.model.UserData
import com.yugentech.quill.ui.common.glow.GlowCircleButton
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowPanelInset
import com.yugentech.quill.ui.common.glow.GlowPanelShape
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.SwapText
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowStyle

/**
 * Who's reading, laid out as in Mynt: a card with their avatar, name and email, which opens the one
 * sheet that edits them, over three blocks of their numbers.
 */
@Composable
internal fun ProfileHeader(
    userData: UserData,
    streak: Int,
    finishedBooks: Int,
    highlights: Int,
    onEditClick: () -> Unit
) {
    val glow = LocalGlow.current
    // Until the reader is loaded the card holds its place, with nothing written on it
    val loaded = userData.userId.isNotEmpty()
    Column(Modifier.padding(horizontal = GlowPanelInset)) {
        Column(
            Modifier
                .fillMaxWidth()
                .glowClickable(
                    enabled = loaded,
                    onClickLabel = stringResource(R.string.profile_edit),
                    pressedScale = 1f,
                    onClick = onEditClick
                )
                .background(glow.listPanel, GlowPanelShape)
                .padding(22.dp)
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Crossfade(if (loaded) userData.avatarId else null, animationSpec = tween(280), label = "avatar") { shown ->
                    if (shown == null && !loaded) Spacer(Modifier.size(72.dp)) else AvatarCircle(avatarId = shown, size = 72.dp)
                }
                GlowCircleButton(
                    icon = GlowIcons.Write,
                    contentDescription = stringResource(R.string.profile_edit),
                    onClick = onEditClick,
                    enabled = loaded,
                    size = 44.dp
                )
            }
            Spacer(Modifier.height(18.dp))
            SwapText(
                text = if (loaded) userData.name?.ifBlank { null } ?: stringResource(R.string.profile_default_name) else "",
                style = glowStyle(28.sp, 36.sp, tracking = (-0.02).em),
                color = glow.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // A guest has no email: their avatar's title instead
            SwapText(
                text = when {
                    !loaded -> ""
                    !userData.email.isNullOrBlank() -> userData.email.orEmpty()
                    else -> stringResource(AvatarRepository.getAvatarName(userData.avatarId) ?: AvatarRepository.getDefaultAvatar().name)
                },
                style = glowStyle(15.sp, 21.sp),
                color = glow.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp).height(IntrinsicSize.Min)
        ) {
            NumberBlock(streak, stringResource(R.string.insights_glance_streak), glow.accent, glow.onAccent, Modifier.weight(1f))
            NumberBlock(finishedBooks, stringResource(R.string.insights_glance_finished), glow.gold, glow.onAccent, Modifier.weight(1f))
            NumberBlock(highlights, stringResource(R.string.insights_highlights_label), glow.deep, glow.onDeep, Modifier.weight(1f))
        }
    }
}

@Composable
private fun NumberBlock(number: Int, label: String, color: Color, ink: Color, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 124.dp)
            .background(color, RoundedCornerShape(28.dp))
            .padding(16.dp)
            .semantics(mergeDescendants = true) {}
    ) {
        Text(
            text = label,
            style = glowStyle(14.sp, 20.sp, FontWeight.Medium),
            color = ink.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$number",
            style = glowStyle(if (number < 1000) 36.sp else 28.sp, 44.sp, tracking = (-0.03).em),
            color = ink,
            maxLines = 1
        )
    }
}
