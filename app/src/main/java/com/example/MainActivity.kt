package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.IndoorCricketApp
import com.example.ui.theme.IndoorCricketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0A0F16")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#131B26"))
        )
        setContent {
            IndoorCricketTheme {
                IndoorCricketApp()
            }
        }
    }
}
