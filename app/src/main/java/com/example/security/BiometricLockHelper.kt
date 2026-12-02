package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat

/**
 * Native Android BiometricPrompt (API 28+) helper with KeyguardManager confirm-credential
 * fallback for Android 7.0–8.1 (API 24–27) devices.
 */
object BiometricLockHelper {

    fun requiresLegacyCredentialFallback(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.P

    @Suppress("DEPRECATION")
    fun createDeviceCredentialIntent(
        context: Context,
        title: String = "Unlock AI Cleaner",
        subtitle: String = "Verify your device PIN, pattern, or password"
    ): Intent? {
        return try {
            val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguard?.createConfirmDeviceCredentialIntent(title, subtitle)
        } catch (_: Exception) {
            null
        }
    }

    fun isDeviceSecurityAvailable(context: Context): Boolean {
        val keyguard = try {
            context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        } catch (_: Exception) {
            null
        }
        val keyguardSecure = try {
            keyguard?.isDeviceSecure == true
        } catch (_: Exception) {
            false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return try {
                val bm = context.getSystemService(Context.BIOMETRIC_SERVICE) as? BiometricManager
                val canAuth = bm?.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                canAuth == BiometricManager.BIOMETRIC_SUCCESS || keyguardSecure
            } catch (_: SecurityException) {
                keyguardSecure
            } catch (_: Exception) {
                keyguardSecure
            }
        }
        return keyguardSecure
    }

    fun authenticate(
        context: Context,
        title: String = "Unlock AI Cleaner",
        subtitle: String = "Verify your identity to access local storage tools",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val executor = ContextCompat.getMainExecutor(context)
            val cancellationSignal = CancellationSignal()
            val builder = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                builder.setNegativeButton("Cancel", executor) { _, _ ->
                    onError("Authentication cancelled")
                }
            }

            try {
                builder.build().authenticate(
                    cancellationSignal,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            onError(errString?.toString() ?: "Authentication error")
                        }

                        override fun onAuthenticationFailed() {
                            // User can retry
                        }
                    }
                )
            } catch (e: Exception) {
                onError(e.message ?: "Biometric authentication unavailable on this device")
            }
        } else {
            onError("Use your device PIN/pattern prompt to unlock on Android 7–8.")
        }
    }
}
