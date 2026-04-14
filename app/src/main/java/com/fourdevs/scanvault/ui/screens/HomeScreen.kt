package com.fourdevs.scanvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.ui.components.ShimmerLine
import com.fourdevs.scanvault.ui.components.StorageStatCard
import com.fourdevs.scanvault.viewmodel.HomeUiState
import com.fourdevs.scanvault.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(padding: PaddingValues, viewModel: HomeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var searchText by remember { mutableStateOf("") }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.padding(padding).nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("ScanVault") },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { insets ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search recent scans") },
                )
            }

            when (val ui = state) {
                HomeUiState.Loading -> {
                    item { ShimmerLine() }
                    items(4) { ShimmerLine(modifier = Modifier.fillMaxWidth()) }
                }

                is HomeUiState.Success -> {
                    item {
                        StorageStatCard(
                            totalMb = ui.storageStats.totalMb.toInt(),
                            usedMb = ui.storageStats.appUsedMb.toInt(),
                        )
                    }
                    item { Text("Recent Scans") }
                    val filtered = ui.recent.filter {
                        searchText.isBlank() || it.title.contains(searchText, ignoreCase = true) ||
                            it.ocrText.contains(searchText, ignoreCase = true)
                    }
                    items(filtered, key = { it.id }) { document ->
                        Card(
                            colors = CardDefaults.cardColors(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(document.title)
                                Text("${document.pageCount} pages • ${document.fileSize / 1024} KB")
                            }
                        }
                    }
                }

                is HomeUiState.Error -> item { Text(ui.message) }
            }
        }
    }
}
