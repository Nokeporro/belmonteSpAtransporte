package cl.belmontespa.myapplication.navigation

import cl.belmontespa.myapplication.model.Rol

// Nombres de los grupos de navegación; cada grupo conserva las pantallas principales de un rol.
object Rutas {
    const val GRAFO_ACCESO = "grafo_acceso"
    const val GRAFO_SOLICITANTE = "grafo_solicitante"
    const val GRAFO_ADMINISTRADOR = "grafo_administrador"
    const val GRAFO_CONDUCTOR = "grafo_conductor"

    // Selecciona el grupo de navegación correspondiente al usuario autenticado.
    fun grafoDe(rol: Rol): String = when (rol) {
        Rol.SOLICITANTE -> GRAFO_SOLICITANTE
        Rol.ADMINISTRADOR -> GRAFO_ADMINISTRADOR
        Rol.CONDUCTOR -> GRAFO_CONDUCTOR
    }
}
