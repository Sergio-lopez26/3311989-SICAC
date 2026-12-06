package com.example.sicac.ui

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sicac.R
import com.example.sicac.data.remote.CitaApi
import com.example.sicac.data.remote.RetrofitClient
import com.example.sicac.data.remote.aLista
import com.example.sicac.data.remote.mapearA
import com.example.sicac.data.remote.mensajeError
import com.example.sicac.data.remote.models.CitaNueva
import com.example.sicac.data.remote.models.CitaPaciente
import kotlinx.coroutines.launch

class MisCitas : Fragment() {

    private val citaApi: CitaApi by lazy {
        RetrofitClient.getClient(requireContext()).create(CitaApi::class.java)
    }

    private lateinit var contenedorCargando: LinearLayout
    private lateinit var tvError: TextView
    private lateinit var tvVacio: TextView
    private lateinit var contenedorCitas: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.mis_citas, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        contenedorCargando = view.findViewById(R.id.contenedorCargandoMisCitas)
        tvError = view.findViewById(R.id.tvErrorMisCitas)
        tvVacio = view.findViewById(R.id.tvSinCitas)
        contenedorCitas = view.findViewById(R.id.contenedorMisCitas)
        cargarCitas()
    }

    private fun cargarCitas() {
        contenedorCargando.visibility = View.VISIBLE
        tvError.visibility = View.GONE
        tvVacio.visibility = View.GONE
        contenedorCitas.removeAllViews()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val idPaciente = obtenerIdPacienteSesion(requireContext())
                if (idPaciente == null) {
                    mostrarError("No se encontraron sus datos de paciente. Cierre sesión e ingrese de nuevo.")
                    return@launch
                }

                val res = citaApi.citasDePaciente(idPaciente)
                if (!res.isSuccessful) {
                    mostrarError(res.mensajeError())
                    return@launch
                }

                val citas = res.body().aLista("agendamientos").mapearA<CitaPaciente>()
                if (isAdded) renderizar(citas)
            } catch (e: Exception) {
                mostrarError("Error de conexión: ${e.message}")
            } finally {
                if (isAdded) contenedorCargando.visibility = View.GONE
            }
        }
    }

    private fun renderizar(citas: List<CitaPaciente>) {
        contenedorCitas.removeAllViews()
        if (citas.isEmpty()) {
            tvVacio.visibility = View.VISIBLE
            return
        }
        tvVacio.visibility = View.GONE
        val ctx = requireContext()

        for (cita in citas) {
            val lineas = mutableListOf(
                "Hora: ${cita.horario()}",
                "Tipo de cita: ${cita.tipo_cita?.tipo_cita ?: "N/D"}"
            )
            cita.pago?.let { lineas.add("Pago: ${textoEstado(it.estado_pago)}") }

            var boton: View? = null
            if (cita.estaProgramada()) {
                if (cita.pago == null) {
                    boton = Button(ctx).apply {
                        text = "Cancelar Cita"
                        setTextColor(Color.WHITE)
                        isAllCaps = false
                        setBackgroundResource(R.drawable.boton_rojo)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = ctx.dp(8) }
                        setOnClickListener { confirmarCancelacion(cita) }
                    }
                } else {
                    // Con un pago registrado la cancelación la gestiona la clínica
                    lineas.add("Para cancelar una cita con pago registrado, comuníquese con la clínica.")
                }
            }

            contenedorCitas.addView(
                crearTarjeta(
                    ctx,
                    titulo = "Dr(a). ${cita.medico_nombre?.takeIf { it.isNotBlank() } ?: "No asignado"}",
                    derecha = cita.fechaCorta(),
                    estado = cita.estado_cita,
                    lineas = lineas,
                    accion = boton
                )
            )
        }
    }

    private fun confirmarCancelacion(cita: CitaPaciente) {
        AlertDialog.Builder(requireContext())
            .setTitle("Cancelar Cita")
            .setMessage("¿Está seguro de que desea cancelar la cita del ${cita.fechaCorta()} a las ${(cita.hora_inicio ?: "").take(5)}?")
            .setPositiveButton("Sí, cancelar") { d, _ ->
                d.dismiss()
                cancelar(cita)
            }
            .setNegativeButton("Volver") { d, _ -> d.dismiss() }
            .show()
    }

    private fun cancelar(cita: CitaPaciente) {
        contenedorCargando.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = citaApi.actualizarCita(cita.id, cita.comoCuerpo(CitaNueva.ESTADO_CITA_CANCELADA))
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Cita cancelada", Toast.LENGTH_SHORT).show()
                } else {
                    AlertDialog.Builder(requireContext())
                        .setTitle("No se pudo cancelar")
                        .setMessage(res.mensajeError())
                        .setPositiveButton("Aceptar", null)
                        .show()
                }
                cargarCitas()
            } catch (e: Exception) {
                if (isAdded) {
                    contenedorCargando.visibility = View.GONE
                    Toast.makeText(requireContext(), "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun mostrarError(mensaje: String) {
        if (!isAdded) return
        tvError.text = mensaje
        tvError.visibility = View.VISIBLE
    }
}
