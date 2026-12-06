package com.example.sicac.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sicac.R
import com.example.sicac.data.remote.CitaApi
import com.example.sicac.data.remote.PagoApi
import com.example.sicac.data.remote.RetrofitClient
import com.example.sicac.data.remote.aLista
import com.example.sicac.data.remote.mapearA
import com.example.sicac.data.remote.mensajeError
import com.example.sicac.data.remote.models.CitaPaciente
import kotlinx.coroutines.launch

class MisPagos : Fragment() {

    private val citaApi: CitaApi by lazy {
        RetrofitClient.getClient(requireContext()).create(CitaApi::class.java)
    }
    private val pagoApi: PagoApi by lazy {
        RetrofitClient.getClient(requireContext()).create(PagoApi::class.java)
    }

    private lateinit var contenedorCargando: View //Se cambia por View
    private lateinit var tvError: TextView
    private lateinit var tvVacio: TextView
    private lateinit var contenedorResumen: View //Se cambia por View
    private lateinit var tvTotalPagado: TextView
    private lateinit var tvTotalPendiente: TextView
    private lateinit var contenedorPagos: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.mis_pagos, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        contenedorCargando = view.findViewById(R.id.contenedorCargandoMisPagos)
        tvError = view.findViewById(R.id.tvErrorMisPagos)
        tvVacio = view.findViewById(R.id.tvSinPagos)
        contenedorResumen = view.findViewById(R.id.contenedorResumenPagos)
        tvTotalPagado = view.findViewById(R.id.tvTotalPagado)
        tvTotalPendiente = view.findViewById(R.id.tvTotalPendiente)
        contenedorPagos = view.findViewById(R.id.contenedorMisPagos)
        cargarPagos()
    }

    private fun cargarPagos() {
        contenedorCargando.visibility = View.VISIBLE
        tvError.visibility = View.GONE
        tvVacio.visibility = View.GONE
        contenedorResumen.visibility = View.GONE
        contenedorPagos.removeAllViews()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val idPaciente = obtenerIdPacienteSesion(requireContext())
                if (idPaciente == null) {
                    mostrarError("No se encontraron sus datos de paciente. Cierre sesión e ingrese de nuevo.")
                    return@launch
                }

                val resCitas = citaApi.citasDePaciente(idPaciente)
                if (!resCitas.isSuccessful) {
                    mostrarError(resCitas.mensajeError())
                    return@launch
                }
                val resMetodos = pagoApi.obtenerMetodosPago()
                val nombresMetodo = (if (resMetodos.isSuccessful) resMetodos.body() else null)
                    .orEmpty().associate { it.id to it.nombre_metodo }

                // Los pagos vienen anidados dentro de cada cita
                val conPago = resCitas.body().aLista("agendamientos").mapearA<CitaPaciente>()
                    .filter { it.pago != null }

                if (isAdded) renderizar(conPago, nombresMetodo)
            } catch (e: Exception) {
                mostrarError("Error de conexión: ${e.message}")
            } finally {
                if (isAdded) contenedorCargando.visibility = View.GONE
            }
        }
    }

    private fun renderizar(citas: List<CitaPaciente>, metodos: Map<Int, String>) {
        contenedorPagos.removeAllViews()
        if (citas.isEmpty()) {
            tvVacio.visibility = View.VISIBLE
            return
        }
        tvVacio.visibility = View.GONE
        val ctx = requireContext()

        var totalPagado = 0.0
        var totalPendiente = 0.0

        for (cita in citas) {
            val pago = cita.pago ?: continue
            val monto = pago.monto_pagado ?: 0.0
            when ((pago.estado_pago ?: "").trim().lowercase()) {
                "pagado" -> totalPagado += monto
                "pendiente" -> totalPendiente += monto
            }

            contenedorPagos.addView(
                crearTarjeta(
                    ctx,
                    titulo = formatoPrecio(monto),
                    derecha = (pago.fecha_pago ?: "").take(10),
                    estado = pago.estado_pago,
                    lineas = listOf(
                        "Método: ${metodos[pago.id_metodo_pago] ?: "N/D"}",
                        "Cita: ${cita.fechaCorta()} | ${cita.horario()}",
                        "Médico: ${cita.medico_nombre?.takeIf { it.isNotBlank() } ?: "No asignado"}"
                    )
                )
            )
        }

        tvTotalPagado.text = formatoPrecio(totalPagado)
        tvTotalPendiente.text = formatoPrecio(totalPendiente)
        contenedorResumen.visibility = View.VISIBLE
    }

    private fun mostrarError(mensaje: String) {
        if (!isAdded) return
        tvError.text = mensaje
        tvError.visibility = View.VISIBLE
    }
}
