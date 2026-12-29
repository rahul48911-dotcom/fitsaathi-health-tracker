package com.fitsaathi.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.fitsaathi.health.data.HealthConnectManager
import com.fitsaathi.health.data.LocalDatabase
import com.fitsaathi.health.ui.FitSaathiApp
import com.fitsaathi.health.ui.theme.FitSaathiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = LocalDatabase(applicationContext)
        val healthConnect = HealthConnectManager(applicationContext)
        setContent {
            FitSaathiTheme {
                FitSaathiApp(db = db, healthConnect = healthConnect)
            }
        }
    }
}
