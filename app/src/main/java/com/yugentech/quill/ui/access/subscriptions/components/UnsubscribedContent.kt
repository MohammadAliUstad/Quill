package com.yugentech.quill.ui.access.subscriptions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import com.yugentech.theme.layout.isTwoPane
import com.yugentech.theme.layout.TwoPaneMaxWidth
import com.yugentech.theme.layout.ReadableContentWidth
import com.yugentech.theme.layout.readableSidePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.billingclient.api.ProductDetails
import com.yugentech.quill.ui.access.subscriptions.parent.planOptions
import com.yugentech.quill.R
import androidx.compose.ui.res.stringResource
import com.yugentech.quill.ui.access.common.components.FeatureHighlights
import com.yugentech.quill.ui.access.common.components.ProFeaturesSection

@Composable
fun UnsubscribedContent(
    paddingValues: PaddingValues,
    selectedPlanIndex: Int,
    subProducts: List<ProductDetails>,
    onPlanSelected: (Int) -> Unit
) {
    val planSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.select_plan),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            PlanToggle(selectedPlanIndex = selectedPlanIndex, onPlanSelected = onPlanSelected)
            PriceCard(selectedPlan = planOptions[selectedPlanIndex], subProducts = subProducts)
        }
    }

    val isTwoPane = isTwoPane()
    val sidePadding = readableSidePadding(
        maxContentWidth = if (isTwoPane) TwoPaneMaxWidth else ReadableContentWidth
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = paddingValues.calculateTopPadding(), bottom = paddingValues.calculateBottomPadding()),
        contentPadding = PaddingValues(start = sidePadding, top = 8.dp, end = sidePadding, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        if (isTwoPane) {
            // The plans and their price on the left, so what the button below buys is in view
            // from the start; what Pro brings on the right
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        planSection()
                        FeatureHighlights()
                    }
                    Box(modifier = Modifier.weight(1f)) { ProFeaturesSection() }
                }
            }
            return@LazyColumn
        }

        // 1. The Core Comparison
        item { ProFeaturesSection() }

        // 2. The Value Add
        item { FeatureHighlights() }

        // 3. The Selection Section
        item { planSection() }
    }
}