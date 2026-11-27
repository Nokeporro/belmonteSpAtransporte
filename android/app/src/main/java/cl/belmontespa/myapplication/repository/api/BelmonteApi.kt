// Contrato de todas las rutas HTTP que utiliza Android.
// GET consulta, POST crea o ejecuta una acción y PUT actualiza; Retrofit construye cada petición.
// Body envía JSON, Path sustituye una parte de la dirección y Query agrega un filtro opcional.
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.repository.dto.AbordajeRequest
import cl.belmontespa.myapplication.repository.dto.AbordajeResponse
import cl.belmontespa.myapplication.repository.dto.ActivoRequest
import cl.belmontespa.myapplication.repository.dto.AdministradorRequest
import cl.belmontespa.myapplication.repository.dto.AsignarRequest
import cl.belmontespa.myapplication.repository.dto.CancelarRequest
import cl.belmontespa.myapplication.repository.dto.CatalogosResponse
import cl.belmontespa.myapplication.repository.dto.ConductorRequest
import cl.belmontespa.myapplication.repository.dto.ConductorResponse
import cl.belmontespa.myapplication.repository.dto.EstadoViajeRequest
import cl.belmontespa.myapplication.repository.dto.HabilitacionRequest
import cl.belmontespa.myapplication.repository.dto.HabilitacionResponse
import cl.belmontespa.myapplication.repository.dto.LoginRequest
import cl.belmontespa.myapplication.repository.dto.LoginResponse
import cl.belmontespa.myapplication.repository.dto.MovilRequest
import cl.belmontespa.myapplication.repository.dto.MovilResponse
import cl.belmontespa.myapplication.repository.dto.PagoEstadoRequest
import cl.belmontespa.myapplication.repository.dto.PagoRequest
import cl.belmontespa.myapplication.repository.dto.PagoResponse
import cl.belmontespa.myapplication.repository.dto.PasajeroRequest
import cl.belmontespa.myapplication.repository.dto.PasajeroResponse
import cl.belmontespa.myapplication.repository.dto.PasajeroViajeRequest
import cl.belmontespa.myapplication.repository.dto.PasajeroViajeResponse
import cl.belmontespa.myapplication.repository.dto.PasswordTemporalResponse
import cl.belmontespa.myapplication.repository.dto.RechazarRequest
import cl.belmontespa.myapplication.repository.dto.RecuperarPasswordRequest
import cl.belmontespa.myapplication.repository.dto.SolicitanteRequest
import cl.belmontespa.myapplication.repository.dto.SolicitanteResponse
import cl.belmontespa.myapplication.repository.dto.TokenFcmRequest
import cl.belmontespa.myapplication.repository.dto.UsuarioRequest
import cl.belmontespa.myapplication.repository.dto.UsuarioResponse
import cl.belmontespa.myapplication.repository.dto.ViajeRequest
import cl.belmontespa.myapplication.repository.dto.ViajeResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface BelmonteApi {

    @POST("auth/login")
    // Obtiene una sesión con los permisos de la cuenta indicada.
    suspend fun login(@Body pedido: LoginRequest): LoginResponse

    @POST("auth/logout")
    // Retira del servidor la asociación del token de avisos de la sesión que sale.
    suspend fun logout()

    @POST("auth/token-fcm")
    // Actualiza el destino de las notificaciones para la cuenta autenticada.
    suspend fun tokenFcm(@Body pedido: TokenFcmRequest)

    @POST("auth/recuperar-password")
    // Pide una clave temporal; el servidor exige permisos de administrador.
    suspend fun recuperarPassword(@Body pedido: RecuperarPasswordRequest): PasswordTemporalResponse

    @GET("catalogos")
    // Consulta las opciones válidas que se muestran en los formularios.
    suspend fun catalogos(): CatalogosResponse

    @GET("usuarios/{correo}")
    // Obtiene el perfil identificado por correo.
    suspend fun usuario(@Path("correo") correo: String): UsuarioResponse

    @PUT("usuarios/{correo}")
    // Actualiza el perfil o cambia la contraseña según los campos enviados.
    suspend fun actualizarUsuario(@Path("correo") correo: String, @Body pedido: UsuarioRequest): UsuarioResponse

    @POST("solicitantes")
    // Crea una cuenta solicitante sin necesitar una sesión previa.
    suspend fun registrarSolicitante(@Body pedido: SolicitanteRequest): SolicitanteResponse

    @GET("solicitantes")
    // Filtra las cuentas por estado de aprobación cuando se proporciona ese dato.
    suspend fun solicitantes(@Query("estado") estado: String?): List<SolicitanteResponse>

    @GET("solicitantes/{correo}")
    // Consulta la información de empresa de un solicitante.
    suspend fun solicitante(@Path("correo") correo: String): SolicitanteResponse

    @POST("solicitantes/{correo}/aprobar")
    // Habilita el acceso de una cuenta que esperaba revisión.
    suspend fun aprobarSolicitante(@Path("correo") correo: String): SolicitanteResponse

    @POST("solicitantes/{correo}/rechazar")
    // Rechaza una cuenta solicitante pendiente.
    suspend fun rechazarSolicitante(@Path("correo") correo: String): SolicitanteResponse

    @POST("administradores")
    // Crea otro administrador con contraseña inicial temporal.
    suspend fun registrarAdministrador(@Body pedido: AdministradorRequest): UsuarioResponse

    @GET("conductores")
    // Consulta los conductores y su situación actual en la agenda.
    suspend fun conductores(): List<ConductorResponse>

    @GET("conductores/{correo}")
    // Consulta el detalle de un conductor por correo.
    suspend fun conductor(@Path("correo") correo: String): ConductorResponse

    @POST("conductores")
    // Crea las credenciales de un conductor.
    suspend fun registrarConductor(@Body pedido: ConductorRequest): ConductorResponse

    @PUT("conductores/{correo}")
    // Modifica datos del conductor y, si se envía, su contraseña.
    suspend fun actualizarConductor(@Path("correo") correo: String, @Body pedido: ConductorRequest): ConductorResponse

    @POST("conductores/{correo}/activo")
    // Activa o desactiva al conductor sin eliminar su historial.
    suspend fun cambiarActivoConductor(@Path("correo") correo: String, @Body pedido: ActivoRequest): ConductorResponse

    @GET("moviles")
    // Lista los vehículos registrados.
    suspend fun moviles(): List<MovilResponse>

    @GET("moviles/{patente}")
    // Consulta el vehículo identificado por patente.
    suspend fun movil(@Path("patente") patente: String): MovilResponse

    @POST("moviles")
    // Registra un vehículo y recibe su código de abordaje.
    suspend fun registrarMovil(@Body pedido: MovilRequest): MovilResponse

    @POST("moviles/{patente}/activo")
    // Cambia si el vehículo puede recibir asignaciones.
    suspend fun cambiarActivoMovil(@Path("patente") patente: String, @Body pedido: ActivoRequest): MovilResponse

    @GET("habilitaciones-movil-conductor")
    // Consulta las parejas autorizadas; patente y correo permiten reducir la lista.
    suspend fun habilitaciones(
        @Query("patente") patente: String?,
        @Query("correo") correo: String?,
    ): List<HabilitacionResponse>

    @POST("habilitaciones-movil-conductor")
    // Autoriza a un conductor a usar un vehículo concreto.
    suspend fun habilitar(@Body pedido: HabilitacionRequest): HabilitacionResponse

    @GET("pagos/{hash}")
    // Obtiene el pago identificado por su código único.
    suspend fun pago(@Path("hash") hash: String): PagoResponse

    @POST("pagos")
    // Crea el pago de un viaje; el estado inicial lo decide el servidor.
    suspend fun registrarPago(@Body pedido: PagoRequest): PagoResponse

    @POST("pagos/{hash}/estado")
    // Ejecuta un cambio permitido sobre el estado del pago.
    suspend fun cambiarEstadoPago(@Path("hash") hash: String, @Body pedido: PagoEstadoRequest): PagoResponse

    @POST("pasajeros")
    // Envía el documento y recibe su huella para las relaciones posteriores.
    suspend fun registrarPasajero(@Body pedido: PasajeroRequest): PasajeroResponse

    @POST("pasajeros-viaje")
    // Vincula una persona ya registrada al viaje usando la huella del documento.
    suspend fun agregarPasajero(@Body pedido: PasajeroViajeRequest): PasajeroViajeResponse

    @GET("viajes")
    // Consulta viajes según los permisos de la sesión y los filtros proporcionados.
    suspend fun viajes(@Query("estado") estado: String?, @Query("fecha") fecha: String?): List<ViajeResponse>

    @GET("viajes/{folio}")
    // Consulta un detalle por folio, por ejemplo TR-1042.
    suspend fun viaje(@Path("folio") folio: String): ViajeResponse

    @POST("viajes")
    // Crea primero la solicitud; sus pasajeros se vinculan por una ruta separada.
    suspend fun crearViaje(@Body pedido: ViajeRequest): ViajeResponse

    @POST("viajes/{folio}/asignar")
    // Asigna o reasigna conductor y vehículo al viaje.
    suspend fun asignar(@Path("folio") folio: String, @Body pedido: AsignarRequest): ViajeResponse

    @POST("viajes/{folio}/estado")
    // Solicita iniciar o finalizar; el servidor vuelve a comprobar todas las reglas.
    suspend fun cambiarEstadoViaje(@Path("folio") folio: String, @Body pedido: EstadoViajeRequest): ViajeResponse

    @POST("viajes/{folio}/cancelar")
    // Cancela la solicitud propia sin necesitar un cuerpo adicional.
    suspend fun cancelarComoSolicitante(@Path("folio") folio: String): ViajeResponse

    @POST("viajes/{folio}/cancelar")
    // Usa la misma ruta con motivo y monto de reembolso administrativos.
    suspend fun cancelarComoAdministrador(@Path("folio") folio: String, @Body pedido: CancelarRequest): ViajeResponse

    @POST("viajes/{folio}/rechazar")
    // Permite al conductor devolver una asignación indicando el motivo.
    suspend fun rechazar(@Path("folio") folio: String, @Body pedido: RechazarRequest): ViajeResponse

    @POST("abordajes")
    // Confirma el abordaje sin necesitar cuenta ni enviar un token de sesión.
    suspend fun abordar(@Body pedido: AbordajeRequest): AbordajeResponse
}
