package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Viaje;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a la base para viajes y sus relaciones con clientes, flota y pagos.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 * @EntityGraph carga las relaciones indicadas junto con el registro para preparar las respuestas.
 */
public interface ViajeRepository extends JpaRepository<Viaje, Long> {

	// Comprueba si el conductor tiene viajes en los estados indicados antes de permitir una baja.
	boolean existsByConductorIdUsuarioAndEstadoNombreEstadoIn(Long idUsuario, List<String> estados);
	// Comprueba si el vehículo tiene viajes en los estados indicados antes de permitir una baja.
	boolean existsByMovilIdMovilAndEstadoNombreEstadoIn(Long idMovil, List<String> estados);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select v from Viaje v where v.folio = :folio")
	// Busca el viaje por su folio público y bloquea la fila hasta confirmar o deshacer la operación.
	Optional<Viaje> bloquearPorFolio(@Param("folio") String folio);

	@Query("select v.folio from Viaje v where v.pago.hash = :hash")
	// Encuentra el viaje del pago antes de bloquear ambos registros en un orden consistente.
	Optional<String> folioPorHashPago(@Param("hash") String hash);

	// Vista pequeña de resultados: no carga viajes completos, solo los tres datos del resumen.
	interface ResumenConductor {
		// Clave del conductor al que pertenece este resumen de viajes.
		Long getIdConductor();
		// Cantidad de viajes actualmente ASIGNADO para ese conductor.
		Long getViajesAsignados();
		// Folio de su viaje EN_CURSO, o null si no tiene ninguno.
		String getFolioEnCurso();
	}

	@Query("""
			select v.conductor.idUsuario as idConductor,
			       sum(case when v.estado.nombreEstado = 'ASIGNADO' then 1 else 0 end) as viajesAsignados,
			       min(case when v.estado.nombreEstado = 'EN_CURSO' then v.folio else null end) as folioEnCurso
			from Viaje v
			where v.conductor.idUsuario in :conductores
			  and v.estado.nombreEstado in ('ASIGNADO', 'EN_CURSO')
			group by v.conductor.idUsuario
			""")
	// Cuenta asignados y localiza el viaje en curso de varios conductores en una sola consulta.
	List<ResumenConductor> resumirConductores(@Param("conductores") List<Long> conductores);

	@EntityGraph(attributePaths = {"estado", "solicitante.usuario", "solicitante.empresa",
			"origen.comuna.region", "destino.comuna.region", "conductor.usuario", "movil", "pago.estadoPago"})
	// Encuentra un viaje por su código público y carga las relaciones que necesita la respuesta.
	Optional<Viaje> findByFolio(String folio);

	@EntityGraph(attributePaths = {"estado", "solicitante.usuario", "solicitante.empresa",
			"origen.comuna.region", "destino.comuna.region", "conductor.usuario", "movil", "pago.estadoPago"})
	// Lee solo los viajes del solicitante indicado.
	List<Viaje> findBySolicitanteIdUsuario(Long idUsuario);

	@EntityGraph(attributePaths = {"estado", "solicitante.usuario", "solicitante.empresa",
			"origen.comuna.region", "destino.comuna.region", "conductor.usuario", "movil", "pago.estadoPago"})
	// Lee viajes de un estado para el filtro de administración.
	List<Viaje> findByEstadoNombreEstado(String nombreEstado);

	@EntityGraph(attributePaths = {"estado", "solicitante.usuario", "solicitante.empresa",
			"origen.comuna.region", "destino.comuna.region", "conductor.usuario", "movil", "pago.estadoPago"})
	// Lee viajes del conductor para su agenda y para comprobar cruces de horario.
	List<Viaje> findByConductorIdUsuario(Long idUsuario);

	@EntityGraph(attributePaths = {"estado"})
	// Lee viajes de un vehículo para validar disponibilidad o buscar el viaje de abordaje.
	List<Viaje> findByMovilIdMovil(Long idMovil);

	@Override
	@EntityGraph(attributePaths = {"estado", "solicitante.usuario", "solicitante.empresa",
			"origen.comuna.region", "destino.comuna.region", "conductor.usuario", "movil", "pago.estadoPago"})
	// Lee todos los registros; @EntityGraph indica qué relaciones se traen juntas para evitar consultas separadas.
	List<Viaje> findAll();

	@EntityGraph(attributePaths = {"pago.estadoPago"})
	// Devuelve solo viajes que ya tienen un registro de pago.
	List<Viaje> findByPagoIsNotNull();

	@Query("select v.folio from Viaje v where v.pago.id = :idPago")
	// Obtiene el folio del viaje asociado al número interno de un pago.
	Optional<String> folioDePago(@Param("idPago") Long idPago);
}
