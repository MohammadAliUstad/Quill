package com.yugentech.theme.builder

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.yugentech.theme.R

/** The app's one font. */
val GoogleSansFlex = FontFamily(
    atWeight(FontWeight.Light),
    atWeight(FontWeight.Normal),
    atWeight(FontWeight.Medium),
    atWeight(FontWeight.SemiBold),
    atWeight(FontWeight.Bold)
)

@OptIn(ExperimentalTextApi::class)
private fun atWeight(weight: FontWeight) = Font(
    resId = R.font.google_sans_flex,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
    weight = weight
)
