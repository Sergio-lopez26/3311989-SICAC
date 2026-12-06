package com.example.sicac.data.remote

import com.example.sicac.data.remote.models.MetodoPago
import com.example.sicac.data.remote.models.PagoNuevo
import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface PagoApi {
    @GET("metodo_pago")
    suspend fun obtenerMetodosPago(): Response<List<MetodoPago>>

    @POST("pago")
    suspend fun registrarPago(@Body pago: PagoNuevo): Response<JsonElement>
}
