// Permite obtener el token de avisos sin que los repositorios dependan directamente de Firebase.
package cl.belmontespa.myapplication.notificaciones

interface TokenDispositivo {
    // Devuelve el token conocido, o null cuando esta variante no utiliza notificaciones.
    fun leerToken(): String?

    // Sustituto de demo o pruebas: nunca entrega un token real.
    object Ninguno : TokenDispositivo {
        // Devuelve el token conocido, o null cuando esta variante no utiliza notificaciones.
        override fun leerToken(): String? = null
    }
}
