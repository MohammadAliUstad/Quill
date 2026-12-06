package com.yugentech.quill.bookDetails.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.yugentech.quill.bookDetails.repository.BookDetailsRepository
import com.yugentech.quill.database.dao.BookDao
import com.yugentech.quill.database.model.BookSource
import com.yugentech.quill.database.model.DownloadStatus
import timber.log.Timber
import java.io.File

/**
 * Undoes downloads that saved a web page instead of the book. Before the download worker learned
 * to get past Standard Ebooks' "Your download has started" page, it saved that page as the epub
 * and marked the book downloaded, so Read showed and the reader failed. Each such book has its
 * download removed here, so its page offers Download again. Only catalogue books are checked: an
 * imported file is the reader's own, and it was opened once already when it was imported.
 */
class BrokenDownloadRepairWorker(
    context: Context,
    params: WorkerParameters,
    private val bookDao: BookDao,
    private val bookDetailsRepository: BookDetailsRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val broken = bookDao.getAllBooksOnce().filter { book ->
            book.source == BookSource.STANDARD_EBOOKS &&
                book.downloadStatus == DownloadStatus.DOWNLOADED &&
                book.localFilePath?.let { File(it) }?.takeIf { it.isFile }?.isZip() == false
        }
        broken.forEach { book ->
            Timber.w("Removing a download that isn't an epub: %s", book.id)
            bookDetailsRepository.removeDownload(book.id)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "broken_download_repair"

        /** Checks the downloads once, in the background; at most one check at a time. */
        fun enqueue(workManager: WorkManager) {
            workManager.enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<BrokenDownloadRepairWorker>().build()
            )
        }
    }
}
