/*
 * Es la base compartida de las pruebas que levantan Spring. Conecta la API simulada antes de cada caso.
 */
package cl.belmontespa.transporte.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ReiniciarEsquemaConfig.class)
public abstract class IntegrationTest {

	@Autowired
	protected MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbcDeLaApi;

	protected Api api;

	// Se ejecuta antes de cada caso y crea el ayudante para llamar a la API.
	@BeforeEach
	void iniciarApi() throws Exception {
		api = new Api(mvc, jdbcDeLaApi);
	}
}
