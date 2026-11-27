package cl.belmontespa.transporte.service;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Base de consulta, alta y edición. E es el registro, K su clave, Q los datos recibidos y R la respuesta.
 */
public abstract class CrudService<E, K, Q, R> {

	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected abstract JpaRepository<E, ?> repositorio();

	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected abstract Optional<E> buscar(K clave);

	// Convierte el registro guardado al paquete de datos que se puede devolver a la app.
	protected abstract R aResponse(E entidad);

	// El alta no se permite por defecto; cada servicio debe habilitarla cuando corresponda.
	protected E nuevaEntidad(Q request) {
		throw new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED);
	}

	// La edición queda deshabilitada por defecto para no modificar recursos que solo admiten lectura o alta.
	protected void reemplazar(E entidad, Q request) {
		throw new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED);
	}

	// Sin una regla del servicio, no exige un orden específico a la base.
	protected Sort orden() {
		return Sort.unsorted();
	}

	@Transactional(readOnly = true)
	// Lee en el orden elegido y convierte cada registro en una respuesta de la API.
	public List<R> listar() {
		return repositorio().findAll(orden()).stream().map(this::aResponse).toList();
	}

	@Transactional(readOnly = true)
	// Busca la clave o devuelve 404 antes de construir la respuesta.
	public R obtener(K clave) {
		return aResponse(buscarOFallar(clave));
	}

	@Transactional
	// Construye y guarda el registro nuevo dentro de una sola operación de base de datos.
	public R crear(Q request) {
		return aResponse(repositorio().save(nuevaEntidad(request)));
	}

	@Transactional
	// Carga y modifica el registro; JPA guarda los cambios al confirmar la transacción.
	public R actualizar(K clave, Q request) {
		E entidad = buscarOFallar(clave);
		reemplazar(entidad, request);
		return aResponse(entidad);
	}

	// Convierte una búsqueda vacía en el error 404: el recurso no existe.
	protected E buscarOFallar(K clave) {
		return buscar(clave).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}
}
