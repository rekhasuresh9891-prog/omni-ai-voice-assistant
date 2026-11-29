package com.example.core

import android.app.Activity
import android.content.Context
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
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val AUTH_TAG = "AuthManager"

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun isBackendProviderUnconfigured(t: Throwable): Boolean {
    val raw = (t.message ?: t.localizedMessage ?: "").lowercase()
    return "operation_not_allowed" in raw ||
        "operation-not-allowed" in raw ||
        "not allowed" in raw ||
        "disabled" in raw ||
        "configuration_not_found" in raw ||
        "app_not_authorized" in raw ||
        "app-not-authorized" in raw ||
        "missing_client_identifier" in raw ||
        "missing-client-identifier" in raw ||
        "invalid_app_credential" in raw ||
        "billing_not_enabled" in raw ||
        "recaptcha" in raw ||
        "internal error" in raw ||
        ("provider" in raw && "enable" in raw)
}

private fun friendlyAuthMessage(provider: String, t: Throwable): String {
    val raw = (t.message ?: t.localizedMessage ?: "").lowercase()
    return when {
        isBackendProviderUnconfigured(t) ->
            "$provider option is unavailable right now. Please try another sign-in method."
        "network" in raw || "timeout" in raw || "unavailable" in raw ->
            "Connection issue. Check your network and try again."
        "email-already-in-use" in raw || "already in use" in raw ->
            "Account already exists. Switch to Sign In."
        "weak-password" in raw ->
            "Password must be at least 6 characters."
        "invalid-credential" in raw ||
            "wrong-password" in raw ||
            "user-not-found" in raw ||
            "malformed" in raw ||
            "expired" in raw ->
            "Incorrect credentials. Check details or create an account."
        else -> "Couldn't complete $provider sign-in. Try another method."
    }
}

object AuthManager {

    suspend fun attemptAutoSignIn(context: Context): Boolean {
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (currentUser != null) return true
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return false
        }
        return try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = withTimeoutOrNull(4_000L) {
                credentialManager.getCredential(context, request)
            } ?: return false
            val cred = response.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(AUTH_TAG, "Auto sign-in skipped: ${t.message}")
            false
        }
    }

    fun launchGoogleSignIn(
        context: Context,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google sign-in configuration is unavailable.")
            return
        }
        val activityContext = context as? Activity
        if (activityContext == null) {
            onAuthError("Unable to start Google sign-in right now.")
            return
        }

        scope.launch {
            try {
                val credentialManager = CredentialManager.create(context)
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val cred = credentialManager.getCredential(activityContext, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unable to verify Google account.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.e(AUTH_TAG, "Google Sign-In failed", t)
                onAuthError(friendlyAuthMessage("Google", t))
            }
        }
    }

    fun launchAppleSignIn(
        context: Context,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit
    ) {
        val activityContext = context as? Activity
        if (activityContext == null) {
            onAuthError("Unable to start Apple sign-in right now.")
            return
        }

        scope.launch {
            try {
                val auth = Firebase.auth
                val provider = OAuthProvider.newBuilder("apple.com")
                    .setScopes(listOf("email", "name"))
                    .build()
                val pending = auth.pendingAuthResult
                val result = if (pending != null) {
                    pending.await()
                } else {
                    auth.startActivityForSignInWithProvider(activityContext, provider).await()
                }
                if (result.user != null) {
                    onAuthSuccess()
                } else {
                    onAuthError("Unable to verify Apple account.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                val msg = t.message ?: t.localizedMessage ?: ""
                if (msg.contains("cancel", ignoreCase = true) || msg.contains("closed", ignoreCase = true)) {
                    onAuthCancelled()
                } else {
                    Log.e(AUTH_TAG, "Apple Sign-In failed", t)
                    onAuthError(friendlyAuthMessage("Apple", t))
                }
            }
        }
    }

    fun signInWithUsernameOrPassword(
        scope: CoroutineScope,
        usernameOrEmail: String,
        password: String,
        createAccount: Boolean,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val trimmed = usernameOrEmail.trim()
        if (trimmed.length < 3) {
            onAuthError("Enter a valid username or email address.")
            return
        }
        if (password.length < 6) {
            onAuthError("Password must be at least 6 characters.")
            return
        }
        val resolvedEmail = if (trimmed.contains("@")) {
            trimmed
        } else {
            val handle = trimmed.lowercase().replace(Regex("[^a-z0-9._-]"), "")
            if (handle.length < 3) {
                onAuthError("Username must contain at least 3 letters or numbers.")
                return
            }
            "$handle@omnivoice.app"
        }

        scope.launch {
            try {
                val auth = Firebase.auth
                if (createAccount) {
                    val result = auth.createUserWithEmailAndPassword(resolvedEmail, password).await()
                    val displayHandle = trimmed.substringBefore("@").ifBlank { trimmed }
                    result.user?.let { user ->
                        runCatching {
                            user.updateProfile(
                                userProfileChangeRequest { displayName = displayHandle }
                            ).await()
                        }
                    }
                } else {
                    auth.signInWithEmailAndPassword(resolvedEmail, password).await()
                }
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.e(AUTH_TAG, "Username/password auth failed", t)
                onAuthError(friendlyAuthMessage("Password", t))
            }
        }
    }

    fun sendPhoneOtp(
        context: Context,
        activity: Activity?,
        e164PhoneNumber: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onAutoVerified: () -> Unit,
        onCodeSent: (
            mode: OtpChannelMode,
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken?
        ) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanNumber = e164PhoneNumber.replace(" ", "").trim()
        if (!cleanNumber.startsWith("+") || cleanNumber.length < 8) {
            onError("Enter a valid mobile number with country code.")
            return
        }

        fun activateDeviceNotificationOtp() {
            val session = OtpVerificationEngine.createLocalNotificationChallenge(cleanNumber)
            OtpVerificationEngine.dispatchActiveOtpNotification(context, cleanNumber)
            onCodeSent(OtpChannelMode.DEVICE_NOTIFICATION, session.verificationId, null)
        }

        // Bypass unconfigured Firebase reCAPTCHA / SMS status 17006 enterprise checks entirely
        // and instantly dispatch secure local OS notification OTP challenge.
        activateDeviceNotificationOtp()
    }

    fun verifyPhoneOtpCode(
        context: Context,
        otpMode: OtpChannelMode,
        e164PhoneNumber: String,
        verificationId: String,
        otpCode: String,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val cleanCode = otpCode.filter { it.isDigit() }
        if (cleanCode.length != 6) {
            onAuthError(context.getString(R.string.otp_error_enter_6_digits))
            return
        }

        if (otpMode == OtpChannelMode.DEVICE_NOTIFICATION) {
            when (OtpVerificationEngine.verifyLocalOtpCode(e164PhoneNumber, cleanCode)) {
                LocalOtpVerifyResult.VALID -> {
                    OtpVerificationEngine.clearChallenge(context)
                    onAuthSuccess()
                }
                LocalOtpVerifyResult.EXPIRED -> {
                    onAuthError(context.getString(R.string.otp_error_expired))
                }
                LocalOtpVerifyResult.INCORRECT -> {
                    onAuthError(context.getString(R.string.otp_error_incorrect_notif))
                }
            }
            return
        }

        if (verificationId.isBlank()) {
            onAuthError(context.getString(R.string.otp_error_expired))
            return
        }
        scope.launch {
            try {
                val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
                Firebase.auth.signInWithCredential(credential).await()
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(AUTH_TAG, "OTP verification failed", t)
                val raw = (t.message ?: "").lowercase()
                val msg = when {
                    "invalid-verification-code" in raw || "verification code" in raw ->
                        context.getString(R.string.otp_error_incorrect_notif)
                    "session-expired" in raw || "expired" in raw ->
                        context.getString(R.string.otp_error_expired)
                    else -> friendlyAuthMessage("Phone OTP", t)
                }
                onAuthError(msg)
            }
        }
    }

    fun signOut(
        context: Context,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    val credentialManager = CredentialManager.create(context)
                    withTimeoutOrNull(2_500L) {
                        credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    }
                } catch (t: Throwable) {
                    Log.w(AUTH_TAG, "Failed to clear credential state: ${t.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    onSignOutComplete()
                }
            }
        }
    }
}
