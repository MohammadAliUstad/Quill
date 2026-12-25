package com.yugentech.quill.reader.ui.components.aira.components

import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.yugentech.quill.reader.R

@Composable
fun AiraPeekAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    description: String = "Aira"
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            // The same soft tint as before, laid over the surface so it's opaque: the page's
            // text no longer shows through the circle or Aira's unfilled parts
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                .compositeOver(MaterialTheme.colorScheme.surface)
        ) {}

        Image(
            painter = painterResource(id = R.drawable.pneutral),
            contentDescription = description,
            modifier = Modifier
                .requiredSize(size * (100f / 48f))
                .offset(
                    x = size * (-2f / 48f),
                    y = size * (16f / 48f)
                )
        )
    }
}