package cl.belmontespa.myapplication.view.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.ui.theme.BelmonteTheme
import cl.belmontespa.myapplication.ui.theme.EstilosMono
import cl.belmontespa.myapplication.view.components.Aviso
import cl.belmontespa.myapplication.view.components.AvisoFormularioReiniciado
import cl.belmontespa.myapplication.view.components.BotonAncho
import cl.belmontespa.myapplication.view.components.CampoTexto
import cl.belmontespa.myapplication.view.components.SubirAlAvisar
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.TonoAviso
import cl.belmontespa.myapplication.view.components.formularioReiniciado
import cl.belmontespa.myapplication.viewmodel.auth.LoginUiState
import cl.belmontespa.myapplication.viewmodel.auth.LoginViewModel

// Conecta las credenciales y los avisos del acceso con el ViewModel, incluido el correo recibido al registrarse.
@Composable
fun LoginScreen(
    onCrearCuenta: () -> Unit,
    onAbordarViaje: () -> Unit,
    viewModel: LoginViewModel = viewModel(),
    correoInicial: String = "",
    mostrarSesionExpirada: Boolean = false,
    modoDemoForzado: Boolean? = null,
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(correoInicial) {
        if (correoInicial.isNotBlank()) viewModel.cambiarCorreo(correoInicial)
    }
    LoginContenido(
        estado = if (mostrarSesionExpirada && estado.error == null) estado.copy(error = R.string.error_sesion_terminada) else estado,
        modoDemo = modoDemoForzado ?: viewModel.modoDemo,
        onCorreo = viewModel::cambiarCorreo,
        onPassword = viewModel::cambiarPassword,
        onIniciarSesion = viewModel::iniciarSesion,
        onCrearCuenta = onCrearCuenta,
        onAbordarViaje = onAbordarViaje,
        onConfirmarOtraCuenta = viewModel::confirmarOtraCuenta,
        onCancelarOtraCuenta = viewModel::cancelarOtraCuenta,
        correoInicial = correoInicial,
    )
}

// Dibuja el acceso y las acciones públicas; solicita confirmación si se cambia de cuenta con pendientes.
@Composable
fun LoginContenido(
    estado: LoginUiState,
    modoDemo: Boolean,
    onCorreo: (String) -> Unit,
    onPassword: (String) -> Unit,
    onIniciarSesion: () -> Unit,
    onCrearCuenta: () -> Unit,
    onAbordarViaje: () -> Unit,
    onConfirmarOtraCuenta: () -> Unit = {},
    onCancelarOtraCuenta: () -> Unit = {},
    correoInicial: String = "",
) {
    var verAyudaPassword by remember { mutableStateOf(false) }
    // El correo que llega propuesto desde otra pantalla no cuenta como escrito.
    val reiniciado = formularioReiniciado(
        estado.password.isNotEmpty() || (estado.correo.isNotBlank() && estado.correo != correoInicial),
    )
    val desplazamiento = rememberScrollState()
    SubirAlAvisar(desplazamiento, reiniciado.takeIf { it })
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(desplazamiento)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.marca),
                style = EstilosMono.marca,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.marca_lema),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (modoDemo) {
            Aviso(stringResource(R.string.aviso_modo_demo), TonoAviso.INFORMACION)
        }
        if (reiniciado) AvisoFormularioReiniciado()
        CampoTexto(
            valor = estado.correo,
            onCambio = onCorreo,
            etiqueta = stringResource(R.string.login_correo),
            tipoTeclado = KeyboardType.Email,
            habilitado = !estado.enviando,
        )
        CampoTexto(
            valor = estado.password,
            onCambio = onPassword,
            etiqueta = stringResource(R.string.login_password),
            tipoTeclado = KeyboardType.Password,
            habilitado = !estado.enviando,
        )
        if (estado.error != null) {
            Text(
                stringResource(estado.error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        BotonAncho(
            texto = stringResource(R.string.login_iniciar_sesion),
            onClick = onIniciarSesion,
            habilitado = !estado.enviando,
        )
        BotonAncho(
            texto = stringResource(R.string.login_crear_cuenta),
            onClick = onCrearCuenta,
            tipo = TipoBoton.SECUNDARIO,
        )
        TextButton(onClick = { verAyudaPassword = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.login_recuperar_password))
        }
        if (verAyudaPassword) {
            Aviso(stringResource(R.string.aviso_pedir_password_admin), TonoAviso.INFORMACION)
        }
        OutlinedButton(onClick = onAbordarViaje, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(
                painterResource(R.drawable.ic_qr),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Text(stringResource(R.string.login_abordar_viaje), modifier = Modifier.padding(start = 8.dp))
        }
        Text(
            stringResource(R.string.login_nota_conductores),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (estado.confirmandoOtraCuenta) {
        AlertDialog(
            onDismissRequest = onCancelarOtraCuenta,
            text = { Text(stringResource(R.string.aviso_pendientes_otra_cuenta)) },
            confirmButton = { TextButton(onClick = onConfirmarOtraCuenta) { Text(stringResource(R.string.accion_continuar)) } },
            dismissButton = { TextButton(onClick = onCancelarOtraCuenta) { Text(stringResource(R.string.accion_cancelar)) } },
        )
    }
}

// Vista de ejemplo para Android Studio: usa datos fijos y acciones vacías, sin iniciar sesión realmente.
@Preview(showBackground = true)
@Composable
private fun LoginDemoPreview() {
    BelmonteTheme {
        LoginContenido(
            estado = LoginUiState(correo = "crios@andesconsult.cl", error = R.string.error_credenciales),
            modoDemo = true,
            onCorreo = {},
            onPassword = {},
            onIniciarSesion = {},
            onCrearCuenta = {},
            onAbordarViaje = {},
        )
    }
}
