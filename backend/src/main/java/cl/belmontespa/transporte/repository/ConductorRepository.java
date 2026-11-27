package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Conductor;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

/**
 * Acceso a la base para conductores y datos de su cuenta.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 * @EntityGraph carga las relaciones indicadas junto con el registro para preparar las respuestas.
 */
public interface ConductorRepository extends JpaRepository<Conductor, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Conductor c join c.usuario u where lower(u.correo) = lower(:correo)")
	// Busca por correo y bloquea la fila hasta terminar la transacción para coordinar modificaciones simultáneas.
	Optional<Conductor> bloquearPorCorreo(String correo);

	@EntityGraph(attributePaths = {"usuario", "estadoConductor"})
	// Busca por correo de la cuenta, sin distinguir mayúsculas de minúsculas.
	Optional<Conductor> findByUsuarioCorreoIgnoreCase(String correo);

	@Override
	@EntityGraph(attributePaths = {"usuario", "estadoConductor"})
	// Lee todos los registros; @EntityGraph indica qué relaciones se traen juntas para evitar consultas separadas.
	List<Conductor> findAll(Sort sort);
}
