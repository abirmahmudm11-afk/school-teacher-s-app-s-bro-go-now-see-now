package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SchoolMainShell
import com.example.ui.theme.SchoolManageTheme
import com.example.viewmodel.SchoolUiViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val schoolViewModel: SchoolUiViewModel = viewModel()
            val state by schoolViewModel.uiState.collectAsStateWithLifecycle()
            SchoolManageTheme(darkTheme = state.isDarkTheme) {
                SchoolMainShell(viewModel = schoolViewModel)
            }
        }
    }
}
