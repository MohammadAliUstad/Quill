package com.yugentech.quill.reader.ui.components.paper

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yugentech.quill.reader.R
import com.yugentech.quill.reader.settings.model.PaperSettings

/**
 * A blank page to hold a real one against. No sensor can tell how a sheet of paper looks next to
 * this very screen, but eyes are very good at seeing whether two things side by side are the same.
 */
@Composable
internal fun MatchPaperScreen(
    modifier: Modifier = Modifier,
    paper: PaperSheet,
    settings: PaperSettings,
    onSettingsChange: (PaperSettings) -> Unit,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)
    LaunchedEffect(paper) { paper.clear() }
    val ink = Color(PaperShader.INK)

    // Printed on the page like everything else, so that nothing on it looks like a screen
    Column(
        modifier = modifier
            .fillMaxSize()
            .onPaper(paper)
            .background(Color(PaperShader.PAPER))
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Column(modifier = Modifier.widthIn(max = 420.dp)) {
            Text(
                text = stringResource(R.string.reader_paper_match),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                color = ink
            )
            Text(
                text = stringResource(R.string.reader_paper_match_body),
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = FontFamily.Serif,
                color = ink,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
            InkSlider(
                label = stringResource(R.string.reader_paper_brightness),
                value = settings.brightness,
                range = -2.5f..2.5f,
                ink = ink
            ) { onSettingsChange(settings.copy(brightness = it)) }
            if (paper.isFull) {
                InkSlider(
                    label = stringResource(R.string.reader_paper_warmth),
                    value = settings.warmth,
                    range = -1f..1f,
                    ink = ink
                ) { onSettingsChange(settings.copy(warmth = it)) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val colors = ButtonDefaults.textButtonColors(contentColor = ink)
                TextButton(
                    onClick = { onSettingsChange(settings.copy(brightness = 0f, warmth = 0f)) },
                    colors = colors
                ) { Text(stringResource(R.string.reader_reset)) }
                TextButton(onClick = onDone, colors = colors) {
                    Text(stringResource(R.string.reader_done), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InkSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    ink: Color,
    onChange: (Float) -> Unit
) {
    Text(text = label, style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Serif, color = ink)
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        modifier = Modifier.semantics { contentDescription = label },
        colors = SliderDefaults.colors(
            thumbColor = ink,
            activeTrackColor = ink.copy(alpha = 0.35f),
            inactiveTrackColor = ink.copy(alpha = 0.35f)
        )
    )
}
