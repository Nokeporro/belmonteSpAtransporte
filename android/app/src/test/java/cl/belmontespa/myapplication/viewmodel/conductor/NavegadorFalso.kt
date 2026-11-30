/*
 * Registra o simula las peticiones de navegación sin abrir Maps ni Waze durante una prueba.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 */
package cl.belmontespa.myapplication.viewmodel.conductor

import cl.belmontespa.myapplication.model.AppNavegacion
import cl.belmontespa.myapplication.model.Ubicacion
import cl.belmontespa.myapplication.navegador.Navegador

internal class NavegadorFalso(var disponibles: List<AppNavegacion> = emptyList()) : Navegador {
    // Conserva cada intento de abrir una ruta junto con la aplicación elegida y sus coordenadas.
    val abiertas = mutableListOf<Pair<AppNavegacion, Ubicacion>>()

    // Permite simular que Android no pudo abrir la aplicación aunque se hubiera ofrecido como disponible.
    var puedeAbrir = true

    // La prueba decide cuáles aplicaciones de navegación aparecen instaladas.
    override fun instaladas(): List<AppNavegacion> = disponibles

    // Anota la petición sin salir de la prueba y responde si la apertura simulada tuvo éxito.
    override fun abrir(app: AppNavegacion, punto: Ubicacion): Boolean {
        abiertas += app to punto
        return puedeAbrir
    }
}
