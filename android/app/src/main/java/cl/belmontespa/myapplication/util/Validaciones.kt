// Normaliza lo escrito y reúne errores por campo antes de enviar o guardar un formulario.
// Normalizar limpia el formato; validar comprueba si el contenido cumple las reglas.
package cl.belmontespa.myapplication.util

import cl.belmontespa.myapplication.model.NuevaCuenta
import cl.belmontespa.myapplication.model.NuevaSolicitud
import cl.belmontespa.myapplication.model.NuevoMovil
import cl.belmontespa.myapplication.model.NuevoPasajero
import cl.belmontespa.myapplication.model.RegistroSolicitante
import cl.belmontespa.myapplication.model.TipoDocumento
import java.text.Normalizer
import java.time.LocalDateTime
import java.util.Locale

object Validaciones {
    // Comparte las mismas reglas básicas de nombre, correo, teléfono y contraseña de una cuenta conductora.
    fun administrador(cuenta: NuevaCuenta): Map<String, String> = conductor(cuenta)
    // Quita espacios en los extremos y pasa a minúsculas para comparar la misma identidad.
    fun correo(valor: String) = valor.trim().lowercase(Locale.ROOT)
    // Quita separadores y agrega +56 si se escribieron solo los nueve dígitos nacionales.
    fun telefono(valor: String?): String? = valor?.filterNot { it.isWhitespace() || it in "()-" }
        ?.takeIf { it.isNotBlank() }?.let { if (it.length == 9) "+56$it" else it }
    // Unifica el formato para validar o comparar documentos escritos de distintas maneras.
    fun documento(valor: String) = valor.replace(Regex("[.\\-\\s]"), "").uppercase(Locale.ROOT)
    // Añade el guion antes del dígito verificador, después de quitar separadores.
    fun rut(valor: String): String = documento(valor).let { if (it.length < 2) it else it.dropLast(1) + "-" + it.last() }
    // Quita espacios, usa mayúsculas y convierte el campo vacío en ausencia de vuelo.
    fun vuelo(valor: String?) = valor?.filterNot(Char::isWhitespace)?.uppercase(Locale.ROOT)?.takeIf(String::isNotBlank)
    // Acepta espacios y guiones de escritura, pero devuelve solo letras y números en mayúsculas.
    fun patente(valor: String) = valor.replace(Regex("[\\s-]"), "").uppercase(Locale.ROOT)
    // Elimina tildes, diferencias de mayúsculas y prefijos de región para comparar catálogos.
    fun nombreCatalogo(valor: String) = Normalizer.normalize(valor, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "").lowercase(Locale.ROOT).trim()
        .replace(Regex("^region(?: de la| del| de)?\\s+"), "").replace(Regex("\\s+"), " ")

    // Comprueba longitud y caracteres y después calcula el dígito verificador con módulo 11.
    fun rutValido(valor: String): Boolean {
        val dni = documento(valor)
        if (!dni.matches(Regex("[0-9]{7,8}[0-9K]"))) return false
        // Multiplica los dígitos desde la derecha por los factores 2 a 7 repetidos.
        val suma = dni.dropLast(1).reversed().mapIndexed { i, c -> c.digitToInt() * (2 + i % 6) }.sum()
        val dv = when (val resto = 11 - suma % 11) { 11 -> '0'; 10 -> 'K'; else -> ('0'.code + resto).toChar() }
        return dni.last() == dv
    }
    // Mensaje común de los formularios que piden una contraseña nueva.
    private const val REGLA_PASSWORD = "Usa entre 8 y 72 caracteres, con una letra y un dígito (máximo 72 bytes)."
    // Exige letra y número y respeta también el límite en bytes, que cambia con algunos caracteres.
    fun passwordValida(valor: String) = valor.length in 8..72 && valor.toByteArray(Charsets.UTF_8).size <= 72 &&
        valor.any(Char::isLetter) && valor.any(Char::isDigit)
    // Del correo solo comprueba el formato y el largo; que la cuenta exista lo revisa el repositorio.
    // La clave usa el campo «password», igual que los errores del servidor.
    fun restablecerPassword(correo: String, nueva: String, confirmacion: String): Map<String, String> = buildMap {
        val direccion = correo(correo)
        if (direccion.length > 150 || !direccion.matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) {
            put("correo", "Ingresa un correo válido.")
        }
        if (!passwordValida(nueva)) put("password", REGLA_PASSWORD)
        if (nueva != confirmacion) put("confirmacion", "Las contraseñas no coinciden.")
    }
    // Asocia cada problema a su campo, incluida la confirmación de la nueva clave.
    fun cambioPassword(actual: String, nueva: String, confirmacion: String): Map<String, String> = buildMap {
        if (actual.isEmpty()) put("passwordActual", "Ingresa tu contraseña actual.")
        if (!passwordValida(nueva)) put("passwordNueva", REGLA_PASSWORD)
        if (nueva != confirmacion) put("confirmacion", "Las contraseñas no coinciden.")
    }
    // Usa el dígito verificador para RUT y un formato alfanumérico para pasaporte.
    fun documentoValido(tipo: TipoDocumento, valor: String) = when (tipo) {
        TipoDocumento.RUT -> rutValido(valor)
        TipoDocumento.PASAPORTE -> documento(valor).matches(Regex("[A-Z0-9]{5,20}"))
    }
    // Devuelve un texto de error o null cuando el motivo tiene un largo permitido.
    fun motivo(valor: String): String? = when {
        valor.isBlank() -> "Es obligatorio."
        valor.trim().length !in 5..200 -> "Debe tener entre 5 y 200 caracteres."
        else -> null
    }
    // Comprueba un monto entero entre cero y el total del pago; también atiende la entrada de texto del formulario.
    fun reembolso(texto: String, total: Int): String? {
        if (texto.isBlank()) return "Es obligatorio."
        val monto = texto.trim().toIntOrNull() ?: return "Ingresa un monto entero."
        return reembolso(monto, total)
    }
    // Comprueba un monto entero entre cero y el total del pago; también atiende la entrada de texto del formulario.
    fun reembolso(monto: Int?, total: Int): String? = when {
        monto == null -> "Es obligatorio."
        monto !in 0..total -> "Debe estar entre ${Formatos.monto(0)} y ${Formatos.monto(total)}."
        else -> null
    }
    // Revisa nombre y documento antes de registrar a la persona.
    fun pasajero(p: NuevoPasajero): Map<String, String> = buildMap {
        if (p.nombre.trim().length !in 2..120) put("nombre", "Debe tener entre 2 y 120 caracteres.")
        if (!documentoValido(p.tipoDocumento, p.dni)) put("dni", "Ingresa un documento válido.")
    }
    // Comprueba patente chilena, capacidad y serial GPS opcional.
    fun movil(m: NuevoMovil): Map<String, String> = buildMap {
        if (!patente(m.patente).matches(Regex("[A-Z]{2}[0-9]{4}|[A-Z]{4}[0-9]{2}"))) put("patente", "Ingresa una patente válida: AA1234 o BBBB12.")
        if (m.capacidad !in 1..20) put("capacidad", "La capacidad debe estar entre 1 y 20 pasajeros.")
        if (m.gpsSerial != null && m.gpsSerial !in 1L..Int.MAX_VALUE.toLong()) put("gps", "Ingresa un serial GPS entre 1 y 2147483647, o déjalo vacío.")
    }
    // Al editar puede omitirse la contraseña; al crear sí debe cumplir sus reglas.
    fun conductor(c: NuevaCuenta, passwordRequerida: Boolean = true): Map<String, String> = buildMap {
        if (c.nombre.trim().length !in 2..120) put("nombre", "Debe tener entre 2 y 120 caracteres.")
        if (!correo(c.correo).matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) || correo(c.correo).length > 150) put("correo", "Ingresa un correo válido.")
        if (telefono(c.telefono)?.matches(Regex("\\+56[0-9]{9}")) == false) put("telefono", "Ingresa un teléfono chileno válido.")
        if ((passwordRequerida || c.password.isNotEmpty()) && !passwordValida(c.password)) put("password", REGLA_PASSWORD)
    }
    // Valida los datos personales y los de la empresa solicitante.
    fun registro(r: RegistroSolicitante): Map<String, String> = buildMap {
        if (r.nombre.trim().length !in 2..120) put("nombre", "Debe tener entre 2 y 120 caracteres.")
        if (!correo(r.correo).matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) || correo(r.correo).length > 150) put("correo", "Ingresa un correo válido.")
        if (telefono(r.telefono)?.matches(Regex("\\+56[0-9]{9}")) == false) put("telefono", "Ingresa un teléfono chileno válido.")
        if (!passwordValida(r.password)) put("password", REGLA_PASSWORD)
        if (r.razonSocial.trim().length !in 2..50) put("razonSocial", "Debe tener entre 2 y 50 caracteres.")
        if (!rutValido(r.rutEmpresa)) put("rutEmpresa", "Ingresa un RUT válido.")
    }
    // Revisa fecha de 2 horas a 90 días, personas, lugares distintos y vuelo opcional.
    fun solicitud(s: NuevaSolicitud, ahora: LocalDateTime): Map<String, String> = buildMap {
        val agenda = s.fhAgenda.withSecond(0).withNano(0)
        if (agenda.isBefore(ahora.plusHours(2)) || agenda.isAfter(ahora.plusDays(90))) put("fhAgenda", "Debe estar entre 2 horas y 90 días desde ahora.")
        if (s.pasajeros.isEmpty()) put("pasajeros", "Agrega al menos un pasajero.")
        // Las claves incluyen el índice del pasajero para ubicar el error en la fila correcta del formulario.
        s.pasajeros.forEachIndexed { i, p -> pasajero(p).forEach { (k, v) -> put("pasajeros.$i.$k", v) } }
        if (s.pasajeros.map { documento(it.dni) }.distinct().size != s.pasajeros.size) put("pasajeros", "Hay pasajeros repetidos.")
        if (s.origen.latitud == s.destino.latitud && s.origen.longitud == s.destino.longitud) put("destino", "Debe ser distinto del origen.")
        listOf("origen" to s.origen, "destino" to s.destino).forEach { (campo, u) ->
            if (u.direccion.trim().length !in 1..200) put("$campo.direccion", "Ingresa una dirección válida.")
            if (!u.latitud.isFinite() || u.latitud !in -90.0..90.0 || !u.longitud.isFinite() || u.longitud !in -180.0..180.0) put(campo, "Selecciona una ubicación válida.")
            if (u.comuna.isBlank()) put("$campo.comuna", "Selecciona una comuna del catálogo.")
        }
        if (vuelo(s.numeroVuelo)?.matches(Regex("[A-Z0-9]{2}[0-9]{1,4}[A-Z]?")) == false) put("numeroVuelo", "Ingresa un número de vuelo válido.")
    }
}
