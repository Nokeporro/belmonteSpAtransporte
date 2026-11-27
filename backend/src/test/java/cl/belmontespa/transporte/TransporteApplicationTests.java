/*
 * Comprueba el arranque del contexto de Spring y sus componentes.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte;

import cl.belmontespa.transporte.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class TransporteApplicationTests extends IntegrationTest {

	@Test
	void contextLoads() {
	}

}
