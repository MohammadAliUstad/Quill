package com.yugentech.quill.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Not used any more: the server counts Aira's queries. The table stays only so the database's
 * schema doesn't change for it; drop it in the next migration.
 */
@Entity(tableName = "quotas")
data class QuotaEntity(
    @PrimaryKey val userId: String,
    val queriesUsed: Int,
    val lastResetDate: String
)
