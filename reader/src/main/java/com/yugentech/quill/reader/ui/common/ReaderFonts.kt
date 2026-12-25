package com.yugentech.quill.reader.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

const val LITERATA_ASSET = "font/literata.ttf"
const val GOUDY_ASSET = "font/goudy.ttf"
const val GARAMOND_ASSET = "font/eb_garamond.ttf"
const val GOOGLE_SANS_ASSET = "font/google_sans_flex.ttf"

/** One of the fonts books are set in, for use in the reader's own controls. */
@Composable
fun rememberBookFont(asset: String): FontFamily {
    val assets = LocalContext.current.assets
    return remember(asset, assets) { FontFamily(Font(path = asset, assetManager = assets)) }
}
