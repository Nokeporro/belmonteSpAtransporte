/*
 * Le indica a Spring que use el grabador de avisos de prueba en lugar del cliente real de Firebase.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
public class NotificacionesTestConfig {

	// Spring usará este grabador como emisor de avisos durante las pruebas de integración.
	@Bean
	FcmGrabador fcmGrabador() {
		return new FcmGrabador();
	}
}
