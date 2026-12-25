package com.yugentech.quill.ui.access.onboarding.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.glow.LocalGlow
import com.yugentech.quill.ui.common.glow.glowClickable
import com.yugentech.quill.ui.common.glow.glowStyle

private class ShelfBook(val title: String, val author: String, val width: Float, val height: Float)

private val Shelf = listOf(
    ShelfBook("Pride and Prejudice", "Jane Austen", 53f, 212f),
    ShelfBook("Moby-Dick", "Herman Melville", 60f, 236f),
    ShelfBook("Frankenstein", "Mary Shelley", 46f, 192f),
    ShelfBook("Dracula", "Bram Stoker", 55f, 222f),
    ShelfBook("Little Women", "Louisa May Alcott", 50f, 202f),
    ShelfBook("The Odyssey", "Homer", 58f, 230f)
)

/** Straight across: here the line is the shelf. */
private val ShelfLine: InkPath.() -> Unit = {
    enter(TO_LIBRARY)
    lineTo(SHEET_WIDTH, TO_AIRA)
    leave(TO_AIRA)
}

/** The line becomes a shelf, and classics land on it as it's drawn. Tap one and it lifts out. */
@Composable
internal fun LibraryScene(frame: SceneFrame, words: SceneWords, active: Boolean) = frame.Scene(words) {
    val glow = LocalGlow.current
    val ink = rememberInk(active)
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }
    val covers = listOf(
        glow.strong to glow.onSelected,
        glow.gold to glow.onAccent,
        glow.selected to glow.onSelected,
        glow.accent to glow.onAccent,
        glow.deep to glow.onDeep,
        glow.gold to glow.onAccent
    )

    frame.InkLine({ ink.value }, ShelfLine)
    Row(
        horizontalArrangement = Arrangement.spacedBy(frame.size(5f), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
        // Down to the top of the line, not its middle
        modifier = Modifier
            .offset(x = frame.left)
            .size(frame.columnWidth, frame.y(TO_LIBRARY))
            .padding(bottom = 1.5.dp)
    ) {
        Shelf.forEachIndexed { i, book ->
            val (cover, coverInk) = covers[i]
            BookSpine(
                frame = frame,
                book = book,
                cover = cover,
                ink = coverInk,
                isLifted = picked == i,
                landed = { ((ink.value - (0.1f + 0.145f * i)) / 0.14f).coerceIn(0f, 1f) },
                onClick = { picked = if (picked == i) null else i }
            )
        }
    }
    AnimatedContent(
        targetState = picked,
        transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(120))) },
        label = "pickedBook",
        modifier = Modifier.offset(x = frame.x(20f), y = frame.y(TO_LIBRARY) + 16.dp).width(frame.columnWidth - 40.dp)
    ) { index ->
        if (index == null) {
            Text(
                text = stringResource(R.string.onboarding_library_tap),
                style = glowStyle(16.sp, 22.sp, FontWeight.Medium),
                color = glow.text
            )
        } else {
            Column {
                Text(Shelf[index].title, style = glowStyle(22.sp, 28.sp, tracking = (-0.02).em), color = glow.text)
                Text(Shelf[index].author, style = glowStyle(16.sp, 22.sp), color = glow.muted)
            }
        }
    }
    frame.Feather({ ink.value }, ShelfLine)
}

/** A book, spine out, its title running up it as on a real shelf. */
@Composable
private fun BookSpine(
    frame: SceneFrame,
    book: ShelfBook,
    cover: Color,
    ink: Color,
    isLifted: Boolean,
    landed: () -> Float,
    onClick: () -> Unit
) {
    val measurer = rememberTextMeasurer()
    val textSize = frame.size(16f).asText()
    val style = glowStyle(textSize, textSize * 1.2f, FontWeight.Medium)
    val lift by animateFloatAsState(
        targetValue = if (isLifted) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "bookLift"
    )
    Spacer(
        Modifier
            .graphicsLayer {
                val t = landed()
                alpha = t
                translationY = -(1f - t) * 44.dp.toPx() - lift * 20.dp.toPx()
                rotationZ = (1f - t) * 7f
            }
            .glowClickable(pressedScale = 0.97f, onClick = onClick)
            .semantics {
                contentDescription = "${book.title}, ${book.author}"
                selected = isLifted
            }
            .size(frame.size(book.width), frame.size(book.height))
            .drawWithCache {
                val margin = 14.dp.toPx()
                val title = measurer.measure(
                    text = book.title,
                    style = style,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = (size.height - margin * 2).toInt().coerceAtLeast(1))
                )
                val band = Size(size.width, 2.dp.toPx())
                val corner = CornerRadius(minOf(10.dp.toPx(), size.width / 4))
                onDrawBehind {
                    drawRoundRect(cover, cornerRadius = corner)
                    drawRect(ink.copy(alpha = 0.3f), topLeft = Offset(0f, margin - band.height), size = band)
                    drawRect(ink.copy(alpha = 0.3f), topLeft = Offset(0f, size.height - margin), size = band)
                    rotate(-90f) {
                        drawText(
                            textLayoutResult = title,
                            color = ink,
                            topLeft = Offset(center.x - title.size.width / 2f, center.y - title.size.height / 2f)
                        )
                    }
                }
            }
    )
}
