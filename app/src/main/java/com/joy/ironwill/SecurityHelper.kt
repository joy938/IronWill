package com.joy.ironwill

import android.app.Activity
import android.app.AlertDialog
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.Toast

object SecurityHelper {

    fun canUseBiometric(act: Activity): Boolean {
        return try {
            val bm = act.getSystemService(BiometricManager::class.java)
            bm?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    fun authenticate(act: Activity, title: String, onSuccess: () -> Unit) {
        if (!WillStore.isLockEnabled(act)) {
            onSuccess()
            return
        }
        if (WillStore.isBioEnabled(act) && canUseBiometric(act)) {
            try {
                val cancel = CancellationSignal()
                val prompt = BiometricPrompt.Builder(act)
                    .setTitle(title)
                    .setSubtitle("Use fingerprint or PIN")
                    .setNegativeButton("Use PIN", act.mainExecutor) { _, _ ->
                        askPin(act, title, onSuccess)
                    }
                    .build()
                prompt.authenticate(cancel, act.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        act.runOnUiThread { onSuccess() }
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        act.runOnUiThread {
                            if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED &&
                                errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                            ) {
                                askPin(act, title, onSuccess)
                            }
                        }
                    }
                })
                return
            } catch (_: Exception) {}
        }
        askPin(act, title, onSuccess)
    }

    private fun askPin(act: Activity, title: String, onSuccess: () -> Unit) {
        val et = EditText(act).apply {
            hint = "Enter PIN"
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(act)
            .setTitle(title)
            .setView(et)
            .setCancelable(false)
            .setPositiveButton("Unlock") { _, _ ->
                if (WillStore.verifyPin(act, et.text.toString().trim())) {
                    onSuccess()
                } else {
                    Toast.makeText(act, "Wrong PIN", Toast.LENGTH_SHORT).show()
                    askPin(act, title, onSuccess)
                }
            }
            .show()
    }

    fun askSetPin(act: Activity, onSaved: () -> Unit) {
        val et = EditText(act).apply {
            hint = "4-6 digit PIN"
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(act)
            .setTitle("Set PIN")
            .setView(et)
            .setPositiveButton("Save") { _, _ ->
                val p = et.text.toString().trim()
                if (p.length >= 4) {
                    WillStore.setPin(act, p)
                    WillStore.setLockEnabled(act, true)
                    Toast.makeText(act, "Security enabled", Toast.LENGTH_SHORT).show()
                    onSaved()
                } else {
                    Toast.makeText(act, "Enter at least 4 digits", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
