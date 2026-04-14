package com.fourdevs.scanvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.viewmodel.DocumentSortOption
import com.fourdevs.scanvault.viewmodel.DocumentsUiState
import com.fourdevs.scanvault.viewmodel.DocumentsViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Sort

private val categories = listOf("All", "Work", "Personal", "Finance", "Legal")

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(padding: PaddingValues, viewModel: DocumentsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val ui = state) {
        DocumentsUiState.Loading -> Text("Loading...", modifier = Modifier.padding(24.dp))
        is DocumentsUiState.Error -> Text(ui.message, modifier = Modifier.padding(24.dp))
        is DocumentsUiState.Success -> {
            var query by remember { mutableStateOf("") }
            var sortExpanded by remember { mutableStateOf(false) }
            var categoryExpanded by remember { mutableStateOf(false) }

            ColumnContainer(padding = padding) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            viewModel.setQuery(it)
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Search OCR / title") },
                    )
                    IconButton(onClick = { sortExpanded = true }) { Icon(Icons.Default.Sort, contentDescription = "Sort") }
                    IconButton(onClick = viewModel::toggleLayout) {
                        Icon(if (ui.isGrid) Icons.Default.List else Icons.Default.GridView, contentDescription = "Toggle layout")
                    }
                }

                Box {
                    FilterChip(
                        selected = true,
                        onClick = { categoryExpanded = true },
                        label = { Text("Category: ${ui.selectedCategory}") },
                    )
                    DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category) },
                                onClick = {
                                    categoryExpanded = false
                                    viewModel.selectCategory(category)
                                },
                            )
                        }
                    }
                }

                DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                    DocumentSortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                sortExpanded = false
                                viewModel.selectSort(option)
                            },
                        )
                    }
                }

                if (ui.isGrid) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(ui.documents, key = { it.id }) { doc ->
                            SwipeableDocumentCard(
                                title = doc.title,
                                onDismissed = { viewModel.moveToTrash(doc) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(ui.documents, key = { it.id }) { doc ->
                            SwipeableDocumentCard(
                                title = doc.title,
                                onDismissed = { viewModel.moveToTrash(doc) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnContainer(padding: PaddingValues, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = { content() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableDocumentCard(
    title: String,
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { it * 0.4f },
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDismissed()
            }
            value == SwipeToDismissBoxValue.EndToStart
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            AnimatedVisibility(visible = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                }
            }
        },
    ) {
        Card(modifier = modifier.fillMaxWidth()) {
            Text(title, modifier = Modifier.padding(16.dp))
        }
    }
}
