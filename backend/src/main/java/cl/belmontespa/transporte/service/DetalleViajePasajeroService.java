package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.dto.request.DetalleViajePasajeroDTORequest;
import cl.belmontespa.transporte.dto.response.DetalleViajePasajeroDTOResponse;
import cl.belmontespa.transporte.model.DetalleViajePasajero;
import cl.belmontespa.transporte.model.DetalleViajePasajeroId;
import cl.belmontespa.transporte.model.Pasajero;
import cl.belmontespa.transporte.model.Viaje;
import cl.belmontespa.transporte.repository.DetalleViajePasajeroRepository;
import cl.belmontespa.transporte.repository.ViajeRepository;
import java.util.Objects;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
/**
 * Vincula pasajeros y viajes sin repetirlos y respetando estado y capacidad.
 */
public class DetalleViajePasajeroService extends CrudService<DetalleViajePasajero,
		DetalleViajePasajeroService.Clave, DetalleViajePasajeroDTORequest, DetalleViajePasajeroDTOResponse> {

	// Los dos valores forman la clave pública de una sola relación.
	public record Clave(String folio, String dniHash) {}

	private final DetalleViajePasajeroRepository detalleRepository;
	private final ViajeRepository viajeRepository;
	private final PasajeroService pasajeroService;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public DetalleViajePasajeroService(DetalleViajePasajeroRepository detalleRepository,
			ViajeRepository viajeRepository, PasajeroService pasajeroService) {
		this.detalleRepository = detalleRepository;
		this.viajeRepository = viajeRepository;
		this.pasajeroService = pasajeroService;
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<DetalleViajePasajero, DetalleViajePasajeroId> repositorio() {
		return detalleRepository;
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<DetalleViajePasajero> buscar(Clave clave) {
		return detalleRepository.findByViajeFolioAndPasajeroDniHash(clave.folio(), clave.dniHash());
	}

	@Transactional(readOnly = true)
	// Comprueba si el pasajero ya está en el viaje para elegir la respuesta de creación adecuada.
	public boolean existe(String folio, String dniHash) {
		return buscar(new Clave(folio, dniHash)).isPresent();
	}

	@Override
	@Transactional
	// Repetir el vínculo devuelve el existente sin insertar otra participación.
	public DetalleViajePasajeroDTOResponse crear(DetalleViajePasajeroDTORequest request) {
		return buscar(new Clave(request.folio(), request.dniHash()))
				.map(this::aResponse)
				.orElseGet(() -> super.crear(request));
	}

	@Override
	// Agrega solo a pendientes o asignados y respeta la capacidad si ya hay vehículo.
	protected DetalleViajePasajero nuevaEntidad(DetalleViajePasajeroDTORequest request) {
		Viaje viaje = viajeRepository.findByFolio(request.folio())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El viaje no existe"));
		String estado = viaje.getEstado().getNombreEstado();
		if (!ViajeService.PENDIENTE.equals(estado) && !ViajeService.ASIGNADO.equals(estado)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Solo se agregan pasajeros a viajes Pendientes o Asignados");
		}
		if (viaje.getMovil() != null
				&& Objects.requireNonNullElse(viaje.getCantidadPasajeros(), 0) >= viaje.getMovil().getCapacidad()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El viaje ya alcanzó la capacidad del móvil");
		}
		Pasajero pasajero = pasajeroService.buscarOFallar(request.dniHash());
		DetalleViajePasajero detalle = new DetalleViajePasajero();
		// Los dos números forman la clave y evitan repetir un pasajero dentro del mismo viaje.
		detalle.setIdViaje(viaje.getIdViaje());
		detalle.setIdPasajero(pasajero.getIdPasajero());
		detalle.setViaje(viaje);
		detalle.setPasajero(pasajero);
		return detalle;
	}

	@Override
	// Convierte el registro guardado al paquete de datos que se puede devolver a la app.
	protected DetalleViajePasajeroDTOResponse aResponse(DetalleViajePasajero detalle) {
		return DetalleViajePasajeroDTOResponse.from(detalle);
	}
}
