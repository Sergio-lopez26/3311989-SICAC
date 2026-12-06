package com.example.sicac.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sicac.R
import com.example.sicac.data.remote.models.Usuario

class GestorUsuarios (
    private var lista: List<Usuario>,
    private val onClickUsuario: (Usuario) -> Unit

) : RecyclerView.Adapter<GestorUsuarios.UsuarioViewHolder>() {
    //Este RecycleView es un componente oficial de Android para mostrar listas largas y dinámicas de datos

    class UsuarioViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvIdU: TextView = view.findViewById(R.id.tvIdU)
        val tvEmailU: TextView = view.findViewById(R.id.tvEmailU)
        val tvPassU: TextView = view.findViewById(R.id.tvPassU)
    }

    //Es para "inflar" el diseño
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UsuarioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.gestor_usuarios, parent, false)
        return UsuarioViewHolder(view)
    }

    //Es para "pintar" los datos
    override fun onBindViewHolder(holder: UsuarioViewHolder, position: Int) {
        val p = lista[position]

        holder.tvIdU.text = "ID: ${p.id}"
        holder.tvEmailU.text = "${p.email}"
        holder.tvPassU.text = "********"

        holder.itemView.setOnClickListener { onClickUsuario(p) }
    }

    override fun getItemCount(): Int = lista.size

    fun actualizarLista(nuevaLista: List<Usuario>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }
}
