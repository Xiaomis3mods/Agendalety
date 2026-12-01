package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    scope.launch {
        performGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            onAuthCancelled = onAuthCancelled
        )
    }
}

fun switchGoogleAccount(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    scope.launch {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w("Auth", "Failed to clear credential state before switch: ${e.message}")
        }
        performGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            onAuthCancelled = onAuthCancelled
        )
    }
}

private suspend fun performGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Falta configuración de Google Sign-In (default_web_client_id)")
        return
    }
    val activity = context as? Activity
    if (activity == null) {
        onAuthError("No se pudo iniciar la ventana de autenticación.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            if (token.isBlank()) {
                onAuthError("Google no devolvió un token válido. Intenta nuevamente.")
                return
            }
            signInWithFirebaseRetry(token)
            onAuthSuccess()
        } else {
            onAuthError("Tipo de credencial inesperado")
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
        onAuthCancelled()
    } catch (e: NoCredentialException) {
        Log.w("Auth", "No Google credentials available: ${e.message}", e)
        onAuthError("No se encontró ninguna cuenta de Google disponible en el dispositivo.")
    } catch (e: FirebaseNetworkException) {
        Log.e("Auth", "Firebase network error during Google Sign-In", e)
        onAuthError("Error de red al conectar con los servidores de Google/Firebase. Revisa tu conexión o VPN e inténtalo de nuevo.")
    } catch (e: FirebaseAuthException) {
        Log.e("Auth", "FirebaseAuthException [${e.errorCode}]: ${e.message}", e)
        val msg = e.message.orEmpty()
        val friendly = if (msg.contains("Json", ignoreCase = true) || e.errorCode == "ERROR_INTERNAL_ERROR") {
            "No se pudo completar la respuesta del servidor de autenticación (${e.errorCode}). Verifica tu conexión a internet o VPN e inténtalo de nuevo."
        } else {
            "Error de autenticación (${e.errorCode}): ${e.localizedMessage ?: "Intenta nuevamente"}"
        }
        onAuthError(friendly)
    } catch (e: Exception) {
        Log.e("Auth", "Google Sign-In failed", e)
        onAuthError(e.localizedMessage ?: "No se pudo iniciar sesión con Google")
    }
}

private suspend fun signInWithFirebaseRetry(idToken: String) {
    val credential = GoogleAuthProvider.getCredential(idToken, null)
    try {
        Firebase.auth.signInWithCredential(credential).await()
    } catch (firstError: Exception) {
        val isTransient = firstError is FirebaseNetworkException ||
            (firstError is FirebaseAuthException &&
                (firstError.message?.contains("Json", ignoreCase = true) == true ||
                    firstError.errorCode == "ERROR_INTERNAL_ERROR"))
        if (!isTransient) throw firstError
        Log.w("Auth", "Retrying Firebase signInWithCredential after transient error: ${firstError.message}")
        delay(500L)
        Firebase.auth.signInWithCredential(credential).await()
    }
}

fun signOutGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
