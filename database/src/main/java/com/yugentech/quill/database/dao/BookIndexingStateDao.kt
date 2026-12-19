package com.yugentech.quill.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.yugentech.quill.database.entity.BookIndexingStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookIndexingStateDao {
    @Query("SELECT * FROM book_indexing_state WHERE bookId = :bookId LIMIT 1")
    suspend fun getState(bookId: String): BookIndexingStateEntity?

    // Always one row, so a book with no indexing state yet reads as false rather than nothing
    @Query("SELECT EXISTS(SELECT 1 FROM book_indexing_state WHERE bookId = :bookId AND isComplete = 1)")
    fun observeIsComplete(bookId: String): Flow<Boolean>

    @Upsert
    suspend fun upsertState(state: BookIndexingStateEntity)

    /**
     * Marks books as not indexed if an older version called them complete without saving anything
     * in that run, because Aira's model couldn't be opened. They're then indexed from the start.
     */
    @Query("UPDATE book_indexing_state SET isComplete = 0 WHERE isComplete = 1 AND lastCompletedChapterIndex = -1")
    suspend fun reopenEmptyIndexes()

    @Query("DELETE FROM book_indexing_state WHERE bookId = :bookId")
    suspend fun deleteState(bookId: String)
}