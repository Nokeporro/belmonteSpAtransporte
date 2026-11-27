/*
 * Facilita consultar los datos locales desde las pruebas y comparar el resultado de las operaciones.
 * Se ejecuta en un teléfono o emulador: puede usar Android, Room y la interfaz real.
 */
package cl.belmontespa.myapplication.repository

import cl.belmontespa.myapplication.model.UsuarioEntity
import cl.belmontespa.myapplication.model.ViajeEntity

// Lee la cuenta preparada; si falta, detiene la prueba con una explicación del dato que no apareció.
suspend fun SoporteLocal.usuario(correo: String): UsuarioEntity = checkNotNull(buscarUsuario(correo)) { "No existe $correo" }

// Lee el viaje preparado; evita que una ausencia de datos se confunda con el fallo de la regla evaluada.
suspend fun SoporteLocal.viaje(folio: String): ViajeEntity = checkNotNull(buscarViaje(folio)) { "No existe $folio" }
