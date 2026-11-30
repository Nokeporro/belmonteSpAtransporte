package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.DetalleMovilConductor;
import cl.belmontespa.transporte.model.DetalleMovilConductorId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;

/**
 * Acceso a la base para habilitaciones de conductores para vehículos.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 * @EntityGraph carga las relaciones indicadas junto con el registro para preparar las respuestas.
 */
public interface DetalleMovilConductorRepository
		extends JpaRepository<DetalleMovilConductor, DetalleMovilConductorId> {

	// Busca la pareja exacta vehículo-conductor para reutilizar una habilitación existente.
	Optional<DetalleMovilConductor> findByMovilPatenteAndConductorUsuarioCorreoIgnoreCase(
			String patente, String correo);

	@EntityGraph(attributePaths = {"movil.estadoMovil", "conductor.usuario", "conductor.estadoConductor"})
	@Query("""
			select d from DetalleMovilConductor d
			where (:patente is null or d.movil.patente = :patente)
			and (:correo is null or lower(d.conductor.usuario.correo) = :correo)
			order by d.movil.patente, d.conductor.usuario.nombre, d.conductor.usuario.correo
			""")
	// Aplica patente o correo solo si se enviaron y ordena por vehículo y nombre del conductor.
	List<DetalleMovilConductor> filtrar(String patente, String correo);

	// Consulta todas las habilitaciones de un conductor.
	List<DetalleMovilConductor> findByIdUsuario(Long idUsuario);
}
