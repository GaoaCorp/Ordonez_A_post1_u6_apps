package com.ejemplo.notasseguras.security

import android.content.Context
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * BiometricHelper
 *
 * Envoltorio sobre BiometricPrompt (androidx.biometric) que maneja de forma
 * unificada huella dactilar y reconocimiento facial. Usa el nivel de
 * autenticación BIOMETRIC_STRONG (Class 3) que es el único aceptado por
 * el Android Keystore para operaciones CryptoObject.
 *
 * Modelo de seguridad:
 *  - La biometría NO almacena datos. Sólo desbloquea el acceso a los datos
 *    que ya están cifrados con la MasterKey del Android Keystore.
 *  - Si el usuario no tiene biometría registrada, el UI debe degradar
 *    elegantemente a PIN (ver MainActivity).
 */
object BiometricHelper {

    private const val TAG = "BiometricHelper"

    /**
     * Estado de la biometría en el dispositivo. Permite mostrar mensajes
     * claros al usuario en lugar del Boolean opaco de canAuthenticate().
     */
    enum class Estado {
        DISPONIBLE,
        SIN_HARDWARE,
        HARDWARE_NO_DISPONIBLE,
        NINGUNA_REGISTRADA,
        ACTUALIZACION_REQUERIDA,
        NO_SOPORTADA,
        DESCONOCIDO
    }

    fun estadoBiometria(context: Context): Estado {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS               -> Estado.DISPONIBLE
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE     -> Estado.SIN_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE  -> Estado.HARDWARE_NO_DISPONIBLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED   -> Estado.NINGUNA_REGISTRADA
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> Estado.ACTUALIZACION_REQUERIDA
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED     -> Estado.NO_SOPORTADA
            else                                             -> Estado.DESCONOCIDO
        }
    }

    fun biometriaDisponible(context: Context): Boolean =
        estadoBiometria(context) == Estado.DISPONIBLE

    /**
     * Lanza el prompt biométrico del sistema.
     *
     * @param activity  FragmentActivity donde se mostrará el prompt.
     * @param onSuccess callback invocado cuando la autenticación es exitosa.
     * @param onError   callback invocado en caso de error; recibe el mensaje
     *                  traducido por el SO para mostrar al usuario.
     * @param onFallback callback invocado cuando el usuario presiona
     *                   "Usar PIN" (botón negativo). Permite al UI abrir
     *                   el diálogo de PIN.
     */
    fun autenticar(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onFallback: () -> Unit = {}
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        val callback = object : BiometricPrompt.AuthenticationCallback() {

            override fun onAuthenticationSucceeded(
                result: BiometricPrompt.AuthenticationResult
            ) {
                super.onAuthenticationSucceeded(result)
                Log.d(TAG, "Autenticación biométrica exitosa")
                onSuccess()
            }

            override fun onAuthenticationError(code: Int, msg: CharSequence) {
                super.onAuthenticationError(code, msg)
                Log.w(TAG, "Error biométrico ($code): $msg")
                when (code) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_USER_CANCELED -> onFallback()
                    else -> onError(msg.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                Log.w(TAG, "Intento biométrico no reconocido")
                onError("Autenticación fallida. Intente de nuevo.")
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Verificación de identidad")
            .setSubtitle("Usar biometría para acceder a las notas")
            .setDescription("Sus datos permanecen cifrados en el dispositivo")
            .setNegativeButtonText("Usar PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setConfirmationRequired(false)
            .build()

        BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
    }
}
