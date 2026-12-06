package com.example.sicac.ui

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sicac.R
//Importanciones propias del proyecto
import com.example.sicac.data.remote.models.Rol
import com.example.sicac.data.remote.RolApi
import com.example.sicac.data.remote.RetrofitClient
//Importaciones de diseño
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
//Corrutinas para tareas pesadas
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class GestionarRoles : Fragment() {

    private val apiService: RolApi by lazy {
        RetrofitClient.getClient(requireContext()).create(RolApi::class.java)
    }

    private var listRol: List<Rol> = emptyList()
    private var rolSeleccionado: Rol? = null

    private lateinit var adapter: GestorRoles
    private lateinit var scrollPrincipalR: NestedScrollView
    private lateinit var cardFormularioR: MaterialCardView
    private lateinit var cardFormularioRNuevo: MaterialCardView
    private lateinit var rvRol: RecyclerView
    private lateinit var tvSinResultados: TextView

    // Campos del formulario
    private lateinit var etRol: TextInputEditText
    private lateinit var etBusqueda: TextInputEditText
    //Campos Form Nuevo
    private lateinit var etRolNuevo: TextInputEditText

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.gestionar_roles, container, false)
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        enlazarVistas(view)
        configurarEventos(view)
        obtenerDatosIniciales()
    }

    private fun enlazarVistas(view: View) {
        scrollPrincipalR = view.findViewById(R.id.scrollPrincipalR)
        cardFormularioR = view.findViewById(R.id.cardFormularioR)
        cardFormularioRNuevo = view.findViewById(R.id.cardFormularioRNuevo)
        rvRol = view.findViewById(R.id.rvRol)
        tvSinResultados = view.findViewById(R.id.tvSinResultados)

        etRol = view.findViewById(R.id.etRol)
        etBusqueda = view.findViewById(R.id.etBusquedaRol)

        etRolNuevo = view.findViewById(R.id.etRolNuevo)

        adapter = GestorRoles(emptyList()) { rol ->
            eligeRegistro(rol)
        }

        rvRol.layoutManager = LinearLayoutManager(requireContext())
        rvRol.adapter = adapter
    }

    private fun configurarEventos(view: View) {
        etBusqueda.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = filtrarRol(s.toString())
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        view.findViewById<Button>(R.id.btnNuevo).setOnClickListener {
            cardFormularioRNuevo.visibility = View.VISIBLE
            cardFormularioR.visibility = View.GONE
        }
        view.findViewById<Button>(R.id.btnActualizar).setOnClickListener { actualizar() }
        view.findViewById<Button>(R.id.btnRegistrar).setOnClickListener { registrar() }
        view.findViewById<Button>(R.id.btnEliminar).setOnClickListener {
            rolSeleccionado?.let { confirmarEliminar(it) }
        }
        view.findViewById<Button>(R.id.btnCancelar).setOnClickListener {
            cardFormularioR.visibility = View.GONE
            rolSeleccionado = null
        }
        view.findViewById<Button>(R.id.btnCancelarNuevo).setOnClickListener {
            cardFormularioR.visibility = View.GONE
            cardFormularioRNuevo.visibility = View.GONE
        }
    }

    private fun obtenerDatosIniciales() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val deferredRol = async { apiService.obtenerRol() }

                val resRol = deferredRol.await()

                if (resRol.isSuccessful) {
                    listRol= resRol.body() ?: emptyList()
                    filtrarRol(etBusqueda.text.toString())
                } else if (resRol.code() == 404) {
                    listRol = emptyList()
                    adapter.actualizarLista(emptyList())
                    tvSinResultados.visibility = View.VISIBLE
                } else {
                    Toast.makeText(requireContext(), "Error al cargar rol (${resRol.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun filtrarRol(query: String) {
        val texto = query.trim()
        val filtrados = if (texto.isEmpty()) {
            listRol
        } else {
            listRol.filter {
                it.rol.contains(texto, ignoreCase = true) ||
                        it.rol.contains(texto, ignoreCase = true)
            }
        }
        adapter.actualizarLista(filtrados)
        tvSinResultados.visibility = if (filtrados.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun eligeRegistro(rol: Rol) {
        rolSeleccionado = rol

        etRol.setText(rol.rol)

        cardFormularioR.visibility = View.VISIBLE
        scrollPrincipalR.smoothScrollTo(0, 0)
        cardFormularioRNuevo.visibility = View.GONE
    }

    private fun actualizar() {
        val idActual = rolSeleccionado ?: return //Para evitar 0 en el id
        val actual = idActual.id ?: return

        val rolActualizado = idActual.copy(
            rol = etRol.text.toString().trim()
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.actualizarRol(actual, rolActualizado)
                if (res.isSuccessful) {
                    obtenerDatosIniciales()
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Rol Actualizado!")
                        .setMessage("El rol ha sido actualizado en el sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar") { _, _ ->
                            cardFormularioR.visibility = View.GONE
                            rolSeleccionado = null
                        }
                        .show()
                } else {
                    val errorBackend = res.errorBody()?.string() ?: "Sin detalle"
                    android.util.Log.e("API_TIPO_DOCUMENTO", "Error ${res.code()}: $errorBackend")
                    Toast.makeText(requireContext(), "Error (${res.code()}): $errorBackend", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error en el servidor: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun registrar() {
        val rol = etRolNuevo.text.toString().trim()

        if (rol.isEmpty()) {
            Toast.makeText(requireContext(), "Por favor completar el campo rol", Toast.LENGTH_SHORT).show()
            return
        }

        //Acá ya es para registrar propiamente
        val nuevoRol = Rol(
            rol = rol
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.crearRol(nuevoRol)
                if (res.isSuccessful) {
                    obtenerDatosIniciales()
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Rol Registrado!")
                        .setMessage("El rol ha sido registrado en el sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar") { _, _ ->
                            etRolNuevo.text?.clear()
                            cardFormularioRNuevo.visibility = View.GONE
                        }
                        .show()
                } else {
                    val errorBackend = res.errorBody()?.string() ?: "Sin detalle"
                    android.util.Log.e("API_ROL", "Error ${res.code()}: $errorBackend")
                    Toast.makeText(requireContext(), "Error (${res.code()}): $errorBackend", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error en el servidor: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun confirmarEliminar(rol: Rol) {
        val idElimina = rol.id ?: return

        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar Rol")
            .setMessage("Estimado Administrador. ¿Desea eliminar el rol '${rol.rol}' ? Esta acción no se puede deshacer.")
            .setPositiveButton("Sí, eliminar") { _, _ ->
                eliminar(idElimina)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminar(id: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.eliminarRol(id)
                if (res.isSuccessful) {
                    obtenerDatosIniciales()
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Rol Eliminado!")
                        .setMessage("El rol ha sido eliminado del sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar") { _, _ ->
                            if (rolSeleccionado?.id == id) {
                                cardFormularioR.visibility = View.GONE
                                rolSeleccionado = null
                            }
                        }
                        .show()
                } else {
                    val errorBackend = res.errorBody()?.string() ?: "Sin detalle"
                    android.util.Log.e("API_ROL", "Error ${res.code()}: $errorBackend")
                    Toast.makeText(requireContext(), "Error (${res.code()}): $errorBackend", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error en el servidor: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

}