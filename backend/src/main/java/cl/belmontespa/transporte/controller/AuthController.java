package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.LoginDTORequest;
import cl.belmontespa.transporte.dto.response.LoginDTOResponse;
import cl.belmontespa.transporte.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
/**
 * Recibe el inicio de sesión. Cerrar sesión ocurre solo en la app: el servidor no guarda sesiones.
 */
public class AuthController {

	private final AuthService authService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	// Recibe correo y contraseña y devuelve el resultado del acceso.
	public LoginDTOResponse login(@Valid @RequestBody LoginDTORequest request) {
		return authService.login(request);
	}
}
