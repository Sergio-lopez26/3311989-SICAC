package com.example.sicac.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.example.sicac.data.remote.PagoApi
import com.example.sicac.data.remote.RetrofitClient
import com.example.sicac.data.remote.aLista
import com.example.sicac.data.remote.mapearA
import com.example.sicac.data.remote.mensajeError
import com.example.sicac.data.remote.models.CitaPaciente
import com.example.sicac.data.remote.models.MetodoPago
import com.example.sicac.data.remote.models.PagoNuevo
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class RealizarPago : Fragment() {

    private val citaApi: CitaApi by lazy {
        RetrofitClient.getClient(requireContext()).create(CitaApi::class.java)
    }
    private val pagoApi: PagoApi by lazy {
        RetrofitClient.getClient(requireContext()).create(PagoApi::class.java)
    }

    private lateinit var contenedorFormulario: View
    private lateinit var tvSinCitas: TextView
    private lateinit var spCita: Spinner
    private lateinit var spMetodo: Spinner
    private lateinit var etMonto: TextInputEditText
    private lateinit var btnRegistrar: Button
    private lateinit var progress: ProgressBar

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.realizar_pago, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        contenedorFormulario = view.findViewById(R.id.contenedorFormularioPago)
        tvSinCitas = view.findViewById(R.id.tvSinCitasPorPagar)
        spCita = view.findViewById(R.id.spCitaPago)
        spMetodo = view.findViewById(R.id.spMetodoPago)
        etMonto = view.findViewById(R.id.etMontoPago)
        btnRegistrar = view.findViewById(R.id.btnRegistrarPago)
        progress = view.findViewById(R.id.progressRealizarPago)

        btnRegistrar.setOnClickListener { registrarPago() }
        cargarDatos()
    }

    private fun cargarDatos() {
        progress.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val idPaciente = obtenerIdPacienteSesion(requireContext())
                if (idPaciente == null) {
                    mostrarSinCitas("No se encontraron sus datos de paciente. Cierre sesión e ingrese de nuevo.")
                    return@launch
                }

                val resCitas = citaApi.citasDePaciente(idPaciente)
                val resMetodos = pagoApi.obtenerMetodosPago()

                if (!resCitas.isSuccessful) {
                    mostrarSinCitas(resCitas.mensajeError())
                    return@launch
                }

                // Solo se puede pagar una cita que no esté cancelada y que aún no tenga pago (1 pago por cita)
                val porPagar = resCitas.body().aLista("agendamientos").mapearA<CitaPaciente>()
                    .filter { !it.estaCancelada() && it.pago == null }
                val metodos = (if (resMetodos.isSuccessful) resMetodos.body() else null).orEmpty()

                if (!isAdded) return@launch

                if (porPagar.isEmpty()) {
                    mostrarSinCitas("No tiene citas pendientes por pagar.")
                    return@launch
                }
                if (metodos.isEmpty()) {
                    mostrarSinCitas("No hay métodos de pago disponibles por el momento.")
                    return@launch
                }

                tvSinCitas.visibility = View.GONE
                contenedorFormulario.visibility = View.VISIBLE
                spCita.adapter = ArrayAdapter(
                    requireContext(), android.R.layout.simple_spinner_dropdown_item, porPagar
                )
                spMetodo.adapter = ArrayAdapter(
                    requireContext(), android.R.layout.simple_spinner_dropdown_item, metodos
                )
            } catch (e: Exception) {
                mostrarSinCitas("Error de conexión: ${e.message}")
            } finally {
                if (isAdded) progress.visibility = View.GONE
            }
        }
    }

    private fun mostrarSinCitas(mensaje: String) {
        if (!isAdded) return
        contenedorFormulario.visibility = View.GONE
        tvSinCitas.text = mensaje
        tvSinCitas.visibility = View.VISIBLE
    }

    private fun registrarPago() {
        val cita = spCita.selectedItem as? CitaPaciente
        val metodo = spMetodo.selectedItem as? MetodoPago
        val monto = etMonto.text.toString().trim().replace(",", ".").toDoubleOrNull()

        if (cita == null || metodo == null) {
            Toast.makeText(requireContext(), "Seleccione la cita y el método de pago", Toast.LENGTH_SHORT).show()
            return
        }
        if (monto == null || monto <= 0) {
            etMonto.error = "Ingrese un monto mayor a 0"
            etMonto.requestFocus()
            return
        }

        val hoy = Calendar.getInstance().let {
            String.format(
                Locale.US, "%04d-%02d-%02d",
                it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH)
            )
        }

        progress.visibility = View.VISIBLE
        btnRegistrar.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = pagoApi.registrarPago(
                    PagoNuevo(
                        id_cita = cita.id,
                        id_metodo_pago = metodo.id,
                        monto_pagado = monto,
                        fecha_pago = hoy
                    )
                )

                if (res.isSuccessful) {
                    etMonto.setText("")
                    AlertDialog.Builder(requireContext())
                        .setTitle("¡Pago Registrado!")
                        .setMessage(
                            "Su pago de ${formatoPrecio(monto)} con ${metodo.nombre_metodo} quedó registrado " +
                                "y está pendiente de confirmación por la clínica."
                        )
                        .setPositiveButton("Aceptar") { d, _ -> d.dismiss() }
                        .show()
                    cargarDatos() //La cita pagada ya no debe aparecer en la lista
                } else {
                    AlertDialog.Builder(requireContext())
                        .setTitle("No se pudo registrar el pago")
                        .setMessage(res.mensajeError())
                        .setPositiveButton("Aceptar", null)
                        .show()
                }
            } catch (e: Exception) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                if (isAdded) {
                    progress.visibility = View.GONE
                    btnRegistrar.isEnabled = true
                }
            }
        }
    }
}
