// Contrato pequeño para consultar y abrir aplicaciones externas de navegación.
package cl.belmontespa.myapplication.navegador

import cl.belmontespa.myapplication.model.AppNavegacion
import cl.belmontespa.myapplication.model.Ubicacion

interface Navegador {
    // Devuelve solo las aplicaciones que realmente se pueden abrir en este teléfono.
    fun instaladas(): List<AppNavegacion>

    // Intenta navegar al punto y devuelve false si la aplicación ya no está disponible.
    fun abrir(app: AppNavegacion, punto: Ubicacion): Boolean
}
