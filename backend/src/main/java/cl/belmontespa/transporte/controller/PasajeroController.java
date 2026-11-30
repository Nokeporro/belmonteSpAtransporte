package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.PasajeroDTORequest;
import cl.belmontespa.transporte.dto.response.PasajeroDTOResponse;
import cl.belmontespa.transporte.service.CrudService;
import cl.belmontespa.transporte.service.PasajeroService;
import cl.belmontespa.transporte.validation.Reglas;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pasajeros")
/**
 * Registra pasajeros por documento protegido y diferencia un alta nueva de un documento ya conocido.
 */
public class PasajeroController extends CrudController<PasajeroDTORequest, PasajeroDTOResponse> {

	private final PasajeroService pasajeroService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public PasajeroController(PasajeroService pasajeroService) {
		this.pasajeroService = pasajeroService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, PasajeroDTORequest, PasajeroDTOResponse> service() {
		return pasajeroService;
	}

	@Override
	// Un documento existente devuelve solo su huella y 200; un pasajero nuevo devuelve 201.
	protected org.springframework.http.HttpStatus estadoCreacion(PasajeroDTOResponse respuesta) {
		return respuesta.nombre() == null ? org.springframework.http.HttpStatus.OK : org.springframework.http.HttpStatus.CREATED;
	}

	@Override
	// Rechaza claves con formato inválido como 404 antes de buscarlas en la base.
	protected void validarClave(String dniHash) {
		exigirFormato(Reglas.esDniHash(dniHash));
	}
}
