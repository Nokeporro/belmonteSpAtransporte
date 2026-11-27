package cl.belmontespa.transporte.client;

import java.util.Map;

/**
 * Contrato para enviar avisos a Firebase; permite reemplazar el emisor real por uno de prueba.
 */
public interface FcmSender {

	// Contrato de envío: recibe dispositivo, texto visible y datos para abrir una pantalla.
	void enviar(String tokenFcm, String titulo, String mensaje, Map<String, String> datos);

	// Conserva si el fallo significa que el dispositivo ya no está registrado en Firebase.
	class FcmException extends RuntimeException {

		private final boolean tokenNoRegistrado;

		// Guarda el motivo y la causa original para que el cliente pueda distinguir este caso.
		public FcmException(boolean tokenNoRegistrado, String mensaje, Throwable causa) {
			super(mensaje, causa);
			this.tokenNoRegistrado = tokenNoRegistrado;
		}

		// Indica si Firebase informó que ese destino de dispositivo ya no existe.
		public boolean isTokenNoRegistrado() {
			return tokenNoRegistrado;
		}
	}
}
