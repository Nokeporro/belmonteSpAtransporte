// Listas cerradas de valores permitidos en la app. Los nombres coinciden con los códigos de la API.
package cl.belmontespa.myapplication.model


// Recorrido principal del viaje; cancelar lo saca de la agenda sin borrar su historial.
enum class EstadoViaje { PENDIENTE, ASIGNADO, EN_CURSO, FINALIZADO, CANCELADO }

// Separa pagos pendientes, recibidos y sus posibles cierres o devoluciones.
enum class EstadoPago { PENDIENTE, PAGADO, RECHAZADO, ANULADO, REEMBOLSADO }

// Ocupado significa que está realizando un viaje, no solo que tiene uno agendado.
enum class EstadoConductor { DISPONIBLE, OCUPADO }

// En uso indica un viaje en curso; una asignación futura no cambia este estado.
enum class EstadoMovil { DISPONIBLE, EN_USO }

// La aprobación controla si una cuenta solicitante puede entrar y operar.
enum class EstadoSolicitante { PENDIENTE, APROBADO, RECHAZADO }

// Un conflicto detiene los reintentos de ese viaje hasta que se revise.
enum class EstadoEnvio { PENDIENTE, CONFLICTO }

// Cada tipo tiene una validación distinta antes de enviar el documento.
enum class TipoDocumento { RUT, PASAPORTE }

// Son formas de registrar un pago; la app no procesa cobros bancarios.
enum class MedioPago { TRANSFERENCIA, TARJETA_DEBITO, TARJETA_CREDITO, EFECTIVO }

// Opciones de comprobante disponibles para el registro administrativo.
enum class TipoRecibo { BOLETA, FACTURA }
