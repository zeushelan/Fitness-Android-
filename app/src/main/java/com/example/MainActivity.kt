package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CampusFitRepository
import com.example.ui.CampusFitApp
import com.example.ui.CampusFitViewModel
import com.example.ui.theme.CampusFitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        val repository = CampusFitRepository.fromContext(applicationContext)
        setContent {
            CampusFitTheme {
                val campusFitViewModel: CampusFitViewModel = viewModel(
                    factory = CampusFitViewModel.Factory(repository)
                )
                CampusFitApp(viewModel = campusFitViewModel)
            }
        }
    }
}
