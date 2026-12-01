package cl.belmontespa.transporte.repository;

import cl.belmontespa.transporte.model.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a la base para cuentas comunes de todos los roles.
 * Spring Data prepara las consultas desde los nombres de métodos o el texto de @Query.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	// Busca una cuenta por correo sin tratar las mayúsculas como una cuenta distinta.
	Optional<Usuario> findByCorreoIgnoreCase(String correo);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from Usuario u where lower(u.correo) = lower(:correo)")
	// Busca por correo y bloquea la fila hasta terminar la transacción para coordinar modificaciones simultáneas.
	Optional<Usuario> bloquearPorCorreo(@Param("correo") String correo);

	// Comprueba si el correo está ocupado antes de crear o modificar una cuenta.
	boolean existsByCorreoIgnoreCase(String correo);
}
