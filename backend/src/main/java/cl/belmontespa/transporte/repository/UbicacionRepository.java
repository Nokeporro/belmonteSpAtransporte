package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Comuna;
import cl.belmontespa.transporte.model.Ubicacion;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a la base para lugares del recorrido con dirección y coordenadas.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface UbicacionRepository extends JpaRepository<Ubicacion, Long> {

	// Reconoce el mismo lugar por dirección, comuna y coordenadas para reutilizarlo.
	Optional<Ubicacion> findByDireccionAndComunaAndLatitudAndLongitud(
			String direccion, Comuna comuna, BigDecimal latitud, BigDecimal longitud);
}
