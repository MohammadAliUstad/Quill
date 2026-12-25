package com.yugentech.quill.ui.common.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.quill.R

/** The way to Aira: the same button as [ResumeFab], with her face and name in it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AiraFab(
    isScrollingDown: Boolean,
    onClick: () -> Unit
) {
    CollapsingFab(
        visible = true,
        isScrollingDown = isScrollingDown,
        onClick = onClick,
        contentPadding = 0.dp,
        icon = {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Behind her
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(60.dp)
                        .background(
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                            shape = MaterialShapes.SoftBurst.toShape()
                        )
                )
                // Larger than the button, whose edge cuts her off below the shoulders
                Image(
                    painter = painterResource(id = R.drawable.psmile_calm),
                    contentDescription = "Aira",
                    modifier = Modifier
                        .requiredSize(101.dp)
                        .offset(y = 10.dp)
                )
            }
        },
        label = {
            Text(
                text = "Aira",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(end = 20.dp)
            )
        }
    )
}
