package com.fourdevs.scanvault.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.viewmodel.DocumentsUiState
import com.fourdevs.scanvault.viewmodel.DocumentsViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DocumentsScreen(padding: PaddingValues, viewModel: DocumentsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val ui = state) {
        DocumentsUiState.Loading -> Text("Loading...", modifier = Modifier.padding(24.dp))
        is DocumentsUiState.Error -> Text(ui.message, modifier = Modifier.padding(24.dp))
        is DocumentsUiState.Success -> {
            if (ui.isGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(ui.documents, key = { it.id }) { doc ->
                        Card(modifier = Modifier.fillMaxWidth().animateItem().clickable { }) {
                            Text(doc.title, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(ui.documents, key = { it.id }) { doc ->
                        Card(modifier = Modifier.fillMaxWidth().animateItem().clickable { }) {
                            Text(doc.title, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }
        }
    }
}
