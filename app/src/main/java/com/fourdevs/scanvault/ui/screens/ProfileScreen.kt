package com.fourdevs.scanvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourdevs.scanvault.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(padding: PaddingValues, viewModel: ProfileViewModel) {
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val cloudSync by viewModel.cloudSync.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings")
        Text("Dark mode")
        Switch(checked = darkMode, onCheckedChange = viewModel::setDarkMode)
        Text("Cloud Sync")
        Switch(checked = cloudSync, onCheckedChange = viewModel::setCloudSync)
        Text("OCR language: ${viewModel.ocrLanguage.collectAsStateWithLifecycle().value}")
    }
}
