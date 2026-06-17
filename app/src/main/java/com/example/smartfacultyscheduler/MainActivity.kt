package com.example.smartfacultyscheduler

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.smartfacultyscheduler.data.repository.RepositoryProvider
import com.example.smartfacultyscheduler.theme.SmartFacultySchedulerTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Initialize data repositories (enables transparent mock fallback and Firestore setup)
    RepositoryProvider.initialize(applicationContext)

    enableEdgeToEdge()
    setContent {
      SmartFacultySchedulerTheme { Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { MainNavigation() } }
    }
  }
}
