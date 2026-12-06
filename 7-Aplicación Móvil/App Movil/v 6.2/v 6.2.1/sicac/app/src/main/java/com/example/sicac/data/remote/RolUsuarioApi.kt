package com.example.sicac.data.remote

import com.example.sicac.data.remote.models.RolUsuario
import com.example.sicac.data.remote.models.RolUsuarioCreateResponse
import com.example.sicac.data.remote.models.RolUsuarioDeleteResponse
import retrofit2.Response
import retrofit2.http.*

interface RolUsuarioApi {

    //Le indica a Retrofit que haga una petición GET acompañado de la direccion, osea https://../api/rol_usuario -> en este caso
    @GET("rol_usuario")
    suspend fun obtenerRolUsuario(): Response<List<RolUsuario>>

    @POST("rol_usuario")
    suspend fun crearRolUsuario(
        @Body rol_usuario: RolUsuario
    ): Response<RolUsuarioCreateResponse>

    @DELETE("rol_usuario/{id_rol}/{id_usuario}")
    suspend fun eliminarRolUsuario(
        @Path("id_rol") idRol: Int,
        @Path("id_usuario") idUsuario: Int
    ): Response<RolUsuarioDeleteResponse>
}