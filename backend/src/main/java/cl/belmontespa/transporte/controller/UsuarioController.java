package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.UsuarioDTORequest;
import cl.belmontespa.transporte.dto.response.UsuarioDTOResponse;
import cl.belmontespa.transporte.service.CrudService;
import cl.belmontespa.transporte.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios")
/**
 * Permite consultar y editar el perfil propio; un administrador, además, fija la contraseña de otras cuentas.
 */
public class UsuarioController extends LecturaController<UsuarioDTOResponse> {

	private final UsuarioService usuarioService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public UsuarioController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, ?, UsuarioDTOResponse> service() {
		return usuarioService;
	}

	@Override
	// La ruta de listado del perfil devuelve únicamente la cuenta de la sesión actual.
	protected List<UsuarioDTOResponse> listarPara(Authentication auth, Map<String, String> filtros) {
		return List.of(usuarioService.obtener(auth.getName()));
	}

	@Override
	// Exige que el correo de la ruta coincida con la cuenta autenticada.
	protected void exigirAccesoPrevio(String correo, Authentication auth) {
		exigirPropio(correo, auth);
	}

	@PutMapping("/{clave}")
	@PreAuthorize("#clave.equalsIgnoreCase(authentication.name) or hasRole('ADMINISTRADOR')")
	// La cuenta propia exige el formulario completo. Sobre otra, el Administrador solo fija la contraseña (RF21):
	// BindingResult deja revisar los errores después de saber de quién es la cuenta.
	public UsuarioDTOResponse actualizar(@PathVariable String clave, @Valid @RequestBody UsuarioDTORequest request,
			BindingResult errores, Authentication auth) throws BindException {
		if (!clave.equalsIgnoreCase(auth.getName())) {
			FieldError password = errores.getFieldError("password");
			return usuarioService.fijarPassword(clave, request.password(),
					password == null ? null : password.getDefaultMessage());
		}
		if (errores.hasErrors()) {
			throw new BindException(errores);
		}
		return usuarioService.actualizar(clave, request);
	}
}
