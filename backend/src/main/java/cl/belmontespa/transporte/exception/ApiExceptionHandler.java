package cl.belmontespa.transporte.exception;

import cl.belmontespa.transporte.dto.response.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;

@Slf4j
@RestControllerAdvice
/**
 * Convierte errores del servidor en respuestas JSON con el mismo formato para todas las rutas.
 */
public class ApiExceptionHandler {

	private static final Set<String> OBLIGATORIEDAD = Set.of("NotNull", "NotBlank", "NotEmpty");

	// Códigos de MariaDB cuyo mensaje tiene una parte que sirve para diagnosticar y no trae datos.
	private static final int DUPLICADO = 1062;
	private static final int FORANEA_AL_BORRAR = 1451;
	private static final int FORANEA_AL_GUARDAR = 1452;
	private static final int RECHAZO_DE_TRIGGER = 1644;
	private static final int CHECK_INCUMPLIDO = 4025;
	private static final Pattern CLAVE_REPETIDA = Pattern.compile("for key '([A-Za-z0-9_.]+)'$");
	private static final Pattern RESTRICCION = Pattern.compile("CONSTRAINT `([A-Za-z0-9_]+)`");

	@ExceptionHandler(ResponseStatusException.class)
	// Respeta el código y motivo elegidos por el servicio al detener una operación.
	public ResponseEntity<ApiError> statusExplicito(ResponseStatusException e, HttpServletRequest request) {
		return error(e.getStatusCode(), e.getReason(), request);
	}

	// MethodArgumentNotValidException, la de @Valid, es una subclase de BindException.
	@ExceptionHandler(BindException.class)
	// Devuelve un mensaje por campo, priorizando que falta un valor antes de explicar su formato.
	public ResponseEntity<ApiError> validacion(BindException e, HttpServletRequest request) {
		// Ordena los campos y conserva un solo motivo por campo para que la app muestre errores legibles.
		Map<String, String> motivos = new TreeMap<>();
		e.getBindingResult().getFieldErrors().stream()
				.sorted(Comparator.comparing((FieldError campo) -> !OBLIGATORIEDAD.contains(campo.getCode()))
						.thenComparing(campo -> Objects.toString(campo.getDefaultMessage(), "")))
				.forEach(campo -> motivos.putIfAbsent(campo.getField(),
						Objects.requireNonNullElse(campo.getDefaultMessage(), "Valor inválido.")));
		String lineas = motivos.entrySet().stream()
				.map(motivo -> motivo.getKey() + ": " + motivo.getValue())
				.collect(Collectors.joining("\n"));
		return error(HttpStatus.BAD_REQUEST, lineas, request);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	// Responde 400 si el contenido recibido no se puede interpretar como el JSON esperado.
	public ResponseEntity<ApiError> cuerpoInvalido(HttpMessageNotReadableException e, HttpServletRequest request) {
		return error(HttpStatus.BAD_REQUEST, "Cuerpo inválido", request);
	}

	@ExceptionHandler(AccessDeniedException.class)
	// Convierte una falta de permiso en 403 con el formato común de errores.
	public ResponseEntity<ApiError> accesoDenegado(AccessDeniedException e, HttpServletRequest request) {
		return error(HttpStatus.FORBIDDEN, null, request);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	// Devuelve 409 cuando una restricción de la base impide guardar la operación.
	public ResponseEntity<ApiError> integridad(DataIntegrityViolationException e, HttpServletRequest request) {
		SQLException base = causaDeLaBase(e);
		log.warn("Violación de integridad en {}: {}", ruta(request),
				base == null ? e.getMostSpecificCause().getClass().getName() : resumen(base));
		return error(HttpStatus.CONFLICT, "La operación viola una restricción de datos", request);
	}

	@ExceptionHandler(Exception.class)
	// Conserva errores HTTP conocidos y registra los demás, devolviendo un mensaje general de error interno.
	public ResponseEntity<ApiError> inesperado(Exception e, HttpServletRequest request) {
		if (e instanceof ErrorResponse respuesta) {
			return error(respuesta.getStatusCode(), respuesta.getBody().getDetail(), request);
		}
		SQLException base = causaDeLaBase(e);
		if (base == null) {
			log.error("Error no controlado en {}", ruta(request), e);
		} else {
			// Los mensajes de un fallo de la base pueden repetir lo que se intentaba guardar: queda la traza sin ellos.
			log.error("Error no controlado en {}: {}", ruta(request), resumen(base), sinMensajes(e));
		}
		return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno", request);
	}

	// La URL puede llevar un correo; el patrón de la ruta dice dónde ocurrió sin repetirlo.
	private static String ruta(HttpServletRequest request) {
		Object patron = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
		return request.getMethod() + " " + Objects.toString(patron, "(ruta sin identificar)");
	}

	// Primer error de la base entre las causas, o null si el fallo no viene de ella.
	private static SQLException causaDeLaBase(Throwable e) {
		for (Throwable causa = e; causa != null; causa = causa.getCause()) {
			if (causa instanceof SQLException sql) {
				return sql;
			}
		}
		return null;
	}

	// Describe el error sin copiar su mensaje, que puede traer correos, direcciones u otros datos (RNF08).
	private static String resumen(SQLException e) {
		String codigo = "código " + e.getErrorCode() + ", SQLState " + e.getSQLState();
		String texto = Objects.toString(e.getMessage(), "");
		return switch (e.getErrorCode()) {
			// El valor repetido va antes del nombre: solo se toma lo que cierra el mensaje.
			case DUPLICADO -> codigo + restriccion(CLAVE_REPETIDA, texto);
			case FORANEA_AL_BORRAR, FORANEA_AL_GUARDAR, CHECK_INCUMPLIDO -> codigo + restriccion(RESTRICCION, texto);
			// Los triggers de las migraciones responden con textos fijos, sin datos.
			case RECHAZO_DE_TRIGGER -> codigo + ": " + texto.replaceFirst("^\\(conn=\\d+\\)\\s*", "");
			default -> codigo;
		};
	}

	private static String restriccion(Pattern patron, String texto) {
		Matcher hallazgo = patron.matcher(texto);
		return hallazgo.find() ? ", restricción " + hallazgo.group(1) : "";
	}

	// Copia los tipos y las trazas de la cadena de excepciones, dejando fuera todos los mensajes.
	private static Throwable sinMensajes(Throwable original) {
		if (original == null) {
			return null;
		}
		Throwable copia = new Throwable(original.getClass().getName(), sinMensajes(original.getCause()));
		copia.setStackTrace(original.getStackTrace());
		return copia;
	}

	// Construye el mismo paquete ApiError con estado HTTP, explicación, momento y ruta.
	private static ResponseEntity<ApiError> error(HttpStatusCode status, String mensaje, HttpServletRequest request) {
		HttpStatus http = HttpStatus.resolve(status.value());
		String nombre = http == null ? String.valueOf(status.value()) : http.getReasonPhrase();
		return ResponseEntity.status(status).body(new ApiError(
				Instant.now(), status.value(), nombre, mensaje, request.getRequestURI()));
	}
}
