package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val TAG = "AppCheckInit"

// App Check contract keys. These strings are defined by the Firebase SDK and
// the runtime harness, so do not rename them.
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

data class AppCheckDiagnosticInfo(
    val isDebugBuild: Boolean = BuildConfig.DEBUG,
    val providerLabelBn: String = if (BuildConfig.DEBUG) "Debug App Check Provider" else "reCAPTCHA Enterprise",
    val hasIntentDebugToken: Boolean = false,
    val storedDebugSecret: String? = null,
    val hasRecaptchaSiteKey: Boolean = false,
    val tokenCheckSuccess: Boolean? = null,
    val tokenCheckMessageBn: String = "",
)

/**
 * Configures Firebase App Check before any Compose UI, ViewModel, or Firebase.ai access.
 * Returns true when a fresh debug token extra was written synchronously to SharedPreferences.
 */
fun configureAppCheck(context: Context, intent: Intent?): Boolean {
    var wroteFreshToken = false
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE,
                )
                val previous = prefs.getString(DEBUG_SECRET_KEY, null)
                // Synchronous commit ensures DebugAppCheckProviderFactory reads the secret immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                wroteFreshToken = previous != debugToken
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName,
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey),
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
    return wroteFreshToken
}

fun readLocalAppCheckMetadata(
    context: Context,
    intent: Intent? = null,
): AppCheckDiagnosticInfo {
    val isDebug = BuildConfig.DEBUG
    val hasIntentToken = !intent?.getStringExtra(DEBUG_TOKEN_EXTRA).isNullOrEmpty()
    val storedSecret = if (isDebug) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE,
            )
            prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
        }.getOrNull()
    } else {
        null
    }

    val hasSiteKey = runCatching {
        val resId = context.resources.getIdentifier(
            RECAPTCHA_SITE_KEY_RES,
            "string",
            context.packageName,
        )
        resId != 0 && context.getString(resId).isNotBlank()
    }.getOrDefault(false)

    return AppCheckDiagnosticInfo(
        isDebugBuild = isDebug,
        providerLabelBn = if (isDebug) {
            "Debug Provider (BuildConfig.DEBUG)"
        } else {
            "reCAPTCHA Enterprise (Release)"
        },
        hasIntentDebugToken = hasIntentToken,
        storedDebugSecret = storedSecret,
        hasRecaptchaSiteKey = hasSiteKey,
    )
}

suspend fun verifyAppCheckTokenLive(
    context: Context,
    forceRefresh: Boolean = false,
): AppCheckDiagnosticInfo = withContext(Dispatchers.IO) {
    val base = readLocalAppCheckMetadata(context)
    val result = withTimeoutOrNull(8_000L) {
        suspendCancellableCoroutine { cont ->
            runCatching {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    FirebaseApp.initializeApp(context)
                }
                FirebaseAppCheck.getInstance()
                    .getAppCheckToken(forceRefresh)
                    .addOnSuccessListener { token ->
                        if (cont.isActive) {
                            val ok = token.token.isNotBlank()
                            cont.resume(
                                ok to if (ok) {
                                    "App Check টোকেন সফলভাবে পাওয়া গেছে।"
                                } else {
                                    "খালি App Check টোকেন পাওয়া গেছে।"
                                }
                            )
                        }
                    }
                    .addOnFailureListener { err ->
                        Log.w(TAG, "App Check token probe failed", err)
                        if (cont.isActive) {
                            val detail = err.message.orEmpty()
                            val lower = detail.lowercase()
                            val msg = when {
                                "403" in detail || "app attestation" in lower || "not registered" in lower ->
                                    if (base.isDebugBuild && !base.hasIntentDebugToken) {
                                        "App Check যাচাই ব্যর্থ (403): এই ডিভাইসের নিচের Debug Token-টি Firebase Console > App Check-এ নিবন্ধিত নয়। টোকেনটি কপি করে Console-এ যোগ করুন অথবা 'নিজস্ব API Key' ব্যবহার করুন।"
                                    } else {
                                        "App Check যাচাই ব্যর্থ (403): Firebase App Check টোকেন অনুমোদিত নয়। অ্যাপ রিফ্রেশ/পুনরায় চালু করে যাচাই করুন অথবা 'নিজস্ব API Key' ব্যবহার করুন।"
                                    }
                                "no appcheckprovider" in lower || "provider" in lower ->
                                    if (!base.isDebugBuild && !base.hasRecaptchaSiteKey) {
                                        "Release বিল্ডে reCAPTCHA site key পাওয়া যায়নি।"
                                    } else {
                                        "App Check প্রোভাইডার চালু করা যায়নি: $detail"
                                    }
                                "network" in lower ->
                                    "ইন্টারনেট সংযোগ না থাকায় App Check টোকেন যাচাই করা যায়নি।"
                                detail.isNotBlank() ->
                                    "App Check ত্রুটি: $detail"
                                else ->
                                    "App Check টোকেন সংগ্রহ করা যায়নি।"
                            }
                            cont.resume(false to msg)
                        }
                    }
            }.onFailure { err ->
                if (cont.isActive) {
                    cont.resume(false to (err.message ?: "App Check শুরু করা যায়নি।"))
                }
            }
        }
    } ?: (false to "App Check টোকেন যাচাইয়ে সময়সীমা শেষ হয়েছে।")

    // Re-read secret after DebugAppCheckProviderFactory initializes its UUID if none existed earlier
    val refreshedBase = readLocalAppCheckMetadata(context)
    refreshedBase.copy(
        tokenCheckSuccess = result.first,
        tokenCheckMessageBn = result.second,
    )
}
