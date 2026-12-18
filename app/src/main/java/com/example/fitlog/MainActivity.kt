package com.example.fitlog

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.fitlog.ui.FitLogApp
import com.example.fitlog.ui.theme.FitLogTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uiPrefs = getSharedPreferences("fitlog_ui_prefs", Context.MODE_PRIVATE)
        val initialDark = uiPrefs.getBoolean("dark_theme", false)

        applySystemBars(initialDark)

        setContent {
            var isDarkTheme by rememberSaveable { mutableStateOf(initialDark) }

            LaunchedEffect(isDarkTheme) {
                applySystemBars(isDarkTheme)
            }

            FitLogTheme(darkTheme = isDarkTheme) {
                FitLogApp(
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = {
                        val next = !isDarkTheme
                        isDarkTheme = next
                        uiPrefs.edit().putBoolean("dark_theme", next).apply()
                    }
                )
            }
        }
    }

    private fun applySystemBars(dark: Boolean) {
        if (dark) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            )
        }
    }
}
