package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.data.remote.ServiceLocator
import com.example.ui.CreatorGrowthApp
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.CreatorGrowthTheme
import com.example.ui.viewmodel.CreatorViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must configure App Check BEFORE any Firebase AI or Firestore calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val localPrefs = remember(applicationContext) {
                ServiceLocator.localPrefs(applicationContext)
            }
            val savedThemeMode by localPrefs.themeModeFlow.collectAsStateWithLifecycle("SYSTEM")
            val savedLanguageCode by localPrefs.languageCodeFlow.collectAsStateWithLifecycle("en")
            val authUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (savedThemeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> systemDark
            }

            CreatorGrowthTheme(darkTheme = darkTheme) {
                val currentUser = authUser
                if (currentUser == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    key(currentUser.uid) {
                        val creatorViewModel: CreatorViewModel = viewModel(
                            key = currentUser.uid,
                            factory = CreatorViewModel.provideFactory(
                                context = applicationContext,
                                currentUserId = currentUser.uid,
                                displayName = currentUser.displayName ?: "Creator",
                                email = currentUser.email,
                                photoUrl = currentUser.photoUrl?.toString()
                            )
                        )
                        val profileState by creatorViewModel.userProfileState.collectAsStateWithLifecycle()
                        val profile = (profileState as? UiState.Success)?.data
                        LaunchedEffect(profile?.darkModePreference) {
                            val remoteMode = profile?.darkModePreference
                            if (!remoteMode.isNullOrBlank() && remoteMode != savedThemeMode) {
                                localPrefs.setThemeMode(remoteMode)
                            }
                        }
                        LaunchedEffect(profile?.languageCode) {
                            val remoteLang = profile?.languageCode
                            if (!remoteLang.isNullOrBlank() && remoteLang != savedLanguageCode) {
                                localPrefs.setLanguageCode(remoteLang)
                            }
                        }

                        CreatorGrowthApp(
                            viewModel = creatorViewModel,
                            fallbackLanguageCode = savedLanguageCode
                        )
                    }
                }
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}
