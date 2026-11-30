package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.response.EmpresaDTOResponse;
import cl.belmontespa.transporte.service.CrudService;
import cl.belmontespa.transporte.service.EmpresaService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/empresas")
/**
 * Expone empresas solo para consulta; su creación se resuelve durante el registro de solicitantes.
 */
public class EmpresaController extends LecturaController<EmpresaDTOResponse> {

	private final EmpresaService empresaService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public EmpresaController(EmpresaService empresaService) {
		this.empresaService = empresaService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, ?, EmpresaDTOResponse> service() {
		return empresaService;
	}
}
