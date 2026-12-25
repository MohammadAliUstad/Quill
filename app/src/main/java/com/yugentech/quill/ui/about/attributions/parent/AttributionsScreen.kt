package com.yugentech.quill.ui.about.attributions.parent

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.about.attributions.components.Credit
import com.yugentech.quill.ui.about.attributions.components.CreditPanel
import com.yugentech.quill.ui.about.attributions.components.DrawingsSample
import com.yugentech.quill.ui.about.attributions.components.IconsSample
import com.yugentech.quill.ui.about.attributions.components.LibrariesPanel
import com.yugentech.quill.ui.about.attributions.components.TypefacesSample
import com.yugentech.quill.ui.common.glow.GlowIcons
import com.yugentech.quill.ui.common.glow.GlowPage
import com.yugentech.quill.ui.common.glow.GlowPageTitle
import com.yugentech.quill.ui.common.glow.GlowPanelTitle
import com.yugentech.quill.ui.common.glow.GlowStartButton
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowPanel
import com.yugentech.quill.ui.common.glow.glowStyle
import com.yugentech.theme.tokens.AppConstants

private const val OPEN_FONT_LICENSE = "SIL Open Font License 1.1"

/**
 * Who made what Quill is built from, laid out as in Hajime: a panel for each kind of work with a
 * sample of it at the top, then the libraries by licence.
 */
@Composable
fun AttributionsScreen(onNavigateBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val open: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }

    GlowPage(onBack = onNavigateBack) {
        val glow = LocalGlow.current
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp)) {
            GlowPageTitle(stringResource(R.string.attributions))
            Text(
                text = stringResource(R.string.attributions_subtitle),
                style = glowStyle(17.sp, 25.sp),
                color = glow.text,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        CreditPanel(
            title = stringResource(R.string.credit_design_title),
            credits = listOf(
                Credit(
                    title = stringResource(R.string.credit_design_artist),
                    detail = stringResource(R.string.credit_design_body),
                    url = AppConstants.PABLO_STANLEY_URL
                )
            ),
            onOpen = open
        ) { DrawingsSample() }

        CreditPanel(
            title = stringResource(R.string.credit_icons_title),
            credits = listOf(
                Credit(title = "Lordicon", detail = stringResource(R.string.credit_icons_body), url = "https://lordicon.com/")
            ),
            onOpen = open
        ) { IconsSample() }

        CreditPanel(
            title = stringResource(R.string.credit_fonts_title),
            credits = Typefaces,
            onOpen = open
        ) { TypefacesSample() }

        SourcePanel(onClick = { open(AppConstants.GITHUB_URL) })
        LibrariesPanel(open)
    }
}

private val Typefaces = listOf(
    Credit("Google Sans Flex", "Google", "https://fonts.google.com/specimen/Google+Sans+Flex", OPEN_FONT_LICENSE),
    Credit("Literata", "TypeTogether", "https://github.com/googlefonts/literata", OPEN_FONT_LICENSE),
    Credit("EB Garamond", "Georg Duffner, Octavio Pardo", "https://github.com/octaviopardo/EBGaramond12", OPEN_FONT_LICENSE),
    Credit("Sorts Mill Goudy", "Barry Schwartz", "https://fonts.google.com/specimen/Sorts+Mill+Goudy", OPEN_FONT_LICENSE)
)

/** Quill's own code is shared too. */
@Composable
private fun SourcePanel(onClick: () -> Unit) {
    val glow = LocalGlow.current
    Column(
        Modifier
            .glowPanel(glow.listPanel, top = 8.dp)
            .padding(12.dp)
    ) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 18.dp)) {
            GlowPanelTitle(stringResource(R.string.credit_oss_title))
            Text(
                text = stringResource(R.string.credit_oss_body),
                style = glowStyle(16.sp, 23.sp),
                color = glow.muted,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = stringResource(R.string.credit_oss_subtitle),
                style = glowStyle(15.sp, 20.sp),
                color = glow.text,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        GlowStartButton(label = stringResource(R.string.view_source_code), icon = GlowIcons.Out, onClick = onClick)
    }
}
