package com.yugentech.quill.ui.about.attributions.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.components.TintedLottieIcon
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowStyle
import com.yugentech.quill.ui.tabs.settingsScreen.components.AvatarCircle

/** Bueno, from the library's empty shelf, with a few of the avatars. */
@Composable
internal fun DrawingsSample() {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.illustration_bueno),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.width(136.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SampleAvatars.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { AvatarCircle(avatarId = it, size = 72.dp) }
                }
            }
        }
    }
}

private val SampleAvatars = listOf(4, 16, 9, 23)

@Composable
internal fun IconsSample() {
    TintedLottieIcon(
        animation = R.raw.attribution_icon,
        color = LocalGlow.current.text,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp).size(112.dp)
    )
}

/** The app's own typeface, then the reader's, each writing the same two letters. */
@Composable
internal fun TypefacesSample() {
    val glow = LocalGlow.current
    val assets = LocalContext.current.assets
    val families = remember(assets) {
        buildList<FontFamily?> {
            add(null)
            ReaderFonts.forEach { add(FontFamily(Font(path = it, assetManager = assets))) }
        }
    }
    // Fitted to the panel rather than to the phone's text size, so all four stay on one line
    val size = with(LocalDensity.current) { 60.dp.toSp() }
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp).clearAndSetSemantics {}
    ) {
        families.forEach { family ->
            val style = glowStyle(size, size * 1.2f)
            Text(
                text = "Aa",
                style = if (family == null) style else style.copy(fontFamily = family),
                color = glow.text,
                maxLines = 1,
                modifier = Modifier.alignByBaseline()
            )
        }
    }
}

/** From the reader's assets, where the pages themselves load them. */
private val ReaderFonts = listOf("font/literata.ttf", "font/eb_garamond.ttf", "font/goudy.ttf")
