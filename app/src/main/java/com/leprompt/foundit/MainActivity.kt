package com.leprompt.foundit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.leprompt.foundit.ui.AppViewModelProvider
import com.leprompt.foundit.ui.navigation.FoundItApp
import com.leprompt.foundit.ui.screens.auth.AuthViewModel
import com.leprompt.foundit.ui.theme.FoundItTheme

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FoundItTheme {
                FoundItApp(authViewModel)
            }
        }
    }
}
