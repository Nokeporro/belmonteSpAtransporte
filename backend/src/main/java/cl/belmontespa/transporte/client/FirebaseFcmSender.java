package cl.belmontespa.transporte.client;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import java.util.Map;

/**
 * Adapta el contrato FcmSender a la biblioteca real de Firebase y traduce sus errores.
 */
public class FirebaseFcmSender implements FcmSender {

	private final FirebaseMessaging messaging;

	// Recibe las dependencias que necesita esta clase; el código que las usa queda en los métodos siguientes.
	public FirebaseFcmSender(FirebaseMessaging messaging) {
		this.messaging = messaging;
	}

	@Override
	@SuppressWarnings("deprecation")
	// Arma el mensaje real y distingue un token ya eliminado de otros fallos de Firebase.
	public void enviar(String tokenFcm, String titulo, String mensaje, Map<String, String> datos) {
		Message message = Message.builder()
				.setToken(tokenFcm)
				.setNotification(Notification.builder().setTitle(titulo).setBody(mensaje).build())
				.putAllData(datos)
				.build();
		try {
			messaging.send(message);
		} catch (FirebaseMessagingException e) {
			MessagingErrorCode codigo = e.getMessagingErrorCode();
			throw new FcmException(codigo == MessagingErrorCode.UNREGISTERED,
					"FCM rechazó el envío (" + e.getErrorCode() + (codigo == null ? "" : "/" + codigo) + "): "
							+ e.getMessage(), e);
		}
	}
}
