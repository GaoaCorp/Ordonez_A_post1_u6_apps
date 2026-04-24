package com.ejemplo.notasseguras

import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.ejemplo.notasseguras.databinding.ActivityMainBinding
import com.ejemplo.notasseguras.security.BiometricHelper
import com.ejemplo.notasseguras.viewmodel.NotesViewModel

/**
 * MainActivity
 *
 * Pantalla principal de la app "Notas Seguras".
 * Orquesta:
 *   1. Registro / verificación de PIN como fallback
 *   2. Autenticación biométrica con BiometricPrompt
 *   3. Operaciones CRUD sobre el token y la nota cifrados
 *   4. Logout seguro
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: NotesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        observarEstado()
        configurarListeners()
        actualizarEstadoBiometria()
    }

    // ---------------------------------------------------------------
    // Bindings reactivos
    // ---------------------------------------------------------------

    private fun observarEstado() {
        viewModel.mensaje.observe(this) { msg ->
            if (msg.isNotBlank()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.tokenGuardado.observe(this) { token ->
            binding.tvEstadoToken.text = if (token.isNullOrBlank()) {
                "Estado: sin token"
            } else {
                "Estado: token guardado (oculto)"
            }
        }

        viewModel.contenidoVisible.observe(this) { visible ->
            if (visible) {
                val token = viewModel.tokenGuardado.value.orEmpty()
                val nota  = viewModel.notaGuardada.value.orEmpty()
                binding.tvTokenRevelado.text = "Token: $token"
                binding.tvNotaRevelada.text  = "Nota: $nota"
                binding.grupoRevelado.visibility = android.view.View.VISIBLE
            } else {
                binding.grupoRevelado.visibility = android.view.View.GONE
            }
        }
    }

    // ---------------------------------------------------------------
    // Listeners
    // ---------------------------------------------------------------

    private fun configurarListeners() {

        binding.btnGuardarToken.setOnClickListener {
            val token = binding.etToken.text.toString()
            viewModel.guardarToken(token)
            binding.etToken.setText("")
        }

        binding.btnGuardarNota.setOnClickListener {
            val nota = binding.etNota.text.toString()
            viewModel.guardarNota(nota)
            binding.etNota.setText("")
        }

        binding.btnAutenticar.setOnClickListener {
            iniciarAutenticacion()
        }

        binding.btnConfigurarPin.setOnClickListener {
            mostrarDialogoConfigurarPin()
        }

        binding.btnLogout.setOnClickListener {
            viewModel.cerrarSesion()
            // Nota para el estudiante / evaluador:
            // Verificar con ADB que el token fue eliminado:
            //   $ adb shell run-as com.ejemplo.notasseguras \
            //       cat shared_prefs/secure_notes_prefs.xml
            //   -> El entry del token ya no debe aparecer (ni cifrado).
        }

        binding.btnBloquear.setOnClickListener {
            viewModel.bloquearContenido()
        }
    }

    // ---------------------------------------------------------------
    // Biometría
    // ---------------------------------------------------------------

    private fun actualizarEstadoBiometria() {
        val estado = BiometricHelper.estadoBiometria(this)
        binding.tvEstadoBiometria.text = "Biometría: ${estado.name}"
    }

    private fun iniciarAutenticacion() {
        when (BiometricHelper.estadoBiometria(this)) {
            BiometricHelper.Estado.DISPONIBLE -> {
                BiometricHelper.autenticar(
                    activity   = this,
                    onSuccess  = { viewModel.marcarAutenticado() },
                    onError    = { msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() },
                    onFallback = { mostrarDialogoIngresarPin() }
                )
            }
            BiometricHelper.Estado.NINGUNA_REGISTRADA,
            BiometricHelper.Estado.SIN_HARDWARE,
            BiometricHelper.Estado.HARDWARE_NO_DISPONIBLE -> {
                Toast.makeText(
                    this,
                    "Biometría no disponible. Usando PIN.",
                    Toast.LENGTH_SHORT
                ).show()
                mostrarDialogoIngresarPin()
            }
            else -> {
                Toast.makeText(this, "Biometría no soportada en este dispositivo",
                    Toast.LENGTH_SHORT).show()
                mostrarDialogoIngresarPin()
            }
        }
    }

    // ---------------------------------------------------------------
    // Diálogos de PIN (fallback)
    // ---------------------------------------------------------------

    private fun mostrarDialogoConfigurarPin() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Mínimo 4 dígitos"
        }
        AlertDialog.Builder(this)
            .setTitle("Configurar PIN")
            .setMessage("Este PIN se usará si la biometría no está disponible.")
            .setView(input)
            .setPositiveButton("Guardar") { _, _ ->
                viewModel.guardarPin(input.text.toString())
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoIngresarPin() {
        if (!viewModel.existePin()) {
            Toast.makeText(this,
                "No hay PIN configurado. Configúrelo primero.",
                Toast.LENGTH_LONG).show()
            return
        }
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Ingrese su PIN"
        }
        AlertDialog.Builder(this)
            .setTitle("Ingresar PIN")
            .setView(input)
            .setPositiveButton("Verificar") { _, _ ->
                viewModel.verificarPin(input.text.toString())
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
