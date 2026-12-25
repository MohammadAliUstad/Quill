package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.ui.draw.clip
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugentech.quill.database.model.UserData
import com.yugentech.theme.tokens.components
import com.yugentech.theme.tokens.dimensions.AppAnimations
import com.yugentech.theme.tokens.icons
import com.yugentech.theme.tokens.spacing
import com.yugentech.quill.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource

// The avatar (tap it or its badge to change it), the name with a pencil to rename, the avatar's
// title, and the reading streak while there is one.
@Composable
fun ProfileCard(
    userData: UserData,
    streakCount: Int,
    onEditName: () -> Unit,
    onEditAvatar: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val fadeThrough = AppAnimations.Transitions.rememberExpressiveFadeThrough()
    val openAvatarSheet = {
        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
        onEditAvatar()
    }
    val avatarSize = 84.dp
    // The drawings are tall portraits with space around the figure, so they're drawn larger than
    // the circle and nudged down
    val avatarImageSize = 116.dp
    val avatarImageOffsetY = 5.dp
    // Null until the user has loaded (the placeholder UserData has avatarId 0), so the first
    // real avatar appears without animating from the default one.
    val loadedAvatarId = if (userData.userId.isEmpty()) null else userData.avatarId

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = SettingsCardShape
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tap the avatar or its badge to change it
            Box(modifier = Modifier.size(avatarSize)) {
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .clickable(
                            onClickLabel = stringResource(R.string.profile_change_avatar),
                            onClick = openAvatarSheet
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // A new avatar pops in (fade + scale up) while the old one fades out.
                    AnimatedContent(
                        targetState = loadedAvatarId,
                        transitionSpec = {
                            if (initialState == null) {
                                // First load: show the avatar without animating from the default.
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                // clip = false: by default AnimatedContent crops to its bounds while
                                // animating, which showed a square edge around the scaling figure.
                                ((fadeIn(tween(220, delayMillis = 60)) +
                                        scaleIn(tween(320, delayMillis = 60), initialScale = 0.85f)) togetherWith
                                        (fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 1.08f)))
                                    .using(SizeTransform(clip = false))
                            }
                        },
                        modifier = Modifier
                            .offset(y = avatarImageOffsetY)
                            .requiredSize(avatarImageSize),
                        label = "avatar"
                    ) { avatarId ->
                        AvatarPortrait(
                            avatarId = avatarId,
                            size = avatarImageSize,
                            contentDescription = stringResource(R.string.profile_avatar)
                        )
                    }
                }

                // Edit badge: a card-coloured circle (the gap that cuts into the avatar) with
                // a smaller primary circle inside. Two plain circles rather than a fill plus
                // a border, which let thin primary arcs show around the edge.
                Surface(
                    onClick = openAvatarSheet,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .size(32.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.profile_change_avatar),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(MaterialTheme.spacing.m))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs)
            ) {
                // A renamed name fades through to the new one, like the book details' download
                // button label.
                AnimatedContent(
                    targetState = userData.name,
                    transitionSpec = {
                        if (initialState.isNullOrEmpty()) {
                            // First load (no name yet): no animation.
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            fadeThrough()
                        }
                    },
                    label = "name"
                ) { name ->
                    Text(
                        text = name ?: stringResource(R.string.profile_default_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // The avatar's title rolls up to the new one when the avatar changes.
                AnimatedContent(
                    targetState = loadedAvatarId,
                    transitionSpec = {
                        if (initialState == null) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(tween(220, delayMillis = 60)) +
                                    slideInVertically(tween(260, delayMillis = 60)) { it / 2 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 2 })
                        }
                    },
                    label = "avatarName"
                ) { avatarId ->
                    Text(
                        text = stringResource(AvatarRepository.getAvatarName(avatarId) ?: R.string.avatar_wise_elder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (streakCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = pluralStringResource(R.plurals.profile_streak_days, streakCount, streakCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    onEditName()
                },
                modifier = Modifier.size(MaterialTheme.components.buttonSmall),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.profile_change_name),
                    modifier = Modifier.size(MaterialTheme.icons.mediumSmall)
                )
            }
        }
    }
}
