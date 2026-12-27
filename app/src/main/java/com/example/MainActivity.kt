package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine.ai.configureAppCheck
import com.example.ui.GameViewModel
import com.example.ui.WildWorldApp
import com.example.ui.theme.WildWorldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            WildWorldTheme {
                val vm: GameViewModel = viewModel()
                WildWorldApp(viewModel = vm)
            }
        }
    }
}
