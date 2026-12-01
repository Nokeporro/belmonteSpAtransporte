// Ayudas para que los avisos de un formulario se vean: cuándo subir hasta ellos y cuándo advertir
// que Android reinició la pantalla.
package cl.belmontespa.myapplication.view.components

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import cl.belmontespa.myapplication.R

// Los errores y avisos van arriba y casi siempre se envía desde abajo: al aparecer uno se sube hasta él.
// Antes se suelta el foco, porque un campo enfocado devuelve la vista hacia sí y deja abierto el teclado.
@Composable
fun SubirAlAvisar(desplazamiento: ScrollState, vararg avisos: Any?) {
    val foco = LocalFocusManager.current
    LaunchedEffect(*avisos) {
        if (avisos.any { it != null }) {
            foco.clearFocus()
            desplazamiento.animateScrollTo(0)
        }
    }
}

// Android puede cerrar la app que está en segundo plano. Al volver reconstruye la pantalla, pero el
// ViewModel llega vacío y lo escrito se perdió. Devuelve verdadero en ese caso, hasta que se vuelva a
// escribir. Al girar el teléfono el ViewModel sobrevive y no se avisa.
@Composable
fun formularioReiniciado(modificado: Boolean): Boolean {
    // Ambos valores se guardan con la pantalla y por eso sobreviven al cierre del proceso.
    var habiaCambios by rememberSaveable { mutableStateOf(false) }
    var reiniciado by rememberSaveable { mutableStateOf(false) }
    // Se calcula una sola vez, antes de que habiaCambios pase a reflejar lo que trae el ViewModel.
    val perdidos = remember { habiaCambios && !modificado }
    LaunchedEffect(Unit) { if (perdidos) reiniciado = true }
    LaunchedEffect(modificado) {
        habiaCambios = modificado
        if (modificado) reiniciado = false
    }
    return reiniciado
}

// El aviso que corresponde mostrar cuando formularioReiniciado devuelve verdadero.
@Composable
fun AvisoFormularioReiniciado() {
    Aviso(
        stringResource(R.string.aviso_formulario_reiniciado), TonoAviso.AVISO,
        modifier = Modifier.testTag("pantalla_reinicio"),
    )
}
