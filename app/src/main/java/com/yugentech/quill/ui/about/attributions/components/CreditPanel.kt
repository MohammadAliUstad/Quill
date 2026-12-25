package com.yugentech.quill.ui.about.attributions.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowPanelTitle
import com.yugentech.quill.ui.common.glow.GlowRowLine
import com.yugentech.quill.ui.common.glow.GlowSection
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowPanel
import com.yugentech.quill.ui.common.glow.glowStyle

/** Someone's work: what it is, who made it or what it does here, and its [license] when it has one. */
internal class Credit(val title: String, val detail: String, val url: String, val license: String? = null)

/** A panel for one kind of work: a [sample] of it at the top, then who made it. */
@Composable
internal fun CreditPanel(title: String, credits: List<Credit>, onOpen: (String) -> Unit, sample: @Composable () -> Unit) {
    Column(
        Modifier
            .glowPanel(LocalGlow.current.listPanel, top = 8.dp)
            .padding(12.dp)
    ) {
        sample()
        GlowPanelTitle(title, Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 4.dp))
        credits.forEachIndexed { i, credit ->
            if (i > 0) GlowRowLine()
            CreditRow(credit, onClick = { onOpen(credit.url) })
        }
    }
}

@Composable
private fun CreditRow(credit: Credit, onClick: () -> Unit) {
    val glow = LocalGlow.current
    Row(
        Modifier
            .fillMaxWidth()
            .glowClickable(onClickLabel = stringResource(R.string.open_website), pressedScale = 0.98f, onClick = onClick)
            .padding(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(credit.title, style = glowStyle(18.sp, 24.sp, FontWeight.Medium), color = glow.text)
            Text(
                text = credit.detail,
                style = glowStyle(15.sp, 21.sp),
                color = glow.muted,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (credit.license != null) {
                Text(
                    text = credit.license,
                    style = glowStyle(15.sp, 20.sp),
                    color = glow.text,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Icon(
            GlowIcons.Out,
            contentDescription = null,
            tint = glow.muted,
            modifier = Modifier.padding(top = 2.dp).size(20.dp)
        )
    }
}

@Composable
internal fun LibrariesPanel(onOpen: (String) -> Unit) {
    val glow = LocalGlow.current
    GlowSection(stringResource(R.string.libraries_we_use)) {
        Libraries.groupBy { it.license }.forEach { (license, group) ->
            Text(
                text = license,
                style = glowStyle(15.sp, 20.sp),
                color = glow.muted,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp).semantics { heading() }
            )
            group.forEachIndexed { i, library ->
                if (i > 0) GlowRowLine()
                LibraryRow(library, onClick = { onOpen(library.url) })
            }
        }
    }
}

@Composable
private fun LibraryRow(library: Library, onClick: () -> Unit) {
    val glow = LocalGlow.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .glowClickable(onClickLabel = stringResource(R.string.open_website), pressedScale = 0.98f, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = library.name,
            style = glowStyle(17.sp, 23.sp, FontWeight.Medium),
            color = glow.text,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(14.dp))
        Text(library.author, style = glowStyle(17.sp, 23.sp), color = glow.muted, textAlign = TextAlign.End)
    }
}
