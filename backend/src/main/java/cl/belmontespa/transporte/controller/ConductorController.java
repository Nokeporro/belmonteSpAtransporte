package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.ConductorDTORequest;
import cl.belmontespa.transporte.dto.request.ActivoDTORequest;
import cl.belmontespa.transporte.dto.response.ConductorDTOResponse;
import cl.belmontespa.transporte.service.ConductorService;
import cl.belmontespa.transporte.service.CrudService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conductores")
/**
 * Expone altas, consultas y cambios administrativos de conductores; limita la consulta del conductor a sí mismo.
 */
public class ConductorController extends CrudController<ConductorDTORequest, ConductorDTOResponse> {

	private final ConductorService conductorService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public ConductorController(ConductorService conductorService) {
		this.conductorService = conductorService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, ConductorDTORequest, ConductorDTOResponse> service() {
		return conductorService;
	}

	@Override
	// Si consulta un conductor, exige que la ruta apunte a su propio correo.
	protected void exigirAccesoPrevio(String correo, Authentication auth) {
		if (tieneRol(auth, CON)) {
			exigirPropio(correo, auth);
		}
	}

	@PostMapping("/{correo}/activo")
	// Entrega al servicio la activación o baja solicitada por administración.
	public ConductorDTOResponse cambiarActivo(@PathVariable String correo, @Valid @RequestBody ActivoDTORequest request) {
		return conductorService.cambiarActivo(correo, request.activo());
	}

	@PutMapping("/{clave}")
	// Edita los datos del conductor identificado en la ruta; @Valid revisa el formulario.
	public ConductorDTOResponse actualizar(@PathVariable String clave, @Valid @RequestBody ConductorDTORequest request) {
		return conductorService.actualizar(clave, request);
	}
}
