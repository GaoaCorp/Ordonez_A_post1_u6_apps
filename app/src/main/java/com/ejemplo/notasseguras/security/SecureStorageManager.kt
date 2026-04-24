package com.ejemplo.notasseguras.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * SecureStorageManager
 *
 * Singleton que centraliza todas las operaciones de almacenamiento seguro
 * de la aplicación. Encapsula la creación de la MasterKey (respaldada por
 * el Android Keystore, hardware-backed cuando el dispositivo lo soporta)
 * y la instancia de EncryptedSharedPreferences.
 *
 * Esquema criptográfico aplicado:
 *  - MasterKey: AES256_GCM (clave maestra generada en el Keystore)
 *  - Nombres de claves (keys): AES256_SIV  (determinístico para permitir lookup)
 *  - Valores (values):         AES256_GCM  (autenticado, con IV aleatorio)
 *
 * El resto de la aplicación NUNCA debe acceder directamente a SharedPreferences
 * ni a las APIs criptográficas. Toda interacción pasa por este objeto.
 */
object SecureStorageManager {

    private const val TAG = "SecureStorageManager"

    // Nombre del archivo de preferencias cifrado generado en /data/data/<pkg>/shared_prefs/
    private const val PREFS_NAME = "secure_notes_prefs"

    // Claves lógicas dentro del archivo cifrado
    private const val KEY_SESSION_TOKEN = "session_token"
    private const val KEY_USER_PIN      = "user_pin"
    private const val KEY_LAST_NOTE     = "last_note_content"

    /**
     * Construye (o recupera) la instancia de EncryptedSharedPreferences.
     * La MasterKey es generada/recuperada del Android Keystore de forma
     * transparente por la librería androidx.security.crypto.
     */
    private fun getPrefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // ---------------------------------------------------------------
    // Token de sesión
    // ---------------------------------------------------------------

    fun guardarToken(context: Context, token: String) {
        getPrefs(context).edit()
            .putString(KEY_SESSION_TOKEN, token)
            .apply()
        Log.d(TAG, "Token de sesión almacenado (cifrado con AES-256-GCM)")
    }

    fun obtenerToken(context: Context): String? =
        getPrefs(context).getString(KEY_SESSION_TOKEN, null)

    // ---------------------------------------------------------------
    // PIN de usuario (segundo factor local)
    // ---------------------------------------------------------------

    fun guardarPin(context: Context, pin: String) {
        getPrefs(context).edit()
            .putString(KEY_USER_PIN, pin)
            .apply()
        Log.d(TAG, "PIN de usuario almacenado (cifrado)")
    }

    fun verificarPin(context: Context, pinIngresado: String): Boolean =
        getPrefs(context).getString(KEY_USER_PIN, null) == pinIngresado

    fun existePin(context: Context): Boolean =
        getPrefs(context).contains(KEY_USER_PIN)

    // ---------------------------------------------------------------
    // Nota personal protegida
    // ---------------------------------------------------------------

    fun guardarNota(context: Context, contenido: String) {
        getPrefs(context).edit()
            .putString(KEY_LAST_NOTE, contenido)
            .apply()
        Log.d(TAG, "Nota personal almacenada cifrada")
    }

    fun obtenerNota(context: Context): String? =
        getPrefs(context).getString(KEY_LAST_NOTE, null)

    // ---------------------------------------------------------------
    // Logout / limpieza de sesión
    // ---------------------------------------------------------------

    /**
     * Elimina el token de sesión del almacenamiento.
     * Nota: conservamos el PIN y las notas por decisión de diseño,
     * ya que el logout cierra la sesión pero no borra los datos del usuario.
     * Para un "wipe" completo usar [borrarTodo].
     */
    fun limpiarSesion(context: Context) {
        getPrefs(context).edit()
            .remove(KEY_SESSION_TOKEN)
            .apply()
        Log.d(TAG, "Sesión cerrada: token eliminado del almacenamiento seguro")
    }

    /**
     * Borra TODO el contenido del archivo cifrado. Útil para desinstalación
     * lógica o "pánic button". La MasterKey permanece en el Keystore.
     */
    fun borrarTodo(context: Context) {
        getPrefs(context).edit().clear().apply()
        Log.d(TAG, "Almacenamiento seguro vaciado por completo")
    }
}
