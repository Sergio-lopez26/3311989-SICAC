package com.example.sicac.data.remote

import com.example.sicac.data.remote.models.Usuario
import com.example.sicac.data.remote.models.UsuarioCreateResponse
import retrofit2.Response
import retrofit2.http.*

interface UsuarioApi {

    //Le indica a Retrofit que haga una petición GET acompañado de la direccion, osea https://../api/usuario -> en este caso
    @GET("usuario")
    suspend fun obtenerUsuario(): Response<List<Usuario>>

    @POST("usuario")
    suspend fun crearUsuario(
        @Body usuario: Usuario
    ): Response<UsuarioCreateResponse>

}