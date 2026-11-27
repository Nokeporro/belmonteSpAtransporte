package cl.belmontespa.myapplication.viewmodel.abordaje

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import cl.belmontespa.myapplication.model.CodigoAbordaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// Avisos esperados de la lectura: código de otro formato o lector no disponible.
enum class AvisoAbordar {
    QR_AJENO,

    LECTOR_NO_DISPONIBLE,
}

// Datos que la pantalla observa: valores del formulario, carga, resultado y avisos.
data class AbordarUiState(
    val aviso: AvisoAbordar? = null,
    val ingresando: Boolean = false,
    val patente: String = "",
    val codigo: String = "",
    val ingresoInvalido: Boolean = false,
    val listo: CodigoAbordaje? = null,
) {
    val puedeContinuar: Boolean get() = patente.isNotBlank() && codigo.isNotBlank()
}

/** Interpreta el QR de la puerta o la patente y el código escritos a mano antes de pedir el documento.
 * El ViewModel conserva estos datos cuando se redibuja la pantalla; la vista solo muestra el estado y envía acciones.
 */
class AbordarViewModel @JvmOverloads constructor(
    application: Application,
) : AndroidViewModel(application) {

    // Solo esta clase cambia _estado; la pantalla recibe una versión de solo lectura y se actualiza al cambiar.
    private val _estado = MutableStateFlow(AbordarUiState())
    val estado: StateFlow<AbordarUiState> = _estado.asStateFlow()

    // Limpia el aviso anterior al comenzar otro intento de lectura.
    fun alEscanear() {
        _estado.update { it.copy(aviso = null) }
    }

    // Acepta únicamente un QR con el formato de Belmonte y prepara los datos para el siguiente paso.
    fun alLeer(contenido: String?) {
        if (contenido == null) return
        val codigo = CodigoAbordaje.desdeQr(contenido)
        _estado.update { if (codigo != null) it.copy(aviso = null, listo = codigo) else it.copy(aviso = AvisoAbordar.QR_AJENO) }
    }

    // Deja un aviso para que la pantalla ofrezca el ingreso manual.
    fun lectorNoDisponible() {
        _estado.update { it.copy(aviso = AvisoAbordar.LECTOR_NO_DISPONIBLE) }
    }

    // Abre el formulario alternativo para escribir patente y código.
    fun abrirIngreso() {
        _estado.update { it.copy(ingresando = true, ingresoInvalido = false) }
    }

    // Cierra el ingreso manual sin avanzar al registro.
    fun cerrarIngreso() {
        _estado.update { it.copy(ingresando = false, ingresoInvalido = false) }
    }

    // Guarda lo escrito en el formulario y quita el aviso anterior para permitir corregirlo.
    fun escribirPatente(texto: String) {
        _estado.update { it.copy(patente = texto, ingresoInvalido = false) }
    }

    // Guarda lo escrito en el formulario y quita el aviso anterior para permitir corregirlo.
    fun escribirCodigo(texto: String) {
        _estado.update { it.copy(codigo = texto, ingresoInvalido = false) }
    }

    // Valida y normaliza la entrada manual; solo avanza si ambos datos forman un código válido.
    fun continuarIngreso() {
        val actual = _estado.value
        if (!actual.puedeContinuar) return
        val codigo = CodigoAbordaje.manual(actual.patente, actual.codigo)
        _estado.update {
            if (codigo != null) it.copy(ingresando = false, ingresoInvalido = false, aviso = null, listo = codigo)
            else it.copy(ingresoInvalido = true)
        }
    }

    // Borra la señal de avance después de navegar para no repetir la misma navegación.
    fun consumirListo() {
        _estado.update { it.copy(listo = null) }
    }
}
