package com.example.sicac.ui;

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sicac.R
import com.example.sicac.data.remote.RetrofitClient
import com.example.sicac.data.remote.RolUsuarioApi
import com.example.sicac.data.remote.models.RolUsuario
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class GestionarRolUsuario : Fragment() {

    private val apiService: RolUsuarioApi by lazy {
        RetrofitClient.getClient(requireContext()).create(RolUsuarioApi::class.java)
    }

    private var listRolUsuario: List<RolUsuario> = emptyList()

    private lateinit var adapter: GestorRolUsuario
    private lateinit var rvRolUsuario: RecyclerView
    private lateinit var tvSinResultados: TextView
    private lateinit var etBusqueda: TextInputEditText

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.gestionar_rol_usuario, container, false)
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        enlazarVistas(view)
        configurarEventos()
        obtenerDatosIniciales()
    }

    private fun enlazarVistas(view: View) {
        rvRolUsuario = view.findViewById(R.id.rvRolUsuario)
        tvSinResultados = view.findViewById(R.id.tvSinResultados)
        etBusqueda = view.findViewById(R.id.etBusquedaRolU)

        adapter = GestorRolUsuario(
            lista = emptyList(),
            onCambiarRol = { nuevoIdRol, usuarioRol, revertirSeleccion ->
                confirmarAsignarRol(nuevoIdRol, usuarioRol, revertirSeleccion)
            },
            onEliminarRol = { usuarioRol ->
                confirmarEliminarRol(usuarioRol)
            }
        )

        rvRolUsuario.layoutManager = LinearLayoutManager(requireContext())
        rvRolUsuario.adapter = adapter
    }

    private fun configurarEventos() {
        etBusqueda.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = filtrarRolUsuario(s.toString())
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun obtenerDatosIniciales() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.obtenerRolUsuario()

                if (res.isSuccessful) {
                    listRolUsuario = res.body() ?: emptyList()
                    filtrarRolUsuario(etBusqueda.text.toString())
                } else if (res.code() == 404) {
                    listRolUsuario = emptyList()
                    adapter.actualizarLista(emptyList())
                    tvSinResultados.visibility = View.VISIBLE
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Error al cargar roles de usuario (${res.code()})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Error de conexión: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun filtrarRolUsuario(query: String) {
        val texto = query.trim()
        val filtrados = if (texto.isEmpty()) {
            listRolUsuario
        } else {
            listRolUsuario.filter {
                (it.nombre_completo?.contains(texto, ignoreCase = true) == true) ||
                        (it.email?.contains(texto, ignoreCase = true) == true) ||
                        (it.rol_asignado?.contains(texto, ignoreCase = true) == true)
            }
        }
        adapter.actualizarLista(filtrados)
        tvSinResultados.visibility = if (filtrados.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun confirmarAsignarRol(
        nuevoIdRol: Int,
        usuarioRol: RolUsuario,
        revertirSeleccion: () -> Unit
    ) {
        val nombreRol = when (nuevoIdRol) {
            1 -> "Administrador"
            2 -> "Médico"
            3 -> "Paciente"
            else -> "Seleccionado"
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Asignar Nuevo Rol")
            .setMessage("Estimado Administrador, ¿desea asignar el rol '$nombreRol' a ${usuarioRol.nombre_completo ?: usuarioRol.email}?")
            .setCancelable(false)
            .setPositiveButton("Sí") { _, _ ->
                registrarRolDirecto(nuevoIdRol, usuarioRol.id_usuario, revertirSeleccion)
            }
            .setNegativeButton("No") { _, _ ->
                revertirSeleccion()
            }
            .show()
    }

    private fun registrarRolDirecto(
        nuevoIdRol: Int,
        idUsuario: Int,
        revertirSeleccion: () -> Unit
    ) {
        val nuevoRegistro = RolUsuario(
            id_rol = nuevoIdRol,
            id_usuario = idUsuario
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.crearRolUsuario(nuevoRegistro)
                if (res.isSuccessful) {
                    obtenerDatosIniciales()
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Registro Exitoso!")
                        .setMessage("El rol ha sido asignado al usuario correctamente.")
                        .setPositiveButton("Continuar", null)
                        .show()
                } else {
                    revertirSeleccion()
                    val errorBackend = res.errorBody()?.string() ?: "Sin detalle"
                    android.util.Log.e("API_ROL_USUARIO", "Error ${res.code()}: $errorBackend")
                    Toast.makeText(
                        requireContext(),
                        "Error (${res.code()}): No se pudo asignar el rol",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                revertirSeleccion()
                Toast.makeText(
                    requireContext(),
                    "Error en el servidor: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun confirmarEliminarRol(usuarioRol: RolUsuario) {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar Rol de Administrador")
            .setMessage("¿Estás seguro de quitar el rol de Administrador a '${usuarioRol.nombre_completo ?: usuarioRol.email}'? Esta acción no se puede deshacer.")
            .setPositiveButton("Sí, eliminar") { _, _ ->
                eliminarRol(usuarioRol.id_rol, usuarioRol.id_usuario)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminarRol(idRol: Int, idUsuario: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.eliminarRolUsuario(idRol, idUsuario)
                if (res.isSuccessful) {
                    obtenerDatosIniciales()
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Rol Eliminado!")
                        .setMessage("La asignación de rol ha sido eliminada del sistema exitosamente.")
                        .setPositiveButton("Continuar", null)
                        .show()
                } else {
                    val errorBackend = res.errorBody()?.string() ?: "Sin detalle"
                    android.util.Log.e("API_ROL_USUARIO", "Error ${res.code()}: $errorBackend")
                    Toast.makeText(
                        requireContext(),
                        "Error (${res.code()}): No se pudo eliminar el rol",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Error en el servidor: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

}