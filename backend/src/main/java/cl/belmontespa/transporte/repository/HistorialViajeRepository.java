package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.HistorialViaje;
import java.util.List;
import org.springframework.data.repository.Repository;

/**
 * Acceso a la base para cambios históricos escritos por la base.
 * Solo declara lectura: el historial se mantiene mediante reglas automáticas de la base.
 */
public interface HistorialViajeRepository extends Repository<HistorialViaje, Long> {

	// Consulta los cambios del viaje desde el más antiguo al más reciente; este repositorio no expone escritura.
	List<HistorialViaje> findByViajeIdViajeOrderByFechaCambio(Long idViaje);
}
