package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthGateViewModel
import com.example.ui.SchoolMainShell
import com.example.ui.screens.AuthRoleScreen
import com.example.ui.theme.SchoolManageTheme
import com.example.viewmodel.SchoolUiViewModel

class MainActivity : ComponentActivity() {
    private var latestIntentState by mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        latestIntentState = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        latestIntentState = intent
        enableEdgeToEdge()
        setContent {
            val authGateViewModel: AuthGateViewModel = viewModel()
            val authState by authGateViewModel.authState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()

            LaunchedEffect(Unit) {
                authGateViewModel.tryAutoSignIn(this@MainActivity)
            }

            LaunchedEffect(latestIntentState) {
                authGateViewModel.handleIncomingAuthIntent(latestIntentState)
            }

            val firebaseUser = authState.firebaseUser
            val verifiedStaff = authState.verifiedStaff

            if (firebaseUser == null || verifiedStaff == null) {
                val previewViewModel: SchoolUiViewModel = viewModel(key = "auth_gate_preview")
                val previewState by previewViewModel.uiState.collectAsStateWithLifecycle()
                val effectiveDark = previewState.themeMode.resolveDark(systemDark)

                SchoolManageTheme(darkTheme = effectiveDark, dynamicColor = true) {
                    AuthRoleScreen(
                        state = previewState,
                        authState = authState,
                        isDarkTheme = effectiveDark,
                        onToggleTheme = { previewViewModel.toggleDarkTheme(systemDark) },
                        onSendEmailLink = { authGateViewModel.sendEmailSignInLink(it) },
                        onVerifyEmailLink = { email, link -> authGateViewModel.verifyPastedEmailLink(email, link) },
                        onResetEmailLink = { authGateViewModel.resetEmailLink() },
                        onGoogleSignInClick = { authGateViewModel.signInWithGoogle(this@MainActivity) },
                        onDismissError = { authGateViewModel.clearError() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                key(firebaseUser.uid) {
                    val schoolViewModel: SchoolUiViewModel = viewModel(key = firebaseUser.uid)
                    val state by schoolViewModel.uiState.collectAsStateWithLifecycle()
                    val effectiveDark = state.themeMode.resolveDark(systemDark)

                    LaunchedEffect(firebaseUser.uid, verifiedStaff.email) {
                        schoolViewModel.attachSignedInStaff(verifiedStaff, firebaseUser.uid)
                    }

                    LaunchedEffect(latestIntentState?.data) {
                        val data = latestIntentState?.data
                        if (data?.scheme == "schoolmanage") {
                            when (data.host) {
                                "result" -> schoolViewModel.openSubScreen(com.example.model.SubScreen.RESULT_PUBLICATION)
                                "admission" -> schoolViewModel.openSubScreen(com.example.model.SubScreen.ADMISSION_WIZARD)
                            }
                        }
                    }

                    SchoolManageTheme(darkTheme = effectiveDark, dynamicColor = true) {
                        SchoolMainShell(
                            viewModel = schoolViewModel,
                            onLogout = {
                                authGateViewModel.signOut(this@MainActivity) {
                                    schoolViewModel.detachSyncListeners()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
