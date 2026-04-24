package com.ejemplo.notasseguras

import android.app.Application
import android.util.Log

/**
 * Clase Application de la app.
 * Aquí se podrían inicializar singletons adicionales (logging remoto,
 * métricas, etc). Por ahora sólo registra el arranque para trazabilidad.
 */
class NotasSegurasApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Log.i("NotasSegurasApp", "Aplicación iniciada. Módulo de seguridad listo.")
    }
}
