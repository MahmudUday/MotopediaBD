package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.navigation.MotopediaApp
import com.example.ui.viewmodel.MotopediaViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    val app = application as MotopediaApplication
    val viewModel =
      ViewModelProvider(this, MotopediaViewModel.factory(app.repository))[MotopediaViewModel::class.java]

    setContent { MotopediaApp(viewModel = viewModel) }
  }
}
