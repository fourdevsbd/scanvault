package com.fourdevs.scanvault

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.fourdevs.scanvault.data.preferences.PreferencesManager
import com.fourdevs.scanvault.security.BiometricHelper
import com.fourdevs.scanvault.ui.navigation.ScanVaultNavHost
import com.fourdevs.scanvault.ui.theme.ScanVaultTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    @Inject
    lateinit var biometricHelper: BiometricHelper

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        askNotificationPermission()

        setContent {
            val darkMode by preferencesManager.darkMode.collectAsState(initial = false)
            var isAuthenticated by remember { mutableStateOf(false) }
            var showBiometricPrompt by remember { mutableStateOf(true) }

            LaunchedEffect(showBiometricPrompt) {
                if (showBiometricPrompt && biometricHelper.isAvailable()) {
                    biometricHelper.showBiometricPrompt(
                        activity = this@MainActivity,
                        onSuccess = {
                            isAuthenticated = true
                            showBiometricPrompt = false
                        },
                        onError = { _, _ ->
                            showBiometricPrompt = false
                            // Optionally set isAuthenticated = true to allow access
                        }
                    )
                } else {
                    isAuthenticated = true
                    showBiometricPrompt = false
                }
            }

            ScanVaultTheme(darkTheme = darkMode) {
                if (isAuthenticated) {
                    ScanVaultNavHost()
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}