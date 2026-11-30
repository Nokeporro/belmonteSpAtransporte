// Datos de vehículos y autorizaciones que usan los formularios y listados de flota.
package cl.belmontespa.myapplication.model

// Vehículo ya registrado, con actividad, estado y código que se imprime para abordar.
data class Movil(
    val patente: String,
    val capacidad: Int,
    val gpsSerial: Long?,
    val activo: Boolean,
    val estado: EstadoMovil,
    val codigoAbordaje: String,
)

// Campos que escribe el administrador; el sistema asigna después los estados y el código.
data class NuevoMovil(
    val patente: String,
    val capacidad: Int,
    val gpsSerial: Long?,
)

// Reúne conductor y vehículo para mostrar si esa pareja está autorizada y activa.
data class Habilitacion(
    val patente: String,
    val capacidad: Int,
    val estadoMovil: EstadoMovil,
    val activoMovil: Boolean,
    val correoConductor: String,
    val nombreConductor: String,
    val estadoConductor: EstadoConductor,
    val activoConductor: Boolean,
)
