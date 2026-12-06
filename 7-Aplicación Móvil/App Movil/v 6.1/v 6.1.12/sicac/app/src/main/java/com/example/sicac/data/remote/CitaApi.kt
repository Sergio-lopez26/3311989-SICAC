package com.example.sicac.data.remote

import com.example.sicac.data.remote.models.CitaNueva
import com.example.sicac.data.remote.models.TipoCita
import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface CitaApi {
    // Devuelve {"agendamientos":[...], "status":200} (incluye medico_nombre, tipo_cita y pago)
    @GET("cita/paciente/{id}")
    suspend fun citasDePaciente(@Path("id") idPaciente: Int): Response<JsonElement>

    // Devuelve un arreglo de citas del médico
    @GET("cita/medico/{id}")
    suspend fun citasDeMedico(@Path("id") idMedico: Int): Response<JsonElement>

    @POST("cita")
    suspend fun agendarCita(@Body cita: CitaNueva): Response<JsonElement>

    // El backend exige todos los campos aunque solo cambie el estado
    @PUT("cita/{id}")
    suspend fun actualizarCita(@Path("id") id: Int, @Body cita: CitaNueva): Response<JsonElement>

    @GET("tipo_cita")
    suspend fun obtenerTiposCita(): Response<List<TipoCita>>
}
