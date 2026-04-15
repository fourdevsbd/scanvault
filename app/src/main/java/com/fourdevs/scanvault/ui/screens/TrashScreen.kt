package com.fourdevs.scanvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.ui.components.EmptyStateView
import com.fourdevs.scanvault.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    paddingValues: PaddingValues,
    viewModel: TrashViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Trash") },
            navigationIcon = {
                IconButton(onClick = { /* empty */ }) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        when (val ui = state) {
            TrashUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is TrashUiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(ui.message)
            }
            is TrashUiState.Success -> {
                if (ui.documents.isEmpty()) {
                    EmptyStateView(
                        title = "Trash Empty",
                        subtitle = "Deleted documents will appear here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = paddingValues.calculateBottomPadding()
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(ui.documents) { doc ->
                            ElevatedCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.title)
                                        Text(
                                            "${doc.pageCount} pages",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { viewModel.restore(doc) }) {
                                            Icon(Icons.Default.Restore, null)
                                        }
                                        IconButton(onClick = { viewModel.deletePermanently(doc) }) {
                                            Icon(Icons.Default.DeleteForever, null)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}