package com.recess.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.recess.app.ui.RecessApp
import com.recess.app.ui.theme.RecessTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as RecessApplication).container
        setContent {
            RecessTheme { RecessApp(container) }
        }
    }
}
