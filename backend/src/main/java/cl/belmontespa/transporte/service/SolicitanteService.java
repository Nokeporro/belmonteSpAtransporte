package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.client.EmailClient;
import cl.belmontespa.transporte.client.FirebaseClient;
import cl.belmontespa.transporte.dto.request.SolicitanteDTORequest;
import cl.belmontespa.transporte.dto.response.SolicitanteDTOResponse;
import cl.belmontespa.transporte.model.EstadoSolicitante;
import cl.belmontespa.transporte.model.Solicitante;
import cl.belmontespa.transporte.repository.EstadoSolicitanteRepository;
import cl.belmontespa.transporte.repository.AdministradorRepository;
import cl.belmontespa.transporte.repository.SolicitanteRepository;
import cl.belmontespa.transporte.repository.UsuarioRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
/**
 * Registra clientes y revisa las nuevas cuentas de empresas existentes antes de permitirles entrar.
 */
public class SolicitanteService
		extends CrudService<Solicitante, String, SolicitanteDTORequest, SolicitanteDTOResponse> {

	static final String APROBADO = "APROBADO";

	private final SolicitanteRepository solicitanteRepository;
	private final EstadoSolicitanteRepository estadoSolicitanteRepository;
	private final UsuarioService usuarioService;
	private final EmpresaService empresaService;
	private final UsuarioRepository usuarioRepository;
	private final EmailClient emailClient;
	private final FirebaseClient firebaseClient;
	private final AdministradorRepository administradorRepository;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public SolicitanteService(SolicitanteRepository solicitanteRepository,
			EstadoSolicitanteRepository estadoSolicitanteRepository, UsuarioService usuarioService,
			EmpresaService empresaService, UsuarioRepository usuarioRepository, EmailClient emailClient,
			FirebaseClient firebaseClient, AdministradorRepository administradorRepository) {
		this.solicitanteRepository = solicitanteRepository;
		this.estadoSolicitanteRepository = estadoSolicitanteRepository;
		this.usuarioService = usuarioService;
		this.empresaService = empresaService;
		this.usuarioRepository = usuarioRepository;
		this.emailClient = emailClient;
		this.firebaseClient = firebaseClient;
		this.administradorRepository = administradorRepository;
	}

	@Override
	@Transactional
	// Guarda la cuenta y avisa a administración si requiere revisión.
	public SolicitanteDTOResponse crear(SolicitanteDTORequest request) {
		Solicitante solicitante = solicitanteRepository.saveAndFlush(nuevaEntidad(request));
		if ("PENDIENTE".equals(solicitante.getEstadoSolicitante().getEstado())) {
			AvisosAdministracion.notificar(administradorRepository, firebaseClient,
					"Cuenta por aprobar", "Hay una cuenta nueva por revisar", Map.of("tipo", "CUENTAS"));
		}
		return aResponse(solicitante);
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<Solicitante, Long> repositorio() {
		return solicitanteRepository;
	}

	@Override
	// Define el orden de lectura para que la lista se presente de forma estable.
	protected Sort orden() {
		return Sort.by("usuario.nombre", "usuario.correo");
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<Solicitante> buscar(String correo) {
		return solicitanteRepository.findByUsuarioCorreoIgnoreCase(correo);
	}

	@Override
	// Una empresa existente deja la cuenta pendiente; la primera cuenta de una empresa nueva queda aprobada.
	protected Solicitante nuevaEntidad(SolicitanteDTORequest request) {
		Solicitante solicitante = new Solicitante();
		// Recuerda si la empresa existía antes de crear o reutilizar su registro.
		boolean existente = empresaService.existe(request.rutEmpresa());
		solicitante.setUsuario(usuarioService.nuevo(
				request.nombre(), request.correo(), request.telefono(), request.password()));
		solicitante.setEmpresa(empresaService.obtenerOCrear(request.razonSocial(), request.rutEmpresa()));
		solicitante.setEstadoSolicitante(estado(existente ? "PENDIENTE" : APROBADO));
		return solicitante;
	}

	@Override
	// Convierte el registro guardado al paquete de datos que se puede devolver a la app.
	protected SolicitanteDTOResponse aResponse(Solicitante solicitante) {
		return SolicitanteDTOResponse.from(solicitante);
	}

	@Transactional(readOnly = true)
	// Valida el filtro de aprobación y devuelve las cuentas correspondientes en orden estable.
	public List<SolicitanteDTOResponse> listarConEstado(String filtro) {
		if (filtro == null || filtro.isBlank()) return listar();
		String nombre = filtro.strip();
		if (!List.of("PENDIENTE", APROBADO, "RECHAZADO").contains(nombre)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "estado: Debe ser PENDIENTE, APROBADO o RECHAZADO.");
		}
		return solicitanteRepository.findByEstadoSolicitanteEstado(nombre, orden()).stream().map(this::aResponse).toList();
	}

	@Transactional
	// Aprueba o rechaza solo cuentas pendientes y programa el correo con el resultado.
	public SolicitanteDTOResponse revisar(String correo, boolean aprobado) {
		var usuario = usuarioRepository.bloquearPorCorreo(correo)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		Solicitante solicitante = solicitanteRepository.findById(usuario.getIdUsuario())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		if (!"PENDIENTE".equals(solicitante.getEstadoSolicitante().getEstado())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta ya fue revisada.");
		}
		solicitante.setEstadoSolicitante(estado(aprobado ? APROBADO : "RECHAZADO"));
		emailClient.enviarCuentaRevisada(usuario.getCorreo(), usuario.getNombre(), solicitante.getEmpresa().getRazonSocial(), aprobado);
		return aResponse(solicitante);
	}

	// Busca el estado del catálogo; si falta, los datos iniciales de la base están incompletos.
	private EstadoSolicitante estado(String nombre) {
		return estadoSolicitanteRepository.findByEstado(nombre)
				.orElseThrow(() -> new IllegalStateException("Falta el estado de solicitante " + nombre));
	}
}
