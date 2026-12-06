package com.example.sicac.data.remote

import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

// Rutas públicas (sin token) de PasswordRecuperacionControlador en Laravel
interface PasswordApi {
    @POST("password/olvido")
    suspend fun solicitarCodigo(@Body datos: Map<String, String>): Response<JsonElement>

    @POST("password/restablecer")
    suspend fun restablecer(@Body datos: Map<String, String>): Response<JsonElement>
}
