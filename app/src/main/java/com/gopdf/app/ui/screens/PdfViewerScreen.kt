package com.gopdf.app.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopdf.app.ui.components.PdfViewer
import kotlinx.coroutines.delay

private const val TOOLBAR_ANIMATION_DURATION = 200 // ms - faster animation
private const val AUTO_HIDE_DELAY = 3000L // 3 seconds

@Composable
fun PdfViewerScreen(
    pdfUri: Uri?,
    fileName: String,
    currentPage: Int,
    totalPages: Int,
    isLoading: Boolean,
    error: String?,
    showControls: Boolean,
    isDarkMode: Boolean,
    initialPage: Int,
    onPageChanged: (Int) -> Unit,
    onTotalPagesLoaded: (Int) -> Unit,
    onToggleControls: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Auto-hide controls after delay
    LaunchedEffect(showControls, pdfUri) {
        if (showControls && pdfUri != null) {
            delay(AUTO_HIDE_DELAY)
            onToggleControls()
        }
    }

    val backgroundColor = if (isDarkMode) Color(0xFF1A1A1A) else Color(0xFFFFFEFC)
    val surfaceColor = if (isDarkMode) Color(0xE61E1E1E) else Color(0xE6FFFFFF)
    val toolbarColor = if (isDarkMode) Color(0xCC1E1E1E) else Color(0xCCFFFFFF)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        if (pdfUri != null) {
            PdfViewer(
                pdfUri = pdfUri,
                initialPage = initialPage,
                isDarkMode = isDarkMode,
                onPageChanged = onPageChanged,
                onTotalPagesLoaded = onTotalPagesLoaded,
                onTap = onToggleControls,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Loading indicator
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp
                )
            }
        }

        // Error message
        if (error != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Text(
                        text = "Unable to open PDF",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Top toolbar - smooth fade and slide
        AnimatedVisibility(
            visible = showControls,
            enter = slideInVertically(
                animationSpec = tween(TOOLBAR_ANIMATION_DURATION, easing = FastOutSlowInEasing),
                initialOffsetY = { -it }
            ) + fadeIn(animationSpec = tween(TOOLBAR_ANIMATION_DURATION)),
            exit = slideOutVertically(
                animationSpec = tween(TOOLBAR_ANIMATION_DURATION, easing = FastOutSlowInEasing),
                targetOffsetY = { -it }
            ) + fadeOut(animationSpec = tween(TOOLBAR_ANIMATION_DURATION)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = toolbarColor,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (totalPages > 0) {
                        Text(
                            text = "${currentPage + 1} / $totalPages",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
        }

        // Page indicator at bottom - smooth fade
        AnimatedVisibility(
            visible = showControls && totalPages > 0,
            enter = slideInVertically(
                animationSpec = tween(TOOLBAR_ANIMATION_DURATION, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(animationSpec = tween(TOOLBAR_ANIMATION_DURATION)),
            exit = slideOutVertically(
                animationSpec = tween(TOOLBAR_ANIMATION_DURATION, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(animationSpec = tween(TOOLBAR_ANIMATION_DURATION)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = toolbarColor,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${currentPage + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = " of ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$totalPages",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
