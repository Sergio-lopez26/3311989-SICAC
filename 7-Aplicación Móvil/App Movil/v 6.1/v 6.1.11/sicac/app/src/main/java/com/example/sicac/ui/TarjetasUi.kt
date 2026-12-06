package com.example.sicac.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView

fun Context.dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()

// Colores (fondo, texto) para el "badge" de estado, igual que los badges de Bootstrap del frontend
fun estiloEstado(estado: String?): Pair<String, String> =
    when ((estado ?: "").trim().lowercase()) {
        "programada" -> "#CFE2FF" to "#084298"
        "atendida", "pagado" -> "#D1E7DD" to "#0F5132"
        "cancelado", "cancelada" -> "#F8D7DA" to "#842029"
        "pendiente" -> "#FFF3CD" to "#664D03"
        else -> "#E2E3E5" to "#41464B"
    }

// Primera letra en mayúscula para mostrar el estado ("programada" -> "Programada")
fun textoEstado(estado: String?): String =
    (estado ?: "Sin estado").trim().replaceFirstChar { it.uppercase() }

// Tarjeta reutilizable: título a la izquierda, texto secundario a la derecha, badge de estado,
// líneas de detalle y, opcionalmente, una vista de acción (por ejemplo un botón) al final.
fun crearTarjeta(
    ctx: Context,
    titulo: String,
    derecha: String?,
    estado: String?,
    lineas: List<String>,
    accion: View? = null
): CardView {
    val card = CardView(ctx).apply {
        radius = ctx.dp(12).toFloat()
        cardElevation = ctx.dp(2).toFloat()
        setCardBackgroundColor(Color.parseColor("#FFFFFF"))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = ctx.dp(12) }
    }

    val interior = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(ctx.dp(16), ctx.dp(14), ctx.dp(16), ctx.dp(14))
    }

    val fila = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = ctx.dp(8) }
    }
    fila.addView(TextView(ctx).apply {
        text = titulo
        textSize = 15f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor("#103E6E"))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    })
    if (!derecha.isNullOrBlank()) {
        fila.addView(TextView(ctx).apply {
            text = derecha
            textSize = 13f
            setTextColor(Color.parseColor("#6C757D"))
        })
    }
    interior.addView(fila)

    if (estado != null) {
        val (fondo, texto) = estiloEstado(estado)
        interior.addView(TextView(ctx).apply {
            text = textoEstado(estado)
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(texto))
            setBackgroundColor(Color.parseColor(fondo))
            setPadding(ctx.dp(10), ctx.dp(4), ctx.dp(10), ctx.dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(8) }
        })
    }

    for (linea in lineas) {
        interior.addView(TextView(ctx).apply {
            text = linea
            textSize = 14f
            setTextColor(Color.parseColor("#212529"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(4) }
        })
    }

    if (accion != null) interior.addView(accion)

    card.addView(interior)
    return card
}
