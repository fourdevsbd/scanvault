package com.fourdevs.scanvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourdevs.scanvault.data.preferences.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val preferences: PreferencesManager
) : ViewModel() {

    val darkMode = preferences.darkMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )
    val ocrScript = preferences.ocrScript.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "latin"
    )
    val cloudSync = preferences.cloudSync.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )
    val notificationsEnabled = preferences.notificationsEnabled.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )
    val lastSyncTime = preferences.lastSyncTime.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0L
    )

    fun setDarkMode(enabled: Boolean) = viewModelScope.launch {
        preferences.setDarkMode(enabled)
    }
    fun setOcrScript(script: String) = viewModelScope.launch {
        preferences.setOcrScript(script)
    }
    fun setCloudSync(enabled: Boolean) = viewModelScope.launch {
        preferences.setCloudSync(enabled)
    }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setNotificationsEnabled(enabled)
    }
}