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
import com.example.sicac.data.remote.models.TipoDocumento
import com.example.sicac.data.remote.TipoDocumentoApi
import com.example.sicac.data.remote.RetrofitClient
//Importaciones de diseño
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
//Corrutinas para tareas pesadas
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class GestionarTipoDocumento: Fragment() {

    private val apiService: TipoDocumentoApi by lazy {
        RetrofitClient.getClient(requireContext()).create(TipoDocumentoApi::class.java)
    }

    private var listTipoDoc: List<TipoDocumento> = emptyList()
    private var tipoDocSeleccionado: TipoDocumento? = null

    private lateinit var adapter: GestorTipoDoc
    private lateinit var scrollPrincipalT: NestedScrollView
    private lateinit var cardFormularioT: MaterialCardView
    private lateinit var cardFormularioTNuevo: MaterialCardView
    private lateinit var rvTipoDoc: RecyclerView
    private lateinit var tvSinResultados: TextView

    // Campos del formulario
    private lateinit var etSigla: TextInputEditText
    private lateinit var etNombreDocumento: TextInputEditText
    private lateinit var etBusqueda: TextInputEditText
    //Campos Form Nuevo
    private lateinit var etSiglaNueva: TextInputEditText
    private lateinit var etNombreDocumentoNuevo: TextInputEditText

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.gestionar_t_documento, container, false)
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        enlazarVistas(view)
        configurarEventos(view)
        obtenerDatosIniciales()
    }

    private fun enlazarVistas(view: View) {
        scrollPrincipalT = view.findViewById(R.id.scrollPrincipalT)
        cardFormularioT = view.findViewById(R.id.cardFormularioT)
        cardFormularioTNuevo = view.findViewById(R.id.cardFormularioTNuevo)
        rvTipoDoc = view.findViewById(R.id.rvTipoDoc)
        tvSinResultados = view.findViewById(R.id.tvSinResultados)

        etSigla = view.findViewById(R.id.etSigla)
        etNombreDocumento = view.findViewById(R.id.etNombreDocumento)
        etBusqueda = view.findViewById(R.id.etBusquedaTDoc)

        etSiglaNueva = view.findViewById(R.id.etSiglaNueva)
        etNombreDocumentoNuevo = view.findViewById(R.id.etNombreDocumentoNuevo)

        adapter = GestorTipoDoc(emptyList()) { tipoDoc ->
            eligeRegistro(tipoDoc)
        }

        rvTipoDoc.layoutManager = LinearLayoutManager(requireContext())
        rvTipoDoc.adapter = adapter
    }

    private fun configurarEventos(view: View) {
        etBusqueda.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = filtrarTipoDoc(s.toString())
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        view.findViewById<Button>(R.id.btnNuevo).setOnClickListener {
            cardFormularioTNuevo.visibility = View.VISIBLE
            cardFormularioT.visibility = View.GONE
        }
        view.findViewById<Button>(R.id.btnActualizar).setOnClickListener { actualizar() }
        view.findViewById<Button>(R.id.btnRegistrar).setOnClickListener { registrar() }
        view.findViewById<Button>(R.id.btnEliminar).setOnClickListener {
            tipoDocSeleccionado?.let { confirmarEliminar(it) }
        }
        view.findViewById<Button>(R.id.btnCancelar).setOnClickListener {
            cardFormularioT.visibility = View.GONE
            tipoDocSeleccionado = null
        }
        view.findViewById<Button>(R.id.btnCancelarNuevo).setOnClickListener {
            cardFormularioT.visibility = View.GONE
            cardFormularioTNuevo.visibility = View.GONE
        }
    }

    private fun obtenerDatosIniciales() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val deferredTiposDoc = async { apiService.obtenerTiposDocumento() }

                val resTiposDoc = deferredTiposDoc.await()

                if (resTiposDoc.isSuccessful) {
                    listTipoDoc = resTiposDoc.body() ?: emptyList()
                    filtrarTipoDoc(etBusqueda.text.toString())
                } else if (resTiposDoc.code() == 404) {
                    listTipoDoc = emptyList()
                    adapter.actualizarLista(emptyList())
                    tvSinResultados.visibility = View.VISIBLE
                } else {
                    Toast.makeText(requireContext(), "Error al cargar tipos de documento (${resTiposDoc.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun filtrarTipoDoc(query: String) {
        val texto = query.trim()
        val filtrados = if (texto.isEmpty()) {
            listTipoDoc
        } else {
            listTipoDoc.filter {
                it.sigla.contains(texto, ignoreCase = true) ||
                        it.nombre_documento.contains(texto, ignoreCase = true)
            }
        }
        adapter.actualizarLista(filtrados)
        tvSinResultados.visibility = if (filtrados.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun eligeRegistro(tipo_documento: TipoDocumento) {
        tipoDocSeleccionado = tipo_documento

        etSigla.setText(tipo_documento.sigla)
        etNombreDocumento.setText(tipo_documento.nombre_documento)

        cardFormularioT.visibility = View.VISIBLE
        scrollPrincipalT.smoothScrollTo(0, 0)
        cardFormularioTNuevo.visibility = View.GONE
    }

    private fun actualizar() {
        val idActual = tipoDocSeleccionado ?: return //Para evitar 0 en el id
        val actual = idActual.id ?: return

        val tipoDocActualizado = idActual.copy(
            sigla = etSigla.text.toString().trim(),
            nombre_documento = etNombreDocumento.text.toString().trim(),
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.actualizarTipoDoc(actual, tipoDocActualizado)
                if (res.isSuccessful) {
                    obtenerDatosIniciales()
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Tipo de Documento Actualizado!")
                        .setMessage("El tipo de documento ha sido actualizado en el sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar") { _, _ ->
                            cardFormularioT.visibility = View.GONE
                            tipoDocSeleccionado = null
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
        val sigla = etSiglaNueva.text.toString().trim()
        val nombreDocumento = etNombreDocumentoNuevo.text.toString().trim()

        if (sigla.isEmpty() || nombreDocumento.isEmpty()) {
            Toast.makeText(requireContext(), "Por favor completar todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        //Acá ya es para registrar propiamente
        val nuevoTipoDoc = TipoDocumento(
            sigla = sigla,
            nombre_documento = nombreDocumento
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.crearTipoDoc(nuevoTipoDoc)
                if (res.isSuccessful) {
                    obtenerDatosIniciales()
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Tipo de Documento Registrado!")
                        .setMessage("El tipo de documento ha sido registrado en el sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar") { _, _ ->
                            etSiglaNueva.text?.clear()
                            etNombreDocumentoNuevo.text?.clear()
                            cardFormularioTNuevo.visibility = View.GONE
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

    private fun confirmarEliminar(tipo_documento: TipoDocumento) {
        val idElimina = tipo_documento.id ?: return

        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar Tipo de Documento")
            .setMessage("Estimado Administrador. ¿Desea eliminar el tipo de documento '${tipo_documento.nombre_documento}' con sigla (${tipo_documento.sigla})? Esta acción no se puede deshacer.")
            .setPositiveButton("Sí, eliminar") { _, _ ->
                eliminar(idElimina)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminar(id: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = apiService.eliminarTipoDoc(id)
                if (res.isSuccessful) {
                    obtenerDatosIniciales()
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Tipo de Documento Eliminado!")
                        .setMessage("El tipo de documento ha sido eliminado del sistema exitosamente.")
                        .setCancelable(false)
                        .setPositiveButton("Continuar") { _, _ ->
                            if (tipoDocSeleccionado?.id == id) {
                                cardFormularioT.visibility = View.GONE
                                tipoDocSeleccionado = null
                            }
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
}