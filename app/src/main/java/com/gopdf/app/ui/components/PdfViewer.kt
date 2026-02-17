package com.gopdf.app.ui.components

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfViewer(
    pdfUri: Uri,
    initialPage: Int,
    isDarkMode: Boolean,
    onPageChanged: (Int) -> Unit,
    onTotalPagesLoaded: (Int) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)
    
    var totalPages by remember { mutableStateOf(0) }
    var pageBitmaps by remember { mutableStateOf(mapOf<Int, Bitmap>()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    
    // Keep track of rendered pages for memory management
    var lastRenderedPage by remember { mutableIntStateOf(-1) }

    // Load PDF metadata first
    LaunchedEffect(pdfUri) {
        withContext(Dispatchers.IO) {
            try {
                val parcelFileDescriptor = context.contentResolver.openFileDescriptor(pdfUri, "r")
                if (parcelFileDescriptor != null) {
                    val pdfRenderer = PdfRenderer(parcelFileDescriptor)
                    totalPages = pdfRenderer.pageCount
                    onTotalPagesLoaded(totalPages)
                    
                    // Pre-load initial page and surrounding pages
                    val startPage = maxOf(0, initialPage - 1)
                    val endPage = minOf(totalPages, initialPage + 2)
                    
                    for (i in startPage until endPage) {
                        val page = pdfRenderer.openPage(i)
                        val bitmap = Bitmap.createBitmap(
                            page.width * 2,
                            page.height * 2,
                            Bitmap.Config.ARGB_8888
                        )
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        pageBitmaps = pageBitmaps + (i to bitmap)
                        page.close()
                        lastRenderedPage = i
                    }
                    
                    pdfRenderer.close()
                    parcelFileDescriptor.close()
                    isLoading = false
                }
            } catch (e: Exception) {
                error = e.message ?: "Unknown error occurred"
                isLoading = false
            }
        }
    }

    // Track current page and load pages on demand
    val currentPage by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex
        }
    }
    
    // Report page changes
    LaunchedEffect(currentPage) {
        onPageChanged(currentPage)
    }

    // Load pages as user scrolls
    LaunchedEffect(currentPage) {
        if (currentPage != lastRenderedPage && !isLoading) {
            withContext(Dispatchers.IO) {
                try {
                    val parcelFileDescriptor = context.contentResolver.openFileDescriptor(pdfUri, "r")
                    if (parcelFileDescriptor != null) {
                        val pdfRenderer = PdfRenderer(parcelFileDescriptor)
                        
                        // Load current page and nearby pages
                        val pagesToLoad = listOf(
                            currentPage,
                            currentPage + 1,
                            currentPage - 1
                        ).filter { it in 0 until totalPages && !pageBitmaps.containsKey(it) }
                        
                        for (pageIndex in pagesToLoad) {
                            if (pageIndex !in pageBitmaps.keys) {
                                val page = pdfRenderer.openPage(pageIndex)
                                val bitmap = Bitmap.createBitmap(
                                    page.width * 2,
                                    page.height * 2,
                                    Bitmap.Config.ARGB_8888
                                )
                                bitmap.eraseColor(Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pageBitmaps = pageBitmaps + (pageIndex to bitmap)
                                page.close()
                            }
                        }
                        
                        // Clean up distant pages to save memory
                        val pagesToRemove = pageBitmaps.keys.filter { 
                            kotlin.math.abs(it - currentPage) > 5 
                        }
                        pagesToRemove.forEach { index ->
                            pageBitmaps[index]?.recycle()
                            pageBitmaps = pageBitmaps - index
                        }
                        
                        lastRenderedPage = currentPage
                        pdfRenderer.close()
                        parcelFileDescriptor.close()
                    }
                } catch (e: Exception) {
                    // Silently fail for lazy loading
                }
            }
        }
    }

    // Clean up bitmaps when composable is disposed
    DisposableEffect(Unit) {
        onDispose {
            pageBitmaps.values.forEach { it.recycle() }
            pageBitmaps = emptyMap()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() }
                )
            }
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (error != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Unable to open PDF",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error ?: "Unknown error",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(totalPages) { pageIndex ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        pageBitmaps[pageIndex]?.let { bitmap ->
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Page ${pageIndex + 1}",
                                modifier = Modifier.fillMaxWidth()
                            )
                        } ?: run {
                            // Show placeholder while loading
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Page ${pageIndex + 1}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
