package com.gopdf.app.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_files")
data class RecentFileEntity(
    @PrimaryKey
    val uri: String,
    val fileName: String,
    val lastOpened: Long,
    val lastPage: Int = 0,
    val totalPages: Int = 0
)
