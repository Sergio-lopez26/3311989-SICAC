package com.example.sicac.login

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.sicac.R
import com.example.sicac.data.local.TokenManager
import com.example.sicac.data.remote.PasswordApi
import com.example.sicac.data.remote.RetrofitClient
import com.example.sicac.data.remote.mensajeError
import kotlinx.coroutines.launch

// Recuperación de contraseña en 2 pasos:
//  1) El usuario digita su correo -> la API le envía un código de 6 dígitos (vigencia 15 min).
//  2) El usuario digita el código y la nueva contraseña -> la API la actualiza.
class ActivityRecuperarContrasena : AppCompatActivity() {

    private val passwordApi: PasswordApi by lazy {
        RetrofitClient.getClient(this).create(PasswordApi::class.java)
    }

    private lateinit var tvInstruccion: TextView
    private lateinit var contenedorPaso1: LinearLayout
    private lateinit var contenedorPaso2: LinearLayout
    private lateinit var etEmail: EditText
    private lateinit var etCodigo: EditText
    private lateinit var etNuevaPassword: EditText
    private lateinit var etConfirmarPassword: EditText
    private lateinit var btnEnviarCodigo: Button
    private lateinit var btnCambiarPassword: Button
    private lateinit var tvReenviar: TextView
    private lateinit var progress: ProgressBar

    private var emailSolicitado: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO) //Igual que el login: siempre modo claro
        super.onCreate(savedInstanceState)
        setContentView(R.layout.recuperar_contrasena)

        TokenManager(this).clearToken() //Aquí no hay sesión: se evita enviar un token viejo

        tvInstruccion = findViewById(R.id.tvInstruccionRecuperar)
        contenedorPaso1 = findViewById(R.id.contenedorPaso1)
        contenedorPaso2 = findViewById(R.id.contenedorPaso2)
        etEmail = findViewById(R.id.etEmailRecuperar)
        etCodigo = findViewById(R.id.etCodigoRecuperar)
        etNuevaPassword = findViewById(R.id.etNuevaPassword)
        etConfirmarPassword = findViewById(R.id.etConfirmarPassword)
        btnEnviarCodigo = findViewById(R.id.btnEnviarCodigo)
        btnCambiarPassword = findViewById(R.id.btnCambiarPassword)
        tvReenviar = findViewById(R.id.tvReenviarCodigo)
        progress = findViewById(R.id.progressRecuperar)

        btnEnviarCodigo.setOnClickListener { enviarCodigo(esReenvio = false) }
        tvReenviar.setOnClickListener { enviarCodigo(esReenvio = true) }
        btnCambiarPassword.setOnClickListener { cambiarPassword() }
        findViewById<Button>(R.id.btnVolverLogin).setOnClickListener { finish() }
    }

    private fun setCargando(cargando: Boolean) {
        progress.visibility = if (cargando) View.VISIBLE else View.GONE
        btnEnviarCodigo.isEnabled = !cargando
        btnCambiarPassword.isEnabled = !cargando
        tvReenviar.isEnabled = !cargando
    }

    private fun mostrarAviso(titulo: String, mensaje: String, alAceptar: (() -> Unit)? = null) {
        AlertDialog.Builder(this)
            .setTitle(titulo)
            .setMessage(mensaje)
            .setCancelable(false)
            .setPositiveButton("Aceptar") { d, _ ->
                d.dismiss()
                alAceptar?.invoke()
            }
            .show()
    }

    // ---------- Paso 1 ----------
    private fun enviarCodigo(esReenvio: Boolean) {
        val email = if (esReenvio) (emailSolicitado ?: "") else etEmail.text.toString().trim()

        if (email.isEmpty()) {
            Toast.makeText(this, "Por favor digite su correo electrónico", Toast.LENGTH_SHORT).show()
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            mostrarAviso("¡Precaución!", "Estimado Usuario. El correo debe tener un formato válido (ejemplo: usuario@dominio.com)")
            return
        }

        setCargando(true)
        lifecycleScope.launch {
            try {
                val res = passwordApi.solicitarCodigo(mapOf("email" to email))
                if (res.isSuccessful) {
                    emailSolicitado = email
                    pasarAPaso2(email)
                    if (esReenvio) Toast.makeText(this@ActivityRecuperarContrasena, "Código reenviado", Toast.LENGTH_SHORT).show()
                } else {
                    mostrarAviso("No se pudo enviar el código", res.mensajeError())
                }
            } catch (e: Exception) {
                Toast.makeText(this@ActivityRecuperarContrasena, "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                setCargando(false)
            }
        }
    }

    private fun pasarAPaso2(email: String) {
        // La API responde igual exista o no el correo (así no se revela quién está registrado)
        tvInstruccion.text = "Si $email está registrado, recibirá un código de 6 dígitos. Digítelo junto con su nueva contraseña (vigencia: 15 minutos)."
        contenedorPaso1.visibility = View.GONE
        contenedorPaso2.visibility = View.VISIBLE
        etCodigo.requestFocus()
    }

    // ---------- Paso 2 ----------
    private fun cambiarPassword() {
        val email = emailSolicitado ?: return
        val codigo = etCodigo.text.toString().trim()
        val password = etNuevaPassword.text.toString().trim()
        val confirmar = etConfirmarPassword.text.toString().trim()

        if (codigo.isEmpty() || password.isEmpty() || confirmar.isEmpty()) {
            Toast.makeText(this, "Por favor completar los campos con sus respectivos datos", Toast.LENGTH_SHORT).show()
            return
        }
        if (codigo.length != 6) {
            mostrarAviso("¡Precaución!", "Estimado Usuario. El código debe tener 6 dígitos")
            return
        }
        //Misma validación del login y del registro (mínimo 8 caracteres)
        if (password.length < 8) {
            mostrarAviso("¡Precaución!", "Estimado Usuario. La contraseña debe tener mínimo 8 caracteres")
            return
        }
        if (password != confirmar) {
            mostrarAviso("¡Precaución!", "Estimado Usuario. La confirmación de la contraseña no coincide") {
                etConfirmarPassword.text?.clear()
                etConfirmarPassword.requestFocus()
            }
            return
        }

        setCargando(true)
        lifecycleScope.launch {
            try {
                val res = passwordApi.restablecer(
                    mapOf(
                        "email" to email,
                        "codigo" to codigo,
                        "password" to password,
                        "password_confirmation" to confirmar
                    )
                )
                if (res.isSuccessful) {
                    mostrarAviso(
                        "¡Contraseña Actualizada!",
                        "Estimado Usuario. Su contraseña fue cambiada exitosamente. Ya puede iniciar sesión."
                    ) { finish() }
                } else {
                    mostrarAviso("No se pudo cambiar la contraseña", res.mensajeError())
                }
            } catch (e: Exception) {
                Toast.makeText(this@ActivityRecuperarContrasena, "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                setCargando(false)
            }
        }
    }
}
