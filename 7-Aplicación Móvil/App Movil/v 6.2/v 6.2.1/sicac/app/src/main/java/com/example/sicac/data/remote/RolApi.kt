package com.example.sicac.data.remote

import com.example.sicac.data.remote.models.Rol
import com.example.sicac.data.remote.models.RolUpdateResponse
import com.example.sicac.data.remote.models.RolCreateResponse
import com.example.sicac.data.remote.models.RolDeleteResponse
import retrofit2.Response
import retrofit2.http.*

interface RolApi {
    //Le indica a Retrofit que haga una petición GET acompañado de la direccion, osea https://../api/rol -> en este caso
    @GET("rol")
    suspend fun obtenerRol(): Response<List<Rol>>

    @PUT("rol/{id}")
    suspend fun actualizarRol(
        @Path("id") id: Int,
        @Body rol: Rol
    ): Response<RolUpdateResponse>

    @POST("rol")
    suspend fun crearRol(
        @Body rol: Rol
    ): Response<RolCreateResponse>

    @DELETE("rol/{id}")
    suspend fun eliminarRol(
        @Path("id") id: Int
    ): Response<RolDeleteResponse>
}