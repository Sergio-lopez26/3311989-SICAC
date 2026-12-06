package com.example.sicac.ui

import android.content.Context
import com.example.sicac.data.remote.PacienteApi
import com.example.sicac.data.remote.RetrofitClient

// El login guarda el id de la tabla "usuario", pero citas y pagos usan el id de la tabla "paciente".
// Se busca una vez y se guarda en la misma sesión (se borra solo al cerrar sesión).
suspend fun obtenerIdPacienteSesion(context: Context): Int? {
    val prefs = context.getSharedPreferences("usuario_sesion", Context.MODE_PRIVATE)
    val guardado = prefs.getInt("id_paciente", 0)
    if (guardado > 0) return guardado

    val idUsuario = prefs.getInt("id", 0)
    if (idUsuario == 0) return null

    val api = RetrofitClient.getClient(context).create(PacienteApi::class.java)
    val respuesta = api.obtenerPacientes()
    if (!respuesta.isSuccessful) return null

    val paciente = respuesta.body()?.find { it.id_usuario == idUsuario } ?: return null
    val idPaciente = paciente.id ?: return null
    prefs.edit().putInt("id_paciente", idPaciente).apply()
    return idPaciente
}
