package cl.belmontespa.myapplication.view.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.view.components.Accion
import cl.belmontespa.myapplication.view.components.CampoFormulario
import cl.belmontespa.myapplication.view.components.ContenedorPantalla
import cl.belmontespa.myapplication.viewmodel.auth.CambiarPasswordViewModel

// Conecta el formulario de cambio de la contraseña propia con su ViewModel.
@Composable
fun CambiarPasswordScreen(
    onVolver: () -> Unit,
    viewModel: CambiarPasswordViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Carga al entrar o cambiar de registro, sin repetir la consulta por cada redibujado.
    LaunchedEffect(Unit) { viewModel.cargar() }
    ContenedorPantalla(
        titulo = stringResource(PantallaDemo.CAMBIAR_PASSWORD.titulo),
        cargando = estado.cargando,
        modificado = estado.modificado,
        onVolver = onVolver,
        error = estado.error,
        aviso = estado.aviso,
        onReintentar = viewModel::reintentar,
    ) {
        val e = estado.error
        val enviando = estado.enviando
        CampoFormulario(estado.passwordActual, viewModel::escribirActual, R.string.campo_password_actual, "passwordActual", e, enviando, KeyboardType.Password)
        CampoFormulario(estado.passwordNueva, viewModel::escribirNueva, R.string.campo_password_nueva, "passwordNueva", e, enviando, KeyboardType.Password)
        CampoFormulario(estado.confirmacion, viewModel::escribirConfirmacion, R.string.campo_confirmacion, "confirmacion", e, enviando, KeyboardType.Password)
        Accion(R.string.accion_guardar, viewModel::guardar, enviando = enviando)
    }
}
