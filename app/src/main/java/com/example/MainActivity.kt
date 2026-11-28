package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.navigation.FotkulAppRoot
import com.example.core.theme.FotkulTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FotkulApplication
        val container = app.container

        setContent {
            val isDarkMode by container.preferences.isDarkModeFlow
                .collectAsStateWithLifecycle(initialValue = false)

            FotkulTheme(darkTheme = isDarkMode) {
                FotkulAppRoot(container = container)
            }
        }
    }
}
