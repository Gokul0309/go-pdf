package com.gopdf.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gopdf.app.GoPdfApplication
import com.gopdf.app.data.database.RecentFileEntity
import com.gopdf.app.data.repository.RecentFilesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RecentFilesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RecentFilesRepository

    private val _recentFiles = MutableStateFlow<List<RecentFileEntity>>(emptyList())
    val recentFiles: StateFlow<List<RecentFileEntity>> = _recentFiles.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        val database = (application as GoPdfApplication).database
        repository = RecentFilesRepository(database.recentFileDao())
        
        viewModelScope.launch {
            repository.getAllRecentFiles().collect { files ->
                _recentFiles.value = files
                _isLoading.value = false
            }
        }
    }

    fun deleteRecentFile(uri: String) {
        viewModelScope.launch {
            repository.deleteRecentFile(uri)
        }
    }

    fun clearAllRecentFiles() {
        viewModelScope.launch {
            repository.clearAllRecentFiles()
        }
    }

    fun getLastOpenedPage(uri: String): Int {
        return _recentFiles.value.find { it.uri == uri }?.lastPage ?: 0
    }
}
