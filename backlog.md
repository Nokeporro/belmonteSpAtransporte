# Backlog priorizado

**Proyecto:** Aplicación de Belmonte SpA · **Actualizado:** 01-12-2026 ·
**Fecha límite:** 01-12-2026, antes de las 20:00 (ampliada desde las 08:00) ·
**Equipo:** un solo desarrollador (el otro integrante no está disponible).

Fuente: [README.md](README.md) (la especificación; si este backlog difiere, gana el README). La
excepción son sus reglas de trabajo en equipo, que hoy no se pueden cumplir: el reparto A/B del
[Plan de trabajo](README.md#plan-de-trabajo) y la aprobación del otro integrante en
[Ramas y pull requests](README.md#ramas-y-pull-requests) y en
[Definición de terminado](README.md#definición-de-terminado).

La cola sale de la auditoría del 30-11 sobre `5b7b5a4` (código, pruebas y emulador con la build
`demo`; Android revisado por muestreo).

## Antes de empezar

- [x] Commit de lo hecho el 30-11 (`770efb8`): README, retiro de Maps y Waze y este backlog,
  juntos.
- [ ] Preparar el keystore y sus claves antes de las 18:00 ([E02](#e02-apk-release-v100)). El 01-12
  no estaban configurados.

## Margen hasta el congelamiento

Las estimaciones son gruesas y no están medidas; incluyen apoyo de IA. Los ajustes de código
de la cola (C01 a C15) están terminados. Queda la entrega (E01 y E02) y, si hay tiempo, E03; lo que
la frena depende de ti: el keystore y la dirección del anfitrión.

## Cola

Un solo desarrollador la recorre en orden. **P0:** entorno; **P1:** historias de prioridad Alta;
**P2:** resto de los incumplimientos; **P3:** detalles. La última hora indicada supone usar la
estimación mayor y terminar a las 18:00.

| # | Ajuste | Prio. | HU / requisito | Estimación | Empezar a más tardar | Estado |
|---|---|---|---|---|---|---|
| C01 | [MariaDB solo local y `.env.demo.example`](#c01-mariadb-solo-local-y-envdemoexample) | P0 | Entorno | 15 min | — | Hecho |
| C02 | [Aviso de envío sin respuesta](#c02-aviso-de-envío-sin-respuesta) | P1 | HU02 | 45 min | — | Hecho |
| C03 | [Deslizar para actualizar](#c03-deslizar-para-actualizar) | P1 | HU07, RF07 | 1 h | — | Hecho |
| C04 | [Búsqueda con Nominatim y retiro de Places](#c04-búsqueda-con-nominatim-y-retiro-de-places) | P1 | HU02, RNF07 | 3 h | — | Hecho |
| C05 | [Contraseñas](#c05-contraseñas) | P2 | HU22, HU28, RF21 | 3 a 4 h | — | Hecho |
| C06 | [Retiro de correo y push](#c06-retiro-de-correo-y-push) | P2 | HU27, RNF07 | 2 a 3 h | — | Hecho |
| C07 | [«Ver mapa» del Conductor y URL del estilo](#c07-ver-mapa-del-conductor-y-url-del-estilo) | P3 | RNF04 | 20 min | — | Hecho |
| C08 | [Mensajes que no se muestran](#c08-mensajes-que-no-se-muestran) | P3 | Textos y estado | 1,5 h | — | Hecho |
| C09 | [Catálogos al iniciar sesión](#c09-catálogos-al-iniciar-sesión) | P3 | Sesión | 45 min | — | Hecho |
| C10 | [Tipografía y botón de envío](#c10-tipografía-y-botón-de-envío) | P3 | Textos y tema | 30 min | — | Hecho |
| C11 | [Log de errores de la base](#c11-log-de-errores-de-la-base) | P3 | RNF08 | 15 min | — | Hecho |
| C12 | [Volver a la lista sin acceso al viaje](#c12-volver-a-la-lista-sin-acceso-al-viaje) | P3 | RF07 | 45 min | — | Hecho |
| C13 | [Formularios con el teclado abierto](#c13-formularios-con-el-teclado-abierto) | P2 | Accesibilidad | 30 min | — | Hecho |
| C14 | [Barra de estado en el mapa](#c14-barra-de-estado-en-el-mapa) | P3 | Accesibilidad | 15 min | — | Hecho |
| C15 | [Barra inferior con texto al 200 %](#c15-barra-inferior-con-texto-al-200-) | P3 | Accesibilidad | 15 min | — | Hecho |

### Reglas de corte

- **El código se congela a las 18:00.** No se empieza lo que no alcance a terminar.
- Cada ajuste termina compilando, con sus pruebas en verde y con su commit. Así se puede cortar
  después de cualquiera.
- Lo que no se haga queda declarado como pendiente en la entrega.
- Borrar archivos requiere un `rm` ejecutado por la persona: el asistente lo tiene denegado.

## Detalle de los ajustes

Las rutas de Android parten de `android/app/src/main/java/cl/belmontespa/myapplication/` y las del
backend, de `backend/src/main/java/cl/belmontespa/transporte/`.

### C01 MariaDB solo local y `.env.demo.example`

- `database/docker-compose.yaml`: publicar MariaDB como `127.0.0.1:${DB_PORT:-3307}:3306`. Hoy no
  limita la dirección y usa claves por defecto.
- Crear `.env.demo.example` con las variables de [Configuración](README.md#configuración) y del
  compose, sin valores. Agregar `!.env.demo.example` a `.gitignore`, que hoy lo ignoraría.
- **Listo cuando:** el contenedor recreado escucha solo en `127.0.0.1` y Git muestra el archivo
  nuevo.

### C02 Aviso de envío sin respuesta

- Hoy un tiempo agotado al crear el viaje dice «Sin conexión… inténtalo de nuevo», aunque el
  servidor quizá ya lo creó. Riesgo de solicitudes duplicadas (visto en el código, sin reproducir).
- `repository/api/ViajeRemoto.kt` (`crearSolicitud`, paso 2) y
  `viewmodel/solicitante/NuevaSolicitudViewModel.kt` (`guardar`): ante `SocketTimeoutException` o
  `InterruptedIOException`, no reintentar, mostrar `error_solicitud_sin_respuesta` (existe y no se
  usa) y recargar la lista ([Flujo de una solicitud](README.md#flujo-de-una-solicitud)).
- **Cuidado:** `ErrorApp` no tiene una variante de tiempo agotado. La cola sin conexión debe seguir
  tratando ese caso como reintento.
- **Listo cuando:** una prueba JVM muestra que el tiempo agotado en el paso 2 enseña el texto, hace
  un solo envío y recarga.

### C03 Deslizar para actualizar

- No existe el gesto. Usar `PullToRefreshBox` de Material 3 con las acciones de recarga actuales en
  Mis solicitudes, Solicitudes, Mis viajes y los tres detalles de viaje.
- Conservar «Actualizar» y **agregarlo** a `view/solicitante/DetalleSolicitudScreen.kt` y
  `view/administrador/DetalleSolicitudAdminScreen.kt`, que no lo tienen
  ([Accesibilidad](README.md#accesibilidad)).
- **Listo cuando:** arrastrar recarga en las seis pantallas y una instrumentada lo cubre en Mis
  viajes (`swipeDown`).

### C04 Búsqueda con Nominatim y retiro de Places

- Cliente de Nominatim en `repository/api/` y pantalla «Buscar lugar»: campo, botón «Buscar» y hasta
  5 resultados. Parámetros y campos según
  [Ubicaciones desde OpenStreetMap](README.md#ubicaciones-desde-openstreetmap); URL base en
  `BuildConfig`.
- Textos: «No pudimos buscar lugares. Revisa tu conexión e inténtalo de nuevo.» y «No encontramos
  lugares con ese texto.»
- `demo` sigue con `DatosDemo.lugares`. **`debug` y `release` nunca deben ofrecer esa lista**; hoy
  lo hacen si falta `PLACES_API_KEY`.
- Quitar `lugares/`, la dependencia `places`, `PLACES_API_KEY` y `PLACES_CONFIGURADO`.
- Pruebas: agregar `BusquedaLugaresTest` (MockWebServer); retirar o adaptar
  `NuevaSolicitudPlacesTest`, `LugarCrudoTest`, `ServicioDeLugaresFalso`,
  `NuevaSolicitudViewModelTest`, `EntornoPruebas` y `ApoyoE2E`.
- **Cuidado:** 1 consulta por segundo como máximo, nunca por cada tecla, y un `User-Agent` que
  identifique la app sin datos personales. Reutilizar el selector de región y comuna de
  `view/components/Lugares.kt`. No se han comprobado las comunas rurales.
- **Listo cuando:** en `debug`, contra el backend, funcionan un aeropuerto, una calle con número y
  un lugar sin comuna (aparece el selector).

### C05 Contraseñas

Hoy se usa una contraseña temporal: el restablecimiento no es el del README, y un Administrador nuevo
recibe una que vence a las 24 h y debe cambiarla (reproducido en el emulador).

- **Backend:**
  - Permitir que un Administrador haga `PUT /usuarios/{correo}` con solo `password` sobre un
    Solicitante u otro Administrador; 404 si es Conductor o no existe. Hoy lo impiden
    `controller/UsuarioController.java`, `config/SecurityConfig.java` y las reglas de
    `dto/request/UsuarioDTORequest.java`.
  - `service/AdministradorService.java`: crear con contraseña normal.
  - Retirar la lógica temporal de `AuthService` y `UsuarioService`, `PasswordTemporalFilter`, la
    ruta `auth/recuperar-password` con sus DTO, el claim `temporal` de `JwtProvider`,
    `cambioPasswordRequerido` y `app.password-temporal.horas`.
- **Migración nueva** (el número sigue el orden real; no se editan V1 a V5):
  1. `UPDATE usuario SET password_hash = password_temporal_hash WHERE password_hash = '*' AND
     password_temporal_hash IS NOT NULL;`
  2. Borrar `password_temporal_hash` y `password_temporal_expira`.

  **Sin el paso 1**, `admin@belmontespa.cl` y los Administradores creados con clave temporal no
  podrán entrar.
- **Android:**
  - «Restablecer contraseña» pide correo, contraseña nueva y confirmación; al terminar muestra
    «Contraseña restablecida. Envíasela desde tu correo institucional.» La operación es
    `restablecerPassword` de `CuentaRepository`.
  - Cambiar el aviso de «Recuperar contraseña» del Login.
  - Retirar la sesión temporal, la pantalla de cambio obligatorio (quedan 44; hay tres pruebas que
    las cuentan) y la lógica de `demo`.
  - Room: las dos columnas temporales pueden quedar sin uso para no migrar a la versión 3. El README
    no las incluye: queda como desviación.
- **Cuidado:** `LoginResponse.cambioPasswordRequerido` no tiene valor por defecto. Si el campo se
  quita solo en el backend, **el login de la app deja de funcionar**.
- **Listo cuando:** un Solicitante entra con la clave que le fijó un Administrador; un Administrador
  nuevo entra sin cambio obligatorio; tras migrar, el Administrador inicial sigue entrando; y las
  pruebas ajustadas pasan.

### C06 Retiro de correo y push

- **Backend:** quitar `client/`, `config/FirebaseConfig.java`, `service/AvisosDeViaje.java`,
  `service/AvisosAdministracion.java` y sus llamadas en `SolicitanteService`, `ViajeService` y
  `PagoService`; las rutas `auth/logout` y `auth/token-fcm`; `tokenFcm`; las dependencias de correo,
  Firebase y GreenMail; sus propiedades, las variables SMTP de `.env.example` y Mailpit del compose.
- **Migración nueva:** borrar la restricción única y la columna `token_fcm`.
- **Android:** quitar `notificaciones/`, el permiso, los datos de Firebase y el servicio del
  manifiesto, `android/app/src/demo/AndroidManifest.xml`, Firebase y `google-services`, el manejo de avisos en la
  navegación y los ViewModel, la pantalla «Notificación de viaje» con el botón «Escenarios de
  demostración» y las reglas de respaldo asociadas.
- **Cuidado:** la app llama a `auth/logout` y `auth/token-fcm`; se retiran en ambos lados a la vez.
  Muchas pruebas comprueban correos y avisos.
- **Listo cuando:** aprobar una cuenta o cambiar un viaje no envía nada, no quedan referencias a FCM
  ni a correo en el código principal y las pruebas pasan.

### C07 «Ver mapa» del Conductor y URL del estilo

- «Ver mapa» mide 48 dp; en el Conductor debe medir 56 dp
  (`view/components/MapaViaje.kt`, que comparten los tres roles).
- Llevar la URL del estilo de OpenFreeMap a `BuildConfig`.

### C08 Mensajes que no se muestran

- Definidos en `strings.xml` y sin uso: sin datos guardados, tiempo agotado, fallo de catálogos,
  fallo de la base local y formulario reiniciado tras la muerte del proceso (esto último se
  reprodujo en el emulador). Los textos exactos están en [Textos y tema](README.md#textos-y-tema).
- Actualizar `error_registro_sin_respuesta` («pide una contraseña nueva a un Administrador») y
  usarlo en el registro.
- Archivos de partida: `repository/api/ErrorMapper.kt`, `view/components/MensajesError.kt` y
  `repository/SoporteLocal.kt`.
- El aviso de `view/components/Pantalla.kt` va arriba del formulario y puede quedar fuera de la
  vista. La pantalla sube sola para el envío sin respuesta (C02) y para el aviso de éxito de
  «Restablecer contraseña» y «Registrar administrador» (C05, `subirAlAvisar`, que además suelta el
  foco: un campo con foco devuelve el desplazamiento hacia él). Revisar los demás avisos y errores de
  formularios largos.

### C09 Catálogos al iniciar sesión

- Hoy solo se piden desde los formularios de pago y solicitud. Deben cargarse al iniciar sesión o
  abrir con sesión y quedar en memoria; los formularios los esperan
  ([Sesión y conectividad](README.md#sesión-y-conectividad)).

### C10 Tipografía y botón de envío

- Usar IBM Plex Mono en la patente de la lista de vehículos y en el folio de «Mis solicitudes» y de
  los títulos de detalle.
- En «Nueva solicitud», el botón dice «Guardar» y debe decir «Enviar solicitud». Usar un texto propio
  (`accion_guardar` lo comparten otras pantallas) y ajustar las pruebas.

### C11 Log de errores de la base

- `exception/ApiExceptionHandler.java` registra la causa del error de la base, que podría incluir un
  correo o una dirección. Riesgo sin reproducir: registrar la causa sin valores.
- **Visto el 30-11 al arrancar:** Hibernate (`org.hibernate.orm.connections.pooling`, «Database
  info») escribe la URL de la base **con la clave**. Se vio con la de desarrollo; en el anfitrión
  sería la real.

### C12 Volver a la lista sin acceso al viaje

- El README ([Sesión y conectividad](README.md#sesión-y-conectividad)) pide que un 403 o 404 en
  `GET /viajes/{folio}` borre el viaje de Room y **vuelva a la lista**. Los tres detalles ocultan el
  viaje, pero se quedan en la pantalla con el error y «Reintentar».
- Lo señalaba el backlog del 14-11 y se perdió al reescribirlo el 30-11.
- **Listo cuando:** ante un 403 o 404 los tres detalles vuelven a su lista, con las pruebas ajustadas.

### C13 Formularios con el teclado abierto

- **Visto el 01-12** en el emulador (1080×2400): con el teclado abierto en «Restablecer contraseña»,
  el área desplazable queda de 222 px, con un hueco en blanco hasta el teclado y el botón oculto. El
  código es anterior a C05.
- Causa probable, por el código y las medidas: el `Scaffold` de `navigation/BelmonteApp.kt` ya
  descuenta el teclado (`safeDrawing` lo incluye) y no consume ese margen, y
  `view/components/Pantalla.kt` lo vuelve a descontar con `imePadding()`. Probar
  `consumeWindowInsets(padding)` en el `NavHost`.
- Revisar también `view/abordaje/ConfirmarAbordajeScreen.kt` y
  `view/administrador/CancelarViajeScreen.kt`, que usan `imePadding()`.
- Las instrumentadas de una sola pantalla no pasan por ese `Scaffold` y no lo detectan.
- **Listo cuando:** en la app completa, con el teclado abierto, el formulario ocupa el espacio hasta
  el teclado y se llega a su botón.

### C14 Barra de estado en el mapa

- **Visto el 01-12** en `demo` y en `MapaRealTest`, con tema claro: con el mapa abierto, los iconos de
  la barra de estado (hora, red y batería) son blancos sobre fondo blanco y no se distinguen. En el
  detalle se ven.
- Causa sin revisar. El diálogo está en `view/components/MapaViaje.kt`; conviene mirar también el de
  `view/components/BuscarLugar.kt`, que es de pantalla completa y no se ha comprobado.
- **Listo cuando:** con tema claro y oscuro, los iconos se distinguen con el mapa abierto.

### C15 Barra inferior con texto al 200 %

- **Visto el 01-12** en `demo`, con texto al 200 %: en el Administrador, que tiene cuatro secciones,
  la barra inferior parte las etiquetas a mitad de palabra («Solicitu-des», «Conduct-ores»,
  «Vehícul-os»).
- Está en `navigation/BarraInferiorRol.kt`. La causa no se ha revisado.
- **Listo cuando:** al 200 % cada etiqueta se entiende sin partirse, en los tres roles.

## Entrega (18:00 a 20:00)

### E01 Verificación final

- [ ] En `android/`: `./gradlew testDebugUnitTest` y después
  `./gradlew lintDebug assembleDebug assembleDemo`.
- [ ] Instrumentadas en el emulador ([Cómo verificar](#cómo-verificar)). Referencia tras C15:
  557 JVM y 358 instrumentadas (352 pasan y 6 se omiten); el número cambia con cada ajuste.
- [ ] Backend: `./gradlew test` con la MariaDB del compose levantada por ti, o CI en verde tras el
  push. Referencia tras C11: 356 pruebas.

### E02 APK release `v1.0.0`

- [ ] `versionName` `1.0.0` (subir `versionCode` si ya se entregó un APK).
- [ ] Agregar el anfitrión a `android/app/src/main/res/xml/network_security_config.xml`.
- [ ] Keystore fuera del repositorio y sus cuatro propiedades `belmonte.keystore.archivo`,
  `belmonte.keystore.password`, `belmonte.key.alias` y `belmonte.key.password` en
  `~/.gradle/gradle.properties`. El 01-12 ese archivo no existía y no se encontró un `.jks` ni un
  `.keystore` en la carpeta personal (hasta cuatro niveles). Si no está en otro sitio, hay que crearlo
  y respaldarlo: **sin firma, el APK release no se instala.** El 01-12 `assembleRelease` compiló
  (con R8), sin firma.
- [ ] **Claves públicas en el anfitrión:** desde C05 ninguna vence. Sin `demo.sql`, cambiar en el
  Perfil la de `admin@belmontespa.cl`, que está escrita en la migración. Con `demo.sql` esa cuenta no
  existe, pero las 9 ficticias comparten una clave escrita en el repositorio.
- [ ] `./gradlew assembleRelease -Pbelmonte.apiBaseUrl=http://<ip-del-anfitrion>:8080/`.
- [ ] Instalarlo y probar el login contra el anfitrión.
- [ ] Publicar `belmonte-1.0.0.apk` y su SHA-256 en GitHub Releases, con la etiqueta `v1.0.0`.

### E03 Solo si hay tiempo

- [ ] Cargar `database/demo.sql` y correr `FlujosE2ETest`. En C05 solo cambió un comentario del
  script; las E2E compilan, pero no se han corrido desde entonces.
- [ ] Pasada con TalkBack (quedó empezada el 17-11).
- [ ] Instrumentadas en API 26 y 36.

## Estado por historia

**Hecha:** no se detectó una desviación en sus criterios propios (en Android se revisó por
muestreo). Los incumplimientos generales de la cola (C08 a C15) ya se resolvieron, y también tocaban
historias hechas.

| HU | RF | SP | Historia | Estado | Pendiente |
|---|---|---|---|---|---|
| HU01 | RF01 | 3 | Registro y login del Solicitante | Hecha | |
| HU02 | RF02 | 5 | Nueva solicitud con búsqueda | Hecha | |
| HU03 | RF03 | 3 | Historial y estado | Hecha | Figuraba hecha por error hasta el 30-11: la lista no consultaba al servidor. Corregida |
| HU04 | RF04 | 3 | Pendientes del Administrador | Hecha | |
| HU05 | RF05 | 5 | Asignar | Hecha | |
| HU06 | RF06 | 2 | Login del Conductor | Hecha | |
| HU07 | RF07 | 3 | Viajes del día | Hecha | |
| HU08 | RF08 | 3 | Detalle del viaje | Hecha | |
| HU09 | RF09 | 3 | En curso y Finalizado | Hecha | |
| HU10 | RF10 | 3 | Ruta en el mapa | Hecha | Falta probar sin conexión en el emulador |
| HU11 | RF11 | 8 | Uso sin conexión | Hecha | |
| HU15 | RF14 | 3 | Alta de Conductor | Hecha | |
| HU16 | RF15 | 3 | Cancelación del Solicitante | Hecha | |
| HU17 | RF16 | 3 | Alta de vehículo | Hecha | |
| HU18 | RF17 | 2 | Habilitaciones | Hecha | |
| HU19 | RF18 | 5 | Registrar pago | Hecha | |
| HU20 | RF19 | 3 | Estado del pago | Hecha | |
| HU21 | RF20 | 2 | Estado de pago del Solicitante | Hecha | |
| HU22 | RF21 | 3 | Restablecer contraseña | Hecha | |
| HU23 | RF22 | 3 | Reasignar | Hecha | |
| HU24 | RF23 | 3 | Cancelación del Administrador | Hecha | |
| HU25 | RF24 | 2 | Rechazar asignación | Hecha | |
| HU26 | RF25 | 3 | Dar de baja | Hecha | |
| HU27 | RF26 | 3 | Aprobar Solicitantes | Hecha | |
| HU28 | RF27 | 2 | Registrar Administrador | Hecha | |
| HU29 | RF28 | 5 | Abordar con QR | Hecha | |
| HU30 | RF29 | 3 | Arqueo de abordaje | Hecha | |

**Total:** 89 SP. Hechas las 27 historias. HU12 a HU14 se retiraron del README; su código se quitó
en C06.

## Ya hecho

- **Etapa 1 (entregada el 28-10):** base del proyecto, tema, navegación, Room, `DatosDemo`, build
  `demo`, migraciones, validaciones, video y entrega (T01 a T13).
- **Etapa 2:** llamadas remotas (T14), backend y job de CI (T15, en verde en GitHub sobre
  `5b7b5a4`), `demo.sql` (T16), E2E (T17) y cola sin conexión (HU11). TalkBack (T18) y el APK (T19)
  pasan al bloque de entrega.
- **30-11:**
  - Se corrigieron las contradicciones del README: el mapa es una línea recta entre origen y destino,
    con MapLibre y OpenFreeMap.
  - Se quitó la navegación con Google Maps y Waze; la app queda con 45 pantallas. Pasan 538 pruebas
    JVM y 103 unitarias del backend, lint sin errores y los APK `debug` y `demo`. En el emulador
    (API 37), de 324 instrumentadas pasan 318 y se omiten 6 (las 5 E2E y `MapaRealTest`, que pasa
    aparte).
  - C01: MariaDB se publica solo en `127.0.0.1` y existe `.env.demo.example`. Con la base del
    compose, pasan las 422 pruebas del backend.
  - C02: si el envío del viaje no responde a tiempo, la app avisa, sube hasta el aviso, conserva el
    formulario y recarga la lista sin reenviar. Probado en el emulador contra el backend, reteniendo
    la respuesta: dos envíos crearon exactamente dos viajes (con 0 pasajeros, que se agregan desde
    el detalle).
  - HU03: «Mis solicitudes» ahora pide la lista al servidor al abrirse, al actualizar y al filtrar.
    En el emulador se probaron abrir, volver, actualizar y la consulta fallida; el filtro, solo en
    JVM.
- **01-12:**
  - C03: las listas y los detalles de viaje admiten deslizar para actualizar, y el indicador dura lo
    que tarde la consulta. Los detalles del Solicitante y del Administrador tienen botón «Actualizar»
    y, sin conexión, conservan lo guardado. Probado en el emulador contra el backend en las seis
    pantallas: un `GET` de viajes por gesto e indicador visible mientras la respuesta estaba retenida.
    En `demo`, el indicador aparece al arrastrar y se retira.
  - C04: `debug` y `release` buscan direcciones en Nominatim y se retiró Google Places; `demo`
    conserva la lista ficticia. En el emulador, contra el backend y Nominatim real, se crearon dos
    solicitudes: la base guardó Pudahuel y Las Condes, y para un lugar sin comuna se eligió Aysén en
    el selector. El texto buscado no apareció en el log del teléfono. Por decisión del 01-12, si
    `city` es «Santiago» y viene `suburb`, la comuna es `suburb` (README actualizado).
  - C05: no hay contraseñas temporales. El Administrador fija la de un Solicitante o de otro
    Administrador con `PUT /usuarios/{correo}`, y uno nuevo entra con la inicial sin cambiarla. La
    migración V6 conserva como contraseña la temporal de las cuentas que no tenían otra, aunque
    hubiera vencido. La app queda con 44 pantallas. Pasan 410 pruebas del backend, 557 JVM y 314 de
    320 instrumentadas (6 omitidas); lint sin errores y compilan `debug`, `demo` y `release` sin
    firma. En el emulador, contra el backend con la base de pruebas vacía (V1 a V6): entraron el
    Administrador inicial y uno nuevo, este cambió su clave, se restableció la de un Solicitante y la
    anterior dejó de servir, y los correos de un Conductor y propio se rechazaron. No hubo claves en
    el log del teléfono ni del backend. En `demo` se recorrió el restablecimiento.
    **Desviación:** Room conserva sin uso las dos columnas temporales para no migrar a la versión 3.
  - C06: la app y el backend no envían correo ni push. Se quitaron `auth/logout`,
    `auth/token-fcm`, `tokenFcm` y Firebase Messaging; cerrar sesión ya no llama al servidor. La
    migración V7 borra `token_fcm`. La app queda con 41 pantallas: se retiraron «Notificación de
    viaje» y, por decisión del 01-12, las vistas previas «Sin conexión» y «Cambio en conflicto», que
    solo se abrían desde ella. Esos estados siguen en el detalle del Conductor. Pasan 346 pruebas
    del backend, 523 JVM y 301 de 307 instrumentadas (6 omitidas); lint sin errores y compilan
    `debug`, `demo` y `release` sin firma. Los tres APK ya no piden `POST_NOTIFICATIONS` ni el
    permiso de FCM. En el emulador, contra el backend con la base de pruebas vacía (V1 a V7), se
    aprobó una cuenta, se asignó un viaje, se anuló un pago, se inició un viaje (con la hora movida
    por SQL) y se cerró la sesión de tres cuentas, sin llamadas a las rutas retiradas ni errores en
    el backend. En `demo` se aprobó una cuenta. **Nota:** el lector de QR de Google trae cuatro
    bibliotecas `com.google.firebase`, sin la de mensajería.
  - C13: el teclado se descontaba dos veces. El `NavHost` ahora marca como consumido el margen del
    `Scaffold`. `FormularioConTecladoTest` lo comprueba en la app completa en los tres formularios
    que usan `imePadding()`: antes del cambio fallaban los tres (el formulario terminaba 883 px, el
    alto del teclado, por encima de él) y ahora pasan. Pasan 523 JVM y 304 de 310 instrumentadas
    (6 omitidas); lint sin errores y compilan `debug`, `demo` y `release` sin firma. En `demo` se
    revisaron con capturas esos formularios y el Login, y con texto al 200 % el aviso de
    «Restablecer contraseña» quedó a la vista.
  - C11: el log del backend ya no muestra la clave de la base ni los valores que la base rechaza. Se
    ajustaron tres registros de Hibernate y del controlador de MariaDB, que escribían la URL con la
    clave al arrancar y repetían el valor rechazado. `ApiExceptionHandler` registra el patrón de la
    ruta en vez de la URL y, en errores de la base, el código, el SQLState y la restricción (o el
    texto fijo del *trigger*); en un 500 de la base, la traza sin mensajes. Pasan 356 pruebas del
    backend; antes del cambio, las dos que revisan la salida real encontraban la clave y un correo.
    Con el backend contra la base de pruebas, 120 altas duplicadas simultáneas llegaron a la base
    sin dejar correos en el log, y un arranque con clave errónea no la escribió.
    **A propósito:** el log ya no dice qué valor se rechazó.
  - C07: «Ver mapa» mide 56 dp en el detalle del Conductor, como Iniciar, Finalizar y Rechazar; en
    los otros detalles sigue en 48 dp. La URL del estilo está en `BuildConfig.ESTILO_MAPA_URL`. La
    prueba nueva de `DetalleViajeScreenTest` fallaba antes del cambio por ese botón y ahora pasa.
    `MapaRealTest` cargó el mapa real y lo reabrió. Pasan 523 JVM y 305 de 311 instrumentadas (6
    omitidas); lint sin errores y compilan `debug`, `demo` y `release` sin firma. En `demo` se
    midieron los cuatro botones del Conductor (56 dp y el mismo ancho) y «Ver mapa» del Solicitante
    (48 dp), y se abrió el mapa.
  - C08: se muestran los seis textos del backlog que estaban sin uso. Un tiempo agotado ya no dice
    «Sin conexión»; Asignar, Cancelar viaje, Mis viajes y el detalle del Conductor siguen usando lo
    guardado, y la cola de envíos no cambió. Un registro sin respuesta avisa que la cuenta puede
    existir y no se reenvía. Los catálogos (salvo sesión o permiso) y la base local tienen su propio
    aviso. Sin conexión ni nada guardado, las seis pantallas con viajes guardados piden conectarse,
    y «Mis solicitudes» ya no dice que no hay solicitudes cuando hubo un error. Tras la muerte del
    proceso, los formularios avisan que se reiniciaron (los diálogos, no). Al aparecer un error o un
    aviso, la pantalla suelta el foco y sube; en el Login el error sigue junto al botón. Pasan 537
    JVM y 330 de 336 instrumentadas (6 omitidas); lint sin errores, con 12 advertencias (había 18),
    y compilan `debug`, `demo` y `release` sin firma. En `debug`, contra el backend y a través de un
    intermediario: registro retenido (un solo `POST`, cuenta creada y aviso a la vista tras enviar
    desde abajo con el teclado abierto), lista lenta con las filas conservadas, catálogos con error y
    recuperados con «Reintentar», lista cortada sin nada guardado, y muerte real del proceso en
    Registro, Cancelar viaje y Login. En Registro, escribir quitó el aviso y girar no lo mostró. El
    fallo de la base local solo se probó con instrumentadas. `aviso_pendientes_al_volver` sigue sin
    uso: no está en los textos del README.
  - C09: la app pide los catálogos al iniciar sesión y al abrir con sesión, sin retrasar el inicio,
    y los guarda en memoria mientras dura la sesión. Un formulario que los necesita espera la
    consulta en camino en vez de hacer otra, y el selector de comuna muestra un indicador mientras
    llegan. Si fallan al abrir no hay aviso: el formulario los vuelve a pedir. Con el servidor sin
    responder, esa espera puede sumar dos plazos de 15 s. Pasan 544 JVM y 332 de 338
    instrumentadas (6 omitidas); lint sin errores y compilan `debug`, `demo` y `release` sin firma.
    Antes del cambio fallaban las 4 JVM y la instrumentada nuevas que describían lo que faltaba. En
    `debug`, contando las consultas en un intermediario: una al iniciar sesión; ninguna más al abrir
    «Registrar pago» dos veces; una al reabrir tras cerrar el proceso, demorada, mientras
    «Registrar pago» la esperaba; al fallar al abrir, la app entró sin aviso y el formulario los
    pidió de nuevo; y una al entrar con otra cuenta. El indicador del selector de comuna solo se
    probó con instrumentadas.
  - Con C09 se ajustó la prueba de HU22 del aviso de «Restablecer contraseña», que fallaba de forma
    intermitente desde antes de C08 (2 de 10 con ese código; 4 y 5 de 10 en dos tandas con el
    actual, con y sin C09). Comprobaba la visibilidad mientras la ventana aún se ajustaba, con el
    aviso ya en su lugar. Ahora espera hasta 5 s, sin desplazar, y pasó 20 de 20.
  - C12: un 403 o un 404 al pedir un viaje devuelve a la lista del rol, con el aviso «No tienes
    permiso para ver esto.» o «No encontramos este registro.», y retira del historial el detalle y
    los formularios abiertos sobre él, de modo que «Atrás» no vuelve. Vale para las seis pantallas
    que piden el viaje: los tres detalles, Confirmar inicio, Asignar y Cancelar viaje. Un 403 de otra
    acción, como iniciar o finalizar, no saca de la pantalla. El aviso no lo pedía el README: es una
    decisión de esta implementación. Pasan 557 JVM y 345 de 351 instrumentadas (6 omitidas); lint sin
    errores y compilan `debug`, `demo` y `release` sin firma. Antes del cambio fallaban las 6 JVM y
    las 4 instrumentadas de la app completa (`SinAccesoAlViajeTest`, con servidor simulado). En
    `debug`, contra el backend: con su viaje abierto, el Conductor lo vio reasignado por la API a otro
    conductor, el servidor respondió 403 al deslizar y la app volvió a «Mis viajes»; en el
    Administrador (404) y el Solicitante (403), con el intermediario, también, y «Atrás» salió de la
    app. **No cambia:** si el viaje se borra por la cola de envíos mientras se mira su detalle, la
    pantalla muestra «No encontramos este registro.» y solo al reintentar vuelve a la lista.
  - C14: con el mapa abierto, los iconos de la barra de estado y de navegación se distinguen. Los
    diálogos de pantalla completa son otra ventana y no heredaban de la actividad el color de esos
    iconos: salían blancos sobre fondo blanco. Pasaba también en «Buscar lugar», que no se había
    comprobado. Un ayudante los fija según el color de la superficie del tema. Pasan 557 JVM y 349
    de 355 instrumentadas (6 omitidas); lint sin errores y compilan `debug`, `demo` y `release` sin
    firma. Las 2 pruebas nuevas con tema claro fallaban antes del cambio (iconos claros); las 2 de
    tema oscuro ya pasaban. En `demo`, con capturas del mapa del Conductor: iconos oscuros con tema
    claro y claros con el oscuro. «Buscar lugar» solo se comprobó con las pruebas.
  - C15: las etiquetas de la barra inferior ya no se parten a mitad de palabra con la letra al 200 %.
    **Desviación:** la barra no crece más de 1,05 veces; con 1,15 «Conductores» seguía partiéndose en un
    teléfono de 360 dp. El resto de la app sigue creciendo al 200 %. Una barra con desplazamiento
    horizontal respetaría el 200 %, pero obliga a reescribir el componente de Material. Pasan 557 JVM
    y 352 de 358 instrumentadas (6 omitidas); `BarraInferiorRolTest` comprueba una sola línea por
    etiqueta, con el texto al 200 % y 360 dp, en los tres roles, y fallaban antes del cambio las del
    Administrador y las del Solicitante («Mis solicitudes» ocupaba dos líneas). Lint sin errores y
    compilan `debug`, `demo` y `release` sin firma. En `demo`, con una captura al 200 %: las cuatro
    etiquetas del Administrador se leen enteras.
  - C10: «Nueva solicitud» tiene el botón «Enviar solicitud», con texto propio. Van en IBM Plex
    Mono el folio en «Mis solicitudes»; la patente en la lista de vehículos y en las
    habilitaciones; el folio dentro de «Viaje TR-…», «¿Iniciar el viaje TR-…?», «Mapa del viaje
    TR-…» y «TR-… en curso»; y las fechas de registro y de pago. A propósito siguen en Roboto las
    horas y patentes dentro de una oración, como «Disponible desde las …». Pasan 544 JVM y 341 de
    347 instrumentadas (6 omitidas); lint sin errores y compilan `debug`, `demo` y `release` sin
    firma. `TipografiaTest` lee la fuente de cada texto dibujado; antes del cambio fallaban 8 de
    sus 9 casos (el otro es de resguardo) y 3 pruebas que envían una solicitud. La E2E se
    actualizó y compila, pero no se corrió. En `demo`, con texto al 200 %, se revisaron con
    capturas el detalle, el inicio y el mapa del Conductor, «Mis solicitudes», «Nueva solicitud»,
    vehículos, habilitaciones y asignación: no se cortó ningún folio ni patente (el título del
    mapa pasa a dos líneas). Con texto normal, el Perfil y «Mis solicitudes».

## Cómo verificar

- **Instrumentadas:** `connectedDebugAndroidTest` falla sin red. Usar
  `./gradlew installDebug installDebugAndroidTest --offline` y después
  `adb shell am instrument -w -r cl.belmontespa.myapplication.test/androidx.test.runner.AndroidJUnitRunner`.
  **Borran los datos de la app.**
- **Mapa real:** agregar `-e mapaReal true -e class cl.belmontespa.myapplication.view.components.MapaRealTest`.
- **`debug` y `demo`** comparten `applicationId` y base: `adb shell pm clear cl.belmontespa.myapplication`
  al pasar de una a otra.
- **E2E:** cargar `database/demo.sql` en `belmonte_test`, arrancar el backend con
  `DB_URL=jdbc:mariadb://localhost:3307/belmonte_test` y agregar
  `-e e2e true -e class cl.belmontespa.myapplication.e2e.FlujosE2ETest`. Recargar antes de cada
  corrida; TR-1005 solo se inicia durante los 90 min siguientes a la carga.
- **`demo.sql` en el anfitrión:** pasar el mismo `DNI_SECRET` de `.env.demo` con
  `--init-command="SET @dni_secret='…'"`; con otro, el abordaje no encuentra a nadie.

## Riesgos

| Riesgo | Mitigación |
|---|---|
| **Puede no caber todo antes de las 20:00.** | Seguir el orden, respetar el congelamiento de las 18:00 y declarar lo pendiente. |
| **El Anexo exige abrir apps de navegación** con *Intents*, con Google Maps y/o Waze y rutas con tráfico (§3.3 y §3.4). La app ya no lo hace; el README lo declara en [Limitaciones aceptadas](README.md#limitaciones-aceptadas). | Consultarlo con quien evalúa. Si hay que deshacerlo, no revertir `770efb8` completo, porque también trae el README y este backlog: recuperar solo sus cambios de `android/` y `backend/`. |
| **Evaluación individual:** habrá que explicar y modificar todo el Android, incluidas partes que escribió el otro integrante, como el mapa. | Reservar tiempo para leer `view/components/MapaViaje.kt` y `mapa/RecorridoMapa.kt`. |
| **Zona horaria del anfitrión:** en UTC fallan pruebas, porque parte de la validación de `fhAgenda` usa la zona de la JVM. | Fijar `TZ=America/Santiago` al arrancar el backend, como hace el CI. |
| **Sin probar:** API 26 y 36, TalkBack y QR con cámara. Contra el backend solo se recorrieron por la interfaz el login de los tres roles, la creación de solicitudes (también sin respuesta), la actualización de listas y detalles de viaje, las contraseñas (restablecer, registrar Administrador y cambiar la propia), registrar una cuenta (con la respuesta retenida), aprobar una cuenta, asignar, anular un pago, iniciar un viaje y volver a la lista sin acceso al viaje (reasignado desde la API; no se reasignó desde su pantalla); no rechazar, cancelar desde su pantalla, registrar un pago, marcarlo pagado ni finalizar. | Cubrir lo posible en E03 y declarar el resto. |
| **Comuna en el Gran Santiago:** Nominatim suele poner «Santiago» en `city`. La regla con `suburb` corrigió los casos vistos (Las Condes, Vitacura y Maipú, con pocas direcciones). Si no viene `suburb`, queda «Santiago» **sin aviso**. | Revisar la comuna al probar direcciones reales; la lista de resultados la muestra antes de elegir. |
| **V6 y V7 no se pueden deshacer:** borran columnas. La base `belmonte`, que sigue en la versión 5, recibirá ambas la próxima vez que el backend arranque contra ella (es la base por defecto). | Respaldarla antes si sus datos importan. |
| **La barra inferior no escala con la letra más allá de 1,05 veces** (C15): sus cuatro etiquetas del Administrador no cabrían al 200 % en un teléfono de 360 dp. | Declararlo en la entrega. Con más tiempo: barra con desplazamiento horizontal. |
| **Muestreo:** la auditoría dio HU03 por hecha sin estarlo. Otras historias de Android marcadas como hechas se revisaron igual. | Recorrerlas contra el backend en E03, empezando por las de prioridad Alta. |
