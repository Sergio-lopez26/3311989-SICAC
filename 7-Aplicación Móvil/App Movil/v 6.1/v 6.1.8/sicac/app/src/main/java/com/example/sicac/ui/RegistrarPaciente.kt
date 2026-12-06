package com.example.sicac.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Toast
import android.app.AlertDialog
import android.app.DatePickerDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.sicac.R
import com.example.sicac.data.remote.models.Paciente
import com.example.sicac.data.remote.models.TipoDocumento
import com.example.sicac.data.remote.PacienteApi
import com.example.sicac.data.remote.RetrofitClient
import com.example.sicac.login.ActivityLogin
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import com.example.sicac.data.local.TokenManager //Para lo del token provisional previo

class RegistrarPaciente : AppCompatActivity() {

    private val pacienteApi: PacienteApi by lazy {
        RetrofitClient.getClient(this).create(PacienteApi::class.java)
    }

    private var idUsuario: Int = -1
    private var emailUsuario: String = ""
    private var passwordUsuario: String = ""
    private var esMenorDeEdad: Boolean = false
    private var tiposDoc: List<TipoDocumento> = emptyList()

    // Vistas principales
    private lateinit var cardAcudiente: MaterialCardView
    private lateinit var spTipoDocumento: Spinner
    private lateinit var etNumeroDocumento: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var tilPassword: TextInputLayout
    private lateinit var etPassword: TextInputEditText
    private lateinit var etPrimerNombre: TextInputEditText
    private lateinit var etSegundoNombre: TextInputEditText
    private lateinit var etPrimerApellido: TextInputEditText
    private lateinit var etSegundoApellido: TextInputEditText
    private lateinit var etFechaNacimiento: TextInputEditText
    private lateinit var etNumeroCelular: TextInputEditText
    private lateinit var spTipoSangre: Spinner
    private lateinit var spGenero: Spinner
    private lateinit var etNombreAcudiente: TextInputEditText
    private lateinit var etDocumentoAcudiente: TextInputEditText

    private val opcionesSangre = listOf("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+")
    private val opcionesGenero = listOf("Femenino", "Masculino")
    private val opcionesEstado = listOf("Activo", "Inactivo")

    override fun onCreate(savedInstanceState: Bundle?){
        super.onCreate(savedInstanceState)
        setContentView(R.layout.registrar_paciente)

        inicializarVistas()
        recibirDatosUsuario()
        configurarSpinners()
        configurarFechaNacimiento()
        configurarBotones()
    }

    private fun inicializarVistas() {
        cardAcudiente = findViewById(R.id.cardAcudiente)
        spTipoDocumento = findViewById(R.id.spTipoDocumento)
        etNumeroDocumento = findViewById(R.id.etNumeroDocumento)
        etEmail = findViewById(R.id.etEmail)
        tilPassword = findViewById(R.id.tilPassword)
        etPassword = findViewById(R.id.etPassword)
        etPrimerNombre = findViewById(R.id.etPrimerNombre)
        etSegundoNombre = findViewById(R.id.etSegundoNombre)
        etPrimerApellido = findViewById(R.id.etPrimerApellido)
        etSegundoApellido = findViewById(R.id.etSegundoApellido)
        etFechaNacimiento = findViewById(R.id.etFechaNacimiento)
        etNumeroCelular = findViewById(R.id.etNumeroCelular)
        spTipoSangre = findViewById(R.id.spTipoSangre)
        spGenero = findViewById(R.id.spGenero)
        etNombreAcudiente = findViewById(R.id.etNombreAcudiente)
        etDocumentoAcudiente = findViewById(R.id.etDocumentoAcudiente)
    }

    private fun recibirDatosUsuario() {
        idUsuario = intent.getIntExtra("id_usuario", -1)
        emailUsuario = intent.getStringExtra("email") ?: ""
        passwordUsuario = intent.getStringExtra("password") ?: ""

        etEmail.setText(emailUsuario)
        etPassword.setText(passwordUsuario)
    }

    private fun configurarFechaNacimiento() {
        etFechaNacimiento.setOnClickListener {
            val hoy = Calendar.getInstance()
            val dialog = DatePickerDialog(
                this,
                { _, year, month, day ->
                    val fecha = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                    etFechaNacimiento.setText(fecha)
                    evaluarMayoriaDeEdad(year, month, day)
                },
                hoy.get(Calendar.YEAR),
                hoy.get(Calendar.MONTH),
                hoy.get(Calendar.DAY_OF_MONTH)
            )
            dialog.datePicker.maxDate = hoy.timeInMillis
            dialog.show()
        }
    }

    private fun evaluarMayoriaDeEdad(anioNac: Int, mesNac: Int, diaNac: Int) {
        val hoy = Calendar.getInstance()
        var edad = hoy.get(Calendar.YEAR) - anioNac

        if (hoy.get(Calendar.MONTH) < mesNac ||
            (hoy.get(Calendar.MONTH) == mesNac && hoy.get(Calendar.DAY_OF_MONTH) < diaNac)
        ) {
            edad--
        }

        if (edad < 18) {
            esMenorDeEdad = true
            cardAcudiente.visibility = View.VISIBLE
        } else {
            esMenorDeEdad = false
            cardAcudiente.visibility = View.GONE
            etNombreAcudiente.text?.clear()
            etDocumentoAcudiente.text?.clear()
        }
    }

    private fun configurarSpinners() {
        lifecycleScope.launch {
            try {
                val resTiposDoc = pacienteApi.obtenerTiposDocumento()
                if (resTiposDoc.isSuccessful) {
                    tiposDoc = resTiposDoc.body() ?: emptyList()
                    spTipoDocumento.adapter = ArrayAdapter(
                        this@RegistrarPaciente,
                        android.R.layout.simple_spinner_dropdown_item,
                        tiposDoc
                    )
                }else {
                    Toast.makeText(this@RegistrarPaciente, "Error al cargar tipos de documento (${resTiposDoc.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@RegistrarPaciente, "Error en el servidor", Toast.LENGTH_SHORT).show()
            }
        }

        spTipoSangre.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item , opcionesSangre)
        spGenero.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item , opcionesGenero)
    }

    private fun configurarBotones() {

        findViewById<Button>(R.id.btnRegistrar).setOnClickListener {
            validarYRegistrarPaciente()
        }

        findViewById<Button>(R.id.btnCancelar).setOnClickListener {
            TokenManager(this).clearToken() //Se limpia el token provisional
            finish() //Es para cerrar la "pantalla" actual o mejor, vista, y volver a la anterior
        }
    }

    private fun validarYRegistrarPaciente() {
        val tipoDocSeleccionado = spTipoDocumento.selectedItem as? TipoDocumento
        val tipoDoc = tipoDocSeleccionado?.id
        val numDoc = etNumeroDocumento.text.toString().trim()
        val primerNombre = etPrimerNombre.text.toString().trim()
        val segundoNombre = etSegundoNombre.text.toString().trim().ifEmpty { null }
        val primerApellido = etPrimerApellido.text.toString().trim()
        val segundoApellido = etSegundoApellido.text.toString().trim().ifEmpty { null }
        val fechaNacimiento = etFechaNacimiento.text.toString().trim()
        val numCelular = etNumeroCelular.text.toString().trim()
        val tipoSangre = spTipoSangre.selectedItem.toString()
        val genero = spGenero.selectedItem.toString()

        if (idUsuario == -1 || tipoDoc == null || numDoc.isEmpty() || primerNombre.isEmpty() || primerApellido.isEmpty() ||
            fechaNacimiento.isEmpty() || numCelular.isEmpty() ){
            Toast.makeText(this, "Por favor completar los campos obligatorios", Toast.LENGTH_SHORT).show()
            return
        }

        //Validar acudiente solo si es menor de edad
        var nombreAcudiente: String? = null
        var docAcudiente: String? = null

        if (esMenorDeEdad) {
            nombreAcudiente = etNombreAcudiente.text.toString().trim()
            docAcudiente = etDocumentoAcudiente.text.toString().trim()

            if (nombreAcudiente.isEmpty() || docAcudiente.isEmpty()) {
                Toast.makeText(this, "Debe ingresar los datos del acudiente para menores de edad", Toast.LENGTH_SHORT).show()
                return
            }
        }

        //Acá ya es para registrar propiamente
        val nuevoPaciente = Paciente(
            id_usuario = idUsuario,
            id_tipo_documento = tipoDoc,
            numero_documento = numDoc,
            email = emailUsuario,
            password = passwordUsuario,
            fecha_nacimiento = fechaNacimiento,
            primer_nombre = primerNombre,
            segundo_nombre = segundoNombre,
            primer_apellido = primerApellido,
            segundo_apellido = segundoApellido,
            numero_celular = numCelular,
            tipo_sangre = tipoSangre,
            genero = genero,
            nombre_acudiente = nombreAcudiente,
            documento_acudiente = docAcudiente,
            estado_paciente = "Activo"
        )

        lifecycleScope.launch {
            try {
                val res = pacienteApi.crearPaciente(nuevoPaciente)
                if (res.isSuccessful) {
                    android.app.AlertDialog.Builder(this@RegistrarPaciente)
                        .setTitle("¡Paciente Registrado!")
                        .setMessage("El paciente ha sido registrado en el sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar") { _, _ ->
                            TokenManager(this@RegistrarPaciente).clearToken() //Se limpia el token provisional
                            val intent = Intent(this@RegistrarPaciente, ActivityLogin::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                            startActivity(intent)
                            finish()
                        }
                        .show()
                } else {
                    val errorJson = res.errorBody()?.string() ?: "Sin detalle"
                    val mensajeLimpio = org.json.JSONObject(errorJson).run {
                        if (has("errors")) getJSONObject("errors").run { getJSONArray(keys().next()).getString(0) }
                        else optString("message", errorJson)
                    }
                    Toast.makeText(this@RegistrarPaciente, "Error (${res.code()}): $mensajeLimpio", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@RegistrarPaciente, "Error en el servidor: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}