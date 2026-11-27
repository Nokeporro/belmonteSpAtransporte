/*
 * Reúne llamadas HTTP de prueba: crea cuentas, viajes y flota ficticios y facilita leer las
 * respuestas. MockMvc pasa por los controladores y la seguridad de Spring sin abrir un puerto HTTP.
 */
package cl.belmontespa.transporte.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import cl.belmontespa.transporte.config.ClockConfig;
import cl.belmontespa.transporte.validation.Reglas;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

public class Api {

	public static final String CLAVE = "Clave12345";
	public static final String ADMIN_CORREO = "admin@belmontespa.cl";
	public static final String ADMIN_CLAVE = "Belmonte2026!";

	private static final AtomicInteger CONTADOR = new AtomicInteger();
	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

	private final MockMvc mvc;
	private final JdbcTemplate jdbc;
	private String tokenAdmin;

	public Api(MockMvc mvc, JdbcTemplate jdbc) {
		this.mvc = mvc;
		this.jdbc = jdbc;
	}

	public record Resp(int status, String cuerpo) {

		// Lee una parte del cuerpo JSON usando una ruta, por ejemplo $.estado.
		public <T> T json(String path) {
			return JsonPath.read(cuerpo, path);
		}

		// Convierte el valor leído en texto y conserva null cuando el campo no tiene valor.
		public String texto(String path) {
			Object valor = json(path);
			return valor == null ? null : String.valueOf(valor);
		}

		// Lee un número del JSON y lo convierte a entero para compararlo en la prueba.
		public int entero(String path) {
			return ((Number) json(path)).intValue();
		}
	}

	public record Cuenta(String correo, String token) {
	}


	// Arma la petición de prueba, agrega la sesión si existe y devuelve el código HTTP junto con el cuerpo.
	public Resp enviar(HttpMethod metodo, String ruta, String token, String cuerpo) {
		MockHttpServletRequestBuilder peticion = request(metodo, "/api/v1" + ruta);
		if (token != null) {
			peticion.header("Authorization", "Bearer " + token);
		}
		if (cuerpo != null) {
			peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
		}
		try {
			var respuesta = mvc.perform(peticion).andReturn().getResponse();
			return new Resp(respuesta.getStatus(), respuesta.getContentAsString(StandardCharsets.UTF_8));
		} catch (Exception e) {
			throw new IllegalStateException("Falló la petición " + metodo + " " + ruta, e);
		}
	}

	// Consulta una ruta sin enviar cuerpo; el token determina con qué usuario se hace la consulta.
	public Resp get(String ruta, String token) {
		return enviar(HttpMethod.GET, ruta, token, null);
	}

	// Envía datos para crear un registro o ejecutar una acción del negocio.
	public Resp post(String ruta, String token, String cuerpo) {
		return enviar(HttpMethod.POST, ruta, token, cuerpo);
	}

	// Envía los datos que reemplazan o actualizan un registro existente.
	public Resp put(String ruta, String token, String cuerpo) {
		return enviar(HttpMethod.PUT, ruta, token, cuerpo);
	}

	// Exige uno de los códigos HTTP esperados y muestra el cuerpo de la respuesta si el caso falla.
	public static Resp exigir(Resp resp, String que, int... esperados) {
		// Compara el resultado real con lo esperado; cualquier diferencia hace fallar la prueba.
		assertThat(Arrays.stream(esperados).anyMatch(e -> e == resp.status()))
				.as("%s: esperado %s, obtenido %d, cuerpo: %s", que, Arrays.toString(esperados), resp.status(),
						resp.cuerpo())
				.isTrue();
		return resp;
	}


	// Prueba la entrada con correo y clave; la otra variante también registra el teléfono para avisos.
	public Resp iniciarSesion(String correo, String clave) {
		return post("/auth/login", null, """
				{"correo":"%s","password":"%s"}""".formatted(correo, clave));
	}

	// Prueba la entrada con correo y clave; la otra variante también registra el teléfono para avisos.
	public Resp iniciarSesion(String correo, String clave, String tokenFcm) {
		return post("/auth/login", null, """
				{"correo":"%s","password":"%s","tokenFcm":"%s"}""".formatted(correo, clave, tokenFcm));
	}

	// Solicita una contraseña temporal usando la sesión del usuario que realiza la petición.
	public Resp recuperarPassword(String token, String correo) {
		return post("/auth/recuperar-password", token, """
				{"correo":"%s"}""".formatted(correo));
	}

	// Asocia una dirección ficticia de Firebase a esta cuenta para poder comprobar sus avisos.
	public String dispositivo(Cuenta cuenta) {
		String tokenFcm = "fcm-" + cuenta.correo();
		exigir(iniciarSesion(cuenta.correo(), CLAVE, tokenFcm), "registrar dispositivo de " + cuenta.correo(), 200);
		return tokenFcm;
	}

	// Prepara un destinatario ficticio para los avisos del administrador inicial.
	public String dispositivoDelAdministrador() {
		admin();
		String tokenFcm = "fcm-" + ADMIN_CORREO;
		exigir(iniciarSesion(ADMIN_CORREO, ADMIN_CLAVE, tokenFcm), "registrar dispositivo del administrador", 200);
		return tokenFcm;
	}

	// Inicia sesión correctamente y devuelve el comprobante de acceso que usarán las siguientes llamadas.
	public String login(String correo, String clave) {
		return exigir(iniciarSesion(correo, clave), "login " + correo, 200).texto("$.accessToken");
	}

	// Reutiliza una sesión de administrador; la primera vez cambia su clave temporal si el servidor lo exige.
	public String admin() {
		if (tokenAdmin == null) {
			Resp login = exigir(iniciarSesion(ADMIN_CORREO, ADMIN_CLAVE), "login administrador", 200);
			tokenAdmin = login.texto("$.accessToken");
			if (Boolean.TRUE.equals(login.json("$.cambioPasswordRequerido"))) {
				exigir(put("/usuarios/" + ADMIN_CORREO, tokenAdmin, """
						{"nombre":"Administrador","correo":"%s","password":"%s","passwordActual":"%s"}
						""".formatted(ADMIN_CORREO, ADMIN_CLAVE, ADMIN_CLAVE)), "cambiar temporal inicial", 200);
				tokenAdmin = login(ADMIN_CORREO, ADMIN_CLAVE);
			}
		}
		return tokenAdmin;
	}


	// Crea una cuenta solicitante y devuelve su correo y sesión listos para las acciones de la prueba.
	public Cuenta solicitante() {
		int n = CONTADOR.incrementAndGet();
		return solicitante("sol%d@test.cl".formatted(n), rut(n), "Empresa " + n);
	}

	// Crea una cuenta solicitante y devuelve su correo y sesión listos para las acciones de la prueba.
	public Cuenta solicitante(String correo, String rutEmpresa, String razonSocial) {
		exigir(post("/solicitantes", null, cuerpoSolicitante(correo, rutEmpresa, razonSocial)),
				"registrar solicitante " + correo, 201);
		return new Cuenta(correo, login(correo, CLAVE));
	}

	// Prepara el JSON del registro con datos ficticios y la empresa elegida para este caso.
	public String cuerpoSolicitante(String correo, String rutEmpresa, String razonSocial) {
		return """
				{"nombre":"Solicitante","correo":"%s","telefono":"+56911111111","password":"%s",\
				"razonSocial":"%s","rutEmpresa":"%s"}""".formatted(correo, CLAVE, razonSocial, rutEmpresa);
	}

	// Crea un conductor con el administrador y luego inicia sesión como ese conductor.
	public Cuenta conductor() {
		String correo = "con%d@test.cl".formatted(CONTADOR.incrementAndGet());
		exigir(post("/conductores", admin(), cuerpoConductor(correo)), "crear conductor " + correo, 201);
		return new Cuenta(correo, login(correo, CLAVE));
	}

	// Prepara los datos ficticios que exige el alta de un conductor.
	public String cuerpoConductor(String correo) {
		return """
				{"nombre":"Conductor","correo":"%s","telefono":"+56933333333","password":"%s"}"""
				.formatted(correo, CLAVE);
	}


	// Genera una patente que no se repita y registra un vehículo de la capacidad solicitada.
	public String movil(int capacidad) {
		String patente = nuevaPatente();
		exigir(post("/moviles", admin(), cuerpoMovil(patente, capacidad)), "crear móvil " + patente, 201);
		return patente;
	}

	// Prepara la patente y capacidad que recibirá el alta de un vehículo.
	public String cuerpoMovil(String patente, int capacidad) {
		return """
				{"patente":"%s","capacidad":%d}""".formatted(patente, capacidad);
	}

	// Pide al servidor asociar un conductor con el vehículo que podrá conducir.
	public Resp habilitar(String patente, String correoConductor) {
		return post("/habilitaciones-movil-conductor", admin(), """
				{"patente":"%s","correoConductor":"%s"}""".formatted(patente, correoConductor));
	}

	// Crea la habilitación y exige éxito; admite tanto la relación nueva como una ya existente.
	public void habilitarOk(String patente, String correoConductor) {
		exigir(habilitar(patente, correoConductor), "habilitar " + correoConductor + " en " + patente, 200, 201);
	}

	// Prepara juntos un conductor, un vehículo y la habilitación que permite asignarlos.
	public Flota flota(int capacidad) {
		Cuenta conductor = conductor();
		String patente = movil(capacidad);
		habilitarOk(patente, conductor.correo());
		return new Flota(conductor, patente);
	}

	public record Flota(Cuenta conductor, String patente) {
	}

	// Consulta el estado actual del conductor desde una sesión de administrador.
	public String estadoConductor(String correo) {
		return exigir(get("/conductores/" + correo, admin()), "consultar conductor", 200).texto("$.estadoConductor");
	}

	// Lee el código del vehículo que se necesita para simular el abordaje de un pasajero.
	public String codigoAbordaje(String patente) {
		return jdbc.queryForObject("SELECT codigo_abordaje FROM movil WHERE patente = ?", String.class, patente);
	}

	// Consulta si el vehículo está disponible o en uso después de una acción.
	public String estadoMovil(String patente) {
		return exigir(get("/moviles/" + patente, admin()), "consultar móvil", 200).texto("$.estadoMovil");
	}


	// Registra un pasajero ficticio para usarlo en las solicitudes de la prueba.
	public Resp pasajero(String token, String dni, String nombre) {
		return post("/pasajeros", token, """
				{"tipoDocumento":"RUT","dni":"%s","nombre":"%s"}""".formatted(dni, nombre));
	}

	// Genera un RUT válido y distinto mediante un contador compartido entre los casos.
	public String rutUnico() {
		String cuerpo = "%d".formatted(10_000_000 + CONTADOR.incrementAndGet());
		return cuerpo + "-" + Reglas.digitoVerificador(cuerpo);
	}

	// Registra un pasajero ficticio para usarlo en las solicitudes de la prueba.
	public String pasajero(Cuenta solicitante) {
		return pasajeroConRut(solicitante, rutUnico());
	}

	// Registra el pasajero con el RUT elegido y devuelve su huella para asociarlo al viaje.
	public String pasajeroConRut(Cuenta solicitante, String rut) {
		return exigir(pasajero(solicitante.token(), rut, "Pasajero"), "crear pasajero", 200, 201).texto("$.dniHash");
	}

	// Envía patente, código y documento al acceso público de abordaje, sin requerir una cuenta.
	public Resp abordar(String patente, String codigoAbordaje, String tipoDocumento, String dni) {
		return post("/abordajes", null, """
				{"patente":"%s","codigoAbordaje":"%s","tipoDocumento":"%s","dni":"%s"}"""
				.formatted(patente, codigoAbordaje, tipoDocumento, dni));
	}

	// Asocia al viaje un pasajero que ya fue registrado y se identifica por su huella.
	public Resp agregarPasajero(String token, String folio, String dniHash) {
		return post("/pasajeros-viaje", token, """
				{"folio":"%s","dniHash":"%s"}""".formatted(folio, dniHash));
	}

	// Agrega el pasajero y exige que el servidor confirme la operación.
	public void agregarPasajeroOk(Cuenta solicitante, String folio, String dniHash) {
		exigir(agregarPasajero(solicitante.token(), folio, dniHash), "agregar pasajero al viaje", 200, 201);
	}


	// Arma una solicitud con horario y ubicaciones ficticias; cada ubicación incluye comuna y coordenadas.
	public String cuerpoViaje(LocalDateTime fhAgenda, String comunaOrigen) {
		return """
				{"fhAgenda":"%s","numeroVuelo":"LA800","origen":%s,"destino":%s}""".formatted(
				FECHA.format(fhAgenda), ubicacion("Av. Providencia 1234", comunaOrigen, "-33.426100", "-70.611000"),
				ubicacion("Av. Apoquindo 4500", "Las Condes", "-33.412500", "-70.575000"));
	}

	// Construye el fragmento JSON que representa una dirección y su posición geográfica.
	private static String ubicacion(String direccion, String comuna, String latitud, String longitud) {
		return """
				{"direccion":"%s","comuna":"%s","region":"Metropolitana de Santiago",\
				"latitud":%s,"longitud":%s}""".formatted(direccion, comuna, latitud, longitud);
	}

	// Crea una solicitud a nombre del solicitante y devuelve el folio asignado por la base de datos.
	public String viaje(Cuenta solicitante) {
		return viaje(solicitante, LocalDateTime.now().plusDays(3));
	}

	// Crea una solicitud a nombre del solicitante y devuelve el folio asignado por la base de datos.
	public String viaje(Cuenta solicitante, LocalDateTime fhAgenda) {
		return exigir(post("/viajes", solicitante.token(), cuerpoViaje(fhAgenda, "Providencia")),
				"crear viaje", 201).texto("$.folio");
	}

	// Añade un pasajero ficticio para que el viaje cumpla el mínimo necesario para asignarse.
	public void conPasajero(Cuenta solicitante, String folio) {
		agregarPasajeroOk(solicitante, folio, pasajero(solicitante));
	}

	// Consulta el detalle con permisos de administrador, sin limitarse al dueño del viaje.
	public Resp verViaje(String folio) {
		return get("/viajes/" + folio, admin());
	}

	// Extrae solo el estado del detalle, para comprobar el efecto de una acción.
	public String estadoViaje(String folio) {
		return exigir(verViaje(folio), "consultar viaje " + folio, 200).texto("$.estado");
	}

	// Envía al servidor el conductor y la patente elegidos para atender este folio.
	public Resp asignar(String folio, String correoConductor, String patente) {
		return post("/viajes/" + folio + "/asignar", admin(), """
				{"correoConductor":"%s","patente":"%s"}""".formatted(correoConductor, patente));
	}

	// Asigna el viaje y exige la respuesta de éxito antes de continuar la prueba.
	public void asignarOk(String folio, String correoConductor, String patente) {
		exigir(asignar(folio, correoConductor, patente), "asignar " + folio, 200);
	}

	// Solicita una transición usando la sesión indicada, para probar también los permisos.
	public Resp cambiarEstado(String folio, String token, String estado) {
		return post("/viajes/" + folio + "/estado", token, """
				{"estado":"%s"}""".formatted(estado));
	}

	// Ejecuta la transición como conductor y exige que el servidor la acepte.
	public void cambiarEstadoOk(String folio, Cuenta conductor, String estado) {
		exigir(cambiarEstado(folio, conductor.token(), estado), "pasar " + folio + " a " + estado, 200);
	}

	// Al iniciar, acerca la agenda a la hora actual para que la prueba no dependa de esperar su horario.
	public Resp cambiarEstadoEnLaVentana(String folio, String token, String estado) {
		LocalDateTime original = jdbc.queryForObject("SELECT fh_agenda FROM viaje WHERE folio = ?",
				LocalDateTime.class, folio);
		fijarAgenda(folio, LocalDateTime.now(ClockConfig.ZONA));
		try {
			return cambiarEstado(folio, token, estado);
		} finally {
			fijarAgenda(folio, original);
		}
	}

	// Inicia el viaje dentro de la ventana permitida y exige una respuesta correcta.
	public void iniciarOk(String folio, Cuenta conductor) {
		exigir(cambiarEstadoEnLaVentana(folio, conductor.token(), "EN_CURSO"), "iniciar " + folio, 200);
	}

	// Ajusta el horario directamente en la base de pruebas para reproducir límites de tiempo.
	public void fijarAgenda(String folio, LocalDateTime fhAgenda) {
		// Modifica la base directamente para preparar una situación que la prueba necesita reproducir.
		assertThat(jdbc.update("UPDATE viaje SET fh_agenda = ? WHERE folio = ?", fhAgenda, folio)).isEqualTo(1);
	}

	// Coloca el viaje fuera del plazo permitido sin tener que esperar una hora real.
	public void vencer(String folio) {
		fijarAgenda(folio, LocalDateTime.now(ClockConfig.ZONA).minusHours(1).minusMinutes(5));
	}

	// Solicita cancelar con la sesión recibida, lo que permite comprobar propiedad y permisos.
	public Resp cancelar(String folio, String token) {
		return post("/viajes/" + folio + "/cancelar", token, null);
	}

	// Incluye el motivo y, cuando corresponde, el monto de reembolso de la cancelación administrativa.
	public Resp cancelarComoAdmin(String folio, String motivo, Integer montoReembolso) {
		String monto = montoReembolso == null ? "" : ",\"montoReembolso\":" + montoReembolso;
		return post("/viajes/" + folio + "/cancelar", admin(), "{\"motivo\":\"%s\"%s}".formatted(motivo, monto));
	}

	// Confirma que el servidor aceptó la cancelación del administrador.
	public void cancelarComoAdminOk(String folio, String motivo, Integer montoReembolso) {
		exigir(cancelarComoAdmin(folio, motivo, montoReembolso), "cancelar " + folio + " como Administrador", 200);
	}

	// Envía el motivo con que el conductor devuelve la asignación a pendiente.
	public Resp rechazar(String folio, String token, String motivo) {
		return post("/viajes/" + folio + "/rechazar", token, "{\"motivo\":\"%s\"}".formatted(motivo));
	}

	// Rechaza como conductor y exige que la respuesta confirme la operación.
	public void rechazarOk(String folio, Cuenta conductor, String motivo) {
		exigir(rechazar(folio, conductor.token(), motivo), "rechazar " + folio, 200);
	}

	// Cancela como dueño de la solicitud y exige que se acepte.
	public void cancelarOk(String folio, Cuenta solicitante) {
		exigir(cancelar(folio, solicitante.token()), "cancelar " + folio, 200);
	}

	// Prepara un viaje con pasajero y flota asignada para probar lo que ocurre después de la asignación.
	public String viajeAsignado(Cuenta solicitante, Flota flota) {
		return viajeAsignado(solicitante, flota, LocalDateTime.now().plusDays(3));
	}

	// Prepara un viaje con pasajero y flota asignada para probar lo que ocurre después de la asignación.
	public String viajeAsignado(Cuenta solicitante, Flota flota, LocalDateTime fhAgenda) {
		String folio = viaje(solicitante, fhAgenda);
		conPasajero(solicitante, folio);
		asignarOk(folio, flota.conductor().correo(), flota.patente());
		return folio;
	}


	// Registra los datos de un pago; esta operación lo crea pendiente y todavía no lo marca pagado.
	public Resp pagar(String token, String folio, int codSbif, String medioPago, int monto) {
		return post("/pagos", token, """
				{"folio":"%s","monto":%d,"codSbif":%d,"medioPago":"%s","tipoRecibo":"BOLETA"}"""
				.formatted(folio, monto, codSbif, medioPago));
	}

	// Registra un pago con datos válidos y devuelve la referencia necesaria para consultarlo.
	public String pagarOk(String folio) {
		return exigir(pagar(admin(), folio, 12, "TRANSFERENCIA", 50_000), "registrar pago de " + folio, 201)
				.texto("$.hash");
	}

	// Envía el nuevo estado del pago usando la sesión indicada.
	public Resp cambiarEstadoPago(String hash, String token, String estado) {
		return post("/pagos/" + hash + "/estado", token, """
				{"estado":"%s"}""".formatted(estado));
	}

	// Consulta el estado persistido del pago desde la cuenta de administrador.
	public String estadoPago(String hash) {
		return exigir(get("/pagos/" + hash, admin()), "consultar pago", 200).texto("$.estadoPago");
	}


	// Construye un RUT ficticio con su dígito verificador correcto.
	private static String rut(int n) {
		String cuerpo = "%d%03d%03d".formatted(70 + n % 20, n / 1000 % 1000, n % 1000);
		return cuerpo + "-" + Reglas.digitoVerificador(cuerpo);
	}

	// Genera una patente ficticia distinta para evitar choques entre registros de pruebas.
	private static String nuevaPatente() {
		int n = CONTADOR.incrementAndGet();
		return "TS%c%c%02d".formatted((char) ('A' + n / 100 % 26), (char) ('A' + n / 2600 % 26), n % 100);
	}
}
