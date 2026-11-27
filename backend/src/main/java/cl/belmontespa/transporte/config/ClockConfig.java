package cl.belmontespa.transporte.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
/**
 * Proporciona el reloj compartido del servidor en la zona de Santiago; las pruebas pueden reemplazarlo por uno fijo.
 */
public class ClockConfig {

	public static final ZoneId ZONA = ZoneId.of("America/Santiago");

	@Bean
	// Entrega un único reloj compartido con la hora local de America/Santiago.
	public Clock clock() {
		return Clock.system(ZONA);
	}
}
