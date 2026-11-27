// Crea huellas SHA-256: valores calculados que permiten comparar sin guardar el texto original.
// Las claves con SHA-256 aquí corresponden al acceso local de demostración; el backend usa su propia protección.
package cl.belmontespa.myapplication.util

import java.security.MessageDigest
import java.util.Base64

object Hashes {
    // Convierte la huella de la contraseña demo a texto hexadecimal.
    fun password(password: String): String =
        sha256(password).joinToString("") { "%02x".format(it) }

    // Normaliza el documento y expresa su huella en Base64 seguro para URLs.
    fun documento(documento: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(sha256(normalizarDocumento(documento)))

    // Quita separadores y unifica mayúsculas para que el mismo documento produzca siempre la misma huella.
    fun normalizarDocumento(documento: String): String =
        documento.filterNot { it == '.' || it == '-' || it.isWhitespace() }.uppercase()

    // Convierte el texto a bytes UTF-8 y calcula la huella de longitud fija.
    private fun sha256(texto: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(texto.toByteArray(Charsets.UTF_8))
}
