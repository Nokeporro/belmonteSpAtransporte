package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.SolicitanteDTORequest;
import cl.belmontespa.transporte.dto.response.SolicitanteDTOResponse;
import cl.belmontespa.transporte.service.CrudService;
import cl.belmontespa.transporte.service.SolicitanteService;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/api/v1/solicitantes")
/**
 * Expone el registro de clientes y la aprobación o rechazo de cuentas por administración.
 */
public class SolicitanteController extends CrudController<SolicitanteDTORequest, SolicitanteDTOResponse> {

	private final SolicitanteService solicitanteService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public SolicitanteController(SolicitanteService solicitanteService) {
		this.solicitanteService = solicitanteService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, SolicitanteDTORequest, SolicitanteDTOResponse> service() {
		return solicitanteService;
	}

	@Override
	// Lee el filtro de aprobación enviado en la URL y lo valida en el servicio.
	protected List<SolicitanteDTOResponse> listarPara(Authentication auth, Map<String, String> filtros) {
		return solicitanteService.listarConEstado(filtros.get("estado"));
	}

	@PostMapping("/{correo}/aprobar")
	// Pide aprobar una cuenta pendiente; la ruta exige rol de administrador.
	public SolicitanteDTOResponse aprobar(@PathVariable String correo) {
		return solicitanteService.revisar(correo, true);
	}

	@PostMapping("/{correo}/rechazar")
	// Pide rechazar una cuenta pendiente; el servicio evita revisarla dos veces.
	public SolicitanteDTOResponse rechazar(@PathVariable String correo) {
		return solicitanteService.revisar(correo, false);
	}

	@Override
	// El cliente solo consulta su propia cuenta; administración puede revisar otras.
	protected void exigirAccesoPrevio(String correo, Authentication auth) {
		if (tieneRol(auth, SOL)) {
			exigirPropio(correo, auth);
		}
	}
}
