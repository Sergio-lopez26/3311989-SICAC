package com.example.sicac.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sicac.R
import com.example.sicac.data.remote.models.Rol

class GestorRoles (
    private var lista: List<Rol>,
    private val onClickRol: (Rol) -> Unit

) : RecyclerView.Adapter<GestorRoles.RolViewHolder>() {
    //Este RecycleView es un componente oficial de Android para mostrar listas largas y dinámicas de datos

    class RolViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvRol: TextView = view.findViewById(R.id.tvRol)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RolViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.gestor_roles, parent, false)
        return RolViewHolder(view)
    }

    override fun onBindViewHolder(holder: RolViewHolder, position: Int) {
        val p = lista[position]

        holder.tvRol.text = "${p.rol}"

        holder.itemView.setOnClickListener { onClickRol(p) }
    }

    override fun getItemCount(): Int = lista.size

    fun actualizarLista(nuevaLista: List<Rol>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }
}
