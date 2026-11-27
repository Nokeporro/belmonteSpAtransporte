/*
 * Es la base compartida de las pruebas que levantan Spring. Conecta la API simulada, limpia los avisos
 * y prepara un buzón de correo local antes de cada caso.
 */
package cl.belmontespa.transporte.support;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetupTest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({ReiniciarEsquemaConfig.class, NotificacionesTestConfig.class})
public abstract class IntegrationTest {

	// GreenMail recibe los correos en memoria; el puerto se elige libre para no chocar con otros procesos.
	protected static final GreenMail CORREO = new GreenMail(ServerSetupTest.SMTP.dynamicPort());

	// Arranca el buzón una vez y registra su cierre cuando termina la JVM.
	static {
		CORREO.start();
		Runtime.getRuntime().addShutdownHook(new Thread(CORREO::stop));
	}

	@DynamicPropertySource
	// Conecta el correo de Spring al buzón de prueba y desactiva autenticación y cifrado en esa conexión local.
	static void configurarCorreo(DynamicPropertyRegistry registry) {
		registry.add("spring.mail.host", () -> "localhost");
		registry.add("spring.mail.port", () -> CORREO.getSmtp().getPort());
		registry.add("spring.mail.properties.mail.smtp.auth", () -> "false");
		registry.add("spring.mail.properties.mail.smtp.starttls.enable", () -> "false");
	}

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected FcmGrabador fcm;

	@Autowired
	private JdbcTemplate jdbcDeLaApi;

	protected Api api;

	// Se ejecuta antes de cada caso para preparar los objetos o datos compartidos de esta clase.
	@BeforeEach
	// Antes de cada caso elimina los tokens y avisos anteriores y crea el ayudante para llamar a la API.
	void iniciarApi() throws Exception {
		jdbcDeLaApi.update("UPDATE usuario SET token_fcm = NULL");
		api = new Api(mvc, jdbcDeLaApi);
		CORREO.purgeEmailFromAllMailboxes();
		fcm.limpiar();
	}
}
