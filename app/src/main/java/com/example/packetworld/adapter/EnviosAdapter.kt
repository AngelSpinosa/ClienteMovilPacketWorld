package com.example.packetworld.adapter

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.packetworld.R
import com.example.packetworld.poko.Envio

class EnviosAdapter(
    private var envios: List<Envio>,
    private val onItemClick: (Envio) -> Unit
) : RecyclerView.Adapter<EnviosAdapter.EnvioViewHolder>() {

    class EnvioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCliente: TextView = itemView.findViewById(R.id.tvNumeroGuia)
        val tvDestino: TextView = itemView.findViewById(R.id.tvDireccionDestino)
        val tvEstadoEnvio: TextView = itemView.findViewById(R.id.tvEstatus)
        val ivEstatus: ImageView = itemView.findViewById(R.id.ivEstatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EnvioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_envio, parent, false)
        return EnvioViewHolder(view)
    }

    override fun onBindViewHolder(holder: EnvioViewHolder, position: Int) {
        val envio = envios[position]
        holder.tvCliente.text = envio.noGuia
        holder.tvDestino.text = envio.destino
        holder.tvEstadoEnvio.text = envio.estadoDeEnvio

        Log.d("EstadoDebug", "Estado recibido: '${envio.estadoDeEnvio}'")

        // Configura el icono según el estado normalizado
        when (normalizarEstado(envio.estadoDeEnvio)) {
            "entregado" -> holder.ivEstatus.setImageResource(android.R.drawable.checkbox_on_background)
            "en transito" -> holder.ivEstatus.setImageResource(R.drawable.ic_en_camino)
            "pendiente" -> holder.ivEstatus.setImageResource(android.R.drawable.ic_dialog_alert)
            "cancelado" -> holder.ivEstatus.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            "detenido" -> holder.ivEstatus.setImageResource(android.R.drawable.ic_media_pause)
            else -> holder.ivEstatus.setImageResource(android.R.drawable.ic_menu_help)
        }

        // Manejar el clic en el elemento
        holder.itemView.setOnClickListener {
            onItemClick(envio) // Ejecuta la función con el envío seleccionado
        }
    }

    override fun getItemCount(): Int = envios.size

    fun actualizarDatos(nuevosEnvios: List<Envio>) {
        this.envios = nuevosEnvios
        notifyDataSetChanged()
    }

    /**
     * Normaliza el texto de estado eliminando acentos y caracteres corruptos
     */
    private fun normalizarEstado(texto: String): String {
        return texto.lowercase()
            .replace("á", "a")
            .replace("é", "e")
            .replace("í", "i")
            .replace("ó", "o")
            .replace("ú", "u")
            .replace("[^a-z\\s]".toRegex(), "")
                .trim()
    }
}