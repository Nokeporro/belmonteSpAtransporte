package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.dto.request.UsuarioDTORequest;
import cl.belmontespa.transporte.dto.response.UsuarioDTOResponse;
import cl.belmontespa.transporte.model.Usuario;
import cl.belmontespa.transporte.repository.AdministradorRepository;
import cl.belmontespa.transporte.repository.SolicitanteRepository;
import cl.belmontespa.transporte.repository.UsuarioRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
/**
 * Centraliza las cuentas y sus cambios de perfil y contraseña para todos los roles.
 */
public class UsuarioService extends CrudService<Usuario, String, UsuarioDTORequest, UsuarioDTOResponse> {

	private final UsuarioRepository usuarioRepository;
	private final AdministradorRepository administradorRepository;
	private final SolicitanteRepository solicitanteRepository;
	private final PasswordEncoder passwordEncoder;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public UsuarioService(UsuarioRepository usuarioRepository, AdministradorRepository administradorRepository,
			SolicitanteRepository solicitanteRepository, PasswordEncoder passwordEncoder) {
		this.usuarioRepository = usuarioRepository;
		this.administradorRepository = administradorRepository;
		this.solicitanteRepository = solicitanteRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<Usuario, Long> repositorio() {
		return usuarioRepository;
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<Usuario> buscar(String correo) {
		return usuarioRepository.findByCorreoIgnoreCase(correo);
	}

	@Override
	@Transactional
	// Bloquea la fila de la cuenta para coordinar cambios de perfil simultáneos.
	public UsuarioDTOResponse actualizar(String correo, UsuarioDTORequest request) {
		Usuario usuario = usuarioRepository.bloquearPorCorreo(correo)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		reemplazar(usuario, request);
		return aResponse(usuario);
	}

	@Transactional
	// Un Administrador fija la contraseña de un Solicitante o de otro Administrador; nada más cambia (RF21).
	// El destino se comprueba antes que la contraseña: sobre un Conductor o una cuenta inexistente es 404.
	public UsuarioDTOResponse fijarPassword(String correo, String password, String motivoInvalida) {
		Usuario usuario = usuarioRepository.bloquearPorCorreo(correo)
				.filter(u -> solicitanteRepository.existsById(u.getIdUsuario())
						|| administradorRepository.existsById(u.getIdUsuario()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		if (password == null || password.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password: Es obligatorio.");
		}
		if (motivoInvalida != null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password: " + motivoInvalida);
		}
		usuario.setPasswordHash(passwordEncoder.encode(password));
		return aResponse(usuario);
	}

	@Override
	// Mantiene fijo el correo y exige contraseña actual para establecer una nueva.
	protected void reemplazar(Usuario usuario, UsuarioDTORequest request) {
		if (!usuario.getCorreo().equalsIgnoreCase(request.correo())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "correo: Debe coincidir con el de la ruta.");
		}
		if (request.password() != null && !request.password().isBlank()) {
			String actual = request.passwordActual();
			if (actual == null || !passwordEncoder.matches(actual, usuario.getPasswordHash())) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "passwordActual: No coincide.");
			}
		}
		reemplazarDatos(usuario, request.nombre(), usuario.getCorreo(), request.telefono(), request.password());
	}

	@Override
	// Convierte el registro guardado al paquete de datos que se puede devolver a la app.
	protected UsuarioDTOResponse aResponse(Usuario usuario) {
		return UsuarioDTOResponse.from(usuario);
	}

	// Crea una cuenta con la huella BCrypt de su contraseña y obtiene la clave interna al guardar.
	Usuario nuevo(String nombre, String correo, String telefono, String password) {
		Usuario usuario = prepararAlta(nombre, correo, telefono, password);
		usuario.setPasswordHash(passwordEncoder.encode(password));
		return usuarioRepository.saveAndFlush(usuario);
	}

	// Exige contraseña inicial y correo no registrado antes de preparar la cuenta.
	private Usuario prepararAlta(String nombre, String correo, String telefono, String password) {
		if (password == null || password.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña es obligatoria");
		}
		if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
		}
		Usuario usuario = new Usuario();
		usuario.setNombre(nombre);
		usuario.setCorreo(correo);
		usuario.setTelefono(telefono);
		return usuario;
	}

	// Actualiza los datos y, si llega una contraseña nueva, reemplaza la anterior.
	void reemplazarDatos(Usuario usuario, String nombre, String correo, String telefono, String password) {
		if (!usuario.getCorreo().equalsIgnoreCase(correo) && usuarioRepository.existsByCorreoIgnoreCase(correo)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
		}
		usuario.setNombre(nombre);
		usuario.setCorreo(correo);
		usuario.setTelefono(telefono);
		if (password != null && !password.isBlank()) {
			usuario.setPasswordHash(passwordEncoder.encode(password));
		}
	}
}
