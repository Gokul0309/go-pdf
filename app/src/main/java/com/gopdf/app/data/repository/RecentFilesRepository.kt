package com.gopdf.app.data.repository

import com.gopdf.app.data.database.RecentFileDao
import com.gopdf.app.data.database.RecentFileEntity
import kotlinx.coroutines.flow.Flow

class RecentFilesRepository(
    private val recentFileDao: RecentFileDao
) {
    fun getAllRecentFiles(): Flow<List<RecentFileEntity>> {
        return recentFileDao.getAllRecentFiles()
    }

    suspend fun getRecentFile(uri: String): RecentFileEntity? {
        return recentFileDao.getRecentFile(uri)
    }

    suspend fun addRecentFile(
        uri: String,
        fileName: String,
        totalPages: Int,
        lastPage: Int = 0
    ) {
        val existingFile = recentFileDao.getRecentFile(uri)
        val currentTime = System.currentTimeMillis()
        
        val recentFile = RecentFileEntity(
            uri = uri,
            fileName = fileName,
            lastOpened = currentTime,
            lastPage = lastPage,
            totalPages = totalPages
        )
        
        recentFileDao.insertRecentFile(recentFile)
    }

    suspend fun updateLastPage(uri: String, lastPage: Int) {
        val existingFile = recentFileDao.getRecentFile(uri)
        existingFile?.let {
            recentFileDao.updateRecentFile(it.copy(lastPage = lastPage, lastOpened = System.currentTimeMillis()))
        }
    }

    suspend fun updateTotalPages(uri: String, totalPages: Int) {
        val existingFile = recentFileDao.getRecentFile(uri)
        existingFile?.let {
            recentFileDao.updateRecentFile(it.copy(totalPages = totalPages))
        }
    }

    suspend fun deleteRecentFile(uri: String) {
        recentFileDao.deleteRecentFileByUri(uri)
    }

    suspend fun clearAllRecentFiles() {
        recentFileDao.clearAllRecentFiles()
    }
}
