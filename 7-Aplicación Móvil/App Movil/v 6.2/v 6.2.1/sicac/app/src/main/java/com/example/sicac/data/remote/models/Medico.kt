package com.example.sicac.data.remote.models

data class Medico (
    val id: Int? = null,
    val id_usuario: Int? = null,
    val id_tipo_documento: Int,
    val numero_documento: String,
    val email: String? = null,
    val password: String? = null,
    val nombres: String,
    val apellidos: String,
    val matricula_profesional: String,
    val numero_celular: String,
    val fecha_registro: String? = null, //La BD pone el TIMESTAMP automáticamente
    val estado_medico: String = "Activo"
)

data class MedicoUpdateResponse(
    val message: String,
    val medico: Medico?,
    val status: Int
)

data class MedicoCreateResponse(
    val message: String,
    val medico: Medico,
    val status: Int
)