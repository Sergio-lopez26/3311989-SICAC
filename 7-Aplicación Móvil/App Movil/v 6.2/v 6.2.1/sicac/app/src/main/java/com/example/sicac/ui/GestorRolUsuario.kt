package com.example.sicac.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.example.sicac.R
import com.example.sicac.data.remote.models.RolUsuario

class GestorRolUsuario (
    private var lista: List<RolUsuario>,
    private val onCambiarRol: (nuevoIdRol: Int, usuarioRol: RolUsuario, revertirSeleccion: () -> Unit) -> Unit,
    private val onEliminarRol: (usuarioRol: RolUsuario) -> Unit
) : RecyclerView.Adapter<GestorRolUsuario.RolUViewHolder>() {
    //Este RecycleView es un componente oficial de Android para mostrar listas largas y dinámicas de datos

    class RolUViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNombreCompleto: TextView = view.findViewById(R.id.tvNombreCompletoRU)
        val tvIdUsuario: TextView = view.findViewById(R.id.tvIdUsuario)
        val tvEmail: TextView = view.findViewById(R.id.tvEmailRU)
        val spRolAsignado: Spinner = view.findViewById(R.id.tvRolAsignado)
        val btnEliminar: ImageButton = view.findViewById(R.id.btnEliminarRU)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RolUViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.gestor_rol_usuario, parent, false)
        return RolUViewHolder(view)
    }

    override fun onBindViewHolder(holder: RolUViewHolder, position: Int) {
        val item = lista[position]
        val context = holder.itemView.context

        holder.tvNombreCompleto.text = item.nombre_completo
        holder.tvIdUsuario.text = "ID: ${item.id_usuario}"
        holder.tvEmail.text = item.email

        val opcionesRoles = listOf("Administrador", "Médico", "Paciente")

        val spinnerAdapter = object : ArrayAdapter<String>(
            context,
            android.R.layout.simple_spinner_item,
            opcionesRoles
        ) {
            override fun isEnabled(pos: Int): Boolean {
                // Posición 1 = Médico (id_rol 2) -> Bloqueado si es perfil_paciente
                if (pos == 1 && item.tipo_perfil == "perfil_paciente") return false
                // Posición 2 = Paciente (id_rol 3) -> Bloqueado si es perfil_medico
                if (pos == 2 && item.tipo_perfil == "perfil_medico") return false
                return true
            }

            override fun getView(pos: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(pos, convertView, parent) as TextView
                view.setTextColor(Color.WHITE)
                view.textSize = 14f
                view.setTypeface(null, android.graphics.Typeface.BOLD)
                return view
            }

            override fun getDropDownView(pos: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getDropDownView(pos, convertView, parent) as TextView
                val habilitado = isEnabled(pos)
                view.setTextColor(if (habilitado) Color.parseColor("#212529") else Color.parseColor("#ADB5BD"))
                view.setBackgroundColor(Color.WHITE)
                view.setPadding(32, 24, 32, 24)
                return view
            }
        }

        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        holder.spRolAsignado.onItemSelectedListener = null
        holder.spRolAsignado.adapter = spinnerAdapter

        //Seleccionar posición inicial según id_rol (1->0, 2->1, 3->2) y pintar fondo
        val posicionActual = when (item.id_rol) {
            1 -> 0
            2 -> 1
            3 -> 2
            else -> 0
        }
        holder.spRolAsignado.setSelection(posicionActual, false)
        aplicarColorSpinner(holder.spRolAsignado, item.id_rol)

        //Bloquear el SuperAdmin (id_usuario == 1)
        holder.spRolAsignado.isEnabled = (item.id_usuario != 1)

        //Mostrar botón eliminar solo si es Admin (id_rol == 1) y no es SuperAdmin
        if (item.id_rol == 1 && item.id_usuario != 1) {
            holder.btnEliminar.visibility = View.VISIBLE
            holder.btnEliminar.setOnClickListener { onEliminarRol(item) }
        } else {
            holder.btnEliminar.visibility = View.GONE
            holder.btnEliminar.setOnClickListener(null)
        }

        //Escuchar cambios manuales en el Spinner
        holder.spRolAsignado.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, posSeleccionada: Int, id: Long) {
                val nuevoIdRol = posSeleccionada + 1
                if (nuevoIdRol != item.id_rol) {
                    aplicarColorSpinner(holder.spRolAsignado, nuevoIdRol)
                    onCambiarRol(nuevoIdRol, item) {
                        //Callback para revertir el Spinner si el usuario pulsa "No" en el diálogo
                        holder.spRolAsignado.setSelection(posicionActual, false)
                        aplicarColorSpinner(holder.spRolAsignado, item.id_rol)
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun aplicarColorSpinner(spinner: Spinner, idRol: Int) {
        val colorHex = when (idRol) {
            1 -> "#DC3545" // Rojo (Administrador)
            2 -> "#0D6EFD" // Azul (Médico)
            3 -> "#198754" // Verde (Paciente)
            else -> "#6C757D"
        }
        val fondo = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 50f
            setColor(Color.parseColor(colorHex))
        }
        spinner.background = fondo
    }

    override fun getItemCount(): Int = lista.size

    fun actualizarLista(nuevaLista: List<RolUsuario>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }
}
