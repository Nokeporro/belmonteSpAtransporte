// Resume el abordaje: cuántos pasajeros subieron, cuántos se esperaban y quiénes faltan.
package cl.belmontespa.myapplication.model

data class Arqueo(
    val abordaron: Int,
    val total: Int,
    val faltan: List<String>,
) {
    // El conteo completo sirve para el aviso previo a iniciar; los faltantes no bloquean el inicio.
    val completo: Boolean get() = abordaron == total
}

private val ESTADOS_CON_ARQUEO = setOf(EstadoViaje.ASIGNADO, EstadoViaje.EN_CURSO, EstadoViaje.FINALIZADO)

// Solo calcula el resumen cuando hay pasajeros y el viaje ya tiene una asignación o una ejecución.
fun Viaje.arqueo(): Arqueo? {
    if (estado !in ESTADOS_CON_ARQUEO || cantidadPasajeros == 0) return null
    return Arqueo(
        abordaron = pasajeros.count { it.fhAbordaje != null },
        total = cantidadPasajeros,
        faltan = pasajeros.filter { it.fhAbordaje == null }.map { it.nombre },
    )
}
