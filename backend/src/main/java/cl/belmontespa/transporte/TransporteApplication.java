package cl.belmontespa.transporte;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
/**
 * Punto de inicio del backend: Spring prepara la configuración, conecta los servicios y abre el servidor HTTP.
 */
public class TransporteApplication {

	// Entrega el control a Spring Boot para poner en marcha el backend.
	public static void main(String[] args) {
		SpringApplication.run(TransporteApplication.class, args);
	}

}
