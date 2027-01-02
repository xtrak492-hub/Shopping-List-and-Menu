package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

data class AppCheckDiagnostic(
    val providerName: String,
    val detail: String,
    val debugTokenHint: String? = null,
)

@Volatile
var currentAppCheckDiagnostic: AppCheckDiagnostic = AppCheckDiagnostic(
    providerName = "Not initialized",
    detail = "App Check has not run yet.",
)
    private set

fun configureAppCheck(context: Context, intent: Intent?): Boolean {
    return try {
        val app = FirebaseApp.getApps(context).firstOrNull()
            ?: FirebaseApp.initializeApp(context)
        if (app == null) {
            currentAppCheckDiagnostic = AppCheckDiagnostic(
                providerName = "None",
                detail = "google-services.json was not bundled into this APK.",
            )
            Log.w(TAG, "FirebaseApp could not be initialized; skipping App Check setup.")
            return false
        }

        val debugToken = if (BuildConfig.DEBUG) intent?.getStringExtra(DEBUG_TOKEN_EXTRA) else null
        if (BuildConfig.DEBUG && !debugToken.isNullOrEmpty()) {
            val persistenceKey = app.persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE,
            )
            // Must commit synchronously before DebugAppCheckProviderFactory reads the secret.
            prefs.edit()
                .putString(DEBUG_SECRET_KEY, debugToken)
                .commit()
            Log.d(TAG, "App Check debug secret configured successfully.")

            FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
            )
            currentAppCheckDiagnostic = AppCheckDiagnostic(
                providerName = "Debug (launch token)",
                detail = "Using FIREBASE_APPCHECK_DEBUG_TOKEN from launch intent.",
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName,
            )
            val siteKey = if (resId != 0) context.getString(resId) else ""
            if (siteKey.isNotBlank() && siteKey != "recaptcha-site-key-pending-publish") {
                FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey),
                )
                currentAppCheckDiagnostic = AppCheckDiagnostic(
                    providerName = "reCAPTCHA Enterprise",
                    detail = "Key loaded for ${context.packageName}. Note: reCAPTCHA Enterprise Android keys can reject sideloaded debug APKs unless Play/App Check debug tokens are registered in Firebase Console.",
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else if (BuildConfig.DEBUG) {
                val persistenceKey = app.persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE,
                )
                val existingSecret = prefs.getString(DEBUG_SECRET_KEY, null)
                Log.w(TAG, "No debug token or valid recaptcha_site_key found; falling back to DebugAppCheckProviderFactory.")
                FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
                val tokenAfterInit = prefs.getString(DEBUG_SECRET_KEY, existingSecret)
                currentAppCheckDiagnostic = AppCheckDiagnostic(
                    providerName = "Debug (unregistered fallback)",
                    detail = "recaptcha_site_key was missing from this build. Add this device's debug token under Firebase Console → App Check → Manage debug tokens, or ensure firebase_applet_config.xml is in the repo.",
                    debugTokenHint = tokenAfterInit,
                )
            } else {
                currentAppCheckDiagnostic = AppCheckDiagnostic(
                    providerName = "Missing key",
                    detail = "recaptcha_site_key resource is missing or blank.",
                )
                Log.e(TAG, "recaptcha_site_key string resource not found or blank.")
            }
        }
        true
    } catch (e: Exception) {
        currentAppCheckDiagnostic = AppCheckDiagnostic(
            providerName = "Error",
            detail = e.localizedMessage ?: "Failed to initialize App Check.",
        )
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        false
    }
}
