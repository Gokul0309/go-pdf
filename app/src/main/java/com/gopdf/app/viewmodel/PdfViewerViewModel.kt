package com.gopdf.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gopdf.app.GoPdfApplication
import com.gopdf.app.data.repository.RecentFilesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PdfViewerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RecentFilesRepository

    private val _pdfUri = MutableStateFlow<Uri?>(null)
    val pdfUri: StateFlow<Uri?> = _pdfUri.asStateFlow()

    private val _fileName = MutableStateFlow<String>("")
    val fileName: StateFlow<String> = _fileName.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _totalPages = MutableStateFlow(0)
    val totalPages: StateFlow<Int> = _totalPages.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _showControls = MutableStateFlow(true)
    val showControls: StateFlow<Boolean> = _showControls.asStateFlow()

    init {
        val database = (application as GoPdfApplication).database
        repository = RecentFilesRepository(database.recentFileDao())
    }

    fun loadPdf(uri: Uri, fileName: String) {
        _pdfUri.value = uri
        _fileName.value = fileName
        _isLoading.value = true
        _error.value = null

        viewModelScope.launch {
            try {
                val recentFile = repository.getRecentFile(uri.toString())
                if (recentFile != null) {
                    _currentPage.value = recentFile.lastPage
                    _totalPages.value = recentFile.totalPages
                }
            } catch (e: Exception) {
                // Ignore error, use defaults
            }
            _isLoading.value = false
        }
    }

    fun setTotalPages(totalPages: Int) {
        _totalPages.value = totalPages
        _pdfUri.value?.let { uri ->
            viewModelScope.launch {
                try {
                    repository.updateTotalPages(uri.toString(), totalPages)
                    if (repository.getRecentFile(uri.toString()) == null) {
                        repository.addRecentFile(
                            uri = uri.toString(),
                            fileName = _fileName.value,
                            totalPages = totalPages
                        )
                    }
                } catch (e: Exception) {
                    // Ignore error
                }
            }
        }
    }

    fun setCurrentPage(page: Int) {
        _currentPage.value = page
        _pdfUri.value?.let { uri ->
            viewModelScope.launch {
                try {
                    repository.updateLastPage(uri.toString(), page)
                } catch (e: Exception) {
                    // Ignore error
                }
            }
        }
    }

    fun toggleControls() {
        _showControls.value = !_showControls.value
    }

    fun setShowControls(show: Boolean) {
        _showControls.value = show
    }

    fun clearError() {
        _error.value = null
    }
}
