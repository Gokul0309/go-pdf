package com.gopdf.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gopdf.app.ui.screens.PdfViewerScreen
import com.gopdf.app.ui.screens.RecentFilesScreen
import com.gopdf.app.ui.theme.GoPdfTheme
import com.gopdf.app.viewmodel.PdfViewerViewModel
import com.gopdf.app.viewmodel.RecentFilesViewModel
import com.gopdf.app.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {

    private lateinit var recentFilesViewModel: RecentFilesViewModel
    private lateinit var pdfViewerViewModel: PdfViewerViewModel
    private lateinit var settingsViewModel: SettingsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        recentFilesViewModel = ViewModelProvider(this)[RecentFilesViewModel::class.java]
        pdfViewerViewModel = ViewModelProvider(this)[PdfViewerViewModel::class.java]
        settingsViewModel = ViewModelProvider(this)[SettingsViewModel::class.java]

        // Handle intent if app was launched with a PDF
        handleIntent(intent)

        setContent {
            val isDarkModeSystem = settingsViewModel.isDarkModeSystem.collectAsState()
            val isDarkMode = settingsViewModel.isDarkMode.collectAsState()
            val systemDark = isSystemInDarkTheme()

            val darkTheme = when {
                isDarkModeSystem.value -> systemDark
                else -> isDarkMode.value
            }

            GoPdfTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = "recent_files",
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable("recent_files") {
                        val recentFiles by recentFilesViewModel.recentFiles.collectAsState()
                        val isLoading by recentFilesViewModel.isLoading.collectAsState()

                        RecentFilesScreen(
                            recentFiles = recentFiles,
                            isLoading = isLoading,
                            isDarkMode = darkTheme,
                            onFileClick = { uri, fileName ->
                                pdfViewerViewModel.loadPdf(Uri.parse(uri), fileName)
                                navController.navigate("pdf_viewer")
                            },
                            onDeleteFile = { uri ->
                                recentFilesViewModel.deleteRecentFile(uri)
                            },
                            onOpenFilePicker = {
                                openFilePicker()
                            },
                            onToggleDarkMode = { enabled ->
                                settingsViewModel.setDarkMode(enabled)
                            }
                        )
                    }

                    composable("pdf_viewer") {
                        val pdfUri by pdfViewerViewModel.pdfUri.collectAsState()
                        val fileName by pdfViewerViewModel.fileName.collectAsState()
                        val currentPage by pdfViewerViewModel.currentPage.collectAsState()
                        val totalPages by pdfViewerViewModel.totalPages.collectAsState()
                        val isLoading by pdfViewerViewModel.isLoading.collectAsState()
                        val error by pdfViewerViewModel.error.collectAsState()
                        val showControls by pdfViewerViewModel.showControls.collectAsState()

                        val initialPage = remember(pdfUri) {
                            if (pdfUri != null) {
                                recentFilesViewModel.getLastOpenedPage(pdfUri.toString())
                            } else {
                                0
                            }
                        }

                        PdfViewerScreen(
                            pdfUri = pdfUri,
                            fileName = fileName,
                            currentPage = currentPage,
                            totalPages = totalPages,
                            isLoading = isLoading,
                            error = error,
                            showControls = showControls,
                            isDarkMode = darkTheme,
                            initialPage = initialPage,
                            onPageChanged = { page ->
                                pdfViewerViewModel.setCurrentPage(page)
                            },
                            onTotalPagesLoaded = { pages ->
                                pdfViewerViewModel.setTotalPages(pages)
                            },
                            onToggleControls = {
                                pdfViewerViewModel.toggleControls()
                            },
                            onBackClick = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                val fileName = getFileName(uri) ?: "Unknown PDF"
                pdfViewerViewModel.loadPdf(uri, fileName)
            }
        }
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/pdf"
        }
        startActivityForResult(intent, REQUEST_CODE_OPEN_FILE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_OPEN_FILE && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                // Take persistent permission
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )

                val fileName = getFileName(uri) ?: "Unknown PDF"
                pdfViewerViewModel.loadPdf(uri, fileName)
            }
        }
    }

    private fun getFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        result = cursor.getString(index)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path?.let { path ->
                val cut = path.lastIndexOf('/')
                if (cut != -1) path.substring(cut + 1) else path
            }
        }
        return result
    }

    companion object {
        private const val REQUEST_CODE_OPEN_FILE = 1001
    }
}
