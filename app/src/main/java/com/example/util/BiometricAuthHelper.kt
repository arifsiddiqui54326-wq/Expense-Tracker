package com.example.util

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricAvailability {
    BIOMETRIC_READY,
    DEVICE_CREDENTIAL_ONLY,
    UNAVAILABLE
}

object BiometricAuthHelper {

    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        val biometricStatus = manager.canAuthenticate(
            Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK
        )
        if (biometricStatus == BiometricManager.BIOMETRIC_SUCCESS) {
            return BiometricAvailability.BIOMETRIC_READY
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val deviceCredStatus = manager.canAuthenticate(
                Authenticators.BIOMETRIC_STRONG or
                    Authenticators.BIOMETRIC_WEAK or
                    Authenticators.DEVICE_CREDENTIAL
            )
            if (deviceCredStatus == BiometricManager.BIOMETRIC_SUCCESS) {
                return BiometricAvailability.DEVICE_CREDENTIAL_ONLY
            }
        }
        return BiometricAvailability.UNAVAILABLE
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        allowDeviceCredentialFallback: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onCancel: () -> Unit = {}
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED -> onCancel()
                    else -> onError(errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // BiometricPrompt handles retry UI natively until user cancels or locks out.
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val promptBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (allowDeviceCredentialFallback) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                promptBuilder.setAllowedAuthenticators(
                    Authenticators.BIOMETRIC_STRONG or
                        Authenticators.BIOMETRIC_WEAK or
                        Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                promptBuilder.setDeviceCredentialAllowed(true)
            }
        } else {
            promptBuilder
                .setAllowedAuthenticators(
                    Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK
                )
                .setNegativeButtonText(negativeButtonText)
        }

        try {
            prompt.authenticate(promptBuilder.build())
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Authentication unavailable on this device")
        }
    }
}
