package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (!isFirebaseInitialized(context)) {
        onUnauthenticated()
        return
    }
    if (runCatching { Firebase.auth.currentUser }.getOrNull() != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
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
    scope: CoroutineScope,
    isBangla: Boolean = false,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {}
) {
    if (!isFirebaseInitialized(context)) {
        onAuthError(
            if (isBangla) {
                "এই APK-তে Gmail ক্লাউড সেভ (google-services.json) যুক্ত করা হয়নি। GitHub বিল্ডে app/google-services.json যুক্ত করুন, অথবা নিচে অফলাইন প্র্যাকটিস খেলুন।"
            } else {
                "Gmail Cloud Save config (google-services.json) is missing in this APK. Include app/google-services.json when building, or try Offline Practice below."
            }
        )
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError(
            if (isBangla) "এই স্ক্রিন থেকে Gmail লগইন চালু করা যাচ্ছে না।"
            else "Unable to launch Gmail Sign-In without an Activity context."
        )
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError(
            if (isBangla) "Gmail সাইন-ইন কনফিগ পাওয়া যায়নি। APK বিল্ড করার আগে app/google-services.json যুক্ত করুন।"
            else "Gmail Sign-In config missing: add app/google-services.json before building APK."
        )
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
                onAuthError(if (isBangla) "Gmail অ্যাকাউন্ট যাচাই করা যায়নি।" else "Unexpected credential type.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            val raw = e.localizedMessage.orEmpty()
            val friendly = when {
                raw.contains("network", ignoreCase = true) || raw.contains("unable to resolve", ignoreCase = true) ->
                    if (isBangla) "ইন্টারনেট সংযোগ নেই। নেট চালু করে আবার চেষ্টা করুন।"
                    else "No internet connection. Please reconnect and try again."
                raw.contains("10") || raw.contains("developer", ignoreCase = true) ->
                    if (isBangla) "APK-এর SHA-1 কী Firebase-এর সাথে মিলছে না (debug.keystore.base64 ও google-services.json যাচাই করুন)।"
                    else "APK signing SHA-1 mismatch with Firebase. Check debug.keystore.base64 and google-services.json."
                else -> raw.ifBlank {
                    if (isBangla) "Gmail সাইন-ইন ব্যর্থ হয়েছে। আবার চেষ্টা করুন।" else "Gmail sign-in failed. Please try again."
                }
            }
            onAuthError(friendly)
        }
    }
}

fun signOutUser(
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
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}

fun isFirebaseInitialized(context: Context): Boolean {
    return runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
}

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}
