package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.LoginDTORequest;
import cl.belmontespa.transporte.dto.request.RecuperarPasswordDTORequest;
import cl.belmontespa.transporte.dto.request.TokenFcmDTORequest;
import cl.belmontespa.transporte.dto.response.LoginDTOResponse;
import cl.belmontespa.transporte.dto.response.PasswordTemporalDTOResponse;
import cl.belmontespa.transporte.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
/**
 * Recibe las acciones de sesión: entrar, salir, renovar el destino de avisos y generar contraseñas temporales.
 */
public class AuthController {

	private final AuthService authService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	// Recibe correo, contraseña y token opcional del dispositivo y devuelve el resultado del acceso.
	public LoginDTOResponse login(@Valid @RequestBody LoginDTORequest request) {
		return authService.login(request);
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	// Usa la cuenta del JWT, no un correo enviado por el cliente, y responde sin contenido.
	public void logout(org.springframework.security.core.Authentication auth) {
		authService.logout(auth.getName());
	}

	@PostMapping("/recuperar-password")
	// Genera una temporal para la cuenta indicada; SecurityConfig reserva la ruta al administrador.
	public PasswordTemporalDTOResponse recuperarPassword(@Valid @RequestBody RecuperarPasswordDTORequest request) {
		return authService.recuperarPassword(request);
	}

	@PostMapping("/token-fcm")
	// Actualiza el destino de avisos de la cuenta identificada por el JWT actual.
	public void registrarTokenFcm(org.springframework.security.core.Authentication auth,
			@Valid @RequestBody TokenFcmDTORequest request) {
		authService.registrarTokenFcm(auth.getName(), request.tokenFcm());
	}
}
