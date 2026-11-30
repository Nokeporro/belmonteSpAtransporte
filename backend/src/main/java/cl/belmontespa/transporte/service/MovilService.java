package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.dto.request.MovilDTORequest;
import cl.belmontespa.transporte.dto.response.MovilDTOResponse;
import cl.belmontespa.transporte.model.EstadoMovil;
import cl.belmontespa.transporte.model.Movil;
import cl.belmontespa.transporte.repository.EstadoMovilRepository;
import cl.belmontespa.transporte.repository.MovilRepository;
import cl.belmontespa.transporte.repository.ViajeRepository;
import java.util.List;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
/**
 * Administra vehículos, disponibilidad y códigos de puerta para registrar la subida de pasajeros.
 */
public class MovilService extends CrudService<Movil, String, MovilDTORequest, MovilDTOResponse> {

	static final String DISPONIBLE = "DISPONIBLE";
	static final String EN_USO = "EN_USO";

	private static final int BYTES_CODIGO_ABORDAJE = 8;

	private final MovilRepository movilRepository;
	private final EstadoMovilRepository estadoMovilRepository;
	private final ViajeRepository viajeRepository;
	private final SecureRandom random = new SecureRandom();

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public MovilService(MovilRepository movilRepository, EstadoMovilRepository estadoMovilRepository,
			ViajeRepository viajeRepository) {
		this.movilRepository = movilRepository;
		this.estadoMovilRepository = estadoMovilRepository;
		this.viajeRepository = viajeRepository;
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<Movil, Long> repositorio() {
		return movilRepository;
	}

	@Override
	// Define el orden de lectura para que la lista se presente de forma estable.
	protected Sort orden() {
		return Sort.by("patente");
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<Movil> buscar(String patente) {
		return movilRepository.findByPatente(patente);
	}

	@Override
	// Rechaza patentes repetidas y prepara un vehículo disponible con código aleatorio de abordaje.
	protected Movil nuevaEntidad(MovilDTORequest request) {
		if (movilRepository.findByPatente(request.patente()).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "La patente ya está registrada");
		}
		Movil movil = new Movil();
		movil.setPatente(request.patente());
		movil.setCapacidad(request.capacidad());
		movil.setGpsSerial(request.gpsSerial());
		movil.setEstadoMovil(estado(DISPONIBLE));
		movil.setCodigoAbordaje(codigoAbordaje());
		return movil;
	}

	@Override
	// Convierte el registro guardado al paquete de datos que se puede devolver a la app.
	protected MovilDTOResponse aResponse(Movil movil) {
		return MovilDTOResponse.from(movil);
	}

	// Cambia disponibilidad del vehículo dentro del inicio o término de un viaje.
	void cambiarEstado(Movil movil, String nombreEstado) {
		movil.setEstadoMovil(estado(nombreEstado));
	}

	// Busca por patente y reserva la fila hasta terminar la operación de base de datos.
	Movil bloquear(String patente) {
		return movilRepository.bloquearPorPatente(patente)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	@Transactional
	// Desactiva o reactiva sin borrar, pero no permite desactivar con viajes asignados o en curso.
	public MovilDTOResponse cambiarActivo(String patente, boolean activo) {
		Movil movil = bloquear(patente);
		if (movil.isActivo() != activo) {
			if (!activo && viajeRepository.existsByMovilIdMovilAndEstadoNombreEstadoIn(
					movil.getIdMovil(), List.of("ASIGNADO", "EN_CURSO"))) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "El vehículo tiene viajes asignados o en curso.");
			}
			movil.setActivo(activo);
		}
		return aResponse(movil);
	}

	// Convierte ocho bytes aleatorios en dieciséis caracteres hexadecimales para el código de la puerta.
	private String codigoAbordaje() {
		byte[] bytes = new byte[BYTES_CODIGO_ABORDAJE];
		random.nextBytes(bytes);
		return HexFormat.of().withUpperCase().formatHex(bytes);
	}

	// Busca el estado del catálogo; si falta, los datos iniciales de la base están incompletos.
	private EstadoMovil estado(String nombre) {
		return estadoMovilRepository.findByNombre(nombre)
				.orElseThrow(() -> new IllegalStateException("Falta el estado de móvil " + nombre));
	}
}
