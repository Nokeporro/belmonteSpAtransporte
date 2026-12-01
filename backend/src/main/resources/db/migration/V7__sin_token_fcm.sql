-- C06: la aplicación no envía notificaciones push ni usa servicios de mensajería de terceros
-- (README, "Comunicación sin servicios de terceros"). V1 a V6 son históricas y no se editan.
-- Los valores guardados solo servían para enviar avisos; MariaDB no revierte este cambio.
ALTER TABLE usuario
  DROP INDEX uk_usuario_token_fcm,
  DROP COLUMN token_fcm;
