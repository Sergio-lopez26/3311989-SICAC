package com.example.sicac.data.remote

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement

val gsonApi = Gson()

// Laravel a veces devuelve un arreglo directo y otras veces {"agendamientos":[...]} o {"data":[...]}.
// Esto lo normaliza siempre a un JsonArray (vacío si no hay nada).
fun JsonElement?.aLista(clave: String? = null): JsonArray {
    if (this == null || this.isJsonNull) return JsonArray()
    if (this.isJsonArray) return this.asJsonArray
    if (this.isJsonObject) {
        val obj = this.asJsonObject
        if (clave != null) {
            val porClave = obj.get(clave)
            if (porClave != null && porClave.isJsonArray) return porClave.asJsonArray
        }
        for (entrada in obj.entrySet()) {
            if (entrada.value.isJsonArray) return entrada.value.asJsonArray
        }
    }
    return JsonArray()
}

inline fun <reified T> JsonArray.mapearA(): List<T> =
    this.mapNotNull {
        try {
            gsonApi.fromJson(it, T::class.java)
        } catch (e: Exception) {
            null
        }
    }
