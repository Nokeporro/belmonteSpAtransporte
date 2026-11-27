// Modelos de pago y de los catálogos que alimentan sus formularios.
package cl.belmontespa.myapplication.model

import java.time.LocalDateTime

// Pago ya registrado: el monto es un número entero de pesos y la fecha puede faltar si aún no se pagó.
data class Pago(
    val hash: String,
    val folio: String,
    val monto: Int,
    val estado: EstadoPago,
    val banco: String,
    val codSbif: Int,
    val rutEmpresa: String,
    val medioPago: MedioPago,
    val tipoRecibo: TipoRecibo,
    val fechaPago: LocalDateTime?,
    val montoReembolsado: Int?,
)

// Datos necesarios para registrar un pago nuevo; el servidor decide su estado inicial.
data class NuevoPago(
    val folio: String,
    val monto: Int,
    val codSbif: Int,
    val medioPago: MedioPago,
    val tipoRecibo: TipoRecibo,
)

// Solo permite cierres manuales desde Pendiente y la anulación desde Pagado; el reembolso es automático.
fun EstadoPago.permiteCambioA(destino: EstadoPago): Boolean =
    this == EstadoPago.PENDIENTE && destino in listOf(EstadoPago.PAGADO, EstadoPago.RECHAZADO, EstadoPago.ANULADO) ||
        this == EstadoPago.PAGADO && destino == EstadoPago.ANULADO

// El código SBIF identifica al banco sin depender de cómo se escribe su nombre.
data class Banco(val nombre: String, val codSbif: Int)

// Agrupa las comunas válidas bajo su región.
data class Region(val nombre: String, val comunas: List<String>)

// Entrega juntas las opciones que los formularios necesitan consultar.
data class Catalogos(
    val bancos: List<Banco>,
    val mediosPago: List<MedioPago>,
    val tiposRecibo: List<TipoRecibo>,
    val regiones: List<Region>,
)
