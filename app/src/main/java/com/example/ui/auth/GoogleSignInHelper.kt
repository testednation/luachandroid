package com.example.ui.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleSignInHelper {

    suspend fun attemptAutoSignIn(activityContext: Context): Boolean {
        val webClientId = activityContext.getString(R.string.default_web_client_id)
        if (webClientId.isBlank()) return false
        val credentialManager = CredentialManager.create(activityContext)
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activityContext, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.d("Auth", "No previously authorized Google account for silent sign-in")
            false
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Auto sign-in cancelled", e)
            false
        } catch (e: Exception) {
            Log.w("Auth", "Auto sign-in skipped", e)
            false
        }
    }

    suspend fun signInInteractive(activityContext: Context): Result<Unit> {
        val webClientId = activityContext.getString(R.string.default_web_client_id)
        if (webClientId.isBlank()) {
            return Result.failure(IllegalStateException("Google Sign-In client ID is not configured."))
        }
        val credentialManager = CredentialManager.create(activityContext)
        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val result = credentialManager.getCredential(activityContext, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Unsupported credential returned."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google sign-in cancelled by user", e)
            Result.failure(IllegalStateException("Sign-in cancelled."))
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google sign-in failed", e)
            Result.failure(IllegalStateException(e.errorMessage?.toString() ?: "Google sign-in failed. Please try again."))
        } catch (e: Exception) {
            Log.e("Auth", "Firebase sign-in failed", e)
            Result.failure(IllegalStateException(e.message ?: "Unable to complete sign-in."))
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                Firebase.auth.signOut()
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Error clearing credential state on sign-out", e)
            }
        }
    }
}
