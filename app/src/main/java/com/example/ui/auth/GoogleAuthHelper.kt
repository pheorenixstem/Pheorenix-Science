package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

enum class FederatedAuthProvider(
    val providerId: String,
    val displayName: String,
    val scopes: List<String>,
) {
    MICROSOFT(
        providerId = "microsoft.com",
        displayName = "Microsoft",
        scopes = listOf("User.Read"),
    ),
    META(
        providerId = "facebook.com",
        displayName = "Meta",
        scopes = listOf("email", "public_profile"),
    ),
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type received.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }
}

/**
 * Checks for an in-flight Firebase federated OAuth result if the Activity was recreated
 * while the user completed browser sign-in.
 */
fun checkPendingOAuthResult(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onNoPending: () -> Unit,
) {
    val pendingTask = Firebase.auth.pendingAuthResult
    if (pendingTask == null) {
        onNoPending()
        return
    }
    pendingTask
        .addOnSuccessListener {
            onAuthSuccess()
        }
        .addOnFailureListener { e ->
            val msg = formatOAuthError(providerName = "Federated", error = e)
            if (msg == null) {
                onNoPending()
            } else {
                Log.w(TAG, "Pending OAuth result failed", e)
                onAuthError(msg)
            }
        }
}

/**
 * Launches a real Firebase Auth federated OAuth sign-in flow for Microsoft or Meta.
 */
fun onOAuthProviderSignInClicked(
    context: Context,
    provider: FederatedAuthProvider,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch ${provider.displayName} Sign-In without an Activity context.")
        return
    }

    val builder = OAuthProvider.newBuilder(provider.providerId)
        .setScopes(provider.scopes)
    if (provider == FederatedAuthProvider.MICROSOFT) {
        builder.addCustomParameter("prompt", "select_account")
    }

    val pendingTask = Firebase.auth.pendingAuthResult
    val task = pendingTask ?: Firebase.auth.startActivityForSignInWithProvider(activity, builder.build())

    task
        .addOnSuccessListener {
            onAuthSuccess()
        }
        .addOnFailureListener { e ->
            val msg = formatOAuthError(providerName = provider.displayName, error = e)
            if (msg == null) {
                Log.w(TAG, "${provider.displayName} sign-in cancelled by user")
                onAuthCancelled()
            } else {
                Log.e(TAG, "${provider.displayName} sign-in failed", e)
                onAuthError(msg)
            }
        }
}

private fun formatOAuthError(providerName: String, error: Exception): String? {
    val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
    val rawMessage = error.localizedMessage.orEmpty()
    val lower = rawMessage.lowercase()

    if (code == "ERROR_WEB_CONTEXT_CANCELED" ||
        lower.contains("canceled by the user") ||
        lower.contains("cancelled by the user")
    ) {
        return null
    }

    return when {
        code == "ERROR_OPERATION_NOT_ALLOWED" ||
            lower.contains("operation is not allowed") ||
            lower.contains("not enabled") ||
            lower.contains("given sign-in provider is disabled") -> {
            "$providerName Sign-In isn't enabled yet. Enable ${if (providerName == "Meta") "Facebook" else providerName} in Firebase Console → Authentication → Sign-in method, or continue with Google or as a guest."
        }
        code == "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> {
            "An account already exists with the same email using a different sign-in provider. Please sign in with that provider instead."
        }
        code == "ERROR_NETWORK_REQUEST_FAILED" -> {
            "Network error during $providerName Sign-In. Check your connection and try again."
        }
        else -> {
            rawMessage.ifBlank { "$providerName Sign-In could not be completed. Please try again." }
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
