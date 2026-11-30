package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.CambiarEstadoPagoDTORequest;
import cl.belmontespa.transporte.dto.request.PagoDTORequest;
import cl.belmontespa.transporte.dto.response.PagoDTOResponse;
import cl.belmontespa.transporte.service.CrudService;
import cl.belmontespa.transporte.service.PagoService;
import cl.belmontespa.transporte.validation.Reglas;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/pagos")
/**
 * Expone pagos y estados; cuando consulta un cliente, limita los resultados a sus viajes.
 */
public class PagoController extends CrudController<PagoDTORequest, PagoDTOResponse> {

	private final PagoService pagoService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public PagoController(PagoService pagoService) {
		this.pagoService = pagoService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, PagoDTORequest, PagoDTOResponse> service() {
		return pagoService;
	}

	@Override
	// Rechaza claves con formato inválido como 404 antes de buscarlas en la base.
	protected void validarClave(String hash) {
		exigirFormato(Reglas.esHashPago(hash));
	}

	@Override
	// El solicitante solo consulta pagos propios; administración usa el listado completo.
	protected List<PagoDTOResponse> listarPara(Authentication auth, Map<String, String> filtros) {
		return tieneRol(auth, SOL) ? pagoService.listarDeSolicitante(auth.getName()) : pagoService.listar();
	}

	@Override
	// Aunque conozca la huella, el cliente no puede consultar un pago de otro solicitante.
	protected void exigirAcceso(String hash, PagoDTOResponse pago, Authentication auth) {
		if (tieneRol(auth, SOL) && pagoService.listarDeSolicitante(auth.getName()).stream()
				.noneMatch(propio -> propio.hash().equals(pago.hash()))) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN);
		}
	}

	@PostMapping("/{hash}/estado")
	// Recibe el cambio manual solicitado por administración y deja sus reglas al servicio.
	public PagoDTOResponse cambiarEstado(@PathVariable String hash,
			@Valid @RequestBody CambiarEstadoPagoDTORequest request) {
		return pagoService.cambiarEstado(hash, request);
	}
}
