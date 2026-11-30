/*
 * Reemplaza el envío real de Firebase por una lista de avisos en memoria. Así las pruebas revisan
 * destinatario y contenido sin avisar a teléfonos.
 */
package cl.belmontespa.transporte.support;

import cl.belmontespa.transporte.client.FcmSender;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public class FcmGrabador implements FcmSender {

	// Guarda una foto del aviso que se habría enviado: destinatario, título, texto y datos de navegación.
	public record Envio(String token, String titulo, String mensaje, Map<String, String> datos) {
	}

	// La lista admite escrituras de varios hilos, como los envíos que ocurren después de confirmar una transacción.
	private final List<Envio> envios = new CopyOnWriteArrayList<>();

	@Override
	// En lugar de usar la red, agrega el aviso a la lista de resultados de la prueba.
	public void enviar(String tokenFcm, String titulo, String mensaje, Map<String, String> datos) {
		envios.add(new Envio(tokenFcm, titulo, mensaje, datos));
	}

	// Devuelve una copia para revisar los avisos sin permitir que la prueba cambie la lista interna.
	public List<Envio> envios() {
		return List.copyOf(envios);
	}

	// Filtra por teléfono para comprobar que solo recibió los avisos que le correspondían.
	public List<Envio> para(String tokenFcm) {
		return envios().stream().filter(envio -> envio.token().equals(tokenFcm)).toList();
	}

	// Vacía los resultados antes de probar el siguiente escenario.
	public void limpiar() {
		envios.clear();
	}
}
