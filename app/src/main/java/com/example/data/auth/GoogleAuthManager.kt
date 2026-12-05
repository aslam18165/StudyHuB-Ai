package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.domain.AuthUserSummary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

class GoogleAuthManager(private val appContext: Context) {
    private val auth: FirebaseAuth by lazy { Firebase.auth }
    private val credentialManager: CredentialManager by lazy {
        CredentialManager.create(appContext)
    }

    fun observeAuthUser(): Flow<AuthUserSummary?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toSummary())
        }
        trySend(auth.currentUser?.toSummary())
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun attemptAutoSignIn(): AuthUserSummary? {
        auth.currentUser?.let { return it.toSummary() }
        val clientId = try {
            appContext.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return null
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        return try {
            val result = credentialManager.getCredential(appContext, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                authResult.user?.toSummary()
            } else {
                null
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): SignInResult {
        val clientId = try {
            activityContext.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return SignInResult.Error(
                "Google Sign-In কনফিগারেশন পাওয়া যায়নি (default_web_client_id অনুপস্থিত)।"
            )
        }
        if (clientId.isBlank()) {
            return SignInResult.Error("Google OAuth Client ID খালি রয়েছে।")
        }

        val activity = activityContext.findActivity()
            ?: return SignInResult.Error("সাইন-ইন শুরু করতে সক্রিয় স্ক্রিন (Activity) পাওয়া যায়নি।")

        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            )
            .build()

        val credentialResult = try {
            Result.success(credentialManager.getCredential(activity, primaryRequest).credential)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Primary SignInWithGoogle cancelled: ${e.message}", e)
            if (isLikelyConfigOrCredentialFailure(e.message)) {
                tryFallbackGoogleId(activity, clientId)
            } else if (isExplicitUserCancel(e.message)) {
                return SignInResult.Error(
                    "সাইন-ইন বাতিল হয়েছে অথবা Google অ্যাকাউন্ট থেকে অনুমতি সম্পন্ন হয়নি। আবার চেষ্টা করুন।"
                )
            } else {
                tryFallbackGoogleId(activity, clientId)
            }
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Primary SignInWithGoogle exception (${e.type}): ${e.message}", e)
            if (shouldAttemptFallback(e)) {
                tryFallbackGoogleId(activity, clientId)
            } else {
                Result.failure(e)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Primary SignInWithGoogle unexpected failure", e)
            Result.failure(e)
        }

        val credential = credentialResult.getOrElse { err ->
            return SignInResult.Error(mapCredentialErrorToBangla(err))
        }

        return exchangeCredentialWithFirebase(credential)
    }

    private suspend fun tryFallbackGoogleId(
        activity: Activity,
        clientId: String,
    ): Result<Credential> {
        val fallbackOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val fallbackRequest = GetCredentialRequest.Builder()
            .addCredentialOption(fallbackOption)
            .build()
        return try {
            Result.success(credentialManager.getCredential(activity, fallbackRequest).credential)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "Fallback GetGoogleIdOption failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private suspend fun exchangeCredentialWithFirebase(credential: Credential): SignInResult {
        if (credential !is CustomCredential || credential.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return SignInResult.Error("অপ্রত্যাশিত Google ক্রেডেনশিয়াল পাওয়া গেছে (${credential.type})।")
        }
        return try {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val idToken = googleCred.idToken
            if (idToken.isBlank()) {
                return SignInResult.Error("Google ID টোকেন খালি পাওয়া গেছে। আবার চেষ্টা করুন।")
            }
            val authResult = auth.signInWithCredential(
                GoogleAuthProvider.getCredential(idToken, null)
            ).await()
            val user = authResult.user?.toSummary()
            if (user != null) {
                SignInResult.Success(user)
            } else {
                SignInResult.Error("Firebase অ্যাকাউন্ট তথ্য পাওয়া যায়নি।")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: FirebaseNetworkException) {
            Log.e(TAG, "Firebase auth network error", e)
            SignInResult.Error("ইন্টারনেট সংযোগ দুর্বল বা বিচ্ছিন্ন। নেটওয়ার্ক চালু করে আবার চেষ্টা করুন।")
        } catch (e: FirebaseAuthException) {
            Log.e(TAG, "Firebase auth error (${e.errorCode}): ${e.message}", e)
            SignInResult.Error("Firebase লগইন ত্রুটি (${e.errorCode}): ${e.localizedMessage ?: "পুনরায় চেষ্টা করুন"}")
        } catch (e: Exception) {
            Log.e(TAG, "Credential exchange failed", e)
            SignInResult.Error(mapCredentialErrorToBangla(e))
        }
    }

    private fun shouldAttemptFallback(e: GetCredentialException): Boolean =
        e is NoCredentialException ||
            e is GetCredentialProviderConfigurationException ||
            e is GetCredentialUnknownException ||
            e is GetCredentialUnsupportedException

    private fun isExplicitUserCancel(message: String?): Boolean {
        val msg = message?.lowercase().orEmpty()
        return msg.contains("user cancel") ||
            msg.contains("cancelled by the user") ||
            msg.contains("canceled by the user") ||
            msg.contains("activity is cancelled")
    }

    private fun isLikelyConfigOrCredentialFailure(message: String?): Boolean {
        val msg = message?.lowercase().orEmpty()
        return msg.contains("16:") ||
            msg.contains("10:") ||
            msg.contains("developer") ||
            msg.contains("whitelisted") ||
            msg.contains("matching credential") ||
            msg.contains("reauth") ||
            msg.contains("sha")
    }

    private fun mapCredentialErrorToBangla(err: Throwable): String {
        val msg = err.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            err is NoCredentialException || lower.contains("no credential") ->
                "এই ফোনে সক্রিয় Google অ্যাকাউন্ট বা ক্রেডেনশিয়াল পাওয়া যায়নি। ফোনের Settings → Google-এ অ্যাকাউন্ট লগইন আছে কিনা দেখুন।"
            err is GetCredentialProviderConfigurationException || lower.contains("provider") ->
                "ডিভাইসে Google Play Services Credential Provider সক্রিয় নেই। Play Services আপডেট করে চেষ্টা করুন।"
            err is GetCredentialUnsupportedException ->
                "এই ডিভাইস বা এম্যুলেটরে Google Credential Manager সমর্থিত নয়।"
            lower.contains("10:") ||
                lower.contains("developer") ||
                lower.contains("whitelisted") ||
                lower.contains("signature") ||
                lower.contains("sha") ||
                lower.contains("16:") ->
                "Google Sign-In-এর অ্যাপ স্বাক্ষর (SHA-1) বা Play Services কনফিগারেশন মিলছে না। প্রজেক্টের মূল ডিবাগ কীস্টোর দিয়ে তৈরি APK ব্যবহার করুন।"
            lower.contains("network") || lower.contains("timeout") || lower.contains("unavailable") ->
                "নেটওয়ার্ক সমস্যার কারণে Google লগইন সম্পন্ন হয়নি। ইন্টারনেট যাচাই করে আবার চেষ্টা করুন।"
            err is GetCredentialCancellationException ->
                "Google সাইন-ইন শিট সম্পন্ন হওয়ার আগেই বন্ধ হয়ে গেছে (${msg.ifBlank { "বাতিল" }})। আবার চেষ্টা করুন।"
            else -> msg.ifBlank { "Google দিয়ে সাইন-ইন সম্পন্ন করা যায়নি।" }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    private fun FirebaseUser.toSummary() = AuthUserSummary(
        uid = uid,
        displayName = displayName,
        email = email,
        photoUrl = photoUrl?.toString(),
    )

    sealed interface SignInResult {
        data class Success(val user: AuthUserSummary) : SignInResult
        data object Cancelled : SignInResult
        data class Error(val message: String) : SignInResult
    }
}
