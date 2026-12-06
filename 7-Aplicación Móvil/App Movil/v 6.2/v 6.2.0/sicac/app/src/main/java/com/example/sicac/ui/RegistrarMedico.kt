package com.example.sicac.ui

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sicac.R
import com.example.sicac.data.remote.models.Usuario
import com.example.sicac.data.remote.models.Medico
import com.example.sicac.data.remote.models.TipoDocumento
import com.example.sicac.data.remote.UsuarioApi
import com.example.sicac.data.remote.MedicoApi
import com.example.sicac.data.remote.RetrofitClient
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class RegistrarMedico : Fragment() {

    private val usuarioApi: UsuarioApi by lazy {
        RetrofitClient.getClient(requireContext()).create(UsuarioApi::class.java)
    }
    private val medicoApi: MedicoApi by lazy {
        RetrofitClient.getClient(requireContext()).create(MedicoApi::class.java)
    }

    // Vistas principales
    private lateinit var rvUsuarios: RecyclerView
    private lateinit var etBuscarEmail: EditText
    private lateinit var cardFormularioRM: MaterialCardView
    private lateinit var spTipoDocumento: Spinner
    private lateinit var etNumeroDocumento: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etNombres: TextInputEditText
    private lateinit var etApellidos: TextInputEditText
    private lateinit var etMatriculaProfesional: TextInputEditText
    private lateinit var etNumeroCelular: TextInputEditText

    // Gestor (Adapter) y estado
    private lateinit var adapterGU: GestorUsuarios
    private var listaUsuarios: List<Usuario> = emptyList()
    private var tiposDoc: List<TipoDocumento> = emptyList()
    private var usuarioSeleccionado: Usuario? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.registrar_medico, container, false)
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        inicializarVistas(view)
        configurarRecyclerYBuscador()
        configurarBotones(view)
        cargarUsuarios()
    }

    private fun inicializarVistas(view: View) {
        rvUsuarios = view.findViewById(R.id.rvUsuarios)
        etBuscarEmail = view.findViewById(R.id.etBuscarEmail)
        cardFormularioRM = view.findViewById(R.id.cardFormularioRM)
        spTipoDocumento = view.findViewById(R.id.spTipoDocumento)
        etNumeroDocumento = view.findViewById(R.id.etNumeroDocumento)
        etEmail = view.findViewById(R.id.etEmail)
        etPassword = view.findViewById(R.id.etPassword)
        etNombres = view.findViewById(R.id.etNombres)
        etApellidos = view.findViewById(R.id.etApellidos)
        etMatriculaProfesional = view.findViewById(R.id.etMatriculaProfesional)
        etNumeroCelular = view.findViewById(R.id.etNumeroCelular)
    }

    private fun configurarRecyclerYBuscador() {
        rvUsuarios.layoutManager = LinearLayoutManager(requireContext())

        adapterGU = GestorUsuarios(emptyList()) { usuario ->
            seleccionarUsuario(usuario)
        }
        rvUsuarios.adapter = adapterGU

        //Filtro por email
        etBuscarEmail.addTextChangedListener { texto ->
            val query = texto.toString().trim().lowercase()
            val filtrados = listaUsuarios.filter {
                it.email.lowercase().contains(query)
            }
            adapterGU.actualizarLista(filtrados)
        }
    }

    private fun configurarBotones(view: View) {

        view.findViewById<Button>(R.id.btnRegistrarUsuarioM).setOnClickListener {
            mostrarModalNuevoUsuario()
        }

        view.findViewById<Button>(R.id.btnRegistrar).setOnClickListener {
            validarYRegistrarMedico()
        }

        view.findViewById<Button>(R.id.btnCancelar).setOnClickListener {
            limpiarYOcultarFormulario()
        }
    }

    private fun cargarUsuarios(filtroEmail: String? = null) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val deferredUsuarios = async { usuarioApi.obtenerUsuario() }
                val deferredTiposDoc = async { medicoApi.obtenerTiposDocumento() }

                val resUsuario = deferredUsuarios.await()
                val resTiposDoc = deferredTiposDoc.await()

                if (resTiposDoc.isSuccessful) {
                    tiposDoc = resTiposDoc.body() ?: emptyList()
                    spTipoDocumento.adapter = ArrayAdapter(
                        requireContext(),
                        android.R.layout.simple_spinner_dropdown_item,
                        tiposDoc
                    )
                }

                if (resUsuario.isSuccessful && resUsuario.body() != null) {
                    listaUsuarios = resUsuario.body()!!

                    //Si se creo un usuario previamente, aplicamos el filtro en el buscador
                    if (!filtroEmail.isNullOrEmpty()) {
                        etBuscarEmail.setText(filtroEmail)
                        etBuscarEmail.setSelection(filtroEmail.length) //Mueve el cursor al final
                    } else {
                        // Si hay texto previo en el buscador, se mantiene el filtro y si no, se muestran los usuarios registrados
                        val queryActual = etBuscarEmail.text.toString().trim().lowercase()
                        val filtrados = if (queryActual.isEmpty()) listaUsuarios else {
                            listaUsuarios.filter { it.email.lowercase().contains(queryActual) }
                        }
                        adapterGU.actualizarLista(filtrados)
                    }
                } else if (resUsuario.code() == 404) {
                    listaUsuarios = emptyList()
                    adapterGU.actualizarLista(emptyList())
                } else {
                    Toast.makeText(requireContext(), "Error al cargar usuarios (${resUsuario.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error de red: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun seleccionarUsuario(usuario: Usuario) {
        //Esto es para ocultar el form si se oprime el mismo usuario que abrio el form - por decirlo de alguna manera
        if (usuarioSeleccionado?.id == usuario.id && cardFormularioRM.visibility == View.VISIBLE) {
            limpiarYOcultarFormulario()
            return
        }
        //Esto es si el form está oculto (lo que se dejo por default)
        usuarioSeleccionado = usuario
        cardFormularioRM.visibility = View.VISIBLE
        etEmail.setText(usuario.email)
        etPassword.setText(usuario.password ?: "********")
    }

    private fun limpiarYOcultarFormulario() {
        usuarioSeleccionado = null
        spTipoDocumento.setSelection(0)
        etNumeroDocumento.text?.clear()
        etEmail.text?.clear()
        etPassword.text?.clear()
        etNombres.text?.clear()
        etApellidos.text?.clear()
        etMatriculaProfesional.text?.clear()
        etNumeroCelular.text?.clear()
        cardFormularioRM.visibility = View.GONE
        if (spTipoDocumento.adapter != null && spTipoDocumento.adapter.count > 0) {
            spTipoDocumento.setSelection(0)
        }
    }

    private fun validarYRegistrarMedico() {
        val usuario = usuarioSeleccionado
        val tipoDocSeleccionado = spTipoDocumento.selectedItem as? TipoDocumento
        val tipoDoc = tipoDocSeleccionado?.id
        val numDoc = etNumeroDocumento.text.toString().trim()
        val nombres = etNombres.text.toString().trim()
        val apellidos = etApellidos.text.toString().trim()
        val matriculaProfesional = etMatriculaProfesional.text.toString().trim()
        val numCelular = etNumeroCelular.text.toString().trim()

        if (usuario == null || usuario.id == null || tipoDoc == null || numDoc.isEmpty() || nombres.isEmpty() || apellidos.isEmpty() || matriculaProfesional.isEmpty() || numCelular.isEmpty()) {
            Toast.makeText(requireContext(), "Por favor completar los campos obligatorios", Toast.LENGTH_SHORT).show()
            return
        }

        //Acá ya es para registrar propiamente
        val nuevoMedico = Medico(
            id_usuario = usuario.id,
            id_tipo_documento = tipoDoc,
            numero_documento = numDoc,
            email = usuario.email,
            password = etPassword.text.toString().trim(),
            nombres = nombres,
            apellidos = apellidos,
            matricula_profesional = matriculaProfesional,
            numero_celular = numCelular,
            estado_medico = "Activo"
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = medicoApi.crearMedico(nuevoMedico)
                if (res.isSuccessful) {
                    android.app.AlertDialog.Builder(requireContext())
                        .setTitle("¡Médico Registrado!")
                        .setMessage("El médico ha sido registrado en el sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar") { _, _ ->
                            limpiarYOcultarFormulario()
                        }
                        .show()
                } else {
                    val errorJson = res.errorBody()?.string() ?: "Sin detalle"
                    val mensajeLimpio = org.json.JSONObject(errorJson).run {
                        if (has("errors")) getJSONObject("errors").run { getJSONArray(keys().next()).getString(0) }
                        else optString("message", errorJson)
                    }
                    Toast.makeText(requireContext(), "Error (${res.code()}): $mensajeLimpio", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error en el servidor: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun mostrarModalNuevoUsuario() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.nuevo_usuario_medico, null)

        val etNuevoEmail = dialogView.findViewById<TextInputEditText>(R.id.etNuevoEmail)
        val etNuevaPassword = dialogView.findViewById<TextInputEditText>(R.id.etNuevaPassword)
        val btnRegistrar = dialogView.findViewById<Button>(R.id.btnRegistrarNuevo)
        val btnCancelar = dialogView.findViewById<Button>(R.id.btnCancelarNuevo)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        btnRegistrar.setOnClickListener {
            val email = etNuevoEmail.text.toString().trim()
            val password = etNuevaPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Completa los campos de email y/o password", Toast.LENGTH_SHORT).show()
            } else {
                registrarUsuario(email, password, dialog)
            }
        }

        btnCancelar.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun registrarUsuario(email: String, password: String, dialog: AlertDialog) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val nuevoUsuario = Usuario(email = email, password = password)
                val response = usuarioApi.crearUsuario(nuevoUsuario)

                if (response.isSuccessful && response.body() != null) {
                    val resultado = response.body()!! //Captura los datos ingresados
                    Toast.makeText(requireContext(), resultado.message, Toast.LENGTH_SHORT).show()

                    dialog.dismiss()
                    //Acá ya se coloca el email recien creado o mejor, registrado
                    cargarUsuarios(filtroEmail = email)

                    resultado.usuario?.let { usuarioCreado ->
                        seleccionarUsuario(usuarioCreado)
                    }
                } else {
                    val errorJson = response.errorBody()?.string() ?: "Sin respuesta"
                    val mensajeLimpio = org.json.JSONObject(errorJson).run {
                        if (has("errors")) getJSONObject("errors").run { getJSONArray(keys().next()).getString(0) }
                        else optString("message", errorJson)
                    }
                    Toast.makeText(requireContext(), "Error ${response.code()}: $mensajeLimpio", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error de red: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}