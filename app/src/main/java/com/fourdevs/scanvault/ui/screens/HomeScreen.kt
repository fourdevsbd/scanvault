package com.fourdevs.scanvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.ui.components.*
import com.fourdevs.scanvault.ui.theme.*
import com.fourdevs.scanvault.viewmodel.HomeUiState
import com.fourdevs.scanvault.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    paddingValues: PaddingValues,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Unique gradient LargeTopAppBar
        LargeTopAppBar(
            title = {
                Column {
                    Text(
                        "ScanVault",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        "Secure Document Vault",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = { /* e.g., open drawer */ }) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                }
            },
            actions = {
                IconButton(onClick = { /* sync */ }) {
                    Icon(Icons.Default.Sync, contentDescription = "Sync", tint = Color.White)
                }
                IconButton(onClick = { /* settings */ }) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.largeTopAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White
            ),
            modifier = Modifier.background(
                Brush.horizontalGradient(
                    colors = listOf(BrandBlue, BrandIndigo, BrandPurple)
                )
            ),
            scrollBehavior = scrollBehavior
        )

        when (val ui = state) {
            HomeUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        ShimmerLine(modifier = Modifier.width(200.dp))
                    }
                }
            }
            is HomeUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GlassCard(title = "Oops!", subtitle = ui.message) {
                        Button(onClick = viewModel::refresh) { Text("Try Again") }
                    }
                }
            }
            is HomeUiState.Success -> {
                val filteredDocs = ui.recent.filter {
                    searchQuery.isBlank() ||
                            it.title.contains(searchQuery, ignoreCase = true) ||
                            it.ocrText.contains(searchQuery, ignoreCase = true)
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = 0.dp,
                            bottom = paddingValues.calculateBottomPadding(),
                            start = 16.dp,
                            end = 16.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    item {
                        PremiumSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Search documents or OCR text...",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        StorageOverviewCard(
                            usedMb = ui.storageStats.appUsedMb.toInt(),
                            totalMb = ui.storageStats.totalMb.toInt()
                        )
                    }
                    item {
                        StatsGrid(
                            weeklyScans = ui.weeklyScanCount,
                            wordsExtracted = ui.totalWordsExtracted,
                            syncStatus = ui.syncStatus
                        )
                    }
                    item {
                        Text(
                            "Recent Documents",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    if (filteredDocs.isEmpty()) {
                        item { EmptyDocumentsState(searchQuery.isNotBlank()) }
                    } else {
                        items(filteredDocs, key = { it.id }) { doc ->
                            PremiumDocumentCard(
                                title = doc.title,
                                subtitle = "${doc.pageCount} pages • ${doc.fileSize / 1024} KB",
                                synced = doc.isSynced
                            )
                        }
                    }
                }
            }
        }
    }
}

// Existing helper composables (unchanged)
@Composable
private fun StorageOverviewCard(usedMb: Int, totalMb: Int) {
    GlassCard(
        title = "Storage Overview",
        subtitle = "$usedMb MB used of $totalMb MB",
        icon = Icons.Default.Storage
    ) {
        val progress = if (totalMb == 0) 0f else usedMb.toFloat() / totalMb.toFloat()
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(100.dp)),
            color = BrandBlue,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun StatsGrid(weeklyScans: Int, wordsExtracted: Int, syncStatus: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Description,
                title = "Weekly Scans",
                value = "$weeklyScans",
                gradient = listOf(BrandBlue, BrandIndigo)
            )
            MiniStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Analytics,
                title = "OCR Words",
                value = "$wordsExtracted",
                gradient = listOf(BrandIndigo, BrandPurple)
            )
        }
        MiniStatCard(
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Default.CloudDone,
            title = "Cloud Sync",
            value = syncStatus,
            gradient = listOf(SuccessGreen, BrandBlue)
        )
    }
}

@Composable
private fun MiniStatCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    gradient: List<Color>
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color.White)
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PremiumDocumentCard(title: String, subtitle: String, synced: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AssistChip(
                onClick = {},
                label = { Text(if (synced) "Synced" else "Pending") },
                leadingIcon = {
                    Icon(Icons.Default.CloudDone, null, modifier = Modifier.size(18.dp))
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (synced) SuccessGreen.copy(alpha = 0.12f) else WarningOrange.copy(alpha = 0.12f),
                    labelColor = if (synced) SuccessGreen else WarningOrange
                )
            )
        }
    }
}

@Composable
private fun EmptyDocumentsState(isSearchActive: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                if (isSearchActive) Icons.Default.Search else Icons.Default.Storage,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                if (isSearchActive) "No matching documents" else "No Documents Found",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                if (isSearchActive) "Try a different keyword" else "Start scanning to build your digital vault.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}