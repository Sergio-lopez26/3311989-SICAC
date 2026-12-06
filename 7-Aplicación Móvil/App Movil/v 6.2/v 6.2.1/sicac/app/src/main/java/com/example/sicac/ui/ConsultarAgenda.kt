package com.example.sicac.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sicac.R
import com.example.sicac.data.remote.CitaApi
import com.example.sicac.data.remote.MedicoApi
import com.example.sicac.data.remote.PacienteApi
import com.example.sicac.data.remote.RetrofitClient
import com.example.sicac.data.remote.aLista
import com.example.sicac.data.remote.mensajeError
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.launch

// Vista del médico: lista las citas que los pacientes le han agendado.
class ConsultarAgenda : Fragment() {

    // Cita ya "aplanada": el backend a veces trae tipo_cita / paciente como texto y otras como objeto.
    private data class CitaAgenda(
        val id: Int,
        val idPaciente: Int,
        val idMedico: Int,
        val fecha: String,
        val horaInicio: String,
        val horaFin: String,
        val estado: String,
        val tipoCita: String,
        val nombrePaciente: String?
    )

    private val citaApi: CitaApi by lazy {
        RetrofitClient.getClient(requireContext()).create(CitaApi::class.java)
    }
    private val medicoApi: MedicoApi by lazy {
        RetrofitClient.getClient(requireContext()).create(MedicoApi::class.java)
    }
    private val pacienteApi: PacienteApi by lazy {
        RetrofitClient.getClient(requireContext()).create(PacienteApi::class.java)
    }

    private lateinit var contenedorCargando: View
    private lateinit var tvError: TextView
    private lateinit var tvVacio: TextView
    private lateinit var contenedorCitas: LinearLayout
    private lateinit var spFiltro: Spinner

    private var todas: List<CitaAgenda> = emptyList()
    private var datosListos = false

    private val opcionesFiltro = listOf("Programadas", "Todas", "Canceladas")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.consultar_agenda, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        contenedorCargando = view.findViewById(R.id.contenedorCargandoAgenda)
        tvError = view.findViewById(R.id.tvErrorAgenda)
        tvVacio = view.findViewById(R.id.tvSinCitasAgenda)
        contenedorCitas = view.findViewById(R.id.contenedorAgenda)
        spFiltro = view.findViewById(R.id.spFiltroAgenda)

        spFiltro.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, opcionesFiltro
        )
        spFiltro.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = renderizar()
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        cargarAgenda()
    }

    // El login guarda el id de la tabla "usuario", pero las citas usan el id de la tabla "medico".
    private suspend fun obtenerIdMedicoSesion(ctx: Context): Int? {
        val prefs = ctx.getSharedPreferences("usuario_sesion", Context.MODE_PRIVATE)
        val guardado = prefs.getInt("id_medico", 0)
        if (guardado > 0) return guardado

        val idUsuario = prefs.getInt("id", 0)
        if (idUsuario == 0) return null

        val res = medicoApi.obtenerMedicos()
        if (!res.isSuccessful) return null
        val idMedico = res.body()?.find { it.id_usuario == idUsuario }?.id ?: return null
        prefs.edit().putInt("id_medico", idMedico).apply()
        return idMedico
    }

    private fun cargarAgenda() {
        contenedorCargando.visibility = View.VISIBLE
        tvError.visibility = View.GONE
        tvVacio.visibility = View.GONE
        contenedorCitas.removeAllViews()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val ctx = requireContext()
                val idMedico = obtenerIdMedicoSesion(ctx)
                if (idMedico == null) {
                    mostrarError("No se encontraron sus datos de médico. Cierre sesión e ingrese de nuevo.")
                    return@launch
                }

                val res = citaApi.citasDeMedico(idMedico)
                if (!res.isSuccessful) {
                    mostrarError(res.mensajeError())
                    return@launch
                }
                var crudas = res.body().aLista("agendamientos")

                // Respaldo: algunas versiones del backend buscan por id_usuario en vez de id_medico
                if (crudas.size() == 0) {
                    val idUsuario = ctx.getSharedPreferences("usuario_sesion", Context.MODE_PRIVATE).getInt("id", 0)
                    if (idUsuario > 0 && idUsuario != idMedico) {
                        val res2 = citaApi.citasDeMedico(idUsuario)
                        if (res2.isSuccessful) crudas = res2.body().aLista("agendamientos")
                    }
                }

                // Nombres de pacientes (si la cita no los trae anidados)
                val nombres = HashMap<Int, String>()
                try {
                    val rp = pacienteApi.obtenerPacientes()
                    if (rp.isSuccessful) {
                        rp.body()?.forEach { p ->
                            val id = p.id ?: return@forEach
                            nombres[id] = listOfNotNull(
                                p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido
                            ).filter { it.isNotBlank() && it != "null" }.joinToString(" ")
                        }
                    }
                } catch (_: Exception) { /* se muestra "Paciente #id" */ }

                todas = crudas.mapNotNull { it.asObjetoOrNull() }
                    .map { aCitaAgenda(it, nombres) }
                    // El backend también trae citas de otro médico cuyo id_usuario coincida
                    .filter { it.idMedico == 0 || it.idMedico == idMedico }
                    .sortedWith(compareBy({ it.fecha }, { it.horaInicio }))

                datosListos = true
                if (isAdded) renderizar()
            } catch (e: Exception) {
                mostrarError("Error de conexión: ${e.message}")
            } finally {
                if (isAdded) contenedorCargando.visibility = View.GONE
            }
        }
    }

    private fun renderizar() {
        if (!isAdded || !datosListos) return
        contenedorCitas.removeAllViews()

        val filtradas = when (spFiltro.selectedItemPosition) {
            0 -> todas.filter { it.estado.trim().equals("programada", true) }
            2 -> todas.filter { it.estado.trim().equals("cancelado", true) || it.estado.trim().equals("cancelada", true) }
            else -> todas
        }

        if (filtradas.isEmpty()) {
            tvVacio.text = if (todas.isEmpty())
                "Aún no tiene citas agendadas por pacientes."
            else
                "No hay citas con este filtro."
            tvVacio.visibility = View.VISIBLE
            return
        }
        tvVacio.visibility = View.GONE

        val ctx = requireContext()
        for (c in filtradas) {
            contenedorCitas.addView(
                crearTarjeta(
                    ctx,
                    titulo = c.nombrePaciente ?: "Paciente #${c.idPaciente}",
                    derecha = c.fecha,
                    estado = c.estado,
                    lineas = listOf(
                        "Hora: ${c.horaInicio} - ${c.horaFin}",
                        "Tipo de cita: ${c.tipoCita}"
                    )
                )
            )
        }
    }

    private fun mostrarError(mensaje: String) {
        if (!isAdded) return
        tvError.text = mensaje
        tvError.visibility = View.VISIBLE
    }

    // ---------- Parseo tolerante del JSON ----------

    private fun JsonElement.asObjetoOrNull(): JsonObject? = if (isJsonObject) asJsonObject else null

    private fun JsonObject.texto(vararg claves: String): String? {
        for (k in claves) {
            val v = get(k) ?: continue
            if (v.isJsonNull) continue
            if (v.isJsonPrimitive) return v.asString
        }
        return null
    }

    private fun JsonObject.entero(vararg claves: String): Int =
        texto(*claves)?.toDoubleOrNull()?.toInt() ?: 0

    private fun aCitaAgenda(o: JsonObject, nombres: Map<Int, String>): CitaAgenda {
        val pacienteObj = o.get("paciente")?.takeIf { it.isJsonObject }?.asJsonObject
        val idPaciente = o.entero("id_paciente", "paciente_id").takeIf { it != 0 }
            ?: pacienteObj?.entero("id") ?: 0

        val nombreAnidado = pacienteObj?.let { p ->
            listOfNotNull(
                p.texto("primer_nombre"), p.texto("segundo_nombre"),
                p.texto("primer_apellido"), p.texto("segundo_apellido")
            ).filter { it.isNotBlank() && it != "null" }.joinToString(" ").ifBlank { null }
        }
        val nombrePaciente = o.texto("paciente_nombre")?.takeIf { it.isNotBlank() }
            ?: nombreAnidado
            ?: nombres[idPaciente]

        val tipoElem = o.get("tipo_cita")
        val tipo = when {
            tipoElem == null || tipoElem.isJsonNull -> null
            tipoElem.isJsonPrimitive -> tipoElem.asString
            tipoElem.isJsonObject -> tipoElem.asJsonObject.texto("tipo_cita", "nombre_cita", "nombre")
            else -> null
        } ?: "N/D"

        return CitaAgenda(
            id = o.entero("id"),
            idPaciente = idPaciente,
            idMedico = o.entero("id_medico"),
            fecha = (o.texto("fecha_cita") ?: "").take(10),
            horaInicio = (o.texto("hora_inicio") ?: "").take(5),
            horaFin = (o.texto("hora_fin") ?: "").take(5),
            estado = o.texto("estado_cita", "estado") ?: "",
            tipoCita = tipo,
            nombrePaciente = nombrePaciente
        )
    }
}
