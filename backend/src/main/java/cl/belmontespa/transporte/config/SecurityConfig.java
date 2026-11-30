package cl.belmontespa.transporte.config;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
/**
 * Define qué rutas son públicas y qué roles pueden usar las demás. Cada petición debe traer su JWT si requiere acceso.
 */
public class SecurityConfig {

	private static final String ADM = "ADMINISTRADOR";
	private static final String CON = "CONDUCTOR";
	private static final String SOL = "SOLICITANTE";

	@Bean
	// Ordena autenticación y permisos por método HTTP y ruta; lo no declarado se rechaza.
	public SecurityFilterChain securityFilterChain(HttpSecurity http, tools.jackson.databind.ObjectMapper json) throws Exception {
		return http
				// La API usa JWT enviado en la cabecera, sin login de formulario ni sesión guardada en el servidor.
				.csrf(csrf -> csrf.disable())
				.httpBasic(basic -> basic.disable())
				.formLogin(form -> form.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(rolDelToken())))
				// Primero verifica el JWT y luego restringe las sesiones que aún deben cambiar contraseña.
				.addFilterAfter(new PasswordTemporalFilter(json), org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class)
				// Las reglas se evalúan en este orden; cada una combina verbo HTTP, ruta y permiso requerido.
				.authorizeHttpRequests(auth -> auth
						// Entrada, registro y sesión: permitAll abre una ruta; las otras reglas exigen el permiso indicado.
						.requestMatchers("/error").permitAll()
						.requestMatchers(POST, "/api/v1/auth/login").permitAll()
						.requestMatchers(POST, "/api/v1/auth/recuperar-password").hasRole(ADM)
						.requestMatchers(POST, "/api/v1/solicitantes").permitAll()
						.requestMatchers(POST, "/api/v1/abordajes").permitAll()
						.requestMatchers(POST, "/api/v1/auth/logout", "/api/v1/auth/token-fcm").authenticated()
						.requestMatchers(GET, "/api/v1/catalogos").hasAnyRole(ADM, CON, SOL)

						// Entrar a una ruta por rol no basta: los controladores verifican además si el recurso es propio.
						.requestMatchers(GET, "/api/v1/usuarios", "/api/v1/usuarios/*").hasAnyRole(ADM, CON, SOL)
						.requestMatchers(PUT, "/api/v1/usuarios/*").hasAnyRole(ADM, SOL)

						.requestMatchers("/api/v1/administradores/**").hasRole(ADM)

						// El conductor puede consultar su ficha; crear, editar o dar de baja requiere administración.
						.requestMatchers(GET, "/api/v1/conductores/*").hasAnyRole(ADM, CON)
						.requestMatchers(GET, "/api/v1/conductores").hasRole(ADM)
						.requestMatchers(POST, "/api/v1/conductores").hasRole(ADM)
						.requestMatchers(POST, "/api/v1/conductores/*/activo").hasRole(ADM)
						.requestMatchers(PUT, "/api/v1/conductores/*").hasRole(ADM)

						.requestMatchers(GET, "/api/v1/solicitantes/*").hasAnyRole(ADM, SOL)
						.requestMatchers(GET, "/api/v1/solicitantes").hasRole(ADM)
						.requestMatchers(POST, "/api/v1/solicitantes/*/aprobar", "/api/v1/solicitantes/*/rechazar").hasRole(ADM)

						.requestMatchers(GET, "/api/v1/empresas/**").hasRole(ADM)

						.requestMatchers("/api/v1/moviles/**", "/api/v1/habilitaciones-movil-conductor/**").hasRole(ADM)

						// Solo administración modifica pagos; el cliente puede consultar únicamente los de sus viajes.
						.requestMatchers(POST, "/api/v1/pagos", "/api/v1/pagos/*/estado").hasRole(ADM)
						.requestMatchers(GET, "/api/v1/pagos/**").hasAnyRole(ADM, SOL)

						.requestMatchers(POST, "/api/v1/pasajeros", "/api/v1/pasajeros-viaje").hasRole(SOL)
						.requestMatchers(GET, "/api/v1/pasajeros/**").hasRole(ADM)
						.requestMatchers(GET, "/api/v1/pasajeros-viaje/**").hasAnyRole(ADM, SOL)

						// Asigna administración, conduce el conductor y crea solicitudes el cliente.
						.requestMatchers(POST, "/api/v1/viajes/*/asignar").hasRole(ADM)
						.requestMatchers(POST, "/api/v1/viajes/*/estado").hasRole(CON)
						.requestMatchers(POST, "/api/v1/viajes/*/rechazar").hasRole(CON)
						.requestMatchers(POST, "/api/v1/viajes").hasRole(SOL)
						.requestMatchers(POST, "/api/v1/viajes/*/cancelar").hasAnyRole(ADM, SOL)
						.requestMatchers(GET, "/api/v1/viajes/**").hasAnyRole(ADM, CON, SOL)

						// Una ruta nueva queda cerrada hasta que se le defina un permiso de forma explícita.
						.anyRequest().denyAll())
				.build();
	}

	@Bean
	// Comparte el verificador JWT con el filtro de seguridad de Spring.
	public JwtDecoder jwtDecoder(JwtProvider jwtProvider) {
		return jwtProvider.decoder();
	}

	@Bean
	// BCrypt crea y comprueba huellas de contraseñas sin guardar su texto original.
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	// Traduce el campo rol del JWT a los permisos ROLE_... que usan las reglas de acceso.
	private static JwtAuthenticationConverter rolDelToken() {
		JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
		roles.setAuthoritiesClaimName("rol");
		roles.setAuthorityPrefix("ROLE_");
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(roles);
		return converter;
	}
}
