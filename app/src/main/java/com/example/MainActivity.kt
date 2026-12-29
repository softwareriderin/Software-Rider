package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.HOME_URL
import com.example.ui.SoftwareRiderApp
import com.example.ui.isSoftwareRiderHost
import com.example.ui.theme.SoftwareRiderTheme

class MainActivity : ComponentActivity() {

    private var targetUrl by mutableStateOf(HOME_URL)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        targetUrl = extractSafeUrl(intent) ?: HOME_URL

        setContent {
            SoftwareRiderTheme {
                SoftwareRiderApp(initialUrl = targetUrl)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSafeUrl(intent)?.let { incoming ->
            targetUrl = incoming
        }
    }

    private fun extractSafeUrl(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val scheme = data.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        return if (isSoftwareRiderHost(data)) data.toString() else null
    }
}
