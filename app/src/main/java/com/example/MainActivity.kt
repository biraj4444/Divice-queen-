package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.configureAppCheck
import com.example.ui.navigation.DeviceQueenAppShell
import com.example.ui.state.DeviceQueenViewModel
import com.example.ui.theme.DeviceQueenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch Intent before setContent / ViewModels / Firebase calls.
        configureAppCheck(this, intent)

        setContent {
            DeviceQueenTheme {
                val vm: DeviceQueenViewModel = viewModel()
                DeviceQueenAppShell(viewModel = vm)
            }
        }
    }
}
