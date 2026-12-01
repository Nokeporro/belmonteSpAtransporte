/*
 * Arranca la aplicación real y revisa todo lo que escribe, también lo de las bibliotecas: ni la clave
 * de la base ni los valores que la base rechaza deben quedar en el log (RNF08).
 * IT significa prueba de integración: recorre varias capas y usa la base de datos de pruebas.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.belmontespa.transporte.model.Usuario;
import cl.belmontespa.transporte.repository.UsuarioRepository;
import cl.belmontespa.transporte.support.ReiniciarEsquemaConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Log del backend: sin la clave de la base ni los valores rechazados")
class LogSinDatosIT {

	// Cada caso arranca la aplicación aquí, para que la captura vea desde la primera línea.
	// ReiniciarEsquemaConfig impide limpiar una base cuyo nombre no termine en _test.
	private static ConfigurableApplicationContext arrancar() {
		return new SpringApplicationBuilder(TransporteApplication.class, ReiniciarEsquemaConfig.class)
				.profiles("test")
				.run("--server.port=0", "--server.address=127.0.0.1");
	}

	@Test
	void elArranqueNoEscribeLaClaveDeLaBase(CapturedOutput salida) {
		try (ConfigurableApplicationContext app = arrancar()) {
			String clave = app.getEnvironment().getRequiredProperty("spring.datasource.password");

			// Control: sin esta línea de Flyway, la captura no estaría viendo el arranque.
			assertThat(salida).contains("Successfully applied");
			assertThat(salida.getAll()).doesNotContain(clave);
		}
	}

	@Test
	void unDuplicadoRechazadoPorLaBaseNoEscribeElCorreo(CapturedOutput salida) {
		try (ConfigurableApplicationContext app = arrancar()) {
			UsuarioRepository usuarios = app.getBean(UsuarioRepository.class);
			String correo = "duplicado-" + System.nanoTime() + "@test.cl";
			usuarios.saveAndFlush(usuario(correo));

			// El segundo guardado llega hasta la base, que lo rechaza por el correo repetido.
			assertThatThrownBy(() -> usuarios.saveAndFlush(usuario(correo)))
					.isInstanceOf(DataIntegrityViolationException.class);

			assertThat(salida).contains("Successfully applied").doesNotContain(correo);
		}
	}

	private static Usuario usuario(String correo) {
		Usuario usuario = new Usuario();
		usuario.setNombre("Cuenta duplicada");
		usuario.setCorreo(correo);
		usuario.setPasswordHash("sin-uso");
		return usuario;
	}
}
