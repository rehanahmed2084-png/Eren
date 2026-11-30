package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.FaceboteDatabase
import com.example.data.local.ThemePreferences
import com.example.data.repository.FaceboteRepository
import com.example.ui.FaceboteApp
import com.example.ui.viewmodel.FaceboteViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = FaceboteDatabase.getInstance(applicationContext)
        val themePreferences = ThemePreferences(applicationContext)
        val repository = FaceboteRepository(
            appContext = applicationContext,
            dao = db.faceboteDao(),
            themePreferences = themePreferences,
        )

        setContent {
            val viewModel: FaceboteViewModel = viewModel(
                factory = FaceboteViewModel.Factory(repository)
            )
            FaceboteApp(viewModel = viewModel)
        }
    }
}
