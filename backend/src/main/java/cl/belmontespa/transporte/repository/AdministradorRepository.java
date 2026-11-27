package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Administrador;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para cuentas con rol administrador.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface AdministradorRepository extends JpaRepository<Administrador, Long> {

	// Busca por correo de la cuenta, sin distinguir mayúsculas de minúsculas.
	Optional<Administrador> findByUsuarioCorreoIgnoreCase(String correo);
}
