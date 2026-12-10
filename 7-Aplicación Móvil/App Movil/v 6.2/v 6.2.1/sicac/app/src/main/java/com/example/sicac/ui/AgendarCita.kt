package com.example.sicac.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sicac.R
import com.example.sicac.data.remote.CitaApi
import com.example.sicac.data.remote.MedicoApi
import com.example.sicac.data.remote.RetrofitClient
import com.example.sicac.data.remote.aLista
import com.example.sicac.data.remote.mapearA
import com.example.sicac.data.remote.mensajeError
import com.example.sicac.data.remote.models.CitaNueva
import com.example.sicac.data.remote.models.CitaPaciente
import com.example.sicac.data.remote.models.TipoCita
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class AgendarCita : Fragment() {

    // Para que el Spinner muestre el nombre pero guardemos el id del médico
    private data class OpcionMedico(val id: Int, val nombre: String) {
        override fun toString(): String = nombre
    }

    private val citaApi: CitaApi by lazy {
        RetrofitClient.getClient(requireContext()).create(CitaApi::class.java)
    }
    private val medicoApi: MedicoApi by lazy {
        RetrofitClient.getClient(requireContext()).create(MedicoApi::class.java)
    }

    private lateinit var spMedico: Spinner
    private lateinit var spTipoCita: Spinner
    private lateinit var btnFecha: Button
    private lateinit var spHora: Spinner
    private lateinit var tvAvisoHorario: TextView
    private lateinit var btnAgendar: Button
    private lateinit var progress: ProgressBar

    private var fechaSeleccionada: String? = null //Formato yyyy-MM-dd (el que valida Laravel)
    private var contadorSolicitudes = 0 //Evita que una respuesta lenta pise a una más reciente

    companion object {
        // Jornada de atención: citas de 1 hora entre las 8:00 y las 17:00
        private const val HORA_APERTURA = 8
        private const val HORA_CIERRE = 17
        private const val DURACION_MIN = 60
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.agendar_cita, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        spMedico = view.findViewById(R.id.spMedicoCita)
        spTipoCita = view.findViewById(R.id.spTipoCita)
        btnFecha = view.findViewById(R.id.btnFechaCita)
        spHora = view.findViewById(R.id.spHoraCita)
        tvAvisoHorario = view.findViewById(R.id.tvAvisoHorario)
        btnAgendar = view.findViewById(R.id.btnAgendarCitaConfirmar)
        progress = view.findViewById(R.id.progressAgendarCita)

        btnFecha.setOnClickListener { elegirFecha() }
        btnAgendar.setOnClickListener { agendar() }

        // Si cambia el médico, se recalculan las horas libres
        spMedico.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                cargarHorasDisponibles()
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        mostrarHoras(emptyList(), "Seleccione un médico y una fecha para ver las horas disponibles")
        cargarCatalogos()
    }

    private fun setCargando(cargando: Boolean) {
        progress.visibility = if (cargando) View.VISIBLE else View.GONE
        btnAgendar.isEnabled = !cargando
    }

    private fun cargarCatalogos() {
        setCargando(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resMedicos = medicoApi.obtenerMedicos()
                val resTipos = citaApi.obtenerTiposCita()

                //Solo médicos activos (si no hay registros Laravel responde 404)
                val medicos = (if (resMedicos.isSuccessful) resMedicos.body() else null)
                    .orEmpty()
                    .filter { it.id != null && it.estado_medico.equals("Activo", ignoreCase = true) }
                    .map { OpcionMedico(it.id!!, "Dr(a). ${it.nombres} ${it.apellidos}".trim()) }

                val tipos = (if (resTipos.isSuccessful) resTipos.body() else null).orEmpty()

                if (!isAdded) return@launch

                spMedico.adapter = ArrayAdapter(
                    requireContext(), android.R.layout.simple_spinner_dropdown_item, medicos
                )
                spTipoCita.adapter = ArrayAdapter(
                    requireContext(), android.R.layout.simple_spinner_dropdown_item, tipos
                )

                if (medicos.isEmpty() || tipos.isEmpty()) {
                    btnAgendar.isEnabled = false
                    Toast.makeText(
                        requireContext(),
                        "No hay médicos o tipos de cita disponibles por el momento",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                //if (isAdded) progress.visibility = View.GONE
                if (isAdded){
                    setCargando(false)
                    //Solucion al bug de agendar => Se deshabilita el progress solo si no hay médicos o tipos de cita
                    val sinDatos = spMedico.adapter?.count == 0 || spTipoCita.adapter?.count == 0
                    if (sinDatos) btnAgendar.isEnabled = false
                }
            }
        }
    }

    private fun elegirFecha() {
        val cal = Calendar.getInstance()
        val dialogo = DatePickerDialog(
            requireContext(),
            { _, anio, mes, dia ->
                fechaSeleccionada = String.format(Locale.US, "%04d-%02d-%02d", anio, mes + 1, dia)
                btnFecha.text = String.format(Locale.US, "%02d/%02d/%04d", dia, mes + 1, anio)
                cargarHorasDisponibles()
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        )
        dialogo.datePicker.minDate = System.currentTimeMillis() - 1000 //No se permiten fechas pasadas
        dialogo.show()
    }

    private fun aMinutos(hora: String?): Int {
        val partes = (hora ?: "").take(5).split(":")
        val h = partes.getOrNull(0)?.toIntOrNull() ?: 0
        val m = partes.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    private fun deMinutos(minutos: Int): String =
        String.format(Locale.US, "%02d:%02d", minutos / 60, minutos % 60)

    // Consulta las citas del médico ese día y deja solo las horas que no se cruzan
    private fun cargarHorasDisponibles() {
        val fecha = fechaSeleccionada
        val medico = spMedico.selectedItem as? OpcionMedico
        if (fecha == null || medico == null) {
            mostrarHoras(emptyList(), "Seleccione un médico y una fecha para ver las horas disponibles")
            return
        }

        val solicitud = ++contadorSolicitudes
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = citaApi.citasDeMedico(medico.id)
                //El backend también trae citas de otro médico cuyo id_usuario coincida, por eso se filtra por id_medico
                val ocupadas = if (res.isSuccessful) {
                    res.body().aLista().mapearA<CitaPaciente>()
                        .filter { it.id_medico == medico.id && it.fechaCorta() == fecha && !it.estaCancelada() }
                        .map { aMinutos(it.hora_inicio) to aMinutos(it.hora_fin) }
                } else emptyList()

                val ahora = Calendar.getInstance()
                val hoy = String.format(
                    Locale.US, "%04d-%02d-%02d",
                    ahora.get(Calendar.YEAR), ahora.get(Calendar.MONTH) + 1, ahora.get(Calendar.DAY_OF_MONTH)
                )
                val minutosAhora = ahora.get(Calendar.HOUR_OF_DAY) * 60 + ahora.get(Calendar.MINUTE)

                val libres = (HORA_APERTURA until HORA_CIERRE).map { it * 60 }.filter { inicio ->
                    val fin = inicio + DURACION_MIN
                    val seCruza = ocupadas.any { (oIni, oFin) -> inicio < oFin && fin > oIni }
                    val yaPaso = fecha == hoy && inicio <= minutosAhora
                    !seCruza && !yaPaso
                }.map { deMinutos(it) }

                if (!isAdded || solicitud != contadorSolicitudes) return@launch

                mostrarHoras(
                    libres,
                    if (libres.isEmpty()) "El médico no tiene horas disponibles ese día. Elija otra fecha." else ""
                )
            } catch (e: Exception) {
                if (isAdded && solicitud == contadorSolicitudes) {
                    mostrarHoras(emptyList(), "No se pudo consultar la disponibilidad: ${e.message}")
                }
            }
        }
    }

    private fun mostrarHoras(horas: List<String>, aviso: String) {
        spHora.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, horas
        )
        tvAvisoHorario.text = aviso
        tvAvisoHorario.visibility = if (aviso.isBlank()) View.GONE else View.VISIBLE
    }

    private fun agendar() {
        val medico = spMedico.selectedItem as? OpcionMedico
        val tipo = spTipoCita.selectedItem as? TipoCita
        val fecha = fechaSeleccionada
        val hora = spHora.selectedItem as? String

        if (medico == null || tipo == null || fecha == null || hora == null) {
            Toast.makeText(requireContext(), "Complete todos los campos para agendar la cita", Toast.LENGTH_SHORT).show()
            return
        }

        setCargando(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val idPaciente = obtenerIdPacienteSesion(requireContext())
                if (idPaciente == null) {
                    mostrarDialogo("¡Precaución!", "No se encontraron sus datos de paciente. Cierre sesión e ingrese de nuevo.")
                    return@launch
                }

                val horaFin = deMinutos(aMinutos(hora) + DURACION_MIN)
                val res = citaApi.agendarCita(
                    CitaNueva(
                        id_paciente = idPaciente,
                        id_medico = medico.id,
                        id_tipo_cita = tipo.id,
                        fecha_cita = fecha,
                        hora_inicio = hora,
                        hora_fin = horaFin
                    )
                )

                if (res.isSuccessful) {
                    mostrarDialogo(
                        "¡Cita Agendada!",
                        "Su cita con ${medico.nombre} quedó programada para el ${btnFecha.text} de $hora a $horaFin."
                    )
                    fechaSeleccionada = null
                    btnFecha.text = "Seleccionar fecha"
                    mostrarHoras(emptyList(), "Seleccione un médico y una fecha para ver las horas disponibles")
                } else {
                    // Por ejemplo 409: "El medico ya tiene un agendamiento en esa fecha y hora"
                    mostrarDialogo("No se pudo agendar", res.mensajeError())
                    cargarHorasDisponibles()
                }
            } catch (e: Exception) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                if (isAdded) setCargando(false)
            }
        }
    }

    private fun mostrarDialogo(titulo: String, mensaje: String) {
        if (!isAdded) return
        AlertDialog.Builder(requireContext())
            .setTitle(titulo)
            .setMessage(mensaje)
            .setPositiveButton("Aceptar") { d, _ -> d.dismiss() }
            .show()
    }
}
