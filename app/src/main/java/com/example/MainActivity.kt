package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CourseRepository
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
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val savoirViewModel: SavoirViewModel = viewModel()
            val savoirUiState by savoirViewModel.uiState.collectAsStateWithLifecycle()
            val useDarkTheme = when (savoirUiState.themeMode) {
                CourseRepository.THEME_DARK -> true
                CourseRepository.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }
            SavoirTheme(darkTheme = useDarkTheme) {
                SavoirRoot(savoirViewModel = savoirViewModel)
            }
        }
    }
}

@Composable
private fun SavoirRoot(savoirViewModel: SavoirViewModel) {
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
                    val handleDeleteAccount: () -> Unit = {
                        scope.launch {
                            classroomViewModel.deleteOwnProfileSuspend()
                                .onFailure { savoirViewModel.showMessage("Suppression de la fiche cloud impossible.") }
                            savoirViewModel.wipeAllUserLocalData()
                            try {
                                user.delete().await()
                                currentUser = null
                            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                                savoirViewModel.showMessage("Par sécurité, reconnectez-vous puis supprimez à nouveau votre compte.")
                                handleSignOut()
                            } catch (_: Exception) {
                                handleSignOut()
                            }
                        }
                    }

                    when {
                        profile == null || !profile.hasCompleteRegistration() -> {
                            RegistrationScreen(
                                initialProfile = profile,
                                defaultFullName = displayName,
                                isBusy = isBusy,
                                errorMessage = profileError,
                                onSubmit = { fullName, age, city, neighborhood, employmentStatus, profession, maritalStatus, role, itTrack, mathLevel, physicsLevel, privacyAccepted ->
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
                                        privacyConsentAccepted = privacyAccepted,
                                    )
                                },
                                onSignOut = handleSignOut,
                            )
                        }

                        profile.isSuspended -> {
                            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(28.dp)) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Block,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(56.dp),
                                        )
                                        Text(
                                            text = "Compte suspendu",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Votre accès a été temporairement suspendu par l’administration Savoir. Contactez votre enseignant ou l’administrateur pour réactiver votre compte.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Button(onClick = handleSignOut) {
                                            Text("Se déconnecter")
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            SavoirApp(
                                viewModel = savoirViewModel,
                                classroomViewModel = classroomViewModel,
                                userProfile = profile,
                                userDisplayName = profile.effectiveName.ifBlank { displayName },
                                userEmail = user.email,
                                onSignOut = handleSignOut,
                                onDeleteAccount = handleDeleteAccount,
                            )
                        }
                    }
                }
            }
        }
    }
}
