package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.ui.components.MotopediaSplashScreen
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

    setContent { MotopediaLaunch(viewModel = viewModel) }
  }
}

@Composable
private fun MotopediaLaunch(viewModel: MotopediaViewModel) {
  var showSplash by remember { mutableStateOf(true) }

  Box(modifier = Modifier.fillMaxSize()) {
    MotopediaApp(viewModel = viewModel)
    AnimatedVisibility(
      visible = showSplash,
      exit = fadeOut(animationSpec = tween(durationMillis = 240)),
    ) {
      MotopediaSplashScreen(onFinished = { showSplash = false })
    }
  }
}
