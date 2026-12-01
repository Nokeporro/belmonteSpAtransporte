/*
 * Comprueba la creación de administradores con la contraseña inicial que define quien los registra.
 * IT significa prueba de integración: recorre varias capas y usa la base de datos de pruebas.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.belmontespa.transporte.config.JwtProvider;
import cl.belmontespa.transporte.dto.request.AdministradorDTORequest;
import cl.belmontespa.transporte.service.AdministradorService;
import cl.belmontespa.transporte.support.Api;
import cl.belmontespa.transporte.support.IntegrationTest;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class HU28IT extends IntegrationTest {
    private static final String INICIAL = "Inicial12345";
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired AdministradorService administradores;
    @Autowired PlatformTransactionManager transacciones;
    @Autowired JwtProvider jwt;
    private String correo() { return "hu28-" + System.nanoTime() + "@test.cl"; }
    private String cuerpo(String correo) {
        return "{\"nombre\":\"Nueva Administradora\",\"correo\":\"" + correo + "\",\"password\":\"" + INICIAL + "\"}";
    }
    private String crear() {
        String correo = correo(); Api.exigir(api.post("/administradores", api.admin(), cuerpo(correo)), "alta", 201); return correo;
    }
    private String columna(String correo, String campo) {
        return jdbc.queryForObject("select " + campo + " from usuario where correo=?", String.class, correo);
    }
    private String cambio(String correo, String actual) {
        return "{\"nombre\":\"Nueva Administradora\",\"correo\":\"" + correo + "\",\"password\":\"NuevaClave987\",\"passwordActual\":\"" + actual + "\"}";
    }

    @Test void altaNormalizadaGuardaLaClaveConBcryptYRespondeSinSecretos() {
        String correo = correo();
        var alta = Api.exigir(api.post("/administradores", api.admin(), cuerpo("  " + correo.toUpperCase(java.util.Locale.ROOT) + "  ")
                .replace("Nueva Administradora", "  Nueva Administradora  ").replace("\"password\"", "\"telefono\":\"9 5555-0101\",\"password\"")), "alta normalizada", 201);
        // Compara el resultado real con lo esperado; cualquier diferencia hace fallar la prueba.
        assertThat(alta.texto("$.nombre")).isEqualTo("Nueva Administradora");
        assertThat(alta.texto("$.correo")).isEqualTo(correo); assertThat(alta.texto("$.telefono")).isEqualTo("+56955550101");
        assertThat(alta.texto("$.fechaRegistro")).isNotBlank();
        assertThat(alta.cuerpo()).doesNotContain(INICIAL, "password", "Hash", "$2");
        String hash = columna(correo, "password_hash");
        assertThat(hash).startsWith("$2").isNotEqualTo(INICIAL); assertThat(encoder.matches(INICIAL, hash)).isTrue();
        var guardado = Api.exigir(api.get("/administradores/" + correo.toUpperCase(java.util.Locale.ROOT), api.admin()), "consultar", 200);
        assertThat(guardado.cuerpo()).isEqualTo(alta.cuerpo());
    }

    @Test void elNuevoAdministradorEntraYOperaSinCambiarLaClave() {
        String correo = crear();
        var login = Api.exigir(api.iniciarSesion(correo, INICIAL), "login inicial", 200);
        assertThat(login.cuerpo()).doesNotContain("cambioPasswordRequerido");
        String token = login.texto("$.accessToken");
        assertThat(jwt.decoder().decode(token).getClaims()).doesNotContainKey("temporal");
        for (String ruta : List.of("/usuarios/" + correo, "/viajes", "/administradores"))
            assertThat(api.get(ruta, token).status()).as(ruta).isEqualTo(200);
        assertThat(api.post("/administradores", token, cuerpo(correo())).status()).isEqualTo(201);
    }

    @Test void laClaveInicialSePuedeCambiarEnElPerfil() {
        String correo = crear(), token = api.login(correo, INICIAL), hash = columna(correo, "password_hash");
        assertThat(api.put("/usuarios/" + correo, token, cambio(correo, "Incorrecta123")).status()).isEqualTo(400);
        assertThat(columna(correo, "password_hash")).isEqualTo(hash);
        Api.exigir(api.put("/usuarios/" + correo, token, cambio(correo, INICIAL)), "cambiar", 200);
        assertThat(api.iniciarSesion(correo, INICIAL).status()).isEqualTo(401);
        assertThat(api.iniciarSesion(correo, "NuevaClave987").status()).isEqualTo(200);
    }

    @Test void soloAdministradorAutenticadoDaDeAltaYCorreosRepetidosNoSeSobrescriben() {
        String correo = crear(), hash = columna(correo, "password_hash");
        assertThat(api.post("/administradores", null, cuerpo(correo())).status()).isEqualTo(401);
        for (String token : List.of(api.conductor().token(), api.solicitante().token()))
            assertThat(api.post("/administradores", token, cuerpo(correo())).status()).isEqualTo(403);
        for (String repetido : List.of(correo.toUpperCase(java.util.Locale.ROOT), Api.ADMIN_CORREO, api.conductor().correo(), api.solicitante().correo()))
            assertThat(api.post("/administradores", api.admin(), cuerpo(repetido)).status()).isEqualTo(409);
        assertThat(columna(correo, "password_hash")).isEqualTo(hash);
    }

    @Test void validarAntesDeCrearEvitaCuentasIncompletasYElListadoOrdenaNombreYCorreo() {
        String correo = correo(), valido = cuerpo(correo);
        for (String invalido : List.of(valido.replace(INICIAL, "corta"), valido.replace(INICIAL, "abcdefgh"),
                valido.replace(INICIAL, "ñ".repeat(36) + "1"), valido.replace("Nueva Administradora", "A"),
                valido.replace(correo, "invalido"), valido.replace("\"password\":\"" + INICIAL + "\"", "\"password\":null"),
                valido.replace(",\"password\":\"" + INICIAL + "\"", ""))) {
            assertThat(api.post("/administradores", api.admin(), invalido).status()).isEqualTo(400);
        }
        assertThat(jdbc.queryForObject("select count(*) from usuario where correo=?", Integer.class, correo)).isZero();
        String prefijo = "OrdenHU28" + System.nanoTime(), a = "a-" + correo, b = "b-" + correo, z = "z-" + correo;
        for (String c : List.of(b, z, a)) Api.exigir(api.post("/administradores", api.admin(), cuerpo(c)
                .replace("Nueva Administradora", prefijo + (c.equals(z) ? " Zeta" : " Ana"))), "alta orden", 201);
        var lista = Api.exigir(api.get("/administradores", api.admin()), "listar", 200);
        assertThat(lista.<List<String>>json("$[?(@.nombre =~ /" + prefijo + ".*/)].correo")).containsExactly(a, b, z);
    }

    @Test void altasSimultaneasDejanUnaCuentaYUnRol() throws Exception {
        String correo = correo(), token = api.admin(); var inicio = new CountDownLatch(1);
        // Usa hilos separados para que las dos operaciones puedan avanzar al mismo tiempo.
        try (var hilos = Executors.newFixedThreadPool(2)) {
            var a = hilos.submit(() -> { inicio.await(); return api.post("/administradores", token, cuerpo(correo)).status(); });
            var b = hilos.submit(() -> { inicio.await(); return api.post("/administradores", token, cuerpo(correo.toUpperCase(java.util.Locale.ROOT))).status(); });
            // Libera la señal de espera para que las operaciones preparadas puedan continuar.
            inicio.countDown(); assertThat(List.of(a.get(30, TimeUnit.SECONDS), b.get(30, TimeUnit.SECONDS))).containsExactlyInAnyOrder(201, 409);
        }
        assertThat(jdbc.queryForObject("select count(*) from usuario where correo=?", Integer.class, correo)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from administrador a join usuario u on a.id_usuario=u.id_usuario where u.correo=?", Integer.class, correo)).isEqualTo(1);
    }

    @Test void rollbackNoDejaUsuarioNiAdministrador() {
        String correo = correo();
        // Ejecuta los cambios dentro de una transacción controlada para comprobar también qué ocurre al deshacerla.
        assertThatThrownBy(() -> new TransactionTemplate(transacciones).executeWithoutResult(tx -> {
            administradores.crear(new AdministradorDTORequest("Administrador Revertido", correo, null, INICIAL));
            throw new IllegalStateException("Revertir alta");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("select count(*) from usuario where correo=?", Integer.class, correo)).isZero();
        assertThat(api.get("/administradores/" + correo, api.admin()).status()).isEqualTo(404);
    }
}
