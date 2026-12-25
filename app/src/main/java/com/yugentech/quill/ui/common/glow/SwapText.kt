package com.yugentech.quill.ui.common.glow

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/** How long [SwapText] takes to fade one text into the next. */
const val SWAP_TEXT_MS = 220

/**
 * Text that fades into its new words when they change, in place, and otherwise is plain text:
 * for a screen whose layout stays while what it shows changes underneath, so only the words move.
 *
 * With [resize], its width eases from the old words' to the new, so whatever sits beside it
 * glides along instead of jumping when the fade ends; for text sized to its words.
 */
@Composable
fun SwapText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    resize: Boolean = false
) {
    val content: @Composable (String) -> Unit = { shown ->
        Text(
            text = shown,
            style = style,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
            softWrap = maxLines != 1,
            overflow = overflow
        )
    }
    if (resize) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                fadeIn(tween(SWAP_TEXT_MS)) togetherWith fadeOut(tween(SWAP_TEXT_MS)) using
                    SizeTransform(clip = false) { _, _ -> tween(SWAP_TEXT_MS, easing = FastOutSlowInEasing) }
            },
            contentAlignment = Alignment.BottomStart,
            label = "swapText",
            modifier = modifier
        ) { shown -> content(shown) }
    } else {
        Crossfade(targetState = text, animationSpec = tween(SWAP_TEXT_MS), label = "swapText", modifier = modifier) { shown ->
            content(shown)
        }
    }
}
