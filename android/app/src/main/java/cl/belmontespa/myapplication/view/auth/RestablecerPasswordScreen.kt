package cl.belmontespa.myapplication.view.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.view.components.Accion
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.CampoFormulario
import cl.belmontespa.myapplication.view.components.ContenedorPantalla
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.viewmodel.auth.RestablecerPasswordViewModel

// Permite al administrador definir la contraseña nueva de otra cuenta; la app no la genera ni la envía.
@Composable
fun RestablecerPasswordScreen(
    onVolver: () -> Unit,
    viewModel: RestablecerPasswordViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ContenedorPantalla(
        titulo = stringResource(PantallaDemo.RESTABLECER.titulo),
        cargando = false,
        modificado = estado.modificado,
        onVolver = onVolver,
        error = estado.error,
        aviso = estado.aviso,
        // El aviso pide enviar la clave por correo: no puede quedar fuera de la vista.
        subirAlAvisar = true,
    ) {
        val e = estado.error
        val enviando = estado.enviando
        Aviso(stringResource(R.string.restablecer_explicacion), TonoAviso.INFORMACION)
        CampoFormulario(estado.correo, viewModel::escribirCorreo, R.string.campo_correo_cuenta, "correo", e, enviando, KeyboardType.Email)
        CampoFormulario(estado.password, viewModel::escribirPassword, R.string.campo_password_nueva, "password", e, enviando, KeyboardType.Password)
        CampoFormulario(estado.confirmacion, viewModel::escribirConfirmacion, R.string.campo_confirmacion, "confirmacion", e, enviando, KeyboardType.Password)
        Accion(R.string.accion_restablecer_password, viewModel::restablecer, enviando = enviando)
    }
}
