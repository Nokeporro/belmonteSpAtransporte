package cl.belmontespa.transporte.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

@Component
/**
 * Crea y comprueba JWT: pases firmados que contienen cuenta, rol, vencimiento y marca de contraseña temporal.
 */
public class JwtProvider {

	private final SecretKey key;
	private final JwtEncoder encoder;
	private final long expirationSeconds;

	// Carga la clave secreta Base64 y exige que la duración del token sea positiva.
	public JwtProvider(
			@Value("${app.jwt.secret}") String base64Secret,
			@Value("${app.jwt.expiration-seconds:28800}") long expirationSeconds) {
		if (expirationSeconds < 1) {
			throw new IllegalArgumentException("La expiración del JWT debe ser positiva");
		}
		this.key = new SecretKeySpec(Base64.getDecoder().decode(base64Secret), "HmacSHA256");
		this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
		this.expirationSeconds = expirationSeconds;
	}

	// Firma el token con cuenta, rol y vencimiento; la variante sin temporal equivale a una sesión habitual.
	public String generar(String correo, String rol) {
		return generar(correo, rol, false);
	}

	// Firma el token con cuenta, rol y vencimiento; la variante sin temporal equivale a una sesión habitual.
	public String generar(String correo, String rol, boolean temporal) {
		Instant ahora = Instant.now();
		// Los claims son los datos firmados del pase: cuenta, rol, marca temporal y fechas de emisión y caducidad.
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(correo)
				.claim("rol", rol)
				.claim("temporal", temporal)
				.issuedAt(ahora)
				.expiresAt(ahora.plusSeconds(expirationSeconds))
				.build();
		// La firma permite detectar cambios en el token; el contenido del JWT no está cifrado.
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	// Prepara la comprobación de firma y vencimiento con la misma clave secreta del emisor.
	public JwtDecoder decoder() {
		return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
	}

	// Expone la duración en segundos para que el login informe cuándo vencerá el token.
	public long getExpirationSeconds() {
		return expirationSeconds;
	}
}
