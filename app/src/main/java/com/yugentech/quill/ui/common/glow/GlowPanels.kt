package com.yugentech.quill.ui.common.glow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** A full-width panel of [color], inset from the screen's edges and [top] below what's above it. */
fun Modifier.glowPanel(color: Color, top: Dp = 0.dp): Modifier = this
    .padding(start = GlowPanelInset, end = GlowPanelInset, top = top)
    .fillMaxWidth()
    .background(color, GlowPanelShape)

/** The large light title a page opens with. */
@Composable
fun GlowPageTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = glowStyle(48.sp, 50.sp, FontWeight.Light, tracking = (-0.045).em),
        color = LocalGlow.current.text,
        modifier = modifier.semantics { heading() }
    )
}

/** The title at the top of a panel. */
@Composable
fun GlowPanelTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = glowStyle(30.sp, 36.sp, tracking = (-0.03).em),
        color = LocalGlow.current.text,
        modifier = modifier.semantics { heading() }
    )
}

/** A feature's name with what it does under it. */
@Composable
fun GlowFeatureText(title: String, description: String, modifier: Modifier = Modifier) {
    val glow = LocalGlow.current
    Column(modifier) {
        Text(title, style = glowStyle(18.sp, 24.sp, FontWeight.Medium), color = glow.text)
        Text(
            text = description,
            style = glowStyle(16.sp, 23.sp),
            color = glow.muted,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
