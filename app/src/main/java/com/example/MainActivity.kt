package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ui.LuachApp
import com.example.ui.LuachViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.GoogleSignInHelper
import com.example.ui.theme.LuachTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LuachAuthGate(activity = this)
        }
    }
}

@Composable
private fun LuachAuthGate(activity: ComponentActivity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            isSigningIn = true
            GoogleSignInHelper.attemptAutoSignIn(activity)
            isSigningIn = false
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        LuachTheme {
            AuthScreen(
                isSigningIn = isSigningIn,
                errorMessage = authError,
                onSignInWithGoogle = {
                    scope.launch {
                        isSigningIn = true
                        authError = null
                        val res = GoogleSignInHelper.signInInteractive(activity)
                        isSigningIn = false
                        res.onFailure { err ->
                            authError = err.message
                        }
                    }
                }
            )
        }
    } else {
        key(signedInUser.uid) {
            val vm: LuachViewModel = viewModel(
                key = signedInUser.uid,
                factory = viewModelFactory {
                    initializer {
                        LuachViewModel(
                            application = activity.application,
                            uid = signedInUser.uid
                        )
                    }
                }
            )
            LuachApp(
                viewModel = vm,
                userDisplayName = signedInUser.displayName.orEmpty(),
                userEmail = signedInUser.email.orEmpty(),
                onSignOut = {
                    scope.launch {
                        GoogleSignInHelper.signOut(context)
                    }
                }
            )
        }
    }
}
