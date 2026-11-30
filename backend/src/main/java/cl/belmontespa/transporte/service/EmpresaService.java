package cl.belmontespa.transporte.service;

import cl.belmontespa.transporte.dto.response.EmpresaDTOResponse;
import cl.belmontespa.transporte.model.Empresa;
import cl.belmontespa.transporte.repository.EmpresaRepository;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;

@Service
/**
 * Consulta empresas y las reutiliza por RUT cuando un solicitante se registra.
 */
public class EmpresaService extends CrudService<Empresa, String, Void, EmpresaDTOResponse> {

	private final EmpresaRepository empresaRepository;

	// Spring entrega las dependencias compartidas al crear el servicio durante el inicio del backend.
	public EmpresaService(EmpresaRepository empresaRepository) {
		this.empresaRepository = empresaRepository;
	}

	@Override
	// Indica qué acceso a la base debe usar el flujo compartido de CrudService.
	protected JpaRepository<Empresa, Long> repositorio() {
		return empresaRepository;
	}

	@Override
	// Define el orden de lectura para que la lista se presente de forma estable.
	protected Sort orden() {
		return Sort.by("razonSocial", "rut");
	}

	@Override
	// Traduce la clave pública de la API a una búsqueda; Optional expresa que puede no existir.
	protected Optional<Empresa> buscar(String rut) {
		return empresaRepository.findByRut(rut);
	}

	@Override
	// Convierte el registro guardado al paquete de datos que se puede devolver a la app.
	protected EmpresaDTOResponse aResponse(Empresa empresa) {
		return EmpresaDTOResponse.from(empresa);
	}

	// Permite saber si una cuenta requiere revisión por pertenecer a una empresa ya registrada.
	boolean existe(String rut) {
		return empresaRepository.findByRut(rut).isPresent();
	}

	// Reutiliza el RUT existente; guarda una nueva empresa solo si ese RUT aún no existe.
	Empresa obtenerOCrear(String razonSocial, String rut) {
		return empresaRepository.findByRut(rut)
				.orElseGet(() -> empresaRepository.save(nueva(razonSocial, rut)));
	}

	// Prepara razón social y RUT de la empresa que se guardará.
	private Empresa nueva(String razonSocial, String rut) {
		Empresa empresa = new Empresa();
		empresa.setRazonSocial(razonSocial);
		empresa.setRut(rut);
		return empresa;
	}
}
