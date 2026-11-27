package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.config.JwtProvider;
import cl.belmontespa.transporte.dto.request.LoginDTORequest;
import cl.belmontespa.transporte.dto.request.RecuperarPasswordDTORequest;
import cl.belmontespa.transporte.dto.response.LoginDTOResponse;
import cl.belmontespa.transporte.dto.response.PasswordTemporalDTOResponse;
import cl.belmontespa.transporte.model.Usuario;
import cl.belmontespa.transporte.repository.AdministradorRepository;
import cl.belmontespa.transporte.repository.ConductorRepository;
import cl.belmontespa.transporte.repository.SolicitanteRepository;
import cl.belmontespa.transporte.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
/**
 * Comprueba credenciales y emite el pase de acceso JWT con el rol que corresponde a la cuenta.
 */
public class AuthService {

	private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
	private static final int LARGO_PASSWORD_TEMPORAL = 12;

	private final UsuarioRepository usuarioRepository;
	private final AdministradorRepository administradorRepository;
	private final ConductorRepository conductorRepository;
	private final SolicitanteRepository solicitanteRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtProvider jwtProvider;
	private final Clock clock;
	private final long horasPasswordTemporal;
	private final SecureRandom random = new SecureRandom();

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public AuthService(UsuarioRepository usuarioRepository, AdministradorRepository administradorRepository,
			ConductorRepository conductorRepository, SolicitanteRepository solicitanteRepository,
			PasswordEncoder passwordEncoder, JwtProvider jwtProvider, Clock clock,
			@Value("${app.password-temporal.horas:24}") long horasPasswordTemporal) {
		this.usuarioRepository = usuarioRepository;
		this.administradorRepository = administradorRepository;
		this.conductorRepository = conductorRepository;
		this.solicitanteRepository = solicitanteRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtProvider = jwtProvider;
		this.clock = clock;
		this.horasPasswordTemporal = horasPasswordTemporal;
	}

	@Transactional
	// Valida contraseña, rol, actividad y aprobación, y devuelve un JWT con permisos y duración limitada.
	public LoginDTOResponse login(LoginDTORequest request) {
		Usuario usuario = usuarioRepository.bloquearPorCorreo(request.correo())
				.filter(u -> contrasenaValida(request.password(), u))
				.orElseThrow(AuthService::credencialesInvalidas);
		String rol = rol(usuario.getIdUsuario());
		// Si no coincide con la habitual, la validación previa ya comprobó una temporal vigente.
		boolean temporal = !passwordEncoder.matches(request.password(), usuario.getPasswordHash());
		if ("CONDUCTOR".equals(rol) && (temporal || !conductorRepository.findById(usuario.getIdUsuario()).orElseThrow().isActivo())) {
			throw credencialesInvalidas();
		}
		if ("SOLICITANTE".equals(rol)) {
			String estado = solicitanteRepository.findById(usuario.getIdUsuario()).orElseThrow().getEstadoSolicitante().getEstado();
			if (!"APROBADO".equals(estado)) {
				throw new ResponseStatusException(HttpStatus.FORBIDDEN, "PENDIENTE".equals(estado)
						? "Tu cuenta espera la aprobación de un Administrador."
						: "Tu cuenta no fue aprobada. Contacta a Belmonte SpA.");
			}
		}
		// Entrar con la habitual deja de aceptar cualquier contraseña temporal anterior.
		if (!temporal) {
			usuario.setPasswordTemporalHash(null);
			usuario.setPasswordTemporalExpira(null);
		}
		if (request.tokenFcm() != null && !request.tokenFcm().isBlank()) {
			asignarTokenFcm(usuario, request.tokenFcm());
		}
		return new LoginDTOResponse(jwtProvider.generar(usuario.getCorreo(), rol, temporal), "Bearer",
				jwtProvider.getExpirationSeconds(), usuario.getCorreo(), rol, temporal);
	}

	@Transactional
	// Actualiza el destino de avisos del usuario autenticado dentro de una operación protegida.
	public void registrarTokenFcm(String correo, String tokenFcm) {
		Usuario usuario = usuarioRepository.bloquearPorCorreo(correo)
				.orElseThrow(AuthService::credencialesInvalidas);
		asignarTokenFcm(usuario, tokenFcm);
	}

	// Quita el token de otras cuentas antes de guardarlo para evitar avisos cruzados en un mismo dispositivo.
	private void asignarTokenFcm(Usuario usuario, String tokenFcm) {
		usuarioRepository.quitarTokenFcm(tokenFcm, usuario.getIdUsuario());
		usuario.setTokenFcm(tokenFcm);
	}

	@Transactional
	// Retira el destino de avisos; el JWT sigue siendo válido hasta que vence.
	public void logout(String correo) {
		usuarioRepository.findByCorreoIgnoreCase(correo).ifPresent(u -> u.setTokenFcm(null));
	}

	@Transactional
	// Genera una temporal solo para solicitantes o administradores y entrega su texto para comunicarlo.
	public PasswordTemporalDTOResponse recuperarPassword(RecuperarPasswordDTORequest request) {
		Usuario usuario = usuarioRepository.bloquearPorCorreo(request.correo())
				.filter(u -> solicitanteRepository.existsById(u.getIdUsuario())
						|| administradorRepository.existsById(u.getIdUsuario()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		String passwordTemporal = passwordTemporal();
		// La base recibe solo la huella; el texto se entrega al administrador para que lo comunique.
		usuario.setPasswordTemporalHash(passwordEncoder.encode(passwordTemporal));
		usuario.setPasswordTemporalExpira(LocalDateTime.now(clock).plusHours(horasPasswordTemporal).withNano(0));
		return new PasswordTemporalDTOResponse(usuario.getCorreo(), passwordTemporal, usuario.getPasswordTemporalExpira());
	}

	// Acepta la contraseña habitual o una temporal cuya fecha aún no haya vencido.
	private boolean contrasenaValida(String password, Usuario usuario) {
		if (passwordEncoder.matches(password, usuario.getPasswordHash())) {
			return true;
		}
		return usuario.getPasswordTemporalHash() != null
				&& usuario.getPasswordTemporalExpira() != null
				&& usuario.getPasswordTemporalExpira().isAfter(LocalDateTime.now(clock))
				&& passwordEncoder.matches(password, usuario.getPasswordTemporalHash());
	}

	// Obtiene permisos de las tablas del servidor; una cuenta sin rol válido no puede entrar.
	private String rol(Long idUsuario) {
		if (administradorRepository.existsById(idUsuario)) {
			return "ADMINISTRADOR";
		}
		if (conductorRepository.existsById(idUsuario)) {
			return "CONDUCTOR";
		}
		if (solicitanteRepository.existsById(idUsuario)) {
			return "SOLICITANTE";
		}
		throw credencialesInvalidas();
	}

	// Elige doce caracteres con un generador seguro y evita caracteres parecidos que se puedan confundir.
	private String passwordTemporal() {
		StringBuilder password = new StringBuilder(LARGO_PASSWORD_TEMPORAL);
		for (int i = 0; i < LARGO_PASSWORD_TEMPORAL; i++) {
			password.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
		}
		return password.toString();
	}

	// Usa el mismo 401 para cuenta inexistente, contraseña incorrecta o conductor no habilitado.
	private static ResponseStatusException credencialesInvalidas() {
		return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
	}
}
