/*
 * Comprueba que el alta de un administrador guarda la contraseña inicial como su contraseña.
 * Cada @Test es un caso independiente. Primero prepara datos, luego ejecuta una acción y finalmente
 * comprueba el resultado.
 */
package cl.belmontespa.transporte.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cl.belmontespa.transporte.dto.request.AdministradorDTORequest;
import cl.belmontespa.transporte.repository.AdministradorRepository;
import cl.belmontespa.transporte.repository.SolicitanteRepository;
import cl.belmontespa.transporte.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AltaAdministradorTest {
    @Test void guardaLaContrasenaInicialConBcrypt() {
        var repos = mock(UsuarioRepository.class);
        when(repos.saveAndFlush(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
        var encoder = new BCryptPasswordEncoder();
        var administradores = mock(AdministradorRepository.class);
        var usuarios = new UsuarioService(repos, administradores, mock(SolicitanteRepository.class), encoder);
        var servicio = new AdministradorService(administradores, usuarios, mock(EntityManager.class));
        var cuenta = servicio.nuevaEntidad(new AdministradorDTORequest("Administrador", "admin@test.cl", null, "Inicial12345")).getUsuario();
        // Compara el resultado real con lo esperado; cualquier diferencia hace fallar la prueba.
        assertThat(encoder.matches("Inicial12345", cuenta.getPasswordHash())).isTrue();
    }
}
