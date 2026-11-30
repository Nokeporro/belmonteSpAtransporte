package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.client.FirebaseClient;
import cl.belmontespa.transporte.dto.request.CambiarEstadoPagoDTORequest;
import cl.belmontespa.transporte.dto.request.PagoDTORequest;
import cl.belmontespa.transporte.dto.response.PagoDTOResponse;
import cl.belmontespa.transporte.model.EstadoPago;
import cl.belmontespa.transporte.model.Pago;
import cl.belmontespa.transporte.model.Solicitante;
import cl.belmontespa.transporte.model.Viaje;
import cl.belmontespa.transporte.repository.BancoRepository;
import cl.belmontespa.transporte.repository.EstadoPagoRepository;
import cl.belmontespa.transporte.repository.EstadoSolicitudRepository;
import cl.belmontespa.transporte.repository.MedioPagoRepository;
import cl.belmontespa.transporte.repository.PagoRepository;
import cl.belmontespa.transporte.repository.TipoReciboRepository;
import cl.belmontespa.transporte.repository.ViajeRepository;
import cl.belmontespa.transporte.validation.Reglas;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
/**
 * Registra pagos y devoluciones administrativas; aquí se anotan datos, no se mueve dinero en el banco.
 */
public class PagoService extends CrudService<Pago, String, PagoDTORequest, PagoDTOResponse> {

	static final String PENDIENTE = "PENDIENTE";
	static final String PAGADO = "PAGADO";
	static final String RECHAZADO = "RECHAZADO";
	static final String ANULADO = "ANULADO";
	static final String REEMBOLSADO = "REEMBOLSADO";

	private final PagoRepository pagoRepository;
	private final ViajeRepository viajeRepository;
	private final EstadoPagoRepository estadoPagoRepository;
	private final BancoRepository bancoRepository;
	private final MedioPagoRepository medioPagoRepository;
	private final TipoReciboRepository tipoReciboRepository;
	private final SolicitanteService solicitanteService;
	private final Clock clock;
	private final EstadoSolicitudRepository estadoSolicitudRepository;
	private final FirebaseClient firebaseClient;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public PagoService(PagoRepository pagoRepository, ViajeRepository viajeRepository,
			EstadoPagoRepository estadoPagoRepository, BancoRepository bancoRepository,
			MedioPagoRepository medioPagoRepository, TipoReciboRepository tipoReciboRepository,
			SolicitanteService solicitanteService, Clock clock,
			EstadoSolicitudRepository estadoSolicitudRepository, FirebaseClient firebaseClient) {
		this.pagoRepository = pagoRepository;
		this.viajeRepository = viajeRepository;
		this.estadoPagoRepository = estadoPagoRepository;
		this.bancoRepository = bancoRepository;
		this.medioPagoRepository = medioPagoRepository;
		this.tipoReciboRepository = tipoReciboRepository;
		this.solicitanteService = solicitanteService;
		this.clock = clock;
		this.estadoSolicitudRepository = estadoSolicitudRepository;
		this.firebaseClient = firebaseClient;
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<Pago, Long> repositorio() {
		return pagoRepository;
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<Pago> buscar(String hash) {
		return pagoRepository.findByHash(hash);
	}

	@Override
	// Prepara un único pago pendiente para un viaje válido y comprueba las opciones de los catálogos.
	protected Pago nuevaEntidad(PagoDTORequest request) {
		Viaje viaje = viajeRepository.bloquearPorFolio(request.folio())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El viaje no existe"));
		if (ViajeService.CANCELADO.equals(viaje.getEstado().getNombreEstado())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El viaje está cancelado");
		}
		if (viaje.getPago() != null) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El viaje ya tiene un pago");
		}
		Pago pago = new Pago();
		pago.setHash(UUID.randomUUID().toString().replace("-", ""));
		pago.setMonto(request.monto());
		pago.setEstadoPago(estado(PENDIENTE));
		pago.setBanco(bancoRepository.findByCodSbif(request.codSbif())
				.orElseThrow(() -> catalogoInvalido("banco", request.codSbif())));
		pago.setMedioPago(medioPagoRepository.findByNombre(request.medioPago())
				.orElseThrow(() -> catalogoInvalido("medio de pago", request.medioPago())));
		pago.setTipoRecibo(tipoReciboRepository.findByNombre(request.tipoRecibo())
				.orElseThrow(() -> catalogoInvalido("tipo de recibo", request.tipoRecibo())));
		pago.setEmpresa(viaje.getSolicitante().getEmpresa());
		viaje.setPago(pago);
		return pago;
	}

	@Override
	// Encuentra el viaje del pago para incluir su folio en la respuesta.
	protected PagoDTOResponse aResponse(Pago pago) {
		String folio = viajeRepository.folioDePago(pago.getId())
				.orElseThrow(() -> new IllegalStateException("El pago no está asociado a un viaje"));
		return PagoDTOResponse.from(pago, folio);
	}

	@Override
	@Transactional
	// Guarda el pago y devuelve su relación con el folio del viaje recibido.
	public PagoDTOResponse crear(PagoDTORequest request) {
		Pago pago = pagoRepository.save(nuevaEntidad(request));
		return PagoDTOResponse.from(pago, request.folio());
	}

	@Transactional
	// Aplica transiciones manuales y cancela el viaje pendiente o asignado si se anula el pago.
	public PagoDTOResponse cambiarEstado(String hash, CambiarEstadoPagoDTORequest request) {
		// Bloquea primero viaje y luego pago para seguir un orden consistente entre operaciones.
		String claveViaje = viajeRepository.folioPorHashPago(hash)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		Viaje viaje = viajeRepository.bloquearPorFolio(claveViaje)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		Pago pago = pagoRepository.bloquearPorHash(hash)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		String actual = pago.getEstadoPago().getEstado();
		String nuevo = request.estado().toUpperCase(Locale.ROOT);
		// Los estados cerrados no se reabren; desde PAGADO solo se permite anular manualmente.
		boolean permitido = PENDIENTE.equals(actual) && List.of(PAGADO, RECHAZADO, ANULADO).contains(nuevo)
				|| PAGADO.equals(actual) && ANULADO.equals(nuevo);
		if (!permitido) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede pasar de " + actual + " a " + nuevo);
		}
		pago.setEstadoPago(estado(nuevo));
		if (PAGADO.equals(nuevo)) {
			pago.setFechaPago(LocalDateTime.now(clock).withNano(0));
		}
		String folio = viaje.getFolio();
		String token = viaje.getSolicitante().getUsuario().getTokenFcm();
		Map<String, String> datos = Map.of("tipo", "VIAJE", "folio", folio);
		// Anular el pago solo cancela el traslado mientras aún no haya empezado.
		if (ANULADO.equals(nuevo) && List.of(ViajeService.PENDIENTE, ViajeService.ASIGNADO)
				.contains(viaje.getEstado().getNombreEstado())) {
			viaje.setEstado(estadoSolicitudRepository.findByNombreEstado(ViajeService.CANCELADO)
					.orElseThrow(() -> new IllegalStateException("Falta el estado CANCELADO")));
			firebaseClient.notificar(token, "Viaje cancelado", "Tu viaje " + folio + " fue cancelado", datos);
			if (viaje.getConductor() != null) {
				firebaseClient.notificar(viaje.getConductor().getUsuario().getTokenFcm(),
						"Viaje cancelado", "El viaje " + folio + " fue cancelado", datos);
			}
		}
		String etiqueta = switch (nuevo) {
			case PAGADO -> "Pagado";
			case RECHAZADO -> "Rechazado";
			default -> "Anulado";
		};
		firebaseClient.notificar(token, "Pago del viaje " + folio, "Estado: " + etiqueta, datos);
		return PagoDTOResponse.from(pago, folio);
	}

	@Override
	@Transactional(readOnly = true)
	// Lista pagos ligados a viajes con los folios más altos primero.
	public List<PagoDTOResponse> listar() {
		return pagosPorFolioDescendente(viajeRepository.findByPagoIsNotNull());
	}

	@Transactional(readOnly = true)
	// Devuelve pagos de los viajes propios del cliente, sin incluir los de otras cuentas.
	public List<PagoDTOResponse> listarDeSolicitante(String correo) {
		Solicitante solicitante = solicitanteService.buscarOFallar(correo);
		return pagosPorFolioDescendente(viajeRepository.findBySolicitanteIdUsuario(solicitante.getIdUsuario()));
	}

	// Quita viajes sin pago y ordena por número de folio, no alfabéticamente.
	private List<PagoDTOResponse> pagosPorFolioDescendente(List<Viaje> viajes) {
		return viajes.stream()
				.filter(viaje -> viaje.getPago() != null)
				.sorted(Comparator.comparing(Viaje::getFolio, Reglas.FOLIO_POR_NUMERO).reversed())
				.map(viaje -> PagoDTOResponse.from(viaje.getPago(), viaje.getFolio()))
				.toList();
	}

	// Anula lo pendiente o devuelve la mitad de lo pagado, redondeada hacia abajo.
	void cancelarPorSolicitante(Pago pago) {
		String actual = pago.getEstadoPago().getEstado();
		if (PENDIENTE.equals(actual)) {
			pago.setEstadoPago(estado(ANULADO));
		} else if (PAGADO.equals(actual)) {
			// Los montos son enteros: un total impar devuelve la mitad sin fracciones de peso.
			pago.setMontoReembolsado(pago.getMonto() / 2);
			pago.setEstadoPago(estado(REEMBOLSADO));
		}
	}

	// En un viaje pagado vencido exige un monto de cero al total; en los otros casos toma el total.
	int reembolsoDelAdministrador(Pago pago, boolean vencido, Integer fijado) {
		if (!PAGADO.equals(pago.getEstadoPago().getEstado()) || !vencido) {
			return pago.getMonto();
		}
		if (fijado == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "montoReembolso: Es obligatorio.");
		}
		if (fijado < 0 || fijado > pago.getMonto()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"montoReembolso: Debe estar entre 0 y " + pago.getMonto() + ".");
		}
		return fijado;
	}

	// Anula pendientes o registra una devolución positiva; con cero conserva el pago como PAGADO.
	void cancelarPorAdministrador(Pago pago, int reembolso) {
		String actual = pago.getEstadoPago().getEstado();
		if (PENDIENTE.equals(actual)) {
			pago.setEstadoPago(estado(ANULADO));
		} else if (PAGADO.equals(actual) && reembolso > 0) {
			pago.setMontoReembolsado(reembolso);
			pago.setEstadoPago(estado(REEMBOLSADO));
		}
	}

	// Busca el estado del catálogo; si falta, los datos iniciales de la base están incompletos.
	private EstadoPago estado(String nombre) {
		return estadoPagoRepository.findByEstado(nombre)
				.orElseThrow(() -> new IllegalStateException("Falta el estado de pago " + nombre));
	}

	// Devuelve 400 si la opción no existe en el catálogo del servidor.
	private static ResponseStatusException catalogoInvalido(String catalogo, Object valor) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, "No existe el " + catalogo + " " + valor);
	}
}
