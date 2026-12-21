package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf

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

            var initAttempt by remember { mutableIntStateOf(0) }
            val firebaseAuth = remember(initAttempt) {
                if (FirebaseApp.getApps(applicationContext).isNotEmpty()) {
                    runCatching { Firebase.auth }.getOrNull()
                } else {
                    null
                }
            }

            val authUser by remember(firebaseAuth) {
                firebaseAuth?.authStateFlow() ?: flowOf(null)
            }.collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (savedThemeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> systemDark
            }

            CreatorGrowthTheme(darkTheme = darkTheme) {
                if (firebaseAuth == null) {
                    FirebaseConfigMissingScreen(
                        onRetry = {
                            configureAppCheck(this@MainActivity, intent)
                            initAttempt += 1
                        }
                    )
                } else {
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
}

@Composable
private fun FirebaseConfigMissingScreen(onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = stringResource(R.string.firebase_config_missing_title),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = stringResource(R.string.firebase_config_missing_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.firebase_config_missing_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("firebase_retry_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.firebase_config_missing_retry))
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
