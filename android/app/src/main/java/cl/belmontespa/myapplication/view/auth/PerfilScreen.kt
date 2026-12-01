package cl.belmontespa.myapplication.view.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.R
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.navigation.PantallaDemo
import cl.belmontespa.myapplication.util.Formatos
import cl.belmontespa.myapplication.view.components.Accion
import cl.belmontespa.myapplication.view.components.ContenedorPantalla
import cl.belmontespa.myapplication.view.components.Dato
import cl.belmontespa.myapplication.view.components.TipoBoton
import cl.belmontespa.myapplication.view.components.texto
import cl.belmontespa.myapplication.viewmodel.auth.PerfilViewModel

// Muestra los datos del perfil y las acciones disponibles para su rol, incluido el cierre con cambios pendientes.
@Composable
fun PerfilScreen(
    pantalla: PantallaDemo,
    onNavegar: (PantallaDemo, String) -> Unit,
    onVolver: (() -> Unit)?,
    onCerrarSesion: () -> Unit,
    viewModel: PerfilViewModel = viewModel(),
) {
    // Observa el estado mientras la pantalla está activa; Compose vuelve a dibujar lo que cambió.
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Carga al entrar o cambiar de registro, sin repetir la consulta por cada redibujado.
    LaunchedEffect(Unit) { viewModel.cargar() }
    // Atiende el resultado como una acción de navegación, fuera del dibujo de los componentes.
    LaunchedEffect(estado.cerrar) {
        if (estado.cerrar) {
            viewModel.consumirCierre()
            onCerrarSesion()
        }
    }
    ContenedorPantalla(
        titulo = stringResource(pantalla.titulo),
        cargando = estado.cargando,
        modificado = false,
        onVolver = onVolver,
        error = estado.error,
        onReintentar = { viewModel.cargar(forzar = true) },
    ) {
        estado.cuenta?.let { cuenta ->
            Dato(R.string.campo_nombre, cuenta.nombre)
            Dato(R.string.campo_correo, cuenta.correo)
            Dato(R.string.campo_telefono, cuenta.telefono?.let(Formatos::telefono))
            Dato(R.string.campo_empresa, cuenta.razonSocial)
            Dato(R.string.campo_rut_empresa, cuenta.rutEmpresa?.let(Formatos::rut))
            Dato(R.string.campo_registrado, Formatos.fechaHoraDetalle(cuenta.fechaRegistro))
            if (cuenta.rol != Rol.CONDUCTOR) {
                Accion(R.string.accion_cambiar_password, { onNavegar(PantallaDemo.CAMBIAR_PASSWORD, "") }, TipoBoton.SECUNDARIO)
            }
            if (cuenta.rol == Rol.SOLICITANTE) {
                Accion(R.string.login_abordar_viaje, { onNavegar(PantallaDemo.ABORDAR, "") }, TipoBoton.SECUNDARIO)
            }
            // El perfil reúne aquí las herramientas exclusivas de administración de cuentas.
            if (cuenta.rol == Rol.ADMINISTRADOR) {
                Accion(R.string.t06_registrar_admin, { onNavegar(PantallaDemo.REGISTRAR_ADMIN, "") }, TipoBoton.SECUNDARIO)
                Accion(R.string.accion_restablecer_password, { onNavegar(PantallaDemo.RESTABLECER, "") }, TipoBoton.SECUNDARIO)
                Accion(R.string.t06_cuentas_pendientes, { onNavegar(PantallaDemo.CUENTAS_PENDIENTES, "") }, TipoBoton.SECUNDARIO)
            }
            if (BuildConfig.MODO_LOCAL) {
                Accion(R.string.accion_ver_escenarios, { onNavegar(PantallaDemo.NOTIFICACION, "") }, TipoBoton.SECUNDARIO)
            }
        }
        Accion(R.string.accion_cerrar_sesion, viewModel::pedirCerrarSesion, TipoBoton.SECUNDARIO)
    }
    // Ofrece sincronizar, continuar sin enviar o cancelar el cierre cuando hay cambios pendientes.
    if (estado.confirmandoCierre) {
        AlertDialog(
            onDismissRequest = viewModel::cancelarCierre,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.aviso_cierre_con_pendientes))
                    estado.errorSincronizacion?.let { Text(it.texto(), color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = viewModel::descartarYCerrar, enabled = !estado.sincronizando) {
                        Text(stringResource(R.string.accion_descartar))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::sincronizarYCerrar, enabled = !estado.sincronizando) {
                    Text(stringResource(R.string.accion_sincronizar))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelarCierre, enabled = !estado.sincronizando) {
                    Text(stringResource(R.string.accion_cancelar))
                }
            },
        )
    }
}
