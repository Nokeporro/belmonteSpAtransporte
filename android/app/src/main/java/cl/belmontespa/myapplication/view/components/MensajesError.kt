package cl.belmontespa.myapplication.view.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.MotivoSinPermiso


// Usa el mensaje específico de un conflicto o el texto traducido del tipo de error.
@Composable
fun ErrorApp.texto(): String = when (this) {
    is ErrorApp.Conflicto -> mensaje
    else -> stringResource(mensajeRes())
}

// Convierte los errores de la app en textos visibles, incluidos los motivos de acceso denegado.
@StringRes
fun ErrorApp.mensajeRes(): Int = when (this) {
    ErrorApp.SinConexion -> R.string.error_sin_conexion
    ErrorApp.SesionExpirada -> R.string.error_sesion_terminada
    is ErrorApp.SinPermiso -> when (motivo) {
        MotivoSinPermiso.CUENTA_PENDIENTE -> R.string.error_cuenta_pendiente
        MotivoSinPermiso.CUENTA_RECHAZADA -> R.string.error_cuenta_rechazada
        MotivoSinPermiso.GENERAL -> R.string.error_sin_permiso
    }
    ErrorApp.NoEncontrado -> R.string.error_no_encontrado
    is ErrorApp.Validacion -> R.string.error_revisa_datos
    is ErrorApp.Conflicto, ErrorApp.Inesperado -> R.string.error_inesperado
    ErrorApp.SolicitudSinConfirmar -> R.string.error_solicitud_sin_respuesta
    ErrorApp.TiempoAgotado -> R.string.error_tiempo_agotado
    ErrorApp.RegistroSinConfirmar -> R.string.error_registro_sin_respuesta
    ErrorApp.CatalogosNoDisponibles -> R.string.error_catalogos
    ErrorApp.DatosLocales -> R.string.error_datos_locales
    ErrorApp.SinDatosGuardados -> R.string.error_sin_datos_guardados
}

// Para las pantallas que guardan viajes, cuando no tienen nada que mostrar: sin conexión, el aviso explica
// además que faltan los datos. Un tiempo agotado no cambia, porque el servidor puede estar al alcance.
fun ErrorApp.sinNadaGuardado(): ErrorApp = if (this == ErrorApp.SinConexion) ErrorApp.SinDatosGuardados else this
