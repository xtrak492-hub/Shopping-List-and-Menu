package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppPreferences
import com.example.data.BasketDatabase
import com.example.data.FirestoreShoppingRepository
import com.example.data.ShoppingRepository
import com.example.ui.BasketApp
import com.example.ui.BasketViewModel
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.ModeChooserScreen
import com.example.ui.theme.BasketGridTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val preferences = AppPreferences(applicationContext)
        val localDatabase = BasketDatabase.getInstance(applicationContext)
        val localRepository = ShoppingRepository(localDatabase.shoppingDao())

        setContent {
            BasketGridTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                var hasChosenMode by remember { mutableStateOf(preferences.hasChosenMode()) }
                var isOnlineMode by remember { mutableStateOf(preferences.isOnlineMode()) }
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose {
                        Firebase.auth.removeAuthStateListener(listener)
                    }
                }

                when {
                    !hasChosenMode -> {
                        ModeChooserScreen(
                            onChooseOffline = {
                                preferences.setMode(online = false)
                                isOnlineMode = false
                                hasChosenMode = true
                            },
                            onChooseOnline = {
                                preferences.setMode(online = true)
                                isOnlineMode = true
                                hasChosenMode = true
                            },
                        )
                    }

                    !isOnlineMode -> {
                        key("offline_local") {
                            val offlineViewModel: BasketViewModel = viewModel(
                                key = "offline_local",
                                factory = viewModelFactory {
                                    addInitializer(BasketViewModel::class) {
                                        BasketViewModel(
                                            repository = localRepository,
                                            isOnlineMode = false,
                                        )
                                    }
                                },
                            )
                            BasketApp(
                                viewModel = offlineViewModel,
                                onSwitchMode = { hasChosenMode = false },
                                onSignOut = null,
                            )
                        }
                    }

                    currentUser == null -> {
                        GoogleAuthScreen(
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                            },
                            onSwitchOffline = {
                                preferences.setMode(online = false)
                                isOnlineMode = false
                                hasChosenMode = true
                            },
                        )
                    }

                    else -> {
                        val user = currentUser!!
                        val uid = user.uid
                        key(uid) {
                            val cloudRepository = remember(uid) {
                                val db = FirebaseFirestore.getInstance(
                                    context.applicationContext.getString(R.string.firestore_database_id),
                                )
                                FirestoreShoppingRepository(db)
                            }
                            val onlineViewModel: BasketViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    addInitializer(BasketViewModel::class) {
                                        BasketViewModel(
                                            repository = cloudRepository,
                                            isOnlineMode = true,
                                            signedInEmail = user.email,
                                        )
                                    }
                                },
                            )
                            BasketApp(
                                viewModel = onlineViewModel,
                                onSwitchMode = { hasChosenMode = false },
                                onSignOut = {
                                    signOutFromGoogle(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = {
                                            currentUser = null
                                        },
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
