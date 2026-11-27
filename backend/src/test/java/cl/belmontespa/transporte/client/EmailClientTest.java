/*
 * Comprueba los correos de aprobación y rechazo y el manejo de fallos del servidor de correo.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.internet.MimeMessage;
import java.net.ServerSocket;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@DisplayName("EmailClient")
class EmailClientTest {

	@RegisterExtension
	GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP.dynamicPort());

	private ListAppender<ILoggingEvent> logs;

	// Se ejecuta antes de cada caso para preparar los objetos o datos compartidos de esta clase.
	@BeforeEach
	void capturarLogs() {
		Logger raiz = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
		logs = new ListAppender<>();
		logs.start();
		raiz.addAppender(logs);
	}

	// Se ejecuta al terminar cada caso para cerrar recursos y restaurar los ajustes que se sustituyeron.
	@AfterEach
	void soltarLogs() {
		((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).detachAppender(logs);
	}

	private JavaMailSenderImpl servidor(int puerto) {
		JavaMailSenderImpl sender = new JavaMailSenderImpl();
		sender.setHost("localhost");
		sender.setPort(puerto);
		Properties props = sender.getJavaMailProperties();
		props.put("mail.smtp.connectiontimeout", "1000");
		props.put("mail.smtp.timeout", "1000");
		return sender;
	}

	private EmailClient cliente(JavaMailSenderImpl sender) {
		return new EmailClient(sender, "no-reply@belmontespa.cl", Runnable::run);
	}

	private List<String> mensajesDeLog() {
		return logs.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
	}

	@Test
	@DisplayName("envía la aprobación de cuenta con el texto del contrato")
	void enviaAprobacionConTextoDelContrato() throws Exception {
		cliente(servidor(greenMail.getSmtp().getPort())).enviarCuentaRevisada("ana@test.cl", "Ana", "Álamo SpA", true);
		var mensaje = greenMail.getReceivedMessages()[0];
		// Compara el resultado real con lo esperado; cualquier diferencia hace fallar la prueba.
		assertThat(mensaje.getAllRecipients()[0].toString()).isEqualTo("ana@test.cl");
		assertThat(mensaje.getFrom()[0].toString()).isEqualTo("no-reply@belmontespa.cl");
		assertThat(mensaje.getSubject()).isEqualTo("Belmonte SpA: tu cuenta fue aprobada");
		assertThat(((String) mensaje.getContent()).replace("\r\n", "\n").stripTrailing()).isEqualTo(
				"Hola Ana: tu cuenta para Álamo SpA fue aprobada. Ya puedes iniciar sesión con tu correo y contraseña.\n\nBelmonte SpA");
	}

	@Test
	void enviaRechazoConTextoDelContrato() throws Exception {
		cliente(servidor(greenMail.getSmtp().getPort())).enviarCuentaRevisada("ana@test.cl", "Ana", "Álamo SpA", false);
		var mensaje = greenMail.getReceivedMessages()[0];
		assertThat(mensaje.getSubject()).isEqualTo("Belmonte SpA: tu cuenta fue rechazada");
		assertThat(((String) mensaje.getContent()).replace("\r\n", "\n").stripTrailing()).isEqualTo(
				"Hola Ana: tu cuenta para Álamo SpA no fue aprobada. Si crees que es un error, contacta a Belmonte SpA.\n\nBelmonte SpA");
	}

	@Test
	void revisionSinSmtpNoFalla() {
		assertThatCode(() -> new EmailClient(null, "no-reply@belmontespa.cl", Runnable::run)
				.enviarCuentaRevisada("ana@test.cl", "Ana", "Álamo SpA", true)).doesNotThrowAnyException();
		assertThat(greenMail.getReceivedMessages()).isEmpty();
	}

	@Test
	@DisplayName("sin servidor SMTP configurado no falla ni envía")
	void sinServidor() {
		assertThatCode(() -> new EmailClient(null, "no-reply@belmontespa.cl", Runnable::run)
				.enviarCuentaRevisada("ana@test.cl", "Ana", "Álamo SpA", false)).doesNotThrowAnyException();

		assertThat(greenMail.getReceivedMessages()).isEmpty();
		assertThat(mensajesDeLog()).anyMatch(m -> m.contains("Correo no configurado"));
	}

	@Test
	@DisplayName("si el servidor SMTP no responde, la excepción no llega al llamador")
	void servidorCaido() throws Exception {
		int puertoCerrado;
		try (ServerSocket libre = new ServerSocket(0)) {
			puertoCerrado = libre.getLocalPort();
		}

		assertThatCode(() -> cliente(servidor(puertoCerrado)).enviarCuentaRevisada("ana@test.cl", "Ana", "Álamo SpA", true))
				.doesNotThrowAnyException();

		assertThat(mensajesDeLog()).anyMatch(m -> m.contains("No se pudo enviar el resultado de revisión por correo"));
	}
}
