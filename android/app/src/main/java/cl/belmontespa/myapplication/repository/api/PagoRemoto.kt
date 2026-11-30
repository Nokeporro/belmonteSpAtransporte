// Consulta y modifica pagos en el servidor y refresca la copia del viaje afectado.
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.model.EstadoPago
import cl.belmontespa.myapplication.model.NuevoPago
import cl.belmontespa.myapplication.model.Pago
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.dto.PagoEstadoRequest
import cl.belmontespa.myapplication.repository.dto.PagoRequest
import cl.belmontespa.myapplication.repository.dto.aModelo

internal class PagoRemoto(private val local: SoporteLocal) {
    private val api get() = ApiClient.de(local.sesiones)
    private val cache = CacheViajes(local)

    // Obtiene el detalle del pago y convierte sus códigos a tipos de la app.
    suspend fun obtenerPago(hash: String): Resultado<Pago> = llamar { api.pago(hash).aModelo() }

    // Tras crear el pago vuelve a pedir el viaje para actualizar el estado que muestra la pantalla.
    suspend fun registrarPago(pago: NuevoPago): Resultado<Pago> = llamar {
        val respuesta = api.registrarPago(
            PagoRequest(pago.folio, pago.monto, pago.codSbif, pago.medioPago.name, pago.tipoRecibo.name),
        )
        cache.refrescar(respuesta.folio)
        respuesta.aModelo()
    }

    // Actualiza el pago y vuelve a consultar el viaje, que podría haberse cancelado al anularlo.
    suspend fun cambiarEstadoPago(hash: String, estado: EstadoPago): Resultado<Pago> = llamar {
        val respuesta = api.cambiarEstadoPago(hash, PagoEstadoRequest(estado.name))
        cache.refrescar(respuesta.folio)
        respuesta.aModelo()
    }
}
