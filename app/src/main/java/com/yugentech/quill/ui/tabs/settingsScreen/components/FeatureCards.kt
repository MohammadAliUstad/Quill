package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.theme.WindSongFont

/** Aira's card: her name in her own hand, and her portrait rising from the bottom edge. */
@Composable
fun MeetAiraCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onClick()
        },
        shape = SettingsCardShape,
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Box {
            Image(
                painter = painterResource(R.drawable.psmile_calm),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(width = 150.dp, height = 176.dp)
                    // The drawing has space around its figure, which hangs off the card
                    .requiredSize(230.dp)
                    .offset(y = 8.dp)
            )
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .heightIn(min = 196.dp)
                    .padding(start = 24.dp, top = 14.dp, bottom = 20.dp, end = 156.dp)
            ) {
                Column {
                    Text(text = "Aira", fontFamily = WindSongFont, fontSize = 52.sp, lineHeight = 64.sp)
                    Text(
                        text = stringResource(R.string.more_meet_aira_subtitle),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    text = stringResource(R.string.more_meet_aira),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primaryContainer,
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .background(colors.onPrimaryContainer, CircleShape)
                        .padding(horizontal = 20.dp, vertical = 13.dp)
                )
            }
        }
    }
}

/** The plan and what it allows, in the theme's strongest colour. */
@Composable
fun SubscriptionCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onClick()
        },
        shape = SettingsCardShape,
        color = colors.primary,
        contentColor = colors.onPrimary,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 20.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.more_subscriptions),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = stringResource(R.string.more_subscriptions_subtitle),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(52.dp).background(colors.onPrimary, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colors.primary
                )
            }
        }
    }
}
