package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.ClassroomRepository
import com.example.ui.ClassroomViewModel
import com.example.ui.CloudUiState
import com.example.ui.SavoirApp
import com.example.ui.SavoirViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.RegistrationScreen
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.theme.SavoirTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SavoirTheme {
                SavoirRoot()
            }
        }
    }
}

@Composable
private fun SavoirRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Participant"
        val handleSignOut: () -> Unit = {
            signOutFromGoogle(
                credentialManager = credentialManager,
                scope = scope,
                onSignOutComplete = { currentUser = null },
            )
        }
        key(uid) {
            val savoirViewModel: SavoirViewModel = viewModel()
            val classroomViewModel: ClassroomViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY manquant dans CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        ClassroomViewModel(
                            repository = ClassroomRepository(db),
                            currentUserId = uid,
                            defaultDisplayName = displayName,
                            userEmail = user.email,
                            isEmailVerified = user.isEmailVerified,
                        )
                    }
                }
            )
            val profileState by classroomViewModel.profileState.collectAsStateWithLifecycle()
            val isBusy by classroomViewModel.isBusy.collectAsStateWithLifecycle()
            val profileError by classroomViewModel.profileError.collectAsStateWithLifecycle()

            when (val state = profileState) {
                is CloudUiState.Loading -> {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Chargement de votre dossier d’inscription…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                is CloudUiState.Error -> {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Button(onClick = handleSignOut) {
                                    Text("Changer de compte")
                                }
                            }
                        }
                    }
                }

                is CloudUiState.Success -> {
                    val profile = state.data
                    if (profile == null || !profile.hasCompleteRegistration()) {
                        RegistrationScreen(
                            initialProfile = profile,
                            defaultFullName = displayName,
                            isBusy = isBusy,
                            errorMessage = profileError,
                            onSubmit = { fullName, age, city, neighborhood, employmentStatus, profession, maritalStatus, role, itTrack, mathLevel, physicsLevel ->
                                classroomViewModel.saveFullProfile(
                                    fullName = fullName,
                                    age = age,
                                    city = city,
                                    neighborhood = neighborhood,
                                    employmentStatus = employmentStatus,
                                    profession = profession,
                                    maritalStatus = maritalStatus,
                                    role = role,
                                    itTrack = itTrack,
                                    mathLevel = mathLevel,
                                    physicsLevel = physicsLevel,
                                )
                            },
                            onSignOut = handleSignOut,
                        )
                    } else {
                        SavoirApp(
                            viewModel = savoirViewModel,
                            classroomViewModel = classroomViewModel,
                            userProfile = profile,
                            userDisplayName = profile.effectiveName.ifBlank { displayName },
                            userEmail = user.email,
                            onSignOut = handleSignOut,
                        )
                    }
                }
            }
        }
    }
}
