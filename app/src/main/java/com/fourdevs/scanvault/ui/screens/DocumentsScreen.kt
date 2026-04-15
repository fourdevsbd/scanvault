package com.fourdevs.scanvault.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.core.model.Document
import com.fourdevs.scanvault.ui.components.*
import com.fourdevs.scanvault.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    paddingValues: PaddingValues,
    viewModel: DocumentsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showExportSheet by remember { mutableStateOf<Document?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CenterAlignedTopAppBar(
            title = { Text("My Documents") },
            navigationIcon = {
                IconButton(onClick = { /* optional */ }) {
                    Icon(Icons.Default.Description, contentDescription = null)
                }
            },
            actions = {
                IconButton(onClick = { /* filter */ }) {
                    Icon(Icons.Default.FilterList, contentDescription = "Filter")
                }
                IconButton(onClick = { /* info */ }) {
                    Icon(Icons.Default.Info, contentDescription = "Info")
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            )
        )

        when (val ui = state) {
            DocumentsUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is DocumentsUiState.Error -> EmptyStateView(
                title = "Failed to Load",
                subtitle = ui.message,
                icon = Icons.Default.Error
            )
            is DocumentsUiState.Success -> {
                var query by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = 0.dp,
                            bottom = paddingValues.calculateBottomPadding(),
                            start = 16.dp,
                            end = 16.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PremiumSearchBar(
                        query = query,
                        onQueryChange = { query = it; viewModel.setQuery(it) },
                        placeholder = "Search documents..."
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(48.dp),
                            onClick = { viewModel.toggleLayout() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (ui.isGrid) Icons.Default.List else Icons.Default.GridView,
                                    null
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                viewModel.selectSort(
                                    if (ui.selectedSort == DocumentSortOption.NEWEST)
                                        DocumentSortOption.TITLE
                                    else DocumentSortOption.NEWEST
                                )
                            }
                        ) {
                            Icon(Icons.Default.Sort, null)
                            Spacer(Modifier.width(8.dp))
                            Text(ui.selectedSort.label)
                        }
                    }

                    if (ui.documents.isEmpty()) {
                        EmptyStateView(
                            title = "No Documents",
                            subtitle = "Your scanned files will appear here."
                        )
                    } else {
                        AnimatedContent(targetState = ui.isGrid, label = "layout_switch") { isGrid ->
                            if (isGrid) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(ui.documents, key = { it.id }) { doc ->
                                        DocumentPreviewCard(
                                            title = doc.title,
                                            subtitle = "${doc.pageCount} pages",
                                            isSynced = doc.isSynced,
                                            isFavorite = doc.isFavorite,
                                            isPinned = doc.isPinned,
                                            onExportPdf = { showExportSheet = doc }
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(ui.documents, key = { it.id }) { doc ->
                                        DocumentPreviewCard(
                                            title = doc.title,
                                            subtitle = "${doc.pageCount} pages",
                                            isSynced = doc.isSynced,
                                            isFavorite = doc.isFavorite,
                                            isPinned = doc.isPinned,
                                            onExportPdf = { showExportSheet = doc }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportSheet != null) {
        ModalBottomSheet(onDismissRequest = { showExportSheet = null }) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Export Document", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${showExportSheet!!.title} will be exported as PDF",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        viewModel.exportToPdf(context, showExportSheet!!)
                        showExportSheet = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Confirm Export")
                }
            }
        }
    }
}