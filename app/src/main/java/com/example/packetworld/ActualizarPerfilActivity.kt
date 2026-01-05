package com.example.packetworld

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.packetworld.databinding.ActivityActualizarPerfilBinding
import com.example.packetworld.poko.Colaborador
import com.example.packetworld.poko.Mensaje
import com.example.packetworld.util.Constantes
import com.google.gson.Gson
import com.koushikdutta.ion.Ion
import java.io.ByteArrayOutputStream
import java.io.InputStream

class ActualizarPerfilActivity : AppCompatActivity() {

    private lateinit var binding: ActivityActualizarPerfilBinding
    private lateinit var colaborador: Colaborador
    private var fotoPerfilBytes: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityActualizarPerfilBinding.inflate(layoutInflater)
        setContentView(binding.root)

        obtenerColaborador()
        cargarDatosColaborador()
    }

    override fun onStart() {
        super.onStart()

        obtenerFotoColaborador(colaborador.idColaborador)

        binding.cambiarFoto.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            selecionarFotoImagenPerfil.launch(intent)
        }

        binding.guardarCambios.setOnClickListener {
            mostrarDialogoGuardarCambios()
        }

        binding.cerrarSesion.setOnClickListener {
            mostrarDialogoCerrarSesion()
        }
    }

    // =========================================================
    // 🔧 SOLO PARA MOSTRAR TEXTO MAL CODIFICADO
    // =========================================================
    private fun fixEncoding(texto: String?): String {
        if (texto.isNullOrEmpty()) return ""
        return try {
            String(texto.toByteArray(Charsets.ISO_8859_1), Charsets.UTF_8)
        } catch (e: Exception) {
            texto
        }
    }

    // =========================================================
    // CARGA DE DATOS
    // =========================================================
    private fun obtenerColaborador() {
        val json = intent.getStringExtra("colaborador")
        if (json != null) {
            colaborador = Gson().fromJson(json, Colaborador::class.java)
        } else {
            Toast.makeText(this, "Error al cargar colaborador", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun cargarDatosColaborador() {
        binding.nombre.setText(fixEncoding(colaborador.nombre))
        binding.apellidoPaterno.setText(fixEncoding(colaborador.apellidoPaterno))
        binding.apellidoMaterno.setText(fixEncoding(colaborador.apellidoMaterno))

        binding.curp.setText(colaborador.curp)
        binding.email.setText(colaborador.correo)
        binding.contrasena.setText(colaborador.contrasena)
        binding.numeroLicencia.setText(colaborador.numeroDeLicencia)
    }

    private fun validarCampos(): Boolean {
        return binding.nombre.text?.isNotEmpty() == true &&
                binding.apellidoPaterno.text?.isNotEmpty() == true &&
                binding.apellidoMaterno.text?.isNotEmpty() == true &&
                binding.curp.text?.isNotEmpty() == true &&
                binding.email.text?.isNotEmpty() == true &&
                binding.contrasena.text?.isNotEmpty() == true &&
                binding.numeroLicencia.text?.isNotEmpty() == true
    }

    // =========================================================
    // GUARDAR CAMBIOS
    // =========================================================
    private fun mostrarDialogoGuardarCambios() {
        if (!validarCampos()) {
            Toast.makeText(this, "Debes llenar todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Confirmar cambios")
            .setMessage("¿Deseas guardar los cambios?")
            .setPositiveButton("Sí") { _, _ ->
                ejecutarGuardarCambios()
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun ejecutarGuardarCambios() {
        enviarDatosActualizados(cargarDatos())
    }

    // ❌ AQUÍ NO SE USA fixEncoding
    private fun cargarDatos(): Colaborador {
        return Colaborador(
            idColaborador = colaborador.idColaborador,
            nombre = binding.nombre.text.toString(),
            apellidoPaterno = binding.apellidoPaterno.text.toString(),
            apellidoMaterno = binding.apellidoMaterno.text.toString(),
            curp = binding.curp.text.toString(),
            correo = binding.email.text.toString(),
            contrasena = binding.contrasena.text.toString(),
            numeroDeLicencia = binding.numeroLicencia.text.toString(),
            fotografia = colaborador.fotografia,
            noPersonal = colaborador.noPersonal,
            idRol = colaborador.idRol,
            rol = colaborador.rol
        )
    }

    // =========================================================
    // API
    // =========================================================
    private fun enviarDatosActualizados(colaborador: Colaborador) {
        val json = Gson().toJson(colaborador)

        Ion.with(this)
            .load("PUT", "${Constantes().url_ws}/colaborador/editar-colaborador")
            .setHeader("Content-Type", "application/json; charset=UTF-8")
            .setStringBody(json)
            .asString(Charsets.UTF_8)
            .setCallback { e, result ->
                if (e == null) {
                    val mensaje = Gson().fromJson(result, Mensaje::class.java)
                    Toast.makeText(this, mensaje.mensaje, Toast.LENGTH_SHORT).show()
                    if (!mensaje.error) finish()
                } else {
                    Toast.makeText(this, "Error API: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun obtenerFotoColaborador(idColaborador: Int) {
        Ion.with(this)
            .load("GET", "${Constantes().url_ws}/colaborador/obtener-foto/$idColaborador")
            .asString(Charsets.UTF_8)
            .setCallback { _, result ->
                if (!result.isNullOrEmpty()) cargarFoto(result)
            }
    }

    private fun cargarFoto(json: String) {
        val col = Gson().fromJson(json, Colaborador::class.java)
        if (!col.fotografia.isNullOrEmpty()) {
            val bytes = Base64.decode(col.fotografia, Base64.DEFAULT)
            binding.foto.setImageBitmap(
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            )
        }
    }

    // =========================================================
    // FOTO PERFIL
    // =========================================================
    private val selecionarFotoImagenPerfil =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let {
                    fotoPerfilBytes = uriToByteArray(it)
                    subirFotoPerfil(colaborador.idColaborador)
                }
            }
        }

    private fun uriToByteArray(uri: Uri): ByteArray? {
        return try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, output)
            output.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    private fun subirFotoPerfil(idColaborador: Int) {
        fotoPerfilBytes ?: return

        Ion.with(this)
            .load("PUT", "${Constantes().url_ws}/colaborador/subir-foto/$idColaborador")
            .setByteArrayBody(fotoPerfilBytes)
            .asString(Charsets.UTF_8)
            .setCallback { _, result ->
                val msj = Gson().fromJson(result, Mensaje::class.java)
                Toast.makeText(this, msj.mensaje, Toast.LENGTH_SHORT).show()
                if (!msj.error) obtenerFotoColaborador(idColaborador)
            }
    }

    // =========================================================
    // CERRAR SESIÓN
    // =========================================================
    private fun mostrarDialogoCerrarSesion() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar sesión")
            .setMessage("¿Deseas cerrar sesión?")
            .setPositiveButton("Sí") { _, _ ->
                getSharedPreferences("Sesion", MODE_PRIVATE).edit().clear().apply()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .setNegativeButton("No", null)
            .show()
    }
}
