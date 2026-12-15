package com.example.payreminder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.payreminder.ui.navigation.PayReminderApp
import com.example.payreminder.ui.theme.PayreminderTheme
import com.example.payreminder.ui.viewmodel.MainViewModel
import com.example.payreminder.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PayReminderApplication).container
        setContent {
            PayreminderTheme {
                val mainViewModel: MainViewModel = viewModel(
                    factory = MainViewModelFactory(
                        repository = container.repository,
                        settingsStore = container.settingsStore,
                    ),
                )
                PayReminderApp(viewModel = mainViewModel)
            }
        }
    }
}
