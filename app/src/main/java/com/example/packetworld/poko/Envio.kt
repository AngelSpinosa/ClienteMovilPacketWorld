package com.example.packetworld.poko

data class Envio(

    var idEnvio: Int,
    var idCliente: Int,
    var cliente: String,

    // --- IDS PARA RE-ENVÍO Y DETALLE ---
    var idColaborador: Int,
    var colaborador: String,
    var idEstadoDeEnvio: Int,
    var estadoDeEnvio: String,

    // --- DATOS DEL ENVÍO ---
    var noGuia: String,
    var costoDeEnvio: Float,

    // --- UBICACIÓN DE ORIGEN (Lectura y Escritura) ---
    var idOrigenCiudad: Int,       // <-- Faltaba el ID de Ciudad
    var idOrigenEstado: Int,       // <-- Faltaba el ID de Estado

    var origenCalle: String,
    var origenNumero: String,
    var origenColonia: String,
    var origenCodigoPostal: String,
    var nombreCiudadOrigen: String, // <-- Nombre corregido (antes origenCiudad)
    var nombreEstadoOrigen: String, // <-- Nombre corregido (antes origenEstado)

    var origen: String,             // <-- Campo concatenado (para visualización)

    // --- UBICACIÓN DE DESTINO (Lectura y Escritura) ---
    var idDestinoCiudad: Int,      // <-- Faltaba el ID de Ciudad
    var idDestinoEstado: Int,      // <-- Faltaba el ID de Estado

    var destinoCalle: String,
    var destinoNumero: String,
    var destinoColonia: String,
    var destinoCodigoPostal: String,
    var nombreCiudadDestino: String, // <-- Campo agregado
    var nombreEstadoDestino: String, // <-- Campo agregado

    var destino: String              // <-- Campo concatenado (para visualización)
)