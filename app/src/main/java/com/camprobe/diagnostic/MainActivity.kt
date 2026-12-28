package com.camprobe.diagnostic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.camprobe.diagnostic.ui.navigation.CamProbeRoot
import com.camprobe.diagnostic.ui.theme.CamProbeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CamProbeTheme {
                CamProbeRoot()
            }
        }
    }
}
