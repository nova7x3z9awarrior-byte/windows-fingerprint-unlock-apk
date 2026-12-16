package com.example.biometric

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R

object BiometricAuthenticator {

    sealed interface Availability {
        data object Available : Availability
        data class Unavailable(val reason: String) : Availability
    }

    fun checkAvailability(activity: FragmentActivity): Availability {
        val manager = BiometricManager.from(activity)
        return when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> Availability.Available
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> Availability.Unavailable(
                "No fingerprint is enrolled on this phone. Add one in Android Settings first."
            )
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> Availability.Unavailable(
                "This device does not have a strong biometric fingerprint sensor."
            )
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> Availability.Unavailable(
                "Fingerprint sensor is currently unavailable. Try again in a moment."
            )
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> Availability.Unavailable(
                "Biometric security update required before fingerprint unlock can be used."
            )
            else -> Availability.Unavailable(
                "Strong biometric authentication is unavailable on this device."
            )
        }
    }

    fun authenticateForUnlock(
        activity: FragmentActivity,
        pcName: String,
        onSucceeded: () -> Unit,
        onCancelledOrError: (message: String, isUserCancellation: Boolean) -> Unit,
    ) {
        when (val availability = checkAvailability(activity)) {
            is Availability.Unavailable -> {
                onCancelledOrError(availability.reason, false)
                return
            }
            Availability.Available -> Unit
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSucceeded()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    val isCancel = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    onCancelledOrError(errString.toString(), isCancel)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // BiometricPrompt stays open for retry; do not trigger network call.
                }
            },
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.biometric_prompt_title, pcName))
            .setSubtitle(activity.getString(R.string.biometric_prompt_subtitle))
            .setNegativeButtonText(activity.getString(R.string.biometric_prompt_cancel))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        prompt.authenticate(promptInfo)
    }
}
