package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.dto.request.ConductorDTORequest;
import cl.belmontespa.transporte.dto.response.ConductorDTOResponse;
import cl.belmontespa.transporte.model.Conductor;
import cl.belmontespa.transporte.model.EstadoConductor;
import cl.belmontespa.transporte.repository.ConductorRepository;
import cl.belmontespa.transporte.repository.EstadoConductorRepository;
import cl.belmontespa.transporte.repository.ViajeRepository;
import cl.belmontespa.transporte.repository.ViajeRepository.ResumenConductor;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
/**
 * Administra conductores, disponibilidad y resúmenes de viajes para la administración.
 */
public class ConductorService extends CrudService<Conductor, String, ConductorDTORequest, ConductorDTOResponse> {

	static final String DISPONIBLE = "DISPONIBLE";
	static final String OCUPADO = "OCUPADO";

	private final ConductorRepository conductorRepository;
	private final EstadoConductorRepository estadoConductorRepository;
	private final UsuarioService usuarioService;
	private final ViajeRepository viajeRepository;
	private final EntityManager entityManager;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public ConductorService(ConductorRepository conductorRepository,
			EstadoConductorRepository estadoConductorRepository, UsuarioService usuarioService,
			ViajeRepository viajeRepository, EntityManager entityManager) {
		this.conductorRepository = conductorRepository;
		this.estadoConductorRepository = estadoConductorRepository;
		this.usuarioService = usuarioService;
		this.viajeRepository = viajeRepository;
		this.entityManager = entityManager;
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<Conductor, Long> repositorio() {
		return conductorRepository;
	}

	@Override
	// Define el orden de lectura para que la lista se presente de forma estable.
	protected Sort orden() {
		return Sort.by("usuario.nombre", "usuario.correo");
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<Conductor> buscar(String correo) {
		return conductorRepository.findByUsuarioCorreoIgnoreCase(correo);
	}

	@Override
	// Crea una cuenta de conductor con contraseña habitual y disponibilidad inicial DISPONIBLE.
	// Relee la cuenta para obtener la fecha de registro que completa la base.
	protected Conductor nuevaEntidad(ConductorDTORequest request) {
		Conductor conductor = new Conductor();
		conductor.setUsuario(usuarioService.nuevo(
				request.nombre(), request.correo(), request.telefono(), request.password()));
		entityManager.refresh(conductor.getUsuario());
		conductor.setEstadoConductor(estado(DISPONIBLE));
		return conductor;
	}

	@Override
	// Edita datos o contraseña manteniendo el correo de la ruta.
	protected void reemplazar(Conductor conductor, ConductorDTORequest request) {
		if (!conductor.getUsuario().getCorreo().equalsIgnoreCase(request.correo())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "correo: Debe coincidir con el de la ruta.");
		}
		usuarioService.reemplazarDatos(conductor.getUsuario(),
				request.nombre(), request.correo(), request.telefono(), request.password());
	}

	@Override
	// Consulta el resumen de trabajo para incluir asignados y viaje en curso.
	protected ConductorDTOResponse aResponse(Conductor conductor) {
		ResumenConductor resumen = viajeRepository.resumirConductores(List.of(conductor.getIdUsuario()))
				.stream().findFirst().orElse(null);
		return respuesta(conductor, resumen);
	}

	@Override
	@Transactional(readOnly = true)
	// Lee conductores y resúmenes en conjunto para evitar una consulta por cada fila.
	public List<ConductorDTOResponse> listar() {
		List<Conductor> conductores = conductorRepository.findAll(orden());
		if (conductores.isEmpty()) return List.of();
		Map<Long, ResumenConductor> resumenes = viajeRepository.resumirConductores(
				conductores.stream().map(Conductor::getIdUsuario).toList()).stream()
				.collect(Collectors.toMap(ResumenConductor::getIdConductor, Function.identity()));
		return conductores.stream().map(c -> respuesta(c, resumenes.get(c.getIdUsuario()))).toList();
	}

	// Completa con cero asignados y sin viaje en curso si no hay resumen.
	private ConductorDTOResponse respuesta(Conductor conductor, ResumenConductor resumen) {
		return ConductorDTOResponse.from(conductor, resumen == null ? 0 : resumen.getViajesAsignados(),
				resumen == null ? null : resumen.getFolioEnCurso());
	}

	// Cambia la disponibilidad dentro de la operación del viaje que lo llamó.
	void cambiarEstado(Conductor conductor, String nombreEstado) {
		conductor.setEstadoConductor(estado(nombreEstado));
	}

	// Busca por correo y reserva la fila hasta terminar la operación para coordinar cambios simultáneos.
	Conductor bloquear(String correo) {
		return conductorRepository.bloquearPorCorreo(correo)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	@Transactional
	// Desactiva sin borrar, pero impide dar de baja a quien tiene viajes asignados o en curso.
	public ConductorDTOResponse cambiarActivo(String correo, boolean activo) {
		Conductor conductor = bloquear(correo);
		if (conductor.isActivo() != activo) {
			if (!activo && viajeRepository.existsByConductorIdUsuarioAndEstadoNombreEstadoIn(
					conductor.getIdUsuario(), List.of("ASIGNADO", "EN_CURSO"))) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "El conductor tiene viajes asignados o en curso.");
			}
			conductor.setActivo(activo);
		}
		return aResponse(conductor);
	}

	// Busca el estado del catálogo; si falta, los datos iniciales de la base están incompletos.
	private EstadoConductor estado(String nombre) {
		return estadoConductorRepository.findByEstado(nombre)
				.orElseThrow(() -> new IllegalStateException("Falta el estado de conductor " + nombre));
	}
}
