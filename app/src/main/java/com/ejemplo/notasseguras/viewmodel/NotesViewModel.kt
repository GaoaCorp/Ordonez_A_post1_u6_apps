package com.ejemplo.notasseguras.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.ejemplo.notasseguras.security.SecureStorageManager

/**
 * NotesViewModel
 *
 * Coordina el almacenamiento seguro y el estado de la UI.
 * Mantiene la separación de responsabilidades: la Activity no conoce
 * los detalles de cifrado, sólo observa LiveData.
 */
class NotesViewModel(app: Application) : AndroidViewModel(app) {

    /** Token actualmente almacenado (o null si no hay sesión). */
    val tokenGuardado = MutableLiveData<String?>(
        SecureStorageManager.obtenerToken(app)
    )

    /** Contenido de la última nota guardada. */
    val notaGuardada = MutableLiveData<String?>(
        SecureStorageManager.obtenerNota(app)
    )

    /** Mensaje de error o feedback para mostrar al usuario. */
    val mensaje = MutableLiveData<String>("")

    /** Indica si el contenido está actualmente visible (tras biometría). */
    val contenidoVisible = MutableLiveData(false)

    // ---------------------------------------------------------------
    // Operaciones sobre el token
    // ---------------------------------------------------------------

    fun guardarToken(token: String) {
        val limpio = token.trim()
        if (limpio.isBlank()) {
            mensaje.value = "El token no puede estar vacío"
            return
        }
        SecureStorageManager.guardarToken(getApplication(), limpio)
        tokenGuardado.value = limpio
        mensaje.value = "Token guardado (cifrado con AES-256-GCM)"
    }

    // ---------------------------------------------------------------
    // Operaciones sobre la nota
    // ---------------------------------------------------------------

    fun guardarNota(contenido: String) {
        if (contenido.isBlank()) {
            mensaje.value = "La nota no puede estar vacía"
            return
        }
        SecureStorageManager.guardarNota(getApplication(), contenido)
        notaGuardada.value = contenido
        mensaje.value = "Nota guardada de forma segura"
    }

    // ---------------------------------------------------------------
    // PIN
    // ---------------------------------------------------------------

    fun guardarPin(pin: String) {
        if (pin.length < 4) {
            mensaje.value = "El PIN debe tener al menos 4 dígitos"
            return
        }
        SecureStorageManager.guardarPin(getApplication(), pin)
        mensaje.value = "PIN configurado"
    }

    fun verificarPin(pin: String): Boolean {
        val ok = SecureStorageManager.verificarPin(getApplication(), pin)
        mensaje.value = if (ok) "PIN correcto" else "PIN incorrecto"
        if (ok) contenidoVisible.value = true
        return ok
    }

    fun existePin(): Boolean =
        SecureStorageManager.existePin(getApplication())

    // ---------------------------------------------------------------
    // Visibilidad de contenido tras autenticación
    // ---------------------------------------------------------------

    fun marcarAutenticado() {
        contenidoVisible.value = true
        mensaje.value = "Acceso concedido"
    }

    fun bloquearContenido() {
        contenidoVisible.value = false
    }

    // ---------------------------------------------------------------
    // Logout seguro
    // ---------------------------------------------------------------

    fun cerrarSesion() {
        SecureStorageManager.limpiarSesion(getApplication())
        tokenGuardado.value = null
        contenidoVisible.value = false
        mensaje.value = "Sesión cerrada. Token eliminado."
    }
}
