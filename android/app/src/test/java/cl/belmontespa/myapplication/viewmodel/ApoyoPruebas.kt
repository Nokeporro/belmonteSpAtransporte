/*
 * Crea objetos mínimos para probar los ViewModel en la JVM, sin arrancar Android. Se salta el
 * constructor con Unsafe; estos objetos solo sirven cuando sus servicios reales no se usan.
 * Se ejecuta en la JVM, sin arrancar un teléfono; los colaboradores se simulan cuando hace falta.
 */
package cl.belmontespa.myapplication.viewmodel

import android.app.Application
import cl.belmontespa.myapplication.repository.SoporteLocal

// Crea un Application sin iniciar Android; solo sirve para pruebas que no usan sus servicios.
internal fun aplicacionFalsa(): Application = instanciarSinConstructor(Application::class.java)

// Crea el soporte mínimo que exige el constructor de un repositorio que será sustituido por un falso.
internal fun soporteVacio(): SoporteLocal = instanciarSinConstructor(SoporteLocal::class.java)

// Reserva el objeto sin ejecutar su constructor; sus dependencias no están inicializadas para un uso real.
internal fun <T> instanciarSinConstructor(clase: Class<T>): T {
    // Accede por reflexión a Unsafe, la herramienta que permite construir estos objetos mínimos en la JVM.
    val campo = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }
    val unsafe = campo.get(null)
    @Suppress("UNCHECKED_CAST")
    return unsafe.javaClass.getMethod("allocateInstance", Class::class.java).invoke(unsafe, clase) as T
}
