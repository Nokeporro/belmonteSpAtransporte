package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.AbordajeDTORequest;
import cl.belmontespa.transporte.dto.response.AbordajeDTOResponse;
import cl.belmontespa.transporte.service.AbordajeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/abordajes")
/**
 * Recibe la subida de un pasajero sin exigir cuenta; valida los datos y delega la búsqueda al servicio.
 */
public class AbordajeController {

	private final AbordajeService abordajeService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public AbordajeController(AbordajeService abordajeService) {
		this.abordajeService = abordajeService;
	}

	@PostMapping
	// @Valid revisa los campos recibidos antes de registrar la subida en el servicio.
	public AbordajeDTOResponse registrar(@Valid @RequestBody AbordajeDTORequest request) {
		return abordajeService.registrar(request);
	}
}
