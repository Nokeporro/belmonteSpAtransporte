package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.service.CrudService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Añade el alta por HTTP POST al controlador común de lectura. Q representa la entrada y R la respuesta.
 */
public abstract class CrudController<Q, R> extends LecturaController<R> {

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected abstract CrudService<?, String, Q, R> service();

	@PostMapping
	// Valida la entrada y devuelve datos con el código de creación que corresponda.
	public org.springframework.http.ResponseEntity<R> crear(@Valid @RequestBody Q request, Authentication auth) {
		R respuesta = crearPara(request, auth);
		return org.springframework.http.ResponseEntity.status(estadoCreacion(respuesta)).body(respuesta);
	}

	// Por defecto un alta responde 201; recursos reutilizables pueden devolver 200.
	protected HttpStatus estadoCreacion(R respuesta) { return HttpStatus.CREATED; }

	// Permite que un recurso adapte el alta si necesita los datos de quien inició sesión.
	protected R crearPara(Q request, Authentication auth) {
		return service().crear(request);
	}
}
