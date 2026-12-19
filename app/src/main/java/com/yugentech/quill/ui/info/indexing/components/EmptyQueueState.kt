package com.yugentech.quill.ui.info.indexing.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.yugentech.quill.R
import com.yugentech.quill.ui.common.components.EmptyState

@Composable
fun EmptyQueueState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        EmptyState(
            image = R.drawable.empty_queue,
            imageDescription = stringResource(R.string.queue_empty_cd),
            title = stringResource(R.string.queue_empty_title),
            body = stringResource(R.string.queue_empty_body)
        )
    }
}
