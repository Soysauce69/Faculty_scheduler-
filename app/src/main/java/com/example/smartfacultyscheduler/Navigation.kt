package com.example.smartfacultyscheduler

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.smartfacultyscheduler.ui.screens.LoginScreen
import com.example.smartfacultyscheduler.ui.main.MainScreen
import com.example.smartfacultyscheduler.ui.viewmodel.AuthViewModel

@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(Login)
  val authViewModel: AuthViewModel = viewModel()

  NavDisplay(
    backStack = backStack,
    onBack = { 
      if (backStack.size > 1) {
        backStack.removeLastOrNull() 
      }
    },
    entryProvider =
      entryProvider {
        entry<Login> {
          LoginScreen(
            authViewModel = authViewModel,
            onLoginSuccess = {
              backStack.add(Main)
            },
            modifier = Modifier.fillMaxSize()
          )
        }
        entry<Main> {
          MainScreen(
            authViewModel = authViewModel,
            onLogout = {
              backStack.removeLastOrNull()
            },
            modifier = Modifier.fillMaxSize()
          )
        }
      },
  )
}
