package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.config.JwtProvider;
import cl.belmontespa.transporte.dto.request.LoginDTORequest;
import cl.belmontespa.transporte.dto.response.LoginDTOResponse;
import cl.belmontespa.transporte.model.Usuario;
import cl.belmontespa.transporte.repository.AdministradorRepository;
import cl.belmontespa.transporte.repository.ConductorRepository;
import cl.belmontespa.transporte.repository.SolicitanteRepository;
import cl.belmontespa.transporte.repository.UsuarioRepository;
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

	private final UsuarioRepository usuarioRepository;
	private final AdministradorRepository administradorRepository;
	private final ConductorRepository conductorRepository;
	private final SolicitanteRepository solicitanteRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtProvider jwtProvider;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public AuthService(UsuarioRepository usuarioRepository, AdministradorRepository administradorRepository,
			ConductorRepository conductorRepository, SolicitanteRepository solicitanteRepository,
			PasswordEncoder passwordEncoder, JwtProvider jwtProvider) {
		this.usuarioRepository = usuarioRepository;
		this.administradorRepository = administradorRepository;
		this.conductorRepository = conductorRepository;
		this.solicitanteRepository = solicitanteRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtProvider = jwtProvider;
	}

	@Transactional
	// Valida contraseña, rol, actividad y aprobación, y devuelve un JWT con permisos y duración limitada.
	public LoginDTOResponse login(LoginDTORequest request) {
		Usuario usuario = usuarioRepository.bloquearPorCorreo(request.correo())
				.filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
				.orElseThrow(AuthService::credencialesInvalidas);
		String rol = rol(usuario.getIdUsuario());
		if ("CONDUCTOR".equals(rol) && !conductorRepository.findById(usuario.getIdUsuario()).orElseThrow().isActivo()) {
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
		if (request.tokenFcm() != null && !request.tokenFcm().isBlank()) {
			asignarTokenFcm(usuario, request.tokenFcm());
		}
		return new LoginDTOResponse(jwtProvider.generar(usuario.getCorreo(), rol), "Bearer",
				jwtProvider.getExpirationSeconds(), usuario.getCorreo(), rol);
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

	// Usa el mismo 401 para cuenta inexistente, contraseña incorrecta o conductor no habilitado.
	private static ResponseStatusException credencialesInvalidas() {
		return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
	}
}
