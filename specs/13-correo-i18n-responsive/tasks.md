# Tareas — 13 Correo, internacionalización y adaptación a móvil

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Configuración y contrato

- [x] **T01 — Añadir `spring-boot-starter-mail`**
  RF: RF-01
  Hecho cuando: `pom.xml` incluye `spring-boot-starter-mail` y `.\mvnw.cmd -q compile` termina sin errores.

- [x] **T02 — Configurar SMTP y plazo de espera**
  RF: RF-01, RF-02, RF-03, RF-19
  Hecho cuando: `application.properties` define host, puerto, auth, STARTTLS, timeouts de 2 s, usuario, contraseña, remitente y `app.correo.tiempo-espera-ms`; la aplicación arranca aunque las variables de correo estén vacías.

- [x] **T03 — Actualizar `.env.example` y `.env` local**
  RF: RF-01, RF-02
  Hecho cuando: `.env.example` contiene `CORREO_USUARIO`, `APLICATION_PASSWORD`, `CORREO_REMITENTE_NOMBRE` y `CORREO_TIEMPO_ESPERA_MS` con marcadores; el `.env` local contiene `CORREO_USUARIO` y sigue ignorado por git.

## Fase 1 — Correo backend

- [x] **T04 — Crear `ResultadoCorreo`**
  RF: RF-03, RF-06, RF-08, RF-10, RF-13, RF-14
  Hecho cuando: existe el enum con `ENVIADO`, `NO_CONFIRMADO` y `SIN_DESTINATARIOS`, y el proyecto compila.

- [x] **T05 — Plantillas de alta, reseteo y cambio propio**
  RF: RF-04, RF-05, RF-07, RF-09, RF-17, RF-18
  Hecho cuando: `PlantillasCorreo` genera asunto y cuerpo en español para los tres avisos de cuenta, con usuario y rol, sin contraseñas, sin claves y sin enlaces.

- [x] **T06 — Plantillas de competencia**
  RF: RF-11, RF-12, RF-17
  Hecho cuando: `PlantillasCorreo` genera asunto y cuerpo para “Programada” y “Finalizada” con nombre, estado, fechas y sede, sin enlaces ni datos sensibles.

- [x] **T07 — `CorreoService`: configuración y avisos de cuenta**
  RF: RF-04, RF-05, RF-06, RF-07, RF-08, RF-09, RF-10
  Hecho cuando: el servicio compone con `MimeMessageHelper`, envía al correo de la cuenta y devuelve `NO_CONFIRMADO` si la configuración está incompleta, sin lanzar excepción.

- [x] **T08 — `CorreoService`: competencia y destinatarios**
  RF: RF-11, RF-12, RF-13, RF-14, RF-16
  Hecho cuando: el servicio obtiene organizadores y administradores activos, incluye al actor, no excluye inactivos por error, devuelve `SIN_DESTINATARIOS` si la lista está vacía y continúa con el resto si falla un envío.

- [x] **T09 — `CorreoService`: plazo total de 2 segundos**
  RF: RF-19
  Hecho cuando: el envío se ejecuta en un executor con hilos daemon y el método espera como máximo `app.correo.tiempo-espera-ms`, devolviendo `NO_CONFIRMADO` al vencer el plazo.

- [x] **T10 — Consulta de destinatarios activos**
  RF: RF-11, RF-12, RF-13
  Hecho cuando: `UsuarioRepository` expone `findAllByRolInAndActivoTrue` y el proyecto compila.

- [x] **T11 — Retorno DTO en `UsuarioService`**
  RF: RF-07, RF-09
  Hecho cuando: `resetearClave` y `cambiarClavePropia` devuelven `UsuarioResponseDTO` sin cambiar validaciones, transacciones ni mensajes.

- [x] **T12 — Helper del header `X-Aviso-Correo`**
  RF: RF-06, RF-08, RF-10, RF-14
  Hecho cuando: `CorreoAvisoHttp.aplicar` añade `X-Aviso-Correo: no-confirmado` solo cuando el resultado es `NO_CONFIRMADO`.

- [x] **T13 — Aviso de alta en `UsuarioController`**
  RF: RF-04, RF-05, RF-06
  Hecho cuando: el alta responde 201 con el DTO, invoca `avisarAlta` y añade el header cuando el envío no se confirma.

- [x] **T14 — Aviso de reseteo en `UsuarioController`**
  RF: RF-07, RF-08
  Hecho cuando: el reseteo responde 204, invoca `avisarReseteo` incluso para cuentas inactivas y añade el header si falla.

- [x] **T15 — Aviso de cambio propio en `AuthController`**
  RF: RF-09, RF-10
  Hecho cuando: el cambio propio responde 204, invoca `avisarCambioClave` para la cuenta autenticada y añade el header si falla.

- [x] **T16 — Aviso al crear competencia**
  RF: RF-11, RF-16
  Hecho cuando: `CompetenciaController.crear` invoca `avisarCompetencia` después del servicio, porque la competencia nace “Programada”, y añade el header si falla.

- [x] **T17 — Aviso al cambiar estado de competencia**
  RF: RF-12, RF-14, RF-15, RF-16
  Hecho cuando: el cambio a “Finalizada” invoca el aviso, el cambio a “En curso” no lo invoca, no se duplica el envío y se añade el header si falla.

- [x] **T18 — Pruebas de `PlantillasCorreo`**
  RF: RF-04, RF-05, RF-07, RF-09, RF-11, RF-12, RF-17, RF-18
  Hecho cuando: las pruebas verifican asuntos, cuerpos, fechas, remitente y ausencia de contraseñas, claves y enlaces.

- [x] **T19 — Pruebas de `CorreoService`**
  RF: RF-01, RF-02, RF-03, RF-06, RF-08, RF-10, RF-13, RF-14, RF-19
  Hecho cuando: pasan configuración incompleta, envío correcto, fallo, timeout, sin destinatarios y logs sin credenciales ni cuerpo.

- [x] **T20 — Pruebas de controladores de correo**
  RF: RF-04–RF-15, RF-45
  Hecho cuando: pasan alta, reseteo, cambio propio, creación, “En curso”, “Finalizada”, header de fallo y reseteo de inactiva.

- [x] **T21 — Pruebas de repositorio y servicio de usuarios**
  RF: RF-11, RF-12, RF-13, RF-45
  Hecho cuando: pasan la consulta de organizadores/admins activos y los nuevos retornos DTO de `resetearClave` y `cambiarClavePropia`.

## Fase 2 — i18n: núcleo

- [x] **T22 — Implementar `idiomaActual.js`**
  RF: RF-21, RF-22, RF-24
  Hecho cuando: detecta inglés por `navigator.language(s)`, usa español en otro caso, lee/guarda `athelon-idioma` con `try/catch` y expone el idioma actual al módulo.

- [x] **T23 — Implementar `traducir.js`**
  RF: RF-23, RF-29
  Hecho cuando: interpola `{param}`, busca en el diccionario inglés, cae en el texto español si no existe y funciona sin proveedor React.

- [x] **T24 — Diccionario EN de base, autenticación y navegación**
  RF: RF-20, RF-25, RF-26
  Hecho cuando: `en.js` cubre marca, login, cambio de clave, navegación, roles, botones comunes, `aria-label` y títulos.

- [x] **T25 — Diccionario EN de listados y modales**
  RF: RF-26, RF-27
  Hecho cuando: `en.js` cubre atletas, países, ciudades, sedes, entrenadores, competencias, inscripciones, marcas, usuarios, paginación, filtros y formularios.

- [x] **T26 — Diccionario EN de reportes, validaciones y backend**
  RF: RF-26, RF-27, RF-28
  Hecho cuando: `en.js` cubre reportes, estados vacíos, SweetAlert, mensajes de validación del cliente y mensajes conocidos del backend; los PDF no se tocan.

- [x] **T27 — Crear `I18nContext` e integrarlo en `main.jsx`**
  RF: RF-20, RF-23, RF-30
  Hecho cuando: el proveedor inicializa el idioma, actualiza `document.documentElement.lang` y `document.title`, persiste si puede y expone `t` y `cambiarIdioma` con valor por defecto en español.

## Fase 3 — i18n: interfaz

- [x] **T28 — Crear `SelectorIdioma`**
  RF: RF-25, RF-31
  Hecho cuando: el `<select>` tiene opciones Español/English, nombre accesible, foco visible, funciona con teclado y llama a `cambiarIdioma`.

- [x] **T29 — Traducir Login e integrar el selector**
  RF: RF-21, RF-22, RF-23, RF-25, RF-26, RF-32
  Hecho cuando: todos los textos, placeholders y errores del login usan `t()`; el selector está visible y cambiar idioma no borra usuario ni contraseña.

- [x] **T30 — Traducir Sidebar e integrar el selector**
  RF: RF-25, RF-26, RF-30
  Hecho cuando: menú, roles, cambio de clave, cierre de sesión y textos accesibles usan `t()`; el selector aparece en el pie expandido.

- [x] **T31 — Traducir componentes compartidos**
  RF: RF-26
  Hecho cuando: `Paginacion`, `EstadoVacio`, `BotonDescargaPdf`, `SelectorBuscable` y `CampoClave` usan `t()` para textos visibles y accesibles.

- [x] **T32 — Traducir listados A**
  RF: RF-26
  Hecho cuando: atletas, países, ciudades, sedes y entrenadores usan `t()` en títulos, botones, buscador, estados y mensajes.

- [x] **T33 — Traducir listados B**
  RF: RF-26
  Hecho cuando: competencias, inscripciones, marcas y usuarios usan `t()` en títulos, filtros, acciones, estados y mensajes.

- [x] **T34 — Traducir modales A**
  RF: RF-26
  Hecho cuando: modales de atleta, país, ciudad, sede y entrenador usan `t()` en etiquetas, ayudas, errores y botones.

- [x] **T35 — Traducir modales B**
  RF: RF-26
  Hecho cuando: modales de competencia, inscripción, marca, usuario y reset de clave usan `t()` en etiquetas, ayudas, errores y botones.

- [x] **T36 — Traducir CambiarClave, AccesoDenegado y NotFound**
  RF: RF-26
  Hecho cuando: las tres pantallas usan `t()` en todos los textos visibles y accesibles, y conservan su comportamiento actual.

- [x] **T37 — Traducir Reportes y sus componentes**
  RF: RF-26, RF-28
  Hecho cuando: pestañas, filtros, tablas, estados vacíos y botones usan `t()`; la generación de PDF sigue en español.

## Fase 4 — Mensajes del backend y aviso de correo

- [x] **T38 — Traducir mensajes del backend en `http.js`**
  RF: RF-27, RF-29
  Hecho cuando: `leerMensajeError` y los mensajes de 401, 403 y red pasan por `traducir()`; un mensaje desconocido conserva el español.

- [x] **T39 — Detectar `X-Aviso-Correo` y emitir evento**
  RF: RF-06, RF-08, RF-10, RF-14, RF-27
  Hecho cuando: `fetchAutenticado` lee el header, dispara `athelon:aviso-correo` con `no-confirmado` y no altera el flujo ni lanza error.

- [x] **T40 — Crear `AvisoCorreo`**
  RF: RF-06, RF-08, RF-10, RF-14
  Hecho cuando: el componente escucha el evento y muestra un SweetAlert traducido con el texto “La operación se guardó, pero el correo no se pudo confirmar.”; está montado una vez en `App.jsx`.

- [x] **T41 — Pruebas de i18n, selector, http y aviso**
  RF: RF-45, RF-46
  Hecho cuando: pasan detección, persistencia, almacenamiento bloqueado, `t` conocido/desconocido/interpolado, `lang`, cambio sin recarga, selector accesible, header y SweetAlert.

- [x] **T42 — Prueba de conservación de formulario al cambiar idioma**
  RF: RF-32, RF-46
  Hecho cuando: un formulario con valores y errores abiertos conserva ambos después de cambiar de idioma.

## Fase 5 — Responsive

- [x] **T43 — Crear `useEsMovil`**
  RF: RF-33, RF-34, RF-35
  Hecho cuando: el hook usa `matchMedia('(max-width: 767px)')`, reacciona al cambio de ancho y devuelve `false` sin `window.matchMedia`.

- [x] **T44 — Crear `BarraMovil`**
  RF: RF-33, RF-34, RF-43
  Hecho cuando: la barra muestra menú, marca y selector; tiene `aria-label`, `aria-expanded` y `aria-controls`; solo aparece con sesión iniciada y por debajo de 768 px.

- [x] **T45 — Convertir el Sidebar en gaveta móvil**
  RF: RF-34, RF-35, RF-43
  Hecho cuando: en móvil el sidebar es fijo, se oculta con `translateX(-100%)`, se abre con `sidebar--movil-abierto`, cierra al pulsar un enlace y no reserva ancho.

- [x] **T46 — Integrar barra, gaveta y overlay en `App.jsx`**
  RF: RF-33, RF-34, RF-35, RF-43
  Hecho cuando: `App.jsx` gestiona `menuMovilAbierto`, renderiza la barra, el overlay y el sidebar; cierra al cambiar de ruta y al pulsar el overlay.

- [x] **T47 — Tablas con scroll y columnas fijas**
  RF: RF-36, RF-37, RF-38, RF-41
  Hecho cuando: `.tabla-scroll` desplaza, el `thead` queda fijo, la primera columna queda fija con fondo opaco y no se fuerza scroll cuando la tabla entra.

- [x] **T48 — Completar wrappers de tablas**
  RF: RF-36, RF-38
  Hecho cuando: los nueve listados usan `.tabla-scroll` y reportes usa su wrapper; ninguna tabla queda fuera de un contenedor desplazable.

- [x] **T49 — Modales dentro del viewport**
  RF: RF-39, RF-40, RF-44
  Hecho cuando: `ModalAtleta.css` limita la altura a `100dvh`, permite scroll interno, alinea arriba en móvil y mantiene visible el botón de envío.

- [x] **T50 — Controles de 44×44 e inputs de 16 px**
  RF: RF-40
  Hecho cuando: botones, enlaces de navegación, selects, inputs y acciones de tabla tienen al menos 44 px; los inputs usan 16 px en móvil.

- [x] **T51 — Layout móvil de páginas**
  RF: RF-33, RF-39, RF-42
  Hecho cuando: `main-content` usa padding móvil y espacio para la barra; encabezados, toolbars, paginación, acciones y formularios se envuelven sin desbordar.

- [x] **T52 — Reportes responsive**
  RF: RF-33, RF-36, RF-39
  Hecho cuando: las pestañas se desplazan horizontalmente, los filtros pasan a una columna y las tablas conservan su scroll y columnas fijas.

- [x] **T53 — Login responsive**
  RF: RF-33, RF-39, RF-42
  Hecho cuando: la tarjeta usa `min(100%, 420px)`, el selector no desborda, la página permite scroll con teclado/zoom y no hay scroll horizontal desde 320 px.

- [x] **T54 — Pruebas de comportamiento móvil**
  RF: RF-42, RF-43, RF-44, RF-46
  Hecho cuando: pasan barra visible solo en móvil, apertura/cierre de gaveta, cierre al navegar, overlay y acciones disponibles.

## Fase 6 — Verificación

- [x] **T55 — Ejecutar pruebas de backend**
  RF: RF-45
  Hecho cuando: `.\mvnw.cmd test` termina en verde con las pruebas nuevas y las existentes.

- [x] **T56 — Lint, pruebas y build de frontend**
  RF: RF-47
  Hecho cuando: `npm run lint`, `npm run test:run` y `npm run build` terminan en verde.

- [ ] **T57 — Verificación manual de correos**
  RF: RF-19, RF-45
  Hecho cuando: se envían los cinco correos, se prueba un fallo de credenciales, se confirma el aviso “no confirmado”, la operación no se revierte y los logs no muestran secretos.

- [ ] **T58 — Verificación manual de i18n y responsive**
  RF: RF-42, RF-43, RF-44
  Hecho cuando: se prueban ES/EN, persistencia, cambio sin recarga, 320/375/768/1024/1920 px, zoom 200 %, orientaciones, teclado virtual y menú gaveta.

- [x] **T59 — Auditoría final**
  RF: RF-02, RF-48, RF-49
  Hecho cuando: `git diff` no muestra cambios de esquema ni secretos, el código y los commits están en español, la interfaz no expone credenciales y la spec/plan/tasks quedan coherentes.
