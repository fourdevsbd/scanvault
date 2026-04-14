package com.fourdevs.scanvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fourdevs.scanvault.ui.navigation.ScanVaultNavHost
import com.fourdevs.scanvault.ui.theme.ScanVaultTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScanVaultTheme {
                ScanVaultNavHost()
            }
        }
    }
}
