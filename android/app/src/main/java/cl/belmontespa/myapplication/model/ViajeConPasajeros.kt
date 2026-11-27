// Relaciones de Room que permiten leer el viaje y sus pasajeros como un solo resultado.
package cl.belmontespa.myapplication.model

import androidx.room.Embedded
import androidx.room.Relation

// Embedded incluye la fila del viaje; Relation carga las asociaciones que comparten su folio.
data class ViajeConPasajeros(
    @Embedded val viaje: ViajeEntity,
    @Relation(entity = ViajePasajeroEntity::class, parentColumn = "folio", entityColumn = "folio")
    val pasajeros: List<PasajeroDeViaje>,
)

// Une la marca de abordaje de ese viaje con el nombre del pasajero.
data class PasajeroDeViaje(
    @Embedded val detalle: ViajePasajeroEntity,
    @Relation(parentColumn = "dni_hash", entityColumn = "dni_hash")
    val pasajero: PasajeroEntity,
)
