package com.example.sicac.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sicac.R
import com.example.sicac.data.remote.models.TipoDocumento

class GestorTipoDoc (
    private var lista: List<TipoDocumento>,
    private val onClickTipoDoc: (TipoDocumento) -> Unit

) : RecyclerView.Adapter<GestorTipoDoc.TipoDocViewHolder>() {
    //Este RecycleView es un componente oficial de Android para mostrar listas largas y dinámicas de datos

    class TipoDocViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvSiglaTDoc: TextView = view.findViewById(R.id.tvSiglaTDoc)
        val tvNombreDoc: TextView = view.findViewById(R.id.tvNombreDoc)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TipoDocViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.gestor_t_documento, parent, false)
        return TipoDocViewHolder(view)
    }

    override fun onBindViewHolder(holder: TipoDocViewHolder, position: Int) {
        val p = lista[position]

        holder.tvSiglaTDoc.text = "${p.sigla}"
        holder.tvNombreDoc.text = "${p.nombre_documento}"

        holder.itemView.setOnClickListener { onClickTipoDoc(p) }
    }

    override fun getItemCount(): Int = lista.size

    fun actualizarLista(nuevaLista: List<TipoDocumento>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }
}