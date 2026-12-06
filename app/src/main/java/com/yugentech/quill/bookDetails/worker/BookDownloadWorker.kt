package com.yugentech.quill.bookDetails.worker

import com.yugentech.quill.bookDetails.model.DownloadError
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkManager.Companion.getInstance
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.yugentech.quill.aira.rag.BookEmbeddingWorker
import com.yugentech.quill.utils.EpubParser
import com.yugentech.quill.database.dao.BookDao
import com.yugentech.quill.database.model.DownloadStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException
import java.net.ConnectException

class BookDownloadWorker(
    context: Context,
    params: WorkerParameters,
    private val bookDao: BookDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val bookId = inputData.getString("BOOK_ID") ?: return@withContext Result.failure()
        val downloadUrl = inputData.getString("DOWNLOAD_URL") ?: return@withContext Result.failure()
        val bookTitle = inputData.getString("BOOK_TITLE") ?: "Unknown"

        val fileName = "$bookId.epub"
        val booksDir = File(applicationContext.filesDir, "books")
        if (!booksDir.exists()) booksDir.mkdirs()
        val file = File(booksDir, fileName)

        try {
            bookDao.updateDownloadStatus(bookId, DownloadStatus.DOWNLOADING, null)

            val connection = openBookConnection(downloadUrl)

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                val errorMsg = when (connection.responseCode) {
                    HttpURLConnection.HTTP_NOT_FOUND -> DownloadError.NOT_FOUND
                    HttpURLConnection.HTTP_FORBIDDEN -> DownloadError.FORBIDDEN
                    HttpURLConnection.HTTP_UNAVAILABLE -> DownloadError.UNAVAILABLE
                    else -> DownloadError.http(connection.responseCode)
                }
                bookDao.updateDownloadStatus(bookId, DownloadStatus.FAILED, errorMsg)
                return@withContext Result.failure()
            }

            val totalBytes = connection.contentLength.toLong()
            var bytesDownloaded = 0L

            connection.inputStream.use { input ->
                FileOutputStream(file).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var bytesRead: Int
                    var lastProgressUpdate = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        bytesDownloaded += bytesRead

                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastProgressUpdate > 500) {
                            val progressPercent = if (totalBytes > 0) {
                                (bytesDownloaded.toFloat() / totalBytes.toFloat()) * 100f
                            } else {
                                0f
                            }

                            setProgress(
                                workDataOf(
                                    KEY_PROGRESS_PERCENT to progressPercent,
                                    KEY_BYTES_DOWNLOADED to bytesDownloaded,
                                    KEY_TOTAL_BYTES to totalBytes
                                )
                            )
                            lastProgressUpdate = currentTime
                        }
                    }
                }
            }

            // A web page saved as the book (an interstitial nobody saw through) would show as
            // downloaded and then fail in the reader: an epub is a zip, so it starts with "PK".
            if (!file.isZip()) {
                Timber.w("Download of %s wasn't an epub", downloadUrl)
                file.delete()
                bookDao.updateDownloadStatus(bookId, DownloadStatus.FAILED, DownloadError.UNEXPECTED)
                return@withContext Result.failure()
            }

            val parser = EpubParser(applicationContext)
            val parsedData = parser.parse(file.absolutePath, bookTitle)

            val existingBook = bookDao.getBookEntity(bookId)
            if (existingBook != null) {
                val updatedBook = existingBook.copy(
                    localFilePath = file.absolutePath,
                    downloadStatus = DownloadStatus.DOWNLOADED,
                    downloadError = null,
                    fileSizeBytes = file.length(),
                    chapters = parsedData.chapters,
                    totalPages = parsedData.totalPages
                )

                bookDao.insertBook(updatedBook)

                BookEmbeddingWorker.enqueue(getInstance(applicationContext), bookId)

                Result.success()
            } else {
                Result.failure()
            }

        } catch (e: Exception) {
            Timber.e(e, "Book download failed")
            
            if (file.exists()) file.delete()

            return@withContext when (e) {
                is UnknownHostException, is ConnectException -> {
                    // Network issue, let WorkManager retry
                    bookDao.updateDownloadStatus(bookId, DownloadStatus.FAILED, DownloadError.OFFLINE)
                    Result.retry()
                }
                is IOException -> {
                    if (e.message?.contains("ENOSPC", ignoreCase = true) == true) {
                        bookDao.updateDownloadStatus(bookId, DownloadStatus.FAILED, DownloadError.STORAGE)
                    } else {
                        bookDao.updateDownloadStatus(bookId, DownloadStatus.FAILED, DownloadError.NETWORK)
                    }
                    Result.failure()
                }
                else -> {
                    bookDao.updateDownloadStatus(bookId, DownloadStatus.FAILED, DownloadError.UNEXPECTED)
                    Result.failure()
                }
            }
        }
    }

    /**
     * Opens the book's file. Standard Ebooks answers a plain download with a "Your download has
     * started" page (HTTP 200, HTML) whose meta refresh carries a download token; the token only
     * works together with the cookie that page sets. So when HTML comes back, this follows the
     * token with that cookie to reach the epub itself.
     */
    private fun openBookConnection(downloadUrl: String): HttpURLConnection {
        val first = openConnection(URL(downloadUrl), cookie = null)
        if (first.responseCode != HttpURLConnection.HTTP_OK || !first.isHtml()) return first

        val page = first.inputStream.bufferedReader().use { it.readText() }
        val cookie = first.headerFields
            .filterKeys { it.equals("Set-Cookie", ignoreCase = true) }
            .values.flatten()
            .joinToString("; ") { it.substringBefore(';').trim() }
            .ifEmpty { null }
        val tokenPath = TOKEN_URL.find(page)?.groupValues?.get(1)?.replace("&amp;", "&")
        first.disconnect()

        // No token on the page: let the caller see the HTML and fail it as not an epub.
        if (tokenPath == null) return openConnection(URL(downloadUrl), cookie)
        return openConnection(URL(first.url, tokenPath), cookie)
    }

    private fun openConnection(url: URL, cookie: String?): HttpURLConnection =
        (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/epub+zip, */*;q=0.8")
            if (cookie != null) setRequestProperty("Cookie", cookie)
            connect()
        }

    private fun HttpURLConnection.isHtml(): Boolean =
        contentType?.contains("html", ignoreCase = true) == true

    private fun File.isZip(): Boolean = length() >= 4 && inputStream().use { input ->
        val head = ByteArray(2)
        input.read(head) == 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()
    }

    companion object {
        /** The token link in the download page's meta refresh: `url=/…/book.epub?download-token=…`. */
        private val TOKEN_URL = Regex("""url=([^"'\s>]+download-token=[^"'\s>]+)""")

        /** The progress it reports while the file comes in, read by the book's page. */
        const val KEY_PROGRESS_PERCENT = "PROGRESS_PERCENT"
        const val KEY_BYTES_DOWNLOADED = "BYTES_DOWNLOADED"
        const val KEY_TOTAL_BYTES = "TOTAL_BYTES"
    }
}
