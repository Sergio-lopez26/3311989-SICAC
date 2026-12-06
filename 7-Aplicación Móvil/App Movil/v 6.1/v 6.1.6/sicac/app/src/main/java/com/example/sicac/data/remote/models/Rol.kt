package com.example.sicac.data.remote.models

data class Rol (
    val id: Int? = null, //Para que la BD genere el id autoincrementado
    val rol: String
)

data class RolUpdateResponse(
    val message: String,
    val rol: Rol?,
    val status: Int
)

data class RolCreateResponse(
    val message: String,
    val rol: Rol?,
    val status: Int
)

data class RolDeleteResponse(
    val message: String,
    val rol: Rol?,
    val status: Int
)