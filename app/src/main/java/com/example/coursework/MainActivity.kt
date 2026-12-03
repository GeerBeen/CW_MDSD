package com.example.coursework

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.coursework.data.local.AppDatabase
import com.example.coursework.data.local.SettingsPreferences
import com.example.coursework.data.repository.EnergyRepository
import com.example.coursework.ui.navigation.AppNavHost
import com.example.coursework.ui.theme.CourseWorkTheme
import com.example.coursework.ui.viewmodel.EnergyViewModel

class MainActivity : ComponentActivity() {

    private val repository by lazy {
        val db = AppDatabase.getInstance(applicationContext)
        val prefs = SettingsPreferences(applicationContext)
        EnergyRepository(db, prefs)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CourseWorkTheme(darkTheme = false) {
                val vm: EnergyViewModel = viewModel(
                    factory = EnergyViewModel.Factory(repository)
                )
                AppNavHost(viewModel = vm)
            }
        }
    }
}
