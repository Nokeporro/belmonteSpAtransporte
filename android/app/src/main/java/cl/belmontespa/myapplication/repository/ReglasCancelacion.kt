// Calcula cómo queda un pago cuando se cancela el viaje, sin escribir todavía en la base.
package cl.belmontespa.myapplication.repository

import cl.belmontespa.myapplication.model.PagoEntity

// Anula lo pendiente; devuelve la mitad al cliente o el total al cancelar el administrador.
// En viajes vencidos el administrador fija el monto; un reembolso de cero conserva el pago como pagado.
internal fun PagoEntity.alCancelarElViaje(administrador: Boolean, vencido: Boolean, fijado: Int?): PagoEntity = when (estadoPago) {
    "PENDIENTE" -> copy(estadoPago = "ANULADO")
    "PAGADO" -> {
        val reembolso = when {
            !administrador -> monto / 2
            vencido -> requireNotNull(fijado) { "El monto a reembolsar debe validarse antes" }
            else -> monto
        }
        if (administrador && reembolso == 0) this else copy(estadoPago = "REEMBOLSADO", montoReembolsado = reembolso)
    }
    else -> this
}
