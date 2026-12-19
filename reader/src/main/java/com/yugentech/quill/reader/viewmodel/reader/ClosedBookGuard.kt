package com.yugentech.quill.reader.viewmodel.reader

import kotlinx.coroutines.CancellationException
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Try
import org.readium.r2.shared.util.data.ReadError
import org.readium.r2.shared.util.file.FileSystemError
import org.readium.r2.shared.util.resource.Resource
import org.readium.r2.shared.util.resource.TransformingContainer
import java.io.IOException

/**
 * Turns reads that arrive after the book was closed into ordinary read errors.
 *
 * The WebView loads pages on its own threads, so it can still be asking for one while the reader
 * closes the book. The closed zip file answers with an [IllegalStateException], which Readium
 * doesn't handle and which crashes the app from inside the WebView.
 */
internal fun Publication.Builder.guardAgainstClosedBook() {
    container = TransformingContainer(container) { _, resource -> ClosedBookGuard(resource) }
}

private class ClosedBookGuard(private val resource: Resource) : Resource by resource {

    override suspend fun read(range: LongRange?): Try<ByteArray, ReadError> =
        try {
            resource.read(range)
        } catch (e: CancellationException) {
            // Also an IllegalStateException, but it has to go through
            throw e
        } catch (e: IllegalStateException) {
            Try.failure(ReadError.Access(FileSystemError.IO(IOException(e))))
        }
}
