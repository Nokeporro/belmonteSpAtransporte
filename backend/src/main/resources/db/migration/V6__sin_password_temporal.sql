-- C05: las contraseñas no vencen y el sistema ya no genera temporales (README, "Autenticación").
-- V1 a V5 son históricas y no se editan; esta migración corre también sobre bases con datos.
-- MariaDB no revierte el DDL: antes de aplicarla sobre datos que importen, se respalda la base.

-- Una cuenta marcada con '*' solo podía entrar con su temporal, que pasa a ser su contraseña,
-- también si ya había vencido. Sin este paso, el Administrador inicial no podría entrar.
UPDATE usuario
   SET password_hash = password_temporal_hash
 WHERE password_hash = '*'
   AND password_temporal_hash IS NOT NULL;

-- Las demás cuentas conservan su contraseña y pierden cualquier temporal pendiente.
ALTER TABLE usuario
  DROP COLUMN password_temporal_hash,
  DROP COLUMN password_temporal_expira;
