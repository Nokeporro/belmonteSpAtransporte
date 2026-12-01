package cl.belmontespa.myapplication.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.EstadoSesion
import cl.belmontespa.myapplication.model.Rol
import cl.belmontespa.myapplication.view.components.mensajeRes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Monta la navegación completa y la barra inferior según la sesión y el rol del usuario.
@Composable
fun BelmonteApp(
    estadoSesion: EstadoSesion?,
    onCerrarSesion: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val entrada by navController.currentBackStackEntryAsState()
    val destinoActual = entrada?.destination
    // La barra inferior solo tiene secciones cuando la sesión es normal; su contenido depende del rol.
    val items = (estadoSesion as? EstadoSesion.Autenticada)?.sesion?.rol?.let(::itemsBarra).orEmpty()
    val mostrarBarra = items.any { destinoActual?.esRuta(it.ruta) == true }
    val rol = (estadoSesion as? EstadoSesion.Autenticada)?.sesion?.rol
    var previa by remember { mutableStateOf<EstadoSesion?>(null) }
    var cierreManual by remember { mutableStateOf(false) }
    val cerrar: () -> Unit = { cierreManual = true; onCerrarSesion() }
    val volver: () -> Unit = { navController.popBackStack() }
    val navegar: (PantallaDemo, String) -> Unit = { pantalla, id -> navController.irA(pantalla, id, rol) }
    // Si un viaje ya no es accesible, vuelve a la lista y explica el motivo con un aviso breve.
    val avisos = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val recursos = LocalResources.current
    val sinAcceso: (ErrorApp) -> Unit = { error ->
        navController.volverALaLista(rol)
        alcance.launch { avisos.showSnackbar(recursos.getString(error.mensajeRes())) }
    }

    // Esta tarea se repite si cambia la sesión; espera a que exista una ruta antes de navegar.
    LaunchedEffect(estadoSesion) {
        snapshotFlow { entrada }.first { it != null }
        val anterior = previa
        previa = estadoSesion
        val estado = estadoSesion ?: return@LaunchedEffect
        if (anterior != estado) {
            val destino = destinoPorSesion(anterior, estado, cierreManual)
            cierreManual = false
            val actual = navController.currentBackStackEntry.destino()
            if (!conservarPantalla(anterior, estado, actual)) {
                val grafo = grafoDeSesion(destino, estado)
                val yaEstaAhi = if (grafo != null) navController.currentDestination?.esRuta(grafo) == true else actual == destino
                if (!yaEstaAhi) {
                    // Al cambiar de sesión limpia las pantallas anteriores para que Atrás no vuelva a una cuenta cerrada.
                    navController.navigate(grafo ?: destino.ruta()) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    // Scaffold reparte el espacio entre la barra inferior y el contenido, respetando las zonas seguras del teléfono.
    Scaffold(
        snackbarHost = { SnackbarHost(avisos) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        bottomBar = {
            if (mostrarBarra) BarraInferiorRol(items, destinoActual) { item ->
                navController.navigate(item.ruta) {
                    popUpTo(items.first().ruta)
                    launchSingleTop = true
                }
            }
        },
    ) { padding ->
        val acciones = AccionesNav(estadoSesion, navegar, volver, cerrar, sinAcceso)
        // NavHost muestra una sola ruta del conjunto de pantallas registrado a continuación.
        // El margen ya incluye el teclado: se marca como usado para que imePadding() de un formulario no lo reste otra vez.
        NavHost(
            navController,
            startDestination = PantallaDemo.INICIO.ruta,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            pantallaInicio()
            grafoAcceso(acciones)
            grafoSolicitante(acciones)
            grafoAdministrador(acciones)
            grafoConductor(acciones)
        }
    }
}


// Las pantallas raíz son las secciones principales; las demás pueden llevar el identificador de un registro.
private val pantallasRaiz = setOf(
    PantallaDemo.INICIO, PantallaDemo.LOGIN,
    PantallaDemo.MIS_SOLICITUDES, PantallaDemo.PERFIL_SOLICITANTE,
    PantallaDemo.SOLICITUDES, PantallaDemo.CONDUCTORES, PantallaDemo.VEHICULOS, PantallaDemo.PERFIL_ADMIN,
    PantallaDemo.MIS_VIAJES, PantallaDemo.PERFIL_CONDUCTOR,
)
// Formularios que se retiran del historial al guardar, para no volver a un envío ya completado.
private val formulariosConSalida = setOf(
    PantallaDemo.NUEVA_SOLICITUD, PantallaDemo.AGREGAR_PASAJERO, PantallaDemo.CONFIRMAR_CANCELACION,
    PantallaDemo.CANCELAR_VIAJE, PantallaDemo.ASIGNAR, PantallaDemo.REGISTRAR_CONDUCTOR,
    PantallaDemo.REGISTRAR_VEHICULO, PantallaDemo.REGISTRAR_PAGO, PantallaDemo.CONFIRMAR_ABORDAJE,
)
// Detalles del mismo viaje que pueden reemplazarse al regresar desde un formulario.
private val detallesDeViaje = setOf(
    PantallaDemo.DETALLE_SOLICITUD, PantallaDemo.SOLICITUD_SIN_PASAJEROS,
    PantallaDemo.DETALLE_ADMIN, PantallaDemo.SIN_PASAJEROS_ADMIN,
)
// Destinos considerados resultados de un formulario ya confirmado.
private val detallesTrasGuardar = setOf(
    PantallaDemo.DETALLE_SOLICITUD, PantallaDemo.DETALLE_ADMIN, PantallaDemo.DETALLE_VIAJE,
    PantallaDemo.DETALLE_CONDUCTOR, PantallaDemo.DETALLE_VEHICULO, PantallaDemo.DETALLE_PAGO,
    PantallaDemo.SOLICITUD_CANCELADA, PantallaDemo.ABORDADO,
)

// Convierte la pantalla abierta en un destino con identificador; las pantallas raíz no se tratan como detalles.
internal fun NavBackStackEntry?.destino(): Destino? {
    val pantalla = PantallaDemo.deRuta(this?.destination?.route) ?: return null
    if (pantalla in pantallasRaiz) return null
    return Destino(pantalla, this?.arguments?.getString(PantallaDemo.ARGUMENTO_ID).orEmpty())
}

// Vuelve a la lista del rol y retira del historial el viaje y los formularios abiertos sobre él, para que
// Atrás no regrese a una pantalla que ya no tiene nada que mostrar.
private fun NavHostController.volverALaLista(rol: Rol?) {
    val lista = rol?.let { inicioDe(it).ruta } ?: return
    if (!popBackStack(lista, inclusive = false)) {
        navigate(lista) {
            popUpTo(graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
}

// Elige cómo navegar: volver al inicio del rol, reemplazar una lista o abrir un detalle.
private fun NavHostController.irA(pantalla: PantallaDemo, id: String, rol: Rol?) {
    when (pantalla) {
        PantallaDemo.LOGIN, PantallaDemo.LOGIN_DEMO -> navigate(rutaDeInicio(id, rol)) {
            launchSingleTop = true
            popUpTo(graph.id) { inclusive = true }
        }
        PantallaDemo.SOLICITUDES -> navigate(pantalla.ruta) { launchSingleTop = true }
        PantallaDemo.MIS_SOLICITUDES, PantallaDemo.MIS_VIAJES -> navigate(pantalla.ruta) {
            launchSingleTop = true
            popUpTo(pantalla.ruta) { inclusive = true }
        }
        else -> apilar(Destino(pantalla, id))
    }
}

// Lleva al inicio de un rol autenticado o al acceso con el correo previamente escrito.
private fun rutaDeInicio(correo: String, rol: Rol?): String =
    if (rol != null) Rutas.grafoDe(rol) else Destino(PantallaDemo.LOGIN, correo).ruta()

// Añade un destino al historial y retira formularios ya guardados para que Atrás no repita la edición.
private fun NavHostController.apilar(destino: Destino) {
    val actual = currentBackStackEntry.destino()
    val anterior = previousBackStackEntry.destino()
    if (reemplazaDetalleAnterior(actual, anterior, destino)) {
        popBackStack()
        navigate(destino.ruta()) { currentDestination?.id?.let { popUpTo(it) { inclusive = true } } }
    } else {
        navigate(destino.ruta()) {
            launchSingleTop = actual == destino
            if (actual?.pantalla in formulariosConSalida && destino.pantalla in detallesTrasGuardar) {
                currentDestination?.id?.let { popUpTo(it) { inclusive = true } }
            }
        }
    }
}

// Detecta el regreso de un formulario al mismo viaje para no dejar dos copias del detalle en el historial.
internal fun reemplazaDetalleAnterior(formulario: Destino?, anterior: Destino?, destino: Destino): Boolean =
    formulario?.pantalla in formulariosConSalida && destino.pantalla in detallesDeViaje &&
        anterior != null && anterior.pantalla in detallesDeViaje && anterior.id == destino.id


// Comprueba acceso por rol.
internal fun permitePantalla(pantalla: PantallaDemo, estado: EstadoSesion?): Boolean = when (estado) {
    is EstadoSesion.Autenticada -> (pantalla.rol == null || pantalla.rol == estado.sesion.rol) &&
        !(estado.sesion.rol == Rol.CONDUCTOR && pantalla in listOf(PantallaDemo.CAMBIAR_PASSWORD, PantallaDemo.DETALLE_PAGO))
    EstadoSesion.SinSesion -> pantalla.publica
    null -> false
}

// Distingue el cierre voluntario del vencimiento de sesión y decide la siguiente pantalla.
internal fun destinoPorSesion(anterior: EstadoSesion?, estado: EstadoSesion, cierreManual: Boolean): Destino = when (estado) {
    EstadoSesion.SinSesion -> {
        val teniaSesion = anterior is EstadoSesion.Autenticada
        Destino(if (teniaSesion && !cierreManual) PantallaDemo.SESION_EXPIRADA else PantallaDemo.LOGIN)
    }
    is EstadoSesion.Autenticada -> Destino(inicioDe(estado.sesion.rol))
}

// Define qué lista se abre primero para cada tipo de usuario.
internal fun inicioDe(rol: Rol): PantallaDemo = when (rol) {
    Rol.SOLICITANTE -> PantallaDemo.MIS_SOLICITUDES
    Rol.ADMINISTRADOR -> PantallaDemo.SOLICITUDES
    Rol.CONDUCTOR -> PantallaDemo.MIS_VIAJES
}

// Elige el grupo de rutas de acceso o del rol autenticado.
internal fun grafoDeSesion(destino: Destino, estado: EstadoSesion): String? = when {
    destino.pantalla == PantallaDemo.LOGIN -> Rutas.GRAFO_ACCESO
    estado is EstadoSesion.Autenticada -> Rutas.grafoDe(estado.sesion.rol)
    else -> null
}

// Mantiene la pantalla actual solo si la nueva sesión sigue permitiéndola y no se cambió de cuenta.
internal fun conservarPantalla(anterior: EstadoSesion?, estado: EstadoSesion, actual: Destino?): Boolean {
    val cambioDeCuenta = anterior is EstadoSesion.Autenticada && estado is EstadoSesion.Autenticada &&
        anterior.sesion.correo != estado.sesion.correo
    val entrando = estado is EstadoSesion.Autenticada && anterior == EstadoSesion.SinSesion
    val saliendo = estado == EstadoSesion.SinSesion && anterior is EstadoSesion.Autenticada
    return actual != null && !entrando && !cambioDeCuenta && !saliendo &&
        permitePantalla(actual.pantalla, estado)
}
