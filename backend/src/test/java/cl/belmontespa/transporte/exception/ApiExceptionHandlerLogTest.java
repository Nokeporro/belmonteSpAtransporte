/*
 * Comprueba qué escribe en el log el manejador de errores: sirve para diagnosticar sin repetir datos
 * personales (RNF08). Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una
 * acción y finalmente comprueba el resultado.
 */
package cl.belmontespa.transporte.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("ApiExceptionHandler: el log no repite datos personales")
class ApiExceptionHandlerLogTest {

	private final ApiExceptionHandler manejador = new ApiExceptionHandler();

	// Simula la petición ya enrutada: la URL trae el dato real y el patrón, el nombre del parámetro.
	private static MockHttpServletRequest peticion(String metodo, String url, String patron) {
		MockHttpServletRequest peticion = new MockHttpServletRequest(metodo, url);
		if (patron != null) {
			peticion.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, patron);
		}
		return peticion;
	}

	// Reproduce cómo llega un rechazo de MariaDB: Spring envuelve la excepción del controlador JDBC.
	private static DataIntegrityViolationException rechazo(String mensaje, int codigo) {
		return new DataIntegrityViolationException("could not execute statement [" + mensaje + "]",
				new SQLIntegrityConstraintViolationException(mensaje, "23000", codigo));
	}

	@Test
	void unDuplicadoRegistraLaRestriccionSinElValor(CapturedOutput salida) {
		manejador.integridad(
				rechazo("(conn=7) Duplicate entry 'Av. Siempre Viva 742-13101' for key 'uk_ubicacion'", 1062),
				peticion("POST", "/api/v1/viajes", "/api/v1/viajes"));

		// Compara el resultado real con lo esperado; cualquier diferencia hace fallar la prueba.
		assertThat(salida).contains("uk_ubicacion", "1062", "23000").doesNotContain("Siempre Viva");
	}

	@Test
	void unValorQueImitaElNombreDeUnaRestriccionNoSeRegistra(CapturedOutput salida) {
		manejador.integridad(
				rechazo("(conn=7) Duplicate entry 'x' for key 'secreto' CONSTRAINT `reservado`' for key 'uk_usuario_correo'",
						1062),
				peticion("POST", "/api/v1/administradores", "/api/v1/administradores"));

		assertThat(salida).contains("uk_usuario_correo").doesNotContain("secreto", "reservado");
	}

	@Test
	void elLogUsaElPatronDeLaRutaYNoElCorreoDeLaUrl(CapturedOutput salida) {
		manejador.integridad(rechazo("(conn=1) Duplicate entry 'ana@test.cl' for key 'uk_usuario_correo'", 1062),
				peticion("PUT", "/api/v1/usuarios/ana@test.cl", "/api/v1/usuarios/{clave}"));

		assertThat(salida).contains("PUT /api/v1/usuarios/{clave}", "uk_usuario_correo").doesNotContain("ana@test.cl");
	}

	@Test
	void sinPatronDeRutaTampocoSeRegistraLaUrl(CapturedOutput salida) {
		manejador.inesperado(new IllegalStateException("Fallo sin ruta"),
				peticion("GET", "/api/v1/conductores/ana@test.cl", null));

		assertThat(salida).contains("GET (ruta sin identificar)", "Fallo sin ruta").doesNotContain("ana@test.cl");
	}

	@Test
	void unaClaveForaneaRegistraSuNombre(CapturedOutput salida) {
		manejador.integridad(rechazo("(conn=2) Cannot add or update a child row: a foreign key constraint fails "
				+ "(`belmonte`.`viaje`, CONSTRAINT `fk_viaje_origen` FOREIGN KEY (`id_origen`) "
				+ "REFERENCES `ubicacion` (`id_ubicacion`))", 1452),
				peticion("POST", "/api/v1/viajes", "/api/v1/viajes"));

		assertThat(salida).contains("fk_viaje_origen", "1452");
	}

	@Test
	void elMensajeFijoDeUnTriggerSeConserva(CapturedOutput salida) {
		manejador.integridad(rechazo("(conn=3) Transición de estado de pago no permitida", 1644),
				peticion("POST", "/api/v1/pagos/abc/estado", "/api/v1/pagos/{hash}/estado"));

		assertThat(salida).contains("Transición de estado de pago no permitida", "1644");
	}

	@Test
	void unError500DeLaBaseConservaTiposYTrazaSinElValor(CapturedOutput salida) {
		SQLException causa = new SQLException("(conn=4) Incorrect string value: 'Pedro Soto' for column `nombre`",
				"22007", 1366);

		manejador.inesperado(new IllegalStateException("No se pudo guardar a Pedro Soto", causa),
				peticion("POST", "/api/v1/conductores", "/api/v1/conductores"));

		assertThat(salida)
				.contains("1366", "22007", "java.lang.IllegalStateException", "java.sql.SQLException",
						"at cl.belmontespa.transporte.exception.ApiExceptionHandlerLogTest")
				.doesNotContain("Pedro Soto");
	}

	@Test
	void unError500AjenoALaBaseConservaSuMensaje(CapturedOutput salida) {
		manejador.inesperado(new IllegalStateException("Falta el estado de pago ANULADO"),
				peticion("POST", "/api/v1/pagos", "/api/v1/pagos"));

		assertThat(salida).contains("Falta el estado de pago ANULADO", "POST /api/v1/pagos");
	}
}
