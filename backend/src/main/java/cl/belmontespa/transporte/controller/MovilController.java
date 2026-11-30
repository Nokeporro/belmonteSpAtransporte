package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.MovilDTORequest;
import cl.belmontespa.transporte.dto.request.ActivoDTORequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import cl.belmontespa.transporte.dto.response.MovilDTOResponse;
import cl.belmontespa.transporte.service.CrudService;
import cl.belmontespa.transporte.service.MovilService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/moviles")
/**
 * Expone el registro de vehículos, sus consultas y la activación o desactivación administrativa.
 */
public class MovilController extends CrudController<MovilDTORequest, MovilDTOResponse> {

	private final MovilService movilService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public MovilController(MovilService movilService) {
		this.movilService = movilService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, MovilDTORequest, MovilDTOResponse> service() {
		return movilService;
	}

	@PostMapping("/{patente}/activo")
	// Entrega la baja o reactivación al servicio, que verifica si el vehículo tiene viajes pendientes.
	public MovilDTOResponse cambiarActivo(@PathVariable String patente, @Valid @RequestBody ActivoDTORequest request) {
		return movilService.cambiarActivo(patente, request.activo());
	}
}
