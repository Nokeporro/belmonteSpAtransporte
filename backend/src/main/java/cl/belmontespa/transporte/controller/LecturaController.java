package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.service.CrudService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/**
 * Comparte las rutas de listado y consulta por clave. Cada recurso puede ajustar filtros, permisos y datos visibles.
 */
public abstract class LecturaController<R> {

	protected static final String ADM = "ADMINISTRADOR";
	protected static final String CON = "CONDUCTOR";
	protected static final String SOL = "SOLICITANTE";

	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected abstract CrudService<?, String, ?, R> service();

	@GetMapping
	// Recibe filtros de la URL y deja que el recurso aplique el alcance de la sesión.
	public List<R> listar(Authentication auth, @RequestParam Map<String, String> filtros) {
		return listarPara(auth, filtros);
	}

	@GetMapping("/{clave}")
	// Valida la clave, comprueba permisos y prepara la versión visible para el rol.
	public R obtener(@PathVariable String clave, Authentication auth) {
		validarClave(clave);
		exigirAccesoPrevio(clave, auth);
		R recurso = service().obtener(clave);
		exigirAcceso(clave, recurso, auth);
		return paraRol(recurso, auth);
	}

	// Sin reglas adicionales del recurso, usa el listado común del servicio.
	protected List<R> listarPara(Authentication auth, Map<String, String> filtros) {
		return service().listar();
	}

	// Punto de extensión: cada recurso puede exigir el formato de su propia clave.
	protected void validarClave(String clave) {
	}

	// Punto de extensión para comprobar permisos antes de buscar el registro.
	protected void exigirAccesoPrevio(String clave, Authentication auth) {
	}

	// Punto de extensión para revisar permisos que dependen de los datos encontrados.
	protected void exigirAcceso(String clave, R recurso, Authentication auth) {
	}

	// Punto de extensión para ocultar campos según el rol; por defecto devuelve el recurso completo.
	protected R paraRol(R recurso, Authentication auth) {
		return recurso;
	}

	// Responde 404 ante un identificador que no puede representar un recurso válido.
	protected static void exigirFormato(boolean valido) {
		if (!valido) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
	}

	// Comprueba el permiso que Spring obtuvo del JWT usando el prefijo ROLE_.
	protected static boolean tieneRol(Authentication auth, String rol) {
		return auth != null && auth.getAuthorities().stream()
				.anyMatch(authority -> ("ROLE_" + rol).equals(authority.getAuthority()));
	}

	// Impide consultar o modificar una cuenta cuyo correo no sea el de la sesión.
	protected static void exigirPropio(String correo, Authentication auth) {
		if (auth == null || correo == null || !correo.equalsIgnoreCase(auth.getName())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN);
		}
	}
}
