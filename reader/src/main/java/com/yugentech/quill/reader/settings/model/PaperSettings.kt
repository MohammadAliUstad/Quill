package com.yugentech.quill.reader.settings.model

/** Paper mode: the page is made to look like ink on paper, or an e-ink screen, instead of a display. */
data class PaperSettings(
    val enabled: Boolean = false,

    /** Whether the page is kept as bright as real paper would be in the room's light. */
    val followsLight: Boolean = true,

    /** From comparing the page with a real sheet: how much brighter it should be, in doublings. */
    val brightness: Float = 0f,

    /** From the same comparison: -1 is as cool as the page gets, 1 as warm. */
    val warmth: Float = 0f
)
