/*
 * Comprueba quién recibe cada aviso y cuándo corresponde enviarlo.
 * IT significa prueba de integración: recorre varias capas y usa la base de datos de pruebas.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.awaitility.Awaitility.await;

import cl.belmontespa.transporte.config.ClockConfig;
import cl.belmontespa.transporte.dto.request.CambiarEstadoViajeDTORequest;
import cl.belmontespa.transporte.service.ViajeService;
import cl.belmontespa.transporte.support.Api;
import cl.belmontespa.transporte.support.Api.Cuenta;
import cl.belmontespa.transporte.support.Api.Flota;
import cl.belmontespa.transporte.support.FcmGrabador.Envio;
import cl.belmontespa.transporte.support.IntegrationTest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@DisplayName("Avisos externos: push (RF12) y correo")
class NotificacionesIT extends IntegrationTest {
	@Autowired
	private ViajeService viajes;

	@Autowired
	private PlatformTransactionManager transacciones;

	private String fechaDelViaje(String folio) {
		LocalDateTime agenda = LocalDateTime.parse(Api.exigir(api.verViaje(folio), "consultar viaje", 200).texto("$.fhAgenda"));
		return DateTimeFormatter.ofPattern("dd-MM-yyyy · HH:mm").format(agenda);
	}

	private List<Envio> esperarEnvios(int cantidad) {
		await().atMost(5, SECONDS).until(() -> fcm.envios().size() >= cantidad);
		return fcm.envios();
	}

	private static void dejarPasarEnvios() {
		await().pollDelay(Duration.ofMillis(400)).atMost(5, SECONDS).until(() -> true);
	}

	@Nested
	@DisplayName("Contraseña temporal (CU-13): la entrega el Administrador, no el correo del sistema")
	class SinCorreoDeRecuperacion {

		@Test
		@DisplayName("el Administrador recibe la clave en la respuesta y no sale ningún correo")
		void noEnviaCorreo() {
			Cuenta ana = api.solicitante();

			var resp = Api.exigir(api.recuperarPassword(api.admin(), ana.correo()), "recuperar contraseña", 200);

			// Compara el resultado real con lo esperado; cualquier diferencia hace fallar la prueba.
			assertThat(resp.texto("$.passwordTemporal")).matches("[A-Za-z0-9]{12}");
			assertThat(api.iniciarSesion(ana.correo(), resp.texto("$.passwordTemporal")).status()).isEqualTo(200);
			dejarPasarEnvios();
			assertThat(CORREO.getReceivedMessages()).isEmpty();
		}

		@Test
		@DisplayName("un correo inexistente o un conductor no tienen temporal (404) y tampoco reciben correo")
		void soloSolicitanteYAdministrador() {
			Cuenta conductor = api.conductor();

			assertThat(api.recuperarPassword(api.admin(), "fantasma-" + System.nanoTime() + "@test.cl").status())
					.isEqualTo(404);
			assertThat(api.recuperarPassword(api.admin(), conductor.correo()).status()).isEqualTo(404);

			dejarPasarEnvios();
			assertThat(CORREO.getReceivedMessages()).isEmpty();
		}
	}

	@Nested
	@DisplayName("Push a los actores de un viaje (RF12/RF13)")
	class PushDeViajes {

		@Test
		@DisplayName("asignar avisa al conductor y al solicitante, con el folio del viaje")
		void asignar() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			String tokenSolicitante = api.dispositivo(solicitante);
			String tokenConductor = api.dispositivo(flota.conductor());

			String folio = api.viajeAsignado(solicitante, flota);

			List<Envio> envios = esperarEnvios(2);
			assertThat(envios).hasSize(2);
			Envio alConductor = fcm.para(tokenConductor).getFirst();
			assertThat(alConductor.titulo()).isEqualTo("Nuevo viaje asignado");
			assertThat(alConductor.mensaje()).isEqualTo("Viaje " + folio + " para " + fechaDelViaje(folio));
			assertThat(alConductor.datos()).containsOnlyKeys("tipo", "folio")
					.containsEntry("tipo", "VIAJE").containsEntry("folio", folio);
			Envio alSolicitante = fcm.para(tokenSolicitante).getFirst();
			assertThat(alSolicitante.titulo()).isEqualTo("Viaje asignado");
			assertThat(alSolicitante.mensaje()).isEqualTo("Tu viaje " + folio + " ya tiene conductor y vehículo");
			assertThat(alSolicitante.datos()).containsOnlyKeys("tipo", "folio")
					.containsEntry("tipo", "VIAJE").containsEntry("folio", folio);
		}

		@Test
		@DisplayName("reasignar a otro conductor avisa al reemplazado, con tipo AGENDA")
		void reasignarAvisaAlReemplazado() {
			Cuenta solicitante = api.solicitante();
			Flota primera = api.flota(4);
			Flota segunda = api.flota(4);
			String tokenSolicitante = api.dispositivo(solicitante);
			String tokenReemplazado = api.dispositivo(primera.conductor());
			String tokenNuevo = api.dispositivo(segunda.conductor());
			String folio = api.viajeAsignado(solicitante, primera);
			esperarEnvios(2);
			dejarPasarEnvios();
			fcm.limpiar();

			api.asignarOk(folio, segunda.conductor().correo(), segunda.patente());

			esperarEnvios(3);
			dejarPasarEnvios();
			assertThat(fcm.envios()).hasSize(3);
			Envio alReemplazado = fcm.para(tokenReemplazado).getFirst();
			assertThat(alReemplazado.titulo()).isEqualTo("Viaje reasignado");
			assertThat(alReemplazado.mensaje()).isEqualTo("El viaje " + folio + " fue asignado a otro conductor");
			assertThat(alReemplazado.datos()).containsOnlyKeys("tipo", "folio")
					.containsEntry("tipo", "AGENDA").containsEntry("folio", folio);
			Envio alNuevo = fcm.para(tokenNuevo).getFirst();
			assertThat(alNuevo.titulo()).isEqualTo("Nuevo viaje asignado");
			assertThat(alNuevo.mensaje()).isEqualTo("Viaje " + folio + " para " + fechaDelViaje(folio));
			assertThat(alNuevo.datos()).containsOnlyKeys("tipo", "folio")
					.containsEntry("tipo", "VIAJE").containsEntry("folio", folio);
			Envio alSolicitante = fcm.para(tokenSolicitante).getFirst();
			assertThat(alSolicitante.titulo()).isEqualTo("Viaje asignado");
			assertThat(alSolicitante.datos()).containsOnlyKeys("tipo", "folio")
					.containsEntry("tipo", "VIAJE").containsEntry("folio", folio);
		}

		@Test
		@DisplayName("reasignar solo el móvil no genera aviso de reemplazo: el conductor es el mismo")
		void reasignarSoloElMovil() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			String otroMovil = api.movil(4);
			api.habilitarOk(otroMovil, flota.conductor().correo());
			api.dispositivo(solicitante);
			api.dispositivo(flota.conductor());
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(2);
			dejarPasarEnvios();
			fcm.limpiar();

			api.asignarOk(folio, flota.conductor().correo(), otroMovil);

			esperarEnvios(2);
			dejarPasarEnvios();
			assertThat(fcm.envios()).extracting(Envio::titulo)
					.containsExactlyInAnyOrder("Nuevo viaje asignado", "Viaje asignado");
			assertThat(fcm.envios()).allSatisfy(envio -> assertThat(envio.datos()).containsOnlyKeys("tipo", "folio")
					.containsEntry("tipo", "VIAJE").containsEntry("folio", folio));
		}

		@Test
		@DisplayName("repetir la misma asignación no avisa a nadie")
		void asignacionSinCambios() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			api.dispositivo(solicitante);
			api.dispositivo(flota.conductor());
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(2);
			fcm.limpiar();

			api.asignarOk(folio, flota.conductor().correo(), flota.patente());

			dejarPasarEnvios();
			assertThat(fcm.envios()).isEmpty();
		}

		@Test
		@DisplayName("V8: rechazar avisa a los Administradores y al solicitante, no al conductor; un rechazo inválido no avisa")
		void rechazar() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			String tokenSolicitante = api.dispositivo(solicitante);
			String tokenConductor = api.dispositivo(flota.conductor());
			String tokenAdministrador = api.dispositivoDelAdministrador();
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(3);
			dejarPasarEnvios();
			assertThat(fcm.para(tokenAdministrador)).singleElement()
					.satisfies(envio -> assertThat(envio.titulo()).isEqualTo("Nueva solicitud"));
			fcm.limpiar();

			assertThat(api.rechazar(folio, flota.conductor().token(), "abc").status()).isEqualTo(400);
			dejarPasarEnvios();
			assertThat(fcm.para(tokenAdministrador)).isEmpty();
			assertThat(fcm.para(tokenSolicitante)).isEmpty();

			api.rechazarOk(folio, flota.conductor(), "Falla del vehículo");

			await().atMost(5, SECONDS)
					.until(() -> !fcm.para(tokenAdministrador).isEmpty() && !fcm.para(tokenSolicitante).isEmpty());
			dejarPasarEnvios();
			assertThat(fcm.para(tokenAdministrador)).singleElement().satisfies(envio -> {
				assertThat(envio.titulo()).isEqualTo("Viaje rechazado");
				assertThat(envio.mensaje()).isEqualTo("El viaje " + folio + " volvió a pendiente");
				assertThat(envio.datos()).containsOnlyKeys("tipo", "folio").containsEntry("tipo", "VIAJE")
						.containsEntry("folio", folio);
			});
			assertThat(fcm.para(tokenSolicitante)).singleElement().satisfies(envio -> {
				assertThat(envio.titulo()).isEqualTo("Viaje sin conductor");
				assertThat(envio.mensaje()).isEqualTo("Tu viaje " + folio + " volvió a pendiente; se asignará otro conductor");
				assertThat(envio.datos()).containsOnlyKeys("tipo", "folio").containsEntry("tipo", "VIAJE")
						.containsEntry("folio", folio);
			});
			assertThat(fcm.para(tokenConductor)).isEmpty();
		}

		@Test
		@DisplayName("EN_CURSO y FINALIZADO avisan al solicitante")
		void cambioDeEstado() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			String tokenSolicitante = api.dispositivo(solicitante);
			api.dispositivo(flota.conductor());
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(2);
			dejarPasarEnvios();
			fcm.limpiar();

			api.iniciarOk(folio, flota.conductor());
			Envio enCurso = esperarEnvios(1).getFirst();
			dejarPasarEnvios();
			assertThat(fcm.envios()).hasSize(1);
			assertThat(enCurso.token()).isEqualTo(tokenSolicitante);
			assertThat(enCurso.titulo()).isEqualTo("Viaje " + folio);
			assertThat(enCurso.mensaje()).isEqualTo("Estado: En curso");
			assertThat(enCurso.datos()).containsOnlyKeys("tipo", "folio")
					.containsEntry("tipo", "VIAJE").containsEntry("folio", folio);
			fcm.limpiar();

			String tokenActualizado = "token-actualizado-" + solicitante.correo();
			Api.exigir(api.post("/auth/token-fcm", solicitante.token(),
					"{\"tokenFcm\":\"" + tokenActualizado + "\"}"), "actualizar token FCM", 200);
			api.cambiarEstadoOk(folio, flota.conductor(), "FINALIZADO");
			Envio finalizado = esperarEnvios(1).getFirst();
			dejarPasarEnvios();
			assertThat(fcm.envios()).hasSize(1);
			assertThat(finalizado.token()).isEqualTo(tokenActualizado);
			assertThat(finalizado.titulo()).isEqualTo("Viaje " + folio);
			assertThat(finalizado.mensaje()).isEqualTo("Estado: Finalizado");
			assertThat(finalizado.datos()).containsOnlyKeys("tipo", "folio")
					.containsEntry("tipo", "VIAJE").containsEntry("folio", folio);
			assertThat(fcm.para(tokenSolicitante)).isEmpty();
		}

		@Test
		@DisplayName("V3 y V4 no avisan al conductor si el solicitante no tiene dispositivo registrado")
		void cambioDeEstadoSinTokenDelSolicitante() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			api.dispositivo(flota.conductor());
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(1);
			dejarPasarEnvios();
			fcm.limpiar();

			api.iniciarOk(folio, flota.conductor());
			api.cambiarEstadoOk(folio, flota.conductor(), "FINALIZADO");

			dejarPasarEnvios();
			assertThat(fcm.envios()).isEmpty();
		}

		@Test
		@DisplayName("un cambio de estado inválido o por otro conductor no modifica el viaje ni envía push")
		void cambioDeEstadoRechazadoNoAvisa() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			Cuenta otroConductor = api.conductor();
			api.dispositivo(solicitante);
			api.dispositivo(flota.conductor());
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(2);
			dejarPasarEnvios();
			fcm.limpiar();

			assertThat(api.cambiarEstado(folio, flota.conductor().token(), "PENDIENTE").status()).isEqualTo(400);
			assertThat(api.cambiarEstado(folio, otroConductor.token(), "EN_CURSO").status()).isEqualTo(403);
			assertThat(api.cambiarEstado(folio, flota.conductor().token(), "FINALIZADO").status()).isEqualTo(409);
			assertThat(api.cambiarEstado(folio, flota.conductor().token(), "EN_CURSO").status()).isEqualTo(409);

			dejarPasarEnvios();
			assertThat(fcm.envios()).isEmpty();
			assertThat(api.estadoViaje(folio)).isEqualTo("ASIGNADO");
		}

		@Test
		@DisplayName("V3 y V4 solo notifican tras confirmar la transacción; un rollback no envía push")
		void rollbackDelCambioDeEstadoNoAvisa() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			api.dispositivo(solicitante);
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(1);
			dejarPasarEnvios();
			fcm.limpiar();
			api.fijarAgenda(folio, LocalDateTime.now(ClockConfig.ZONA));

			for (String estado : List.of("EN_CURSO", "FINALIZADO")) {
				// Ejecuta los cambios dentro de una transacción controlada para comprobar también qué ocurre al deshacerla.
				new TransactionTemplate(transacciones).executeWithoutResult(tx -> {
					viajes.cambiarEstado(folio, new CambiarEstadoViajeDTORequest(estado), flota.conductor().correo());
					assertThat(fcm.envios()).isEmpty();
					// Fuerza deshacer la operación: los datos y los avisos pendientes no deben quedar confirmados.
					tx.setRollbackOnly();
				});
				dejarPasarEnvios();
				assertThat(fcm.envios()).isEmpty();
				assertThat(api.estadoViaje(folio)).isEqualTo("EN_CURSO".equals(estado) ? "ASIGNADO" : "EN_CURSO");
				if ("EN_CURSO".equals(estado)) {
					api.iniciarOk(folio, flota.conductor());
					esperarEnvios(1);
					dejarPasarEnvios();
					fcm.limpiar();
				}
			}
		}

		@Test
		@DisplayName("cancelar un viaje ASIGNADO avisa al conductor")
		void cancelarAsignado() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			api.dispositivo(solicitante);
			String tokenConductor = api.dispositivo(flota.conductor());
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(2);
			fcm.limpiar();

			api.cancelarOk(folio, solicitante);

			Envio envio = esperarEnvios(1).getFirst();
			assertThat(envio.token()).isEqualTo(tokenConductor);
			assertThat(envio.titulo()).isEqualTo("Viaje cancelado");
			assertThat(envio.datos()).containsEntry("folio", folio);
		}

		@Test
		@DisplayName("cancelar un viaje PENDIENTE no avisa a nadie: no hay conductor")
		void cancelarPendiente() {
			Cuenta solicitante = api.solicitante();
			api.dispositivo(solicitante);
			api.cancelarOk(api.viaje(solicitante), solicitante);

			Cuenta control = api.solicitante();
			api.dispositivo(control);
			api.viajeAsignado(control, api.flota(4));
			esperarEnvios(1);
			dejarPasarEnvios();

			assertThat(fcm.envios()).extracting(Envio::titulo).doesNotContain("Viaje cancelado");
			assertThat(fcm.para("fcm-" + solicitante.correo())).isEmpty();
		}

		@Test
		@DisplayName("el Administrador cancela un viaje ASIGNADO con pago PAGADO: avisa al conductor y al solicitante, también del reembolso")
		void cancelarAsignadoComoAdministrador() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			String tokenSolicitante = api.dispositivo(solicitante);
			String tokenConductor = api.dispositivo(flota.conductor());
			String folio = api.viajeAsignado(solicitante, flota);
			String hash = Api.exigir(api.pagar(api.admin(), folio, 12, "TRANSFERENCIA", 50_000), "registrar pago", 201)
					.texto("$.hash");
			Api.exigir(api.cambiarEstadoPago(hash, api.admin(), "PAGADO"), "marcar pagado", 200);
			esperarEnvios(2);
			dejarPasarEnvios();
			fcm.limpiar();

			api.cancelarComoAdminOk(folio, "Falla del vehículo", null);

			esperarEnvios(3);
			dejarPasarEnvios();
			assertThat(fcm.envios()).hasSize(3);
			assertThat(fcm.para(tokenConductor)).singleElement().satisfies(envio -> {
				assertThat(envio.titulo()).isEqualTo("Viaje cancelado");
				assertThat(envio.mensaje()).isEqualTo("El viaje " + folio + " fue cancelado");
				assertThat(envio.datos()).containsOnlyKeys("tipo", "folio").containsEntry("tipo", "VIAJE")
						.containsEntry("folio", folio);
			});
			assertThat(fcm.para(tokenSolicitante)).extracting(Envio::titulo, Envio::mensaje).containsExactlyInAnyOrder(
					tuple("Viaje cancelado", "Tu viaje " + folio + " fue cancelado"),
					tuple("Pago del viaje " + folio, "Estado: Reembolsado"));
			assertThat(fcm.para(tokenSolicitante)).allSatisfy(envio -> assertThat(envio.datos())
					.containsEntry("tipo", "VIAJE").containsEntry("folio", folio));
		}

		@Test
		@DisplayName("cancelar un viaje PENDIENTE como Administrador avisa solo al solicitante y no avisa del pago si no cambió")
		void cancelarPendienteComoAdministrador() {
			Cuenta solicitante = api.solicitante();
			String tokenSolicitante = api.dispositivo(solicitante);
			String folio = api.viaje(solicitante);
			String hash = Api.exigir(api.pagar(api.admin(), folio, 12, "TRANSFERENCIA", 50_000), "registrar pago", 201)
					.texto("$.hash");
			Api.exigir(api.cambiarEstadoPago(hash, api.admin(), "PAGADO"), "marcar pagado", 200);
			api.vencer(folio);
			dejarPasarEnvios();
			fcm.limpiar();

			api.cancelarComoAdminOk(folio, "Sin reembolso", 0);

			esperarEnvios(1);
			dejarPasarEnvios();
			assertThat(fcm.envios()).singleElement().satisfies(envio -> {
				assertThat(envio.token()).isEqualTo(tokenSolicitante);
				assertThat(envio.titulo()).isEqualTo("Viaje cancelado");
				assertThat(envio.mensaje()).isEqualTo("Tu viaje " + folio + " fue cancelado");
			});
		}

		@Test
		@DisplayName("un 400 al cancelar como Administrador no avisa a nadie")
		void cancelacionRechazada() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			api.dispositivo(solicitante);
			api.dispositivo(flota.conductor());
			String folio = api.viajeAsignado(solicitante, flota);
			esperarEnvios(2);
			fcm.limpiar();

			assertThat(api.cancelarComoAdmin(folio, "mal", null).status()).isEqualTo(400);

			dejarPasarEnvios();
			assertThat(fcm.envios()).isEmpty();
		}

		@Test
		@DisplayName("quien no registró un token FCM no recibe push")
		void sinToken() {
			Cuenta sinDispositivo = api.solicitante();
			Flota flotaSinDispositivo = api.flota(4);
			api.viajeAsignado(sinDispositivo, flotaSinDispositivo);

			Cuenta control = api.solicitante();
			String tokenControl = api.dispositivo(control);
			api.viajeAsignado(control, api.flota(4));
			esperarEnvios(1);
			dejarPasarEnvios();

			assertThat(fcm.envios()).extracting(Envio::token).containsOnly(tokenControl);
		}

		@Test
		@DisplayName("una asignación rechazada (409) no avisa a nadie")
		void asignacionRechazada() {
			Cuenta solicitante = api.solicitante();
			Flota flota = api.flota(4);
			Cuenta noHabilitado = api.conductor();
			api.dispositivo(solicitante);
			api.dispositivo(noHabilitado);
			String rechazado = api.viaje(solicitante);

			assertThat(api.asignar(rechazado, noHabilitado.correo(), flota.patente()).status()).isEqualTo(409);

			Cuenta control = api.solicitante();
			api.dispositivo(control);
			String aceptado = api.viajeAsignado(control, api.flota(4));
			esperarEnvios(1);
			dejarPasarEnvios();

			assertThat(fcm.envios()).extracting(envio -> envio.datos().get("folio")).containsOnly(aceptado);
		}
	}
}
