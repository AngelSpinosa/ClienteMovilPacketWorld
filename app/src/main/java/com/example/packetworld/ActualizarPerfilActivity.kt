package com.example.packetworld

import android.app.Activity
import android.app.AlertDialog // Importación necesaria para el diálogo
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.util.Log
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

    private lateinit var binding : ActivityActualizarPerfilBinding
    private lateinit var colaborador: Colaborador
    private var fotoPerfilBytes : ByteArray ? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configuración de View Binding
        binding = ActivityActualizarPerfilBinding.inflate(layoutInflater)
        setContentView(binding.root)

        obtenerColaborador()
        cargarDatosColaborador()
    }


    override fun onStart() {
        super.onStart()
        obtenerFotoColaborador(colaborador.idColaborador)

        binding.cambiarFoto.setOnClickListener{
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            selecionarFotoImagenPerfil.launch(intent)
        }

        // Muestra diálogo de confirmación para Cerrar Sesión
        binding.cerrarSesion.setOnClickListener {
            mostrarDialogoCerrarSesion()
        }

        // Muestra diálogo de confirmación para Guardar Cambios
        binding.guardarCambios.setOnClickListener {
            mostrarDialogoGuardarCambios()
        }
    }

    // ==========================================================
    // LÓGICA DE CONFIRMACIÓN Y EJECUCIÓN PARA GUARDAR CAMBIOS
    // ==========================================================

    fun mostrarDialogoGuardarCambios() {
        // 1. Validar campos primero
        if(!validarCampos()){
            Toast.makeText(this, "Debes llenar todos los campos", Toast.LENGTH_SHORT).show()
            return // Si falla la validación, no se muestra el diálogo
        }

        // 2. Mostrar diálogo de confirmación
        AlertDialog.Builder(this)
            .setTitle("Confirmar Cambios")
            .setMessage("¿Estás seguro de que deseas guardar las modificaciones realizadas en tu perfil?")
            .setPositiveButton("Sí") { dialog, which ->
                // Llama a la lógica real de guardado si el usuario presiona "Sí"
                ejecutarGuardarCambios()
            }
            .setNegativeButton("No", null) // No hace nada si el usuario presiona "No"
            .show()
    }

    fun ejecutarGuardarCambios(){
        // Esta función solo se llama si la validación pasó y el usuario confirmó
        val colaboradorActualizado = cargarDatos()
        enviarDatosActualizados(colaboradorActualizado)
    }

    // ==========================================================
    // LÓGICA DE CONFIRMACIÓN Y EJECUCIÓN PARA CERRAR SESIÓN
    // ==========================================================

    fun mostrarDialogoCerrarSesion() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Estás seguro de que deseas cerrar la sesión?")
            .setPositiveButton("Sí") { dialog, which ->
                cerrarSesionLogica()
            }
            .setNegativeButton("No", null)
            .show()
    }

    fun cerrarSesionLogica() {
        // Limpia las preferencias de sesión
        val sharedPreferences = getSharedPreferences("Sesion", MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.clear()
        editor.apply()

        // Redirige al LoginActivity
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)

        Toast.makeText(this, "Sesión cerrada correctamente", Toast.LENGTH_SHORT).show()
        finish()
    }

    // ==========================================================
    // FUNCIONES EXISTENTES (SIN MODIFICACIONES MAYORES)
    // ==========================================================

    fun obtenerColaborador(){
        val jsonColaborador =intent.getStringExtra("colaborador")
        if(jsonColaborador != null){
            val gson = Gson()
            colaborador = gson.fromJson(jsonColaborador, Colaborador::class.java)
        } else {
            Toast.makeText(this, "Error: Datos de colaborador no disponibles.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    fun cargarDatosColaborador(){
        binding.nombre.setText(colaborador.nombre)
        binding.apellidoPaterno.setText(colaborador.apellidoPaterno)
        binding.apellidoMaterno.setText(colaborador.apellidoMaterno)
        binding.curp.setText(colaborador.curp)
        binding.email.setText(colaborador.correo)
        binding.contrasena.setText(colaborador.contrasena)
        binding.numeroLicencia.setText(colaborador.numeroDeLicencia)
    }

    fun validarCampos(): Boolean {
        // Verifica si algún campo está vacío
        val nombre = binding.nombre.text.toString()
        val apellidoPaterno = binding.apellidoPaterno.text.toString()
        val apellidoMaterno = binding.apellidoMaterno.text.toString()
        val curp = binding.curp.text.toString()
        val email = binding.email.text.toString()
        val numeroLicencia = binding.numeroLicencia.text.toString()
        val contrasena = binding.contrasena.text.toString()

        return nombre.isNotEmpty() &&
                apellidoPaterno.isNotEmpty() &&
                apellidoMaterno.isNotEmpty() &&
                curp.isNotEmpty() &&
                email.isNotEmpty() &&
                numeroLicencia.isNotEmpty() &&
                contrasena.isNotEmpty()
    }



    fun enviarDatosActualizados(colaborador: Colaborador){
        val gson = Gson()
        val parametros = gson.toJson(colaborador)
        Ion.with(this@ActualizarPerfilActivity)
            .load("PUT","${Constantes().url_ws}/colaborador/editar-colaborador")
            .setHeader("Content-Type","application/json")
            .setStringBody(parametros)
            .asString()
            .setCallback { e, result ->
                if(e == null){
                    Log.d("Colaborador actualizado", result)
                    respuestaEdicion(result)

                }else{
                    Toast.makeText(this@ActualizarPerfilActivity, "Error al conectar con la API: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }

    }


    fun respuestaEdicion(resultado:String){
        try{
            val gson = Gson()
            val mensaje = gson.fromJson(resultado, Mensaje::class.java)

            if(!mensaje.error){
                Toast.makeText(this@ActualizarPerfilActivity, "Información actualizada con éxito", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this@ActualizarPerfilActivity, "Error en API: ${mensaje.mensaje}", Toast.LENGTH_LONG).show()
                Log.e("API_ERROR", mensaje.mensaje)
            }
        }catch (ex : Exception){
            Toast.makeText(this@ActualizarPerfilActivity, "Error al procesar respuesta: ${ex.message}", Toast.LENGTH_SHORT).show()
            Log.e("JSON_PARSE_ERROR", "Error al parsear la respuesta de edición", ex)
        }
    }

    fun cargarDatos():Colaborador{
        return Colaborador(
            nombre = binding.nombre.text.toString(),
            apellidoPaterno = binding.apellidoPaterno.text.toString(),
            apellidoMaterno = binding.apellidoMaterno.text.toString(),
            curp = binding.curp.text.toString(),
            correo = binding.email.text.toString(),
            contrasena = binding.contrasena.text.toString(),
            numeroDeLicencia = binding.numeroLicencia.text.toString(),
            fotografia = colaborador.fotografia,
            idColaborador = colaborador.idColaborador,
            noPersonal = colaborador.noPersonal,
            idRol = colaborador.idRol,
            rol = colaborador.rol
        )
    }


    fun obtenerFotoColaborador(idColaborador : Int) {
        Ion.with(this@ActualizarPerfilActivity)
            .load("GET", "${Constantes().url_ws}/colaborador/obtener-foto/${idColaborador}")
            .asString()
            .setCallback() {
                    e, result ->
                if (e == null) {
                    cargarfotoCliente(result)
                } else {
                    Toast.makeText(this@ActualizarPerfilActivity, "Error al obtener foto: " + e.message, Toast.LENGTH_SHORT).show()
                }
            }
    }


    fun cargarfotoCliente(json :String) {
        if(json.isNotEmpty()){
            val gson = Gson()
            val colaboradorFoto = gson.fromJson(json, Colaborador::class.java)
            if(colaboradorFoto.fotografia != null && colaboradorFoto.fotografia.isNotEmpty()){
                try{
                    val imgBytes = Base64.decode(colaboradorFoto.fotografia, Base64.DEFAULT)
                    val imgBitMap = BitmapFactory.decodeByteArray(imgBytes,0,imgBytes.size)
                    binding.foto.setImageBitmap(imgBitMap)
                }catch (e : Exception){
                    Toast.makeText(this@ActualizarPerfilActivity, "Error al decodificar imagen " + e.message, Toast.LENGTH_SHORT).show()
                }
            }else{
                binding.foto.setImageResource(R.drawable.ic_usuario) // Usar ic_usuario como placeholder
            }
        }
    }

    private val selecionarFotoImagenPerfil = this.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
            result : ActivityResult ->
        if(result.resultCode == Activity.RESULT_OK){
            val data = result.data
            val imgURI = data?.data
            if(imgURI != null){
                fotoPerfilBytes = uriToByteArray(imgURI)
                if(fotoPerfilBytes != null){
                    subirFotoPerfil(colaborador.idColaborador)
                } else {
                    Toast.makeText(this, "No se pudo procesar la imagen seleccionada.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun uriToByteArray(uri: Uri): ByteArray? {
        return try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                throw IllegalArgumentException("Input stream could not be opened for the given URI.")
            }
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val byteArrayOutputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, byteArrayOutputStream)
            byteArrayOutputStream.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error al convertir imagen a bytes", Toast.LENGTH_SHORT).show()
            null
        }
    }


    fun subirFotoPerfil(idColaborador: Int){
        if (fotoPerfilBytes == null) return

        Ion.with(this@ActualizarPerfilActivity)
            .load("PUT", "${Constantes().url_ws}/colaborador/subir-foto/${idColaborador}")
            .setByteArrayBody(fotoPerfilBytes)
            .asString()
            .setCallback() {
                    e, result ->
                if(e==null) {
                    val gson = Gson()
                    val msj = gson.fromJson(result, Mensaje::class.java)
                    Toast.makeText(this@ActualizarPerfilActivity,msj.mensaje, Toast.LENGTH_SHORT).show()
                    if(!msj.error){
                        obtenerFotoColaborador(idColaborador)
                    }
                }else{
                    Toast.makeText(this@ActualizarPerfilActivity, "Error al subir foto: "+e.message, Toast.LENGTH_LONG).show()
                }
            }
    }

}