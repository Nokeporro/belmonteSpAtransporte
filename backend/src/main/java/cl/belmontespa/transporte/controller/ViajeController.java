package cl.belmontespa.transporte.controller;

import cl.belmontespa.transporte.dto.request.AsignarViajeDTORequest;
import cl.belmontespa.transporte.dto.request.CambiarEstadoViajeDTORequest;
import cl.belmontespa.transporte.dto.request.CancelarViajeDTORequest;
import cl.belmontespa.transporte.dto.request.RechazarViajeDTORequest;
import cl.belmontespa.transporte.dto.request.ViajeDTORequest;
import cl.belmontespa.transporte.dto.response.ViajeDTOResponse;
import cl.belmontespa.transporte.service.CrudService;
import cl.belmontespa.transporte.service.FiltroViajes;
import cl.belmontespa.transporte.service.ViajeService;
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
@RequestMapping("/api/v1/viajes")
/**
 * Recibe acciones sobre viajes y elige el flujo según el rol autenticado. Las reglas concretas viven en ViajeService.
 */
public class ViajeController extends CrudController<ViajeDTORequest, ViajeDTOResponse> {

	private final ViajeService viajeService;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public ViajeController(ViajeService viajeService) {
		this.viajeService = viajeService;
	}

	@Override
	// Conecta las rutas heredadas con el servicio que contiene las reglas de este recurso.
	protected CrudService<?, String, ViajeDTORequest, ViajeDTOResponse> service() {
		return viajeService;
	}

	@Override
	// Rechaza claves con formato inválido como 404 antes de buscarlas en la base.
	protected void validarClave(String folio) {
		exigirFormato(Reglas.esFolio(folio));
	}

	@Override
	// Elige viajes propios, agenda del conductor o listado administrativo según el rol.
	protected List<ViajeDTOResponse> listarPara(Authentication auth, Map<String, String> filtros) {
		FiltroViajes filtro = FiltroViajes.de(filtros);
		if (tieneRol(auth, SOL)) {
			return viajeService.listarDeSolicitante(auth.getName(), filtro);
		}
		if (tieneRol(auth, CON)) {
			return viajeService.listarDelConductor(auth.getName(), filtro).stream()
					.map(viaje -> paraRol(viaje, auth)).toList();
		}
		return viajeService.listarDelAdministrador(filtro);
	}

	@Override
	// Oculta los campos de pago en las respuestas dirigidas al conductor.
	protected ViajeDTOResponse paraRol(ViajeDTOResponse viaje, Authentication auth) {
		return tieneRol(auth, CON) ? viaje.sinPago() : viaje;
	}

	@Override
	// Comprueba que el solicitante sea dueño o que el conductor sea el asignado al viaje.
	protected void exigirAcceso(String folio, ViajeDTOResponse viaje, Authentication auth) {
		if (tieneRol(auth, SOL)) {
			exigirPropio(viaje.correoSolicitante(), auth);
		} else if (tieneRol(auth, CON)) {
			exigirPropio(viaje.correoConductor(), auth);
		}
	}

	@Override
	// Vincula el nuevo viaje al correo de la sesión para que el cliente no elija otro dueño.
	protected ViajeDTOResponse crearPara(ViajeDTORequest request, Authentication auth) {
		return viajeService.crear(request, auth.getName());
	}

	@PostMapping("/{folio}/asignar")
	// Recibe conductor y vehículo; el servicio valida que puedan realizar el viaje.
	public ViajeDTOResponse asignar(@PathVariable String folio, @Valid @RequestBody AsignarViajeDTORequest request) {
		return viajeService.asignar(folio, request);
	}

	@PostMapping("/{folio}/estado")
	// Pasa la identidad real del conductor y devuelve el viaje sin datos de pago.
	public ViajeDTOResponse cambiarEstado(@PathVariable String folio,
			@Valid @RequestBody CambiarEstadoViajeDTORequest request, Authentication auth) {
		return paraRol(viajeService.cambiarEstado(folio, request, auth.getName()), auth);
	}

	@PostMapping("/{folio}/rechazar")
	// Pasa el motivo y el conductor autenticado para devolver la asignación a pendientes.
	public ViajeDTOResponse rechazar(@PathVariable String folio,
			@Valid @RequestBody RechazarViajeDTORequest request, Authentication auth) {
		return paraRol(viajeService.rechazar(folio, request, auth.getName()), auth);
	}

	@PostMapping("/{folio}/cancelar")
	// Distingue cancelación del dueño de la administrativa, que debe traer un motivo.
	public ViajeDTOResponse cancelar(@PathVariable String folio,
			@Valid @RequestBody(required = false) CancelarViajeDTORequest request, Authentication auth) {
		if (!tieneRol(auth, ADM)) {
			return viajeService.cancelar(folio, auth.getName());
		}
		if (request == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "motivo: Es obligatorio.");
		}
		return viajeService.cancelarPorAdministrador(folio, request);
	}
}
