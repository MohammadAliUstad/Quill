package com.yugentech.quill.bookDetails.worker

import java.io.File

/**
 * Whether the file is a zip, as every epub is: it starts with "PK". A web page saved in a book's
 * place (Standard Ebooks' "Your download has started" page) isn't, and the reader can't open it.
 */
internal fun File.isZip(): Boolean = isFile && length() >= 4 && inputStream().use { input ->
    val head = ByteArray(2)
    input.read(head) == 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()
}
