/*
 * Antes de probar, vacía y reconstruye únicamente una base cuyo nombre termina en _test. La
 * comprobación del nombre protege las bases que no son de pruebas.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
public class ReiniciarEsquemaConfig {

	@Bean
	// Reemplaza el arranque normal de Flyway por limpieza y reconstrucción de la base de pruebas.
	FlywayMigrationStrategy reiniciarEsquema(@Value("${spring.datasource.url}") String url) {
		return flyway -> {
			exigirEsquemaDePruebas(url);
			// Borra el esquema de pruebas; la validación anterior exige el sufijo _test antes de permitir esta limpieza.
			flyway.clean();
			// Vuelve a crear las tablas aplicando las migraciones en orden, igual que al preparar una base nueva.
			flyway.migrate();
		};
	}

	// Quita los parámetros de la dirección y exige el sufijo _test antes de permitir cualquier borrado.
	static void exigirEsquemaDePruebas(String url) {
		String sinParametros = url == null ? "" : url.split("\\?", 2)[0];
		if (!sinParametros.endsWith("_test")) {
			throw new IllegalStateException(
					"Los tests solo pueden limpiar un esquema cuyo nombre termina en _test; URL: " + url);
		}
	}
}
