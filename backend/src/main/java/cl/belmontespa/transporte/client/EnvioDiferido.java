package cl.belmontespa.transporte.client;

import java.util.concurrent.Executor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
final class EnvioDiferido {

	private EnvioDiferido() {
	}

	// Programa tras confirmar la transacción; si no hay una, despacha inmediatamente y registra los fallos de envío.
	static void ejecutar(Executor executor, String descripcion, Runnable tarea) {
		Runnable seguro = () -> {
			try {
				tarea.run();
			} catch (RuntimeException e) {
				log.warn("No se pudo {}: {}", descripcion, e.toString());
			}
		};
		// Evita avisar de un cambio que todavía puede deshacerse por un error de base de datos.
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				// Solo se ejecuta después de guardar los datos; una operación deshecha no genera este aviso.
				public void afterCommit() {
					despachar(executor, descripcion, seguro);
				}
			});
		} else {
			despachar(executor, descripcion, seguro);
		}
	}

	// Entrega el trabajo al ejecutor sin dejar que un fallo al programarlo rompa la operación principal.
	private static void despachar(Executor executor, String descripcion, Runnable tarea) {
		try {
			executor.execute(tarea);
		} catch (RuntimeException e) {
			log.warn("No se pudo programar {}: {}", descripcion, e.toString());
		}
	}
}
