package com.example.sicac.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatEditText
import androidx.lifecycle.lifecycleScope
import com.example.sicac.R
import com.example.sicac.data.remote.RetrofitClient // Ajusta a tu cliente Retrofit
import com.example.sicac.data.remote.models.Usuario
import com.example.sicac.data.remote.UsuarioApi
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import com.example.sicac.data.local.TokenManager //Para generar un token provisional y poder registrar paciente

class NuevoUsuario : AppCompatActivity() {

    private val usuarioApi: UsuarioApi by lazy {
        RetrofitClient.getClient(this).create(UsuarioApi::class.java)
    }

    private lateinit var etEmailN: AppCompatEditText
    private lateinit var etPasswordN: TextInputEditText
    private lateinit var etPasswordNConfirmar: TextInputEditText
    private lateinit var btnRegistrar: Button
    private lateinit var btnCancelar: Button

    private var idUsuarioCreado: Int? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.nuevo_usuario)

        TokenManager(this).clearToken()

        etEmailN = findViewById(R.id.etEmailN)
        etPasswordN = findViewById(R.id.etPasswordN)
        etPasswordNConfirmar = findViewById(R.id.etPasswordNConfirmar)
        btnRegistrar = findViewById(R.id.btnRegistrar)
        btnCancelar = findViewById(R.id.btnCancelar)

        btnRegistrar.setOnClickListener { registrarse() }
        btnCancelar.setOnClickListener { cancelar() }
    }

    private fun registrarse() {
        val email = etEmailN.text.toString().trim()
        val pass = etPasswordN.text.toString().trim()
        val valida = etPasswordNConfirmar.text.toString().trim()

        if (email.isEmpty() || pass.isEmpty() || valida.isEmpty()) {
            Toast.makeText(this, "Por favor completar los campos con sus respectivos datos", Toast.LENGTH_SHORT).show()
            return
        }

        if (pass.length < 8) {
            AlertDialog.Builder(this)
                .setTitle("¡Precaución!")
                .setMessage("Estimado Usuario. La contraseña debe tener mínimo 8 caracteres")
                .setCancelable(false)
                .setPositiveButton("Aceptar") { _, _ -> etPasswordN.requestFocus() }
                .show()
            return
        }

        if (pass != valida) {
            AlertDialog.Builder(this)
                .setTitle("¡Precaución!")
                .setMessage("Estimado Usuario. La confirmación de la contraseña no coincide")
                .setCancelable(false)
                .setPositiveButton("Aceptar") { _, _ ->
                    etPasswordNConfirmar.text?.clear()
                    etPasswordNConfirmar.requestFocus()
                }
                .show()
            return
        }

        lifecycleScope.launch {
            try {
                val nuevoUsuario = Usuario(email = email, password = pass)
                val response = usuarioApi.crearUsuario(nuevoUsuario)

                if (response.isSuccessful && response.body() != null) {
                    val resultado = response.body()!!
                    idUsuarioCreado = resultado.usuario?.id
                    val emailCapturado = resultado.usuario?.email ?: email

                    //Se guarda el token provisional recibido
                    resultado.token?.let { tokenRecibido ->
                        TokenManager(this@NuevoUsuario).saveToken(tokenRecibido)
                    }

                    //Si el usuario ya existe en la tabla usuario pero no es médico ni paciente
                    if (resultado.registroIncompleto == true) {
                        etEmailN.setText(emailCapturado)

                        AlertDialog.Builder(this@NuevoUsuario)
                            .setTitle("Cuenta Existente!")
                            .setMessage("Detectamos que ya tiene una cuenta de usuario creada, pero aún no ha completado sus datos personales.\n\n¿Desea continuar con el registro de sus datos de paciente ahora?")
                            .setCancelable(false)
                            .setPositiveButton("Continuar registro") { _, _ ->
                                irARegistroPaciente(idUsuarioCreado, emailCapturado, pass)
                            }
                            .setNegativeButton("Cancelar") { _, _ ->
                                limpiarCampos()
                            }
                            .show()
                        return@launch
                    }

                    AlertDialog.Builder(this@NuevoUsuario)
                        .setTitle("¡Registro Exitoso!")
                        .setMessage("Estimado Usuario.\nUsted ha sido registrado en el sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar con el registro") { _, _ ->
                            irARegistroPaciente(idUsuarioCreado, email, pass)
                        }
                        .show()
                } else {
                    val errorJson = response.errorBody()?.string() ?: "Sin respuesta"
                    val mensajeLimpio = org.json.JSONObject(errorJson).run {
                        if (has("errors")) getJSONObject("errors").run { getJSONArray(keys().next()).getString(0) }
                        else optString("message", errorJson)
                    }
                    Toast.makeText(this@NuevoUsuario, "Error (${response.code()}): $mensajeLimpio", Toast.LENGTH_LONG).show()
                    limpiarCampos()
                }
            } catch (e: Exception) {
                Toast.makeText(this@NuevoUsuario, "Hubo un error de conexión con el servidor: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun irARegistroPaciente(idUsuario: Int?, email: String, password: String) {
        if (idUsuario == null) {
            Toast.makeText(this, "Error: No se obtuvo el ID del usuario", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(this, RegistrarPaciente::class.java).apply {
            putExtra("id_usuario", idUsuario) // Aquí ya no es nulo, viaja como Int puro
            putExtra("email", email)
            putExtra("password", password)
        }
        startActivity(intent)
        finish()
    }

    private fun limpiarCampos() {
        etEmailN.text?.clear()
        etPasswordN.text?.clear()
        etPasswordNConfirmar.text?.clear()
        idUsuarioCreado = null
    }

    private fun cancelar() {
        limpiarCampos()
        finish()
    }

}