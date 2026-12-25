package com.yugentech.quill.ui.access.onboarding.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.yugentech.quill.ui.common.glow.GlowTwoPaneMaxWidth
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.fadedSides

/** What a scene says at its top. */
@Immutable
internal class SceneWords(val title: String, val body: String)

/** The drawing under a scene's words is laid out on a sheet this size, then fitted to the screen. */
internal const val SHEET_WIDTH = 390f
internal const val SHEET_HEIGHT = 420f

/** Between a scene's title and the line under it. */
internal val TitleGap = 12.dp

/** Beside the words in landscape, above the buttons. */
private val SplitButtonsRoom = 84.dp

/**
 * One layout for all the scenes, so the line leaves each at the height it enters the next: the words'
 * room is the tallest scene's. The sheet is [columnWidth] wide, [left] in from the page's edge. As in
 * Hajime.
 */
internal class SceneFrame(
    val textHeight: Dp,
    val sheetHeight: Dp,
    val columnWidth: Dp,
    val left: Dp,
    val titleStyle: TextStyle,
    val bodyStyle: TextStyle,
    val split: Boolean = false
) {
    private val across = columnWidth.value / SHEET_WIDTH
    private val down = sheetHeight.value / SHEET_HEIGHT
    private val scale = minOf(across, down)

    fun x(units: Float): Dp = left + (units * across).dp
    fun y(units: Float): Dp = (units * down).dp

    /** A size, such as a circle's: the same both ways, whatever the screen's shape. */
    fun size(units: Float): Dp = (units * scale).dp
}

/** A scene's [words] over its [sheet]. It scrolls only on a screen too short for both. */
@Composable
internal fun SceneFrame.Scene(words: SceneWords, sheet: @Composable BoxScope.() -> Unit) {
    if (split) {
        Row(Modifier.fillMaxSize().wrapContentWidth().widthIn(max = GlowTwoPaneMaxWidth)) {
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(bottom = SplitButtonsRoom)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) { Words(words) }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxHeight().fadedSides()) {
                Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Box(Modifier.fillMaxWidth().height(sheetHeight), content = sheet)
                }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier
                .height(textHeight)
                .padding(start = left + 20.dp)
                .width(columnWidth - 40.dp)
        ) { Words(words) }
        Box(Modifier.fillMaxWidth().height(sheetHeight), content = sheet)
    }
}

@Composable
private fun SceneFrame.Words(words: SceneWords) {
    val glow = LocalGlow.current
    Text(words.title, style = titleStyle, color = glow.text, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(TitleGap))
    Text(words.body, style = bodyStyle, color = glow.text)
}

/** A letter's size when it's part of the drawing: fitted to the sheet, not to the phone's text size. */
@Composable
internal fun Dp.asText(): TextUnit = with(LocalDensity.current) { toSp() }
