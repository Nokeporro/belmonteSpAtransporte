package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.dto.request.PasajeroDTORequest;
import cl.belmontespa.transporte.dto.response.PasajeroDTOResponse;
import cl.belmontespa.transporte.model.Pasajero;
import cl.belmontespa.transporte.repository.PasajeroRepository;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/**
 * Registra pasajeros sin guardar el documento original: usa una huella protegida con clave secreta.
 */
public class PasajeroService extends CrudService<Pasajero, String, PasajeroDTORequest, PasajeroDTOResponse> {

	private static final String HMAC = "HmacSHA256";

	private final PasajeroRepository pasajeroRepository;
	private final SecretKeySpec dniKey;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public PasajeroService(PasajeroRepository pasajeroRepository, @Value("${app.dni.secret}") String dniSecret) {
		this.pasajeroRepository = pasajeroRepository;
		this.dniKey = new SecretKeySpec(dniSecret.getBytes(StandardCharsets.UTF_8), HMAC);
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<Pasajero, Long> repositorio() {
		return pasajeroRepository;
	}

	@Override
	// Define el orden de lectura para que la lista se presente de forma estable.
	protected Sort orden() {
		return Sort.by("nombre", "dniHash");
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<Pasajero> buscar(String dniHash) {
		return pasajeroRepository.findByDniHash(dniHash);
	}

	@Override
	@Transactional
	// Valida documento y reutiliza su huella si existe, sin revelar el nombre ya registrado.
	public PasajeroDTOResponse crear(PasajeroDTORequest request) {
		cl.belmontespa.transporte.validation.Documento.normalizar(request.tipoDocumento(), request.dni());
		return pasajeroRepository.findByDniHash(hashDni(request.dni()))
				// Si el documento ya existía, devuelve solo la huella sin revelar el nombre registrado.
				.map(p -> new PasajeroDTOResponse(p.getDniHash(), null, null))
				.orElseGet(() -> super.crear(request));
	}

	@Override
	// Guarda nombre y huella protegida sin copiar el número original del documento.
	protected Pasajero nuevaEntidad(PasajeroDTORequest request) {
		Pasajero pasajero = new Pasajero();
		pasajero.setDniHash(hashDni(request.dni()));
		pasajero.setNombre(request.nombre());
		return pasajero;
	}

	@Override
	// Convierte el registro guardado al paquete de datos que se puede devolver a la app.
	protected PasajeroDTOResponse aResponse(Pasajero pasajero) {
		return PasajeroDTOResponse.from(pasajero);
	}

	// Limpia el documento y calcula HMAC-SHA256: una huella con clave secreta para reconocerlo sin guardarlo en claro.
	public String hashDni(String dni) {
		String normalizado = dni.replaceAll("[.\\-\\s]", "").toUpperCase(Locale.ROOT);
		try {
			Mac mac = Mac.getInstance(HMAC);
			mac.init(dniKey);
			byte[] hash = mac.doFinal(normalizado.getBytes(StandardCharsets.UTF_8));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("No se pudo calcular el hash del documento", e);
		}
	}
}
