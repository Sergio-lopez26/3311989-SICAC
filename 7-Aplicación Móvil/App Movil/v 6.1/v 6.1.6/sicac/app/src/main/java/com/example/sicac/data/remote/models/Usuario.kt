package com.example.sicac.data.remote.models

data class Usuario (
    val id: Int? = null, //Para que la BD genere el id autoincrementado
    val email: String,
    val password: String? = null
)

data class UsuarioCreateResponse(
    val message: String,
    val usuario: Usuario?,
    val status: Int
)