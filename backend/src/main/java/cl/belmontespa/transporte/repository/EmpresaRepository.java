package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Empresa;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para empresas registradas por RUT.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

	// Busca una empresa por su RUT único para evitar registrarla dos veces.
	Optional<Empresa> findByRut(String rut);
}
