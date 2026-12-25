package com.yugentech.quill.reader.ui.components.overlay

import org.readium.r2.shared.publication.Locator

data class ReaderOverlayState(
    val bookTitle: String,
    val chapterTitle: String,
    val chapterPagesLeft: Int,
    val progress: Float,
    val totalPages: Int,
    val currentChapterIndex: Int = 0,
    // Where each chapter starts in the book, 0 to 1
    val chapterStarts: List<Float> = emptyList(),
    val selectedText: String? = null,
    val selectedTextLocator: Locator? = null
)