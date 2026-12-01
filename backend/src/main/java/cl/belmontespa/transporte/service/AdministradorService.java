package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.dto.request.AdministradorDTORequest;
import cl.belmontespa.transporte.dto.response.AdministradorDTOResponse;
import cl.belmontespa.transporte.model.Administrador;
import cl.belmontespa.transporte.repository.AdministradorRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;

@Service
/**
 * Crea administradores con la contraseña inicial que define quien los registra (CU-18).
 */
public class AdministradorService
		extends CrudService<Administrador, String, AdministradorDTORequest, AdministradorDTOResponse> {

	private final AdministradorRepository administradorRepository;
	private final UsuarioService usuarioService;
	private final EntityManager entityManager;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public AdministradorService(AdministradorRepository administradorRepository, UsuarioService usuarioService,
			EntityManager entityManager) {
		this.administradorRepository = administradorRepository;
		this.usuarioService = usuarioService;
		this.entityManager = entityManager;
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<Administrador, Long> repositorio() {
		return administradorRepository;
	}

	@Override
	// Define el orden de lectura para que la lista se presente de forma estable.
	protected Sort orden() {
		return Sort.by("usuario.nombre", "usuario.correo");
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<Administrador> buscar(String correo) {
		return administradorRepository.findByUsuarioCorreoIgnoreCase(correo);
	}

	@Override
	// Crea la cuenta y relee los datos completados por la base.
	protected Administrador nuevaEntidad(AdministradorDTORequest request) {
		Administrador administrador = new Administrador();
		administrador.setUsuario(usuarioService.nuevo(
				request.nombre(), request.correo(), request.telefono(), request.password()));
		entityManager.refresh(administrador.getUsuario());
		return administrador;
	}

	@Override
	// Convierte el registro guardado al paquete de datos que se puede devolver a la app.
	protected AdministradorDTOResponse aResponse(Administrador administrador) {
		return AdministradorDTOResponse.from(administrador);
	}
}
