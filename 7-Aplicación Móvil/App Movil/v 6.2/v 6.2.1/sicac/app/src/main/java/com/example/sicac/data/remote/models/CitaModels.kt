package com.example.sicac.data.remote.models

// ---------- Citas ----------

// Cuerpo que valida CitaControlador::store y ::update (todos los campos son obligatorios)
data class CitaNueva(
    val id_paciente: Int,
    val id_medico: Int,
    val id_tipo_cita: Int,
    val fecha_cita: String,      // yyyy-MM-dd
    val hora_inicio: String,     // HH:mm
    val hora_fin: String,        // HH:mm
    val estado_cita: String = ESTADO_CITA_PROGRAMADA
) {
    companion object {
        // El médico solo ve las citas en estado "programada" (GestionarHistorial)
        const val ESTADO_CITA_PROGRAMADA = "programada"
        // El cruce de horarios del backend ignora las citas con este estado exacto
        const val ESTADO_CITA_CANCELADA = "cancelado"
    }
}

// tabla tipo_cita -> GET /tipo_cita
data class TipoCita(
    val id: Int = 0,
    val tipo_cita: String = ""
) {
    override fun toString(): String = tipo_cita //Para que el Spinner muestre el nombre
}

// Cita tal como la devuelve GET /cita/paciente/{id} (dentro de "agendamientos")
data class CitaPaciente(
    val id: Int = 0,
    val id_paciente: Int = 0,
    val id_medico: Int = 0,
    val id_tipo_cita: Int = 0,
    val fecha_cita: String? = null,
    val hora_inicio: String? = null,
    val hora_fin: String? = null,
    val estado_cita: String? = null,
    val medico_nombre: String? = null,
    val tipo_cita: TipoCita? = null,
    val pago: PagoCita? = null
) {
    fun fechaCorta(): String = (fecha_cita ?: "").take(10)
    fun horario(): String = "${(hora_inicio ?: "").take(5)} - ${(hora_fin ?: "").take(5)}"
    fun estaCancelada(): Boolean = (estado_cita ?: "").trim().equals("cancelado", ignoreCase = true)
    fun estaProgramada(): Boolean = (estado_cita ?: "").trim().equals("programada", ignoreCase = true)

    // Cuerpo completo para el PUT (el backend valida todos los campos al actualizar)
    fun comoCuerpo(nuevoEstado: String) = CitaNueva(
        id_paciente = id_paciente,
        id_medico = id_medico,
        id_tipo_cita = id_tipo_cita,
        fecha_cita = fechaCorta(),
        hora_inicio = (hora_inicio ?: "").take(5),
        hora_fin = (hora_fin ?: "").take(5),
        estado_cita = nuevoEstado
    )

    fun resumen(): String {
        val tipo = tipo_cita?.tipo_cita?.takeIf { it.isNotBlank() } ?: "Cita"
        return "${fechaCorta()} | ${horario()} | $tipo"
    }

    override fun toString(): String = resumen()
}

// ---------- Pagos ----------

// tabla metodo_pago -> GET /metodo_pago
data class MetodoPago(
    val id: Int = 0,
    val nombre_metodo: String = ""
) {
    override fun toString(): String = nombre_metodo
}

// Pago asociado a una cita (relación 1 a 1, viene anidado en la cita)
data class PagoCita(
    val id: Int = 0,
    val id_cita: Int = 0,
    val id_metodo_pago: Int = 0,
    val numero_pago: Int = 1,
    val monto_pagado: Double? = null,
    val estado_pago: String? = null,
    val fecha_pago: String? = null
)

// Cuerpo que valida PagoControlador::store
data class PagoNuevo(
    val id_cita: Int,
    val id_metodo_pago: Int,
    val numero_pago: Int = 1,        // la cita solo admite un pago (id_cita es único)
    val monto_pagado: Double,
    val estado_pago: String = ESTADO_PAGO_INICIAL,
    val fecha_pago: String           // yyyy-MM-dd
) {
    companion object {
        // El paciente reporta el pago; la clínica lo confirma (PUT /pago/estado/{id} -> "pagado")
        const val ESTADO_PAGO_INICIAL = "pendiente"
    }
}
