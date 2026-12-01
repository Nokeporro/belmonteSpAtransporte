/*
 * Comprueba que un Administrador restablece la contraseña de un Solicitante o de otro Administrador.
 * IT significa prueba de integración: recorre varias capas y usa la base de datos de pruebas.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.belmontespa.transporte.service.UsuarioService;
import cl.belmontespa.transporte.support.Api;
import cl.belmontespa.transporte.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class HU22IT extends IntegrationTest {
    private static final String NUEVA = "NuevaClave987";
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired UsuarioService usuarios;
    @Autowired PlatformTransactionManager transacciones;

    private String columna(String correo, String columna) {
        return jdbc.queryForObject("select " + columna + " from usuario where correo = ?", String.class, correo);
    }
    private String administrador() {
        String correo = "hu22-" + System.nanoTime() + "@test.cl";
        Api.exigir(api.post("/administradores", api.admin(), """
                {"nombre":"Administrador HU22","correo":"%s","password":"%s"}
                """.formatted(correo, Api.CLAVE)), "alta", 201);
        return correo;
    }
    private String cuerpo(String correo, String actual, String nueva) {
        return """
                {"nombre":"Nombre Actualizado","correo":"%s","passwordActual":"%s","password":"%s"}
                """.formatted(correo, actual, nueva);
    }

    @Test void fijaLaClaveDeUnSolicitanteODeOtroAdministradorYNadaMas() {
        for (String correo : List.of(api.solicitante().correo(), administrador())) {
            Map<String, Object> antes = jdbc.queryForMap("select nombre, correo, telefono from usuario where correo = ?", correo);
            // El resto del cuerpo se ignora, aunque no cumpla las reglas del PUT de la cuenta propia.
            var respuesta = Api.exigir(api.put("/usuarios/" + correo.toUpperCase(java.util.Locale.ROOT), api.admin(), """
                    {"password":"%s","nombre":"x","correo":"otro","telefono":"1","passwordActual":"cualquiera"}
                    """.formatted(NUEVA)), "restablecer", 200);
            // Compara el resultado real con lo esperado; cualquier diferencia hace fallar la prueba.
            assertThat(respuesta.texto("$.correo")).isEqualTo(correo);
            assertThat(respuesta.cuerpo()).doesNotContain(NUEVA, "password", "$2");
            assertThat(jdbc.queryForMap("select nombre, correo, telefono from usuario where correo = ?", correo)).isEqualTo(antes);
            assertThat(encoder.matches(NUEVA, columna(correo, "password_hash"))).isTrue();
            assertThat(CORREO.getReceivedMessages()).isEmpty();

            assertThat(api.iniciarSesion(correo, Api.CLAVE).status()).isEqualTo(401);
            var login = Api.exigir(api.iniciarSesion(correo, NUEVA), "entrar con la nueva", 200);
            assertThat(login.cuerpo()).doesNotContain("cambioPasswordRequerido");
            // Sirve de inmediato: no hay un cambio obligatorio antes de operar.
            assertThat(api.get("/viajes", login.texto("$.accessToken")).status()).isEqualTo(200);
        }
    }

    @Test void conductorOCuentaInexistenteDanNotFoundAntesDeRevisarLaClave() {
        var conductor = api.conductor();
        String antes = columna(conductor.correo(), "password_hash");
        for (String correo : List.of(conductor.correo(), "ausente-" + System.nanoTime() + "@test.cl")) {
            for (String pedido : List.of("{\"password\":\"" + NUEVA + "\"}", "{\"password\":\"corta\"}", "{}")) {
                assertThat(api.put("/usuarios/" + correo, api.admin(), pedido).status()).as(pedido).isEqualTo(404);
            }
        }
        assertThat(columna(conductor.correo(), "password_hash")).isEqualTo(antes);
        assertThat(api.iniciarSesion(conductor.correo(), Api.CLAVE).status()).isEqualTo(200);
    }

    @Test void exigeUnaClaveValidaYNoCambiaNadaSiNoLoEs() {
        String correo = api.solicitante().correo(), antes = columna(correo, "password_hash");
        Map<String, String> casos = Map.of(
                "{}", "password: Es obligatorio.",
                "{\"password\":null}", "password: Es obligatorio.",
                "{\"password\":\"\"}", "password: Es obligatorio.",
                "{\"password\":\"corta1\"}", "password: Debe tener entre 8 y 72 caracteres.",
                "{\"password\":\"sinnumeros\"}", "password: Debe incluir al menos una letra y un dígito.",
                "{\"password\":\"" + "ñ".repeat(36) + "1\"}", "password: Debe ocupar como máximo 72 bytes en UTF-8.");
        casos.forEach((pedido, mensaje) -> {
            var error = api.put("/usuarios/" + correo, api.admin(), pedido);
            assertThat(error.status()).as(pedido).isEqualTo(400);
            assertThat(error.texto("$.message")).as(pedido).isEqualTo(mensaje);
        });
        assertThat(columna(correo, "password_hash")).isEqualTo(antes);
    }

    @Test void soloElAdministradorFijaLaClaveDeOtraCuenta() {
        var cuenta = api.solicitante(); var otra = api.solicitante(); var conductor = api.conductor();
        String antes = columna(cuenta.correo(), "password_hash"), pedido = "{\"password\":\"" + NUEVA + "\"}";
        assertThat(api.put("/usuarios/" + cuenta.correo(), null, pedido).status()).isEqualTo(401);
        assertThat(api.put("/usuarios/" + cuenta.correo(), otra.token(), pedido).status()).isEqualTo(403);
        assertThat(api.put("/usuarios/ausente@test.cl", otra.token(), pedido).status()).isEqualTo(403);
        assertThat(api.put("/usuarios/" + cuenta.correo(), conductor.token(), pedido).status()).isEqualTo(403);
        assertThat(columna(cuenta.correo(), "password_hash")).isEqualTo(antes);
    }

    @Test void enSuPropiaCuentaElAdministradorSigueEnviandoElFormularioCompletoYLaClaveActual() {
        String correo = administrador(), token = api.login(correo, Api.CLAVE), antes = columna(correo, "password_hash");
        var incompleto = api.put("/usuarios/" + correo, token, "{\"password\":\"" + NUEVA + "\"}");
        assertThat(incompleto.status()).isEqualTo(400);
        assertThat(incompleto.texto("$.message")).isEqualTo("correo: Es obligatorio.\nnombre: Es obligatorio.");
        var sinActual = api.put("/usuarios/" + correo.toUpperCase(java.util.Locale.ROOT), token, """
                {"nombre":"Administrador","correo":"%s","password":"%s"}""".formatted(correo, NUEVA));
        assertThat(sinActual.status()).isEqualTo(400);
        assertThat(sinActual.texto("$.message")).isEqualTo("passwordActual: No coincide.");
        assertThat(columna(correo, "password_hash")).isEqualTo(antes);
    }

    @Test void cuentaPendienteRecibeLaClaveNuevaPeroNoPuedeEntrar() {
        var pendiente = api.solicitante();
        jdbc.update("update solicitante s join usuario u on u.id_usuario=s.id_usuario set s.estado_solicitante_id=(select id from estado_solicitante where estado='PENDIENTE') where u.correo=?", pendiente.correo());
        Api.exigir(api.restablecerPassword(api.admin(), pendiente.correo(), NUEVA), "restablecer", 200);
        assertThat(api.iniciarSesion(pendiente.correo(), NUEVA).status()).isEqualTo(403);
    }

    @Test void laRecuperacionConContrasenaTemporalYaNoExiste() {
        String pedido = "{\"correo\":\"" + api.solicitante().correo() + "\"}";
        assertThat(api.post("/auth/recuperar-password", api.admin(), pedido).status()).isEqualTo(403);
        assertThat(api.post("/auth/recuperar-password", null, pedido).status()).isEqualTo(401);
    }

    @Test void cambioPropioExigeClaveActualCorreoInmutableYReglas() {
        var cuenta = api.solicitante();
        String ruta = "/usuarios/" + cuenta.correo(), original = api.get(ruta, cuenta.token()).cuerpo();
        assertThat(api.put(ruta, cuenta.token(), cuerpo(cuenta.correo(), "", NUEVA)).status()).isEqualTo(400);
        assertThat(api.put(ruta, cuenta.token(), cuerpo("otra@test.cl", Api.CLAVE, NUEVA)).status()).isEqualTo(400);
        assertThat(api.put(ruta, cuenta.token(), cuerpo(cuenta.correo(), Api.CLAVE, "sinNumeros")).status()).isEqualTo(400);
        assertThat(api.get(ruta, cuenta.token()).cuerpo()).isEqualTo(original);
        Api.exigir(api.put(ruta, cuenta.token(), cuerpo(cuenta.correo(), Api.CLAVE, NUEVA)), "cambiar", 200);
        assertThat(api.iniciarSesion(cuenta.correo(), Api.CLAVE).status()).isEqualTo(401);
        assertThat(api.iniciarSesion(cuenta.correo(), NUEVA).status()).isEqualTo(200);
    }

    @Test void dosCambiosSimultaneosNoAceptanDosVecesLaClaveAnterior() throws Exception {
        var cuenta = api.solicitante(); String ruta = "/usuarios/" + cuenta.correo();
        // Las tareas esperan esta señal para comenzar juntas y reproducir dos peticiones que compiten por los mismos datos.
        var inicio = new CountDownLatch(1);
        // Usa hilos separados para que las dos operaciones puedan avanzar al mismo tiempo.
        try (var hilos = Executors.newFixedThreadPool(2)) {
            var a = hilos.submit(() -> { inicio.await(); return api.put(ruta, cuenta.token(), cuerpo(cuenta.correo(), Api.CLAVE, "NuevaClave111")).status(); });
            var b = hilos.submit(() -> { inicio.await(); return api.put(ruta, cuenta.token(), cuerpo(cuenta.correo(), Api.CLAVE, "NuevaClave222")).status(); });
            // Libera la señal de espera para que las operaciones preparadas puedan continuar.
            inicio.countDown();
            assertThat(List.of(a.get(30, TimeUnit.SECONDS), b.get(30, TimeUnit.SECONDS))).containsExactlyInAnyOrder(200, 400);
        }
    }

    @Test void rollbackDeRestablecimientoConservaLaClave() {
        String correo = api.solicitante().correo(), antes = columna(correo, "password_hash");
        // Ejecuta los cambios dentro de una transacción controlada para comprobar también qué ocurre al deshacerla.
        assertThatThrownBy(() -> new TransactionTemplate(transacciones).executeWithoutResult(tx -> {
            usuarios.fijarPassword(correo, NUEVA, null);
            throw new IllegalStateException("Revertir");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(columna(correo, "password_hash")).isEqualTo(antes);
    }
}
