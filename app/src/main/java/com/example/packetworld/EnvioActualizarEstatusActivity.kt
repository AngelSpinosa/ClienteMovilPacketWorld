package com.example.packetworld

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.packetworld.adapter.EstadoAdapter
import com.example.packetworld.databinding.ActivityEnvioActualizarEstatusBinding
import com.example.packetworld.poko.Colaborador
import com.example.packetworld.poko.Envio
import com.example.packetworld.poko.EstadoEnvio
import com.example.packetworld.poko.HistorialDeEnvio
import com.example.packetworld.util.Constantes
import com.google.gson.Gson
import com.koushikdutta.ion.Ion
import java.text.SimpleDateFormat
import java.util.Date

class EnvioActualizarEstatusActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEnvioActualizarEstatusBinding
    private lateinit var listaEstados: List<EstadoEnvio>
    private lateinit var colaborador: Colaborador
    private lateinit var envio: Envio

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configuración de View Binding
        binding = ActivityEnvioActualizarEstatusBinding.inflate(layoutInflater)
        setContentView(binding.root)

        obtenerColaborador()
        obtenerEnvio()
        cargarEstatusDesdeWeb()
    }


    override fun onStart() {
        super.onStart()

        // Asignar el listener para mostrar el diálogo de confirmación
        binding.btnGuardarCambios.setOnClickListener{
            mostrarDialogoActualizarEstatus()
        }
    }


    // ==========================================================
    // LÓGICA DE CONFIRMACIÓN Y EJECUCIÓN PARA GUARDAR CAMBIOS
    // ==========================================================

    fun mostrarDialogoActualizarEstatus() {
        val estadoSeleccionado = binding.spinnerEstatus.selectedItem as EstadoEnvio
        val nombreEstatus = estadoSeleccionado.nombre
        val comentario = binding.edittextComentario.text.toString()

        // 1. Validar comentario primero (si es necesario)
        if (!validarComentario(nombreEstatus, comentario)) {
            // validarComentario ya muestra un Toast si falla
            return
        }

        // 2. Mostrar diálogo de confirmación
        AlertDialog.Builder(this)
            .setTitle("Confirmar Actualización de Estatus")
            .setMessage("¿Estás seguro de que deseas confirmar los cambios de estatus para el envío ${envio.noGuia}?")
            .setPositiveButton("Sí") { dialog, which ->
                // Si el usuario confirma, ejecuta la lógica de guardado
                ejecutarActualizacionEstatus()
            }
            .setNegativeButton("No", null) // Simplemente cierra el diálogo
            .show()
    }

    private fun ejecutarActualizacionEstatus() {
        val estadoSeleccionado = binding.spinnerEstatus.selectedItem as EstadoEnvio
        val idEstatus = estadoSeleccionado.idEstadoDeEnvio
        val comentario = binding.edittextComentario.text.toString()

        // 1. Actualizar el estado del envío primero
        actualizarEnvio(idEstatus) { envioActualizado ->
            if (envioActualizado) {
                // 2. Si el envío se actualizó, guardar el historial
                enviarCambios(idEstatus, comentario) { historialGuardado ->
                    if (historialGuardado) {
                        Toast.makeText(this, "Cambios guardados con éxito", Toast.LENGTH_SHORT).show()

                        // 3. Navegar de vuelta a la actividad de envíos asignados
                        val intent = Intent(this, EnviosAsignadosActivity::class.java)
                        val jsonColaborador = Gson().toJson(colaborador)
                        intent.putExtra("colaborador", jsonColaborador)
                        startActivity(intent)

                        finish() // Cierra la actividad actual
                    } else {
                        Toast.makeText(this, "Error al guardar el historial", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this, "Error al actualizar el estado del envío", Toast.LENGTH_SHORT).show()
            }
        }
    }


    // ==========================================================
    // FUNCIONES EXISTENTES
    // ==========================================================

    private fun cargarEstatusDesdeWeb() {
        Ion.with(this)
            .load("GET", "${Constantes().url_ws}/envio/obtener-estados-envios")
            .asString()
            .setCallback { e, result ->
                if (e == null) {
                    try {
                        val decodedResult = result?.toByteArray(Charsets.ISO_8859_1)?.toString(Charsets.UTF_8) ?: ""
                        Log.d("EstatusDebug", "Estados decodificados: $decodedResult")

                        val gson = Gson()
                        listaEstados = gson.fromJson(decodedResult, Array<EstadoEnvio>::class.java).toList()
                        llenarSpinnerEstatus(listaEstados)
                    } catch (ex: Exception) {
                        Log.e("CargarEstatusError", "Error al procesar el JSON: ${ex.message}")
                        Toast.makeText(this, "Error al procesar los datos", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Log.e("CargarEstatusError", "Error de conexión: ${e.message}")
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }


    fun llenarSpinnerEstatus(estados: List<EstadoEnvio>) {
        val adapter = EstadoAdapter(this, estados)
        binding.spinnerEstatus.adapter = adapter
    }


    private fun validarComentario(estatus: String, comentario: String): Boolean {
        return if ((estatus == "Detenido" || estatus == "Cancelado") && comentario.isBlank()) {
            Toast.makeText(
                this,
                "El comentario es obligatorio para el estatus '$estatus'",
                Toast.LENGTH_SHORT
            ).show()
            false
        } else {
            true
        }
    }


    private fun actualizarEnvio(idEstatus: Int, callback: (Boolean) -> Unit) {
        envio.idEstadoDeEnvio = idEstatus

        val gson = Gson()
        val parametros = gson.toJson(envio)

        Ion.with(this@EnvioActualizarEstatusActivity)
            .load("PUT", "${Constantes().url_ws}/envio/editar-envio")
            .setHeader("Content-Type", "application/json")
            .setStringBody(parametros)
            .asString()
            .setCallback { e, _ ->
                if (e == null) {
                    callback(true)
                } else {
                    Log.e("ActualizarEnvio", "Error al actualizar el envío", e)
                    callback(false)
                }
            }
    }


    private fun enviarCambios(idEstatus: Int, comentario: String, callback: (Boolean) -> Unit) {
        val fechaActual = SimpleDateFormat("yyyy-MM-dd").format(Date())
        val historial = HistorialDeEnvio(
            idHistorialDeEnvio = 1,
            idEstadoDeEnvio = idEstatus,
            idColaborador = colaborador.idColaborador,
            colaborador = colaborador.nombre,
            noGuia = envio.noGuia,
            motivo = if (comentario.isEmpty()) "S/M" else comentario,
            tiempoDeCambio = fechaActual
        )

        val gson = Gson()
        val parametros = gson.toJson(historial)

        Ion.with(this@EnvioActualizarEstatusActivity)
            .load("POST", "${Constantes().url_ws}/historial-envio/agregar")
            .setHeader("Content-Type", "application/json")
            .setStringBody(parametros)
            .asString()
            .setCallback { e, _ ->
                if (e == null) {
                    callback(true)
                } else {
                    Log.e("EnviarCambios", "Error al guardar el historial", e)
                    callback(false)
                }
            }
    }


    fun obtenerColaborador(){
        val colaboradorJson = intent.getStringExtra("colaborador")
        if (colaboradorJson != null) {
            val gson = Gson()
            colaborador = gson.fromJson(colaboradorJson, Colaborador::class.java)
        } else {
            throw IllegalStateException("Colaborador no inicializado. Asegúrate de pasar el colaborador desde la actividad anterior.")
        }
    }

    fun obtenerEnvio(){
        val envioJson = intent.getStringExtra("envio")
        if (envioJson != null) {
            val gson = Gson()
            envio = gson.fromJson(envioJson, Envio::class.java)
        } else {
            throw IllegalStateException("Envio no inicializado. Asegúrate de pasar el envío desde la actividad anterior.")
        }
    }


}