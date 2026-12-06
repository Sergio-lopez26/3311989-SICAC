package com.example.sicac.data.remote.models

data class RolUsuario (
    val id_rol: Int,
    val id_usuario: Int,
    val email: String? = null,
    val rol_asignado: String? = null,
    val nombre_completo: String? = null,
    val tipo_perfil: String? = null
)

data class RolUsuarioCreateResponse(
    val message: String,
    val rolUsuario: RolUsuario?,
    val status: Int
)

data class RolUsuarioDeleteResponse(
    val message: String,
    val rolUsuario: RolUsuario?,
    val status: Int
)