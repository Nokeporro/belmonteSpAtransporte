package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.AdministradorDTORequest;
import cl.belmontespa.transporte.dto.response.AdministradorDTOResponse;
import cl.belmontespa.transporte.service.AdministradorService;
import cl.belmontespa.transporte.service.CrudService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/administradores")
/**
 * Expone las consultas y altas de administradores mediante el flujo común de CrudController.
 */
public class AdministradorController extends CrudController<AdministradorDTORequest, AdministradorDTOResponse> {

	private final AdministradorService administradorService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public AdministradorController(AdministradorService administradorService) {
		this.administradorService = administradorService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, AdministradorDTORequest, AdministradorDTOResponse> service() {
		return administradorService;
	}
}
