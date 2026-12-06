package com.example.sicac.data.remote

import com.example.sicac.data.remote.models.TipoDocumento
import com.example.sicac.data.remote.models.TipoDocUpdateResponse
import com.example.sicac.data.remote.models.TipoDocCreateResponse
import com.example.sicac.data.remote.models.TipoDocDeleteResponse
import retrofit2.Response
import retrofit2.http.*

interface TipoDocumentoApi {

    //Le indica a Retrofit que haga una petición GET acompañado de la direccion, osea https://../api/tipo_documento -> en este caso
    @GET("tipo_documento")
    suspend fun obtenerTiposDocumento(): Response<List<TipoDocumento>>

    @PUT("tipo_documento/{id}")
    suspend fun actualizarTipoDoc(
        @Path("id") id: Int,
        @Body tipo_documento: TipoDocumento
    ): Response<TipoDocUpdateResponse>

    @POST("tipo_documento")
    suspend fun crearTipoDoc(
        @Body tipo_documento: TipoDocumento
    ): Response<TipoDocCreateResponse>

    @DELETE("tipo_documento/{id}")
    suspend fun eliminarTipoDoc(
        @Path("id") id: Int
    ): Response<TipoDocDeleteResponse>
}