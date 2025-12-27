package com.example.packetworld

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.packetworld.databinding.ActivityEnviosDetallesBinding
import com.example.packetworld.poko.Colaborador
import com.example.packetworld.poko.Envio
import com.example.packetworld.util.Constantes
import com.google.gson.Gson
import com.koushikdutta.ion.Ion
import org.json.JSONArray

class EnviosDetallesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEnviosDetallesBinding
    private lateinit var envio: Envio
    private lateinit var colaborador: Colaborador

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEnviosDetallesBinding.inflate(layoutInflater)
        val view = binding.root
        setContentView(view)

        obtenerEnvio()
        obtenerColaborador()
    }

    override fun onStart() {
        super.onStart()
        binding.btnActualizarEstatus.setOnClickListener {
            irPantallaActualizarEnvio()
        }
        mostrarInformacionEnvio() // Llama a mostrar la información y obtener los paquetes
    }

    fun obtenerPaquetes(callback: (String) -> Unit) {
        Ion.with(this@EnviosDetallesActivity)
            .load("GET", "${Constantes().url_ws}/paquetes/obtener-paquetes-envio/${envio.idEnvio}")
            .asByteArray() // <-- usamos bytes crudos
            .setCallback { e, resultBytes ->
                if (e == null && resultBytes != null) {
                    try {
                        // Decodificación correcta en ISO-8859-1
                        val decodedResult = String(resultBytes, Charsets.UTF_8)
                        Log.d("EnviosDebug", "Texto limpio: $decodedResult")
                        Log.d("EnviosDetallesActivity", "Respuesta decodificada: $decodedResult")

                        callback(decodedResult) // Devuelve la respuesta decodificada al callback
                    } catch (ex: Exception) {
                        Log.e("EnviosDetallesActivity", "Error al procesar el JSON: ${ex.message}")
                        callback("Error al procesar paquetes")
                    }
                } else {
                    Log.e("EnviosDetallesActivity", "Error: ${e?.message}")
                    callback("Error al obtener paquetes")
                }
            }
    }

    private fun mostrarInformacionEnvio() {
        binding.guiaValor.text = envio.noGuia
        binding.origenValor.text = envio.origen
        binding.destinoValor.text = envio.destino
        binding.estatusValor.text = envio.estadoDeEnvio
        binding.clienteValor.text = envio.cliente

        obtenerPaquetes { paquetesJson ->
            try {
                if (paquetesJson.startsWith("Error")) {
                    runOnUiThread {
                        binding.paquetesValor.text = "Error al cargar paquetes"
                    }
                    return@obtenerPaquetes
                }

                val paquetesArray = JSONArray(paquetesJson)
                val stringBuilder = StringBuilder()
                stringBuilder.append("Total de Paquetes: ${paquetesArray.length()}\n\n")

                for (i in 0 until paquetesArray.length()) {
                    val paquete = paquetesArray.getJSONObject(i)
                    stringBuilder.append("PAQUETE ${i + 1}:\n")
                    stringBuilder.append("  Descripción: ${paquete.getString("descripcion")}\n")
                    stringBuilder.append("  Dimensiones: ${paquete.getString("dimensiones")}\n")
                    stringBuilder.append("  Peso: ${paquete.getDouble("peso")} kg\n")
                    stringBuilder.append("  Alto: ${paquete.getString("alto")} cm\n")
                    stringBuilder.append("  Ancho: ${paquete.getString("ancho")} cm\n\n")
                }

                runOnUiThread {
                    binding.paquetesValor.text = stringBuilder.toString()
                }
            } catch (e: Exception) {
                Log.e("EnviosDetallesActivity", "Error al procesar el JSON: ${e.message}")
                runOnUiThread {
                    binding.paquetesValor.text = "No hay paquetes"
                }
            }
        }
    }

    fun irPantallaActualizarEnvio() {
        val intent = Intent(this@EnviosDetallesActivity, EnvioActualizarEstatusActivity::class.java)
        val json = serializarInformacion(envio)
        val jsonColaborador = serializarColaborador(colaborador)
        intent.putExtra("envio", json)
        intent.putExtra("colaborador", jsonColaborador)
        startActivity(intent)
    }

    fun serializarInformacion(envio: Envio): String {
        val gson = Gson()
        return gson.toJson(envio)
    }

    fun obtenerEnvio() {
        val envioJson = intent.getStringExtra("envio")
        if (envioJson != null) {
            val gson = Gson()
            envio = gson.fromJson(envioJson, Envio::class.java)
        } else {
            throw IllegalStateException("Envio no inicializado. Asegúrate de pasar el colaborador desde la actividad anterior.")
        }
    }

    fun serializarColaborador(colaborador: Colaborador): String {
        val gson = Gson()
        return gson.toJson(colaborador)
    }

    fun obtenerColaborador() {
        val colaboradorJson = intent.getStringExtra("colaborador")
        if (colaboradorJson != null) {
            val gson = Gson()
            colaborador = gson.fromJson(colaboradorJson, Colaborador::class.java)
        } else {
            throw IllegalStateException("Colaborador no inicializado. Asegúrate de pasar el colaborador desde la actividad anterior.")
        }
    }
}