package com.sethlen.voynelo // pragma: allowlist secret

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sethlen.voynelo.ui.VoyneloAppRoot // pragma: allowlist secret
import com.sethlen.voynelo.ui.theme.VoyneloTheme // pragma: allowlist secret

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoyneloTheme { // pragma: allowlist secret
                VoyneloAppRoot() // pragma: allowlist secret
            }
        }
    }
}
