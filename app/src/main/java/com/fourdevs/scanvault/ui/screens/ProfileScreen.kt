package com.fourdevs.scanvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.core.ocr.OcrScript
import com.fourdevs.scanvault.ui.components.*
import com.fourdevs.scanvault.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    paddingValues: PaddingValues,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val cloudSync by viewModel.cloudSync.collectAsStateWithLifecycle()
    val notifications by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val ocrScript by viewModel.ocrScript.collectAsStateWithLifecycle()
    val selectedScript = OcrScript.fromValue(ocrScript)
    val haptic = LocalHapticFeedback.current

    var showScriptDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Profile & Settings") },
            navigationIcon = {
                IconButton(onClick = { /* nothing */ }) {
                    Icon(Icons.Default.Person, contentDescription = null)
                }
            },
            actions = {
                IconButton(onClick = { /* help */ }) {
                    Icon(Icons.Default.Help, contentDescription = "Help")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = paddingValues.calculateBottomPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(
                    title = "Settings",
                    subtitle = "Customize your ScanVault experience"
                ) {}
            }
            item {
                SettingRow(
                    title = "Dark Mode",
                    subtitle = "Use dark theme",
                    icon = Icons.Default.DarkMode,
                    trailing = {
                        Switch(
                            checked = darkMode,
                            onCheckedChange = {
                                viewModel.setDarkMode(it)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        )
                    }
                )
            }
            item {
                SettingRow(
                    title = "Cloud Sync",
                    subtitle = "Backup documents automatically",
                    icon = Icons.Default.CloudSync,
                    trailing = {
                        Switch(
                            checked = cloudSync,
                            onCheckedChange = {
                                viewModel.setCloudSync(it)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        )
                    }
                )
            }
            item {
                SettingRow(
                    title = "Notifications",
                    subtitle = "Sync and reminder alerts",
                    icon = Icons.Default.Notifications,
                    trailing = {
                        Switch(
                            checked = notifications,
                            onCheckedChange = {
                                viewModel.setNotificationsEnabled(it)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        )
                    }
                )
            }
            item {
                SettingRow(
                    title = "OCR Language",
                    subtitle = selectedScript.displayName,
                    icon = Icons.Default.Language,
                    onClick = { showScriptDialog = true }
                )
            }
        }
    }

    if (showScriptDialog) {
        AlertDialog(
            onDismissRequest = { showScriptDialog = false },
            title = { Text("Select OCR Script") },
            text = {
                Column {
                    OcrScript.entries.forEach { script ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setOcrScript(script.value)
                                    showScriptDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (script == selectedScript),
                                onClick = {
                                    viewModel.setOcrScript(script.value)
                                    showScriptDialog = false
                                }
                            )
                            Text(script.displayName, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScriptDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}