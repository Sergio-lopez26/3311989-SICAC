package com.example.sicac.data.remote.models

data class TipoDocumento (
    val id: Int? = null, //Para que la BD genere el id autoincrementado
    val sigla: String,
    val nombre_documento: String
) {
    override fun toString(): String {
        return "$sigla - $nombre_documento"
    }
}

data class TipoDocUpdateResponse(
    val message: String,
    val tipo_documento: TipoDocumento?,
    val status: Int
)

data class TipoDocCreateResponse(
    val message: String,
    val tipo_documento: TipoDocumento?,
    val status: Int
)

data class TipoDocDeleteResponse(
    val message: String,
    val tipo_documento: TipoDocumento?,
    val status: Int
)