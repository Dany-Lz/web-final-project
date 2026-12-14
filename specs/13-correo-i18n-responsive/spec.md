# Spec 13 — Correo, internacionalización y adaptación a móvil

## Contexto y objetivo

Los requisitos del curso exigen enviar una notificación por correo electrónico, ofrecer internacionalización y garantizar la adaptabilidad a múltiples dispositivos. Hoy la aplicación no envía correos, muestra toda la interfaz solo en español y no está adaptada a pantallas pequeñas. Las cuentas de usuario ya guardan un correo electrónico; atletas y entrenadores no, por lo que los avisos solo pueden dirigirse a usuarios del sistema.

**Objetivo:** incorporar avisos por correo con Gmail, ofrecer español e inglés en la interfaz del frontend y hacer usable toda la aplicación en teléfonos y tabletas, sin alterar las reglas de negocio ni la base de datos.

**Decisiones acordadas:**
- Una sola spec para las tres funcionalidades.
- Envío con una cuenta Gmail dedicada y contraseña de aplicación configurada por variables de entorno.
- Cuatro tipos de aviso (cinco correos): alta de cuenta, restablecimiento de contraseña por el administrador, cambio propio de contraseña, competencia "Programada" y competencia "Finalizada".
- Destinatarios de los avisos de competencia: organizadores y administradores activos.
- Los correos no incluyen contraseñas ni claves.
- Los correos no incluyen enlaces ni URL de la aplicación.
- El restablecimiento de contraseña por el administrador se aplica también a cuentas inactivas y envía el aviso al correo de esa cuenta.
- El organizador que realiza el cambio de estado recibe el aviso como cualquier organizador activo.
- El fallo de un correo no revierte la operación que lo originó.
- La internacionalización se limita al frontend: español e inglés.
- Detección del idioma del navegador: inglés si el navegador está en inglés y español en otro caso; selector recordado entre sesiones.
- Responsive en toda la aplicación; las tablas se desplazan solo cuando no entran y mantienen fija la primera columna.
- Se enmienda la constitución (punto 3) para permitir español e inglés en el frontend.

## Usuarios / actores

- **Visitante:** persona en el inicio de sesión que elige idioma antes de autenticarse.
- **Consultor:** usuario de solo lectura que recibe los avisos de competencia y puede cambiar su propio idioma y contraseña.
- **Organizador:** usuario que gestiona datos deportivos, recibe avisos de competencia y cambia su propia contraseña.
- **Administrador:** usuario que crea cuentas, restablece contraseñas y también recibe avisos de competencia.
- **Destinatario de correo:** cuenta de usuario activa con correo válido.

## Historias de usuario

- H1: Como administrador quiero que el alta de una cuenta envíe un aviso de bienvenida para que el usuario sepa que su cuenta existe.
- H2: Como administrador quiero avisar por correo cuando restablezco una contraseña para que el usuario note el cambio.
- H3: Como usuario quiero recibir una confirmación cuando cambio mi contraseña para detectar cambios no solicitados.
- H4: Como organizador quiero recibir avisos cuando una competencia se programa o finaliza para estar al tanto.
- H5: Como visitante quiero elegir español o inglés para usar la aplicación en mi idioma.
- H6: Como usuario quiero que la aplicación recuerde mi idioma para no elegirlo en cada visita.
- H7: Como usuario de móvil quiero usar todas las pantallas sin desplazamientos incómodos ni controles diminutos.

## Requisitos funcionales (criterios de aceptación en EARS)

### Correo

- **RF-01 (Ubicuo).** EL SISTEMA enviará los correos únicamente desde el backend con las credenciales configuradas en variables de entorno.
- **RF-02 (Ubicuo).** EL SISTEMA mantendrá las credenciales de correo fuera de la interfaz, de las respuestas de la API, de los logs y del repositorio.
- **RF-03 (No deseado).** SI la configuración de correo falta o es inválida, ENTONCES EL SISTEMA completará la operación solicitada y registrará la causa sin exponer credenciales.
- **RF-04 (Evento).** CUANDO se cree una cuenta, EL SISTEMA enviará al correo de esa cuenta un aviso de bienvenida con el nombre de usuario y el rol asignado.
- **RF-05 (Ubicuo).** EL SISTEMA omitirá contraseñas y claves en todos los correos.
- **RF-06 (No deseado).** SI falla el aviso de alta, ENTONCES EL SISTEMA conservará la cuenta creada e informará al administrador que el envío no se pudo confirmar.
- **RF-07 (Evento).** CUANDO un administrador restablezca la contraseña de una cuenta, EL SISTEMA enviará al correo de esa cuenta un aviso del restablecimiento.
- **RF-08 (No deseado).** SI falla el aviso de restablecimiento, ENTONCES EL SISTEMA conservará vigente la nueva contraseña e informará al administrador que el envío no se pudo confirmar.
- **RF-09 (Evento).** CUANDO un usuario cambie su propia contraseña, EL SISTEMA enviará a su correo una confirmación del cambio.
- **RF-10 (No deseado).** SI falla la confirmación de cambio, ENTONCES EL SISTEMA conservará la contraseña nueva e informará al usuario que el envío no se pudo confirmar.
- **RF-11 (Evento).** CUANDO una competencia quede en estado "Programada", EL SISTEMA enviará un aviso a cada organizador y administrador activo.
- **RF-12 (Evento).** CUANDO una competencia quede en estado "Finalizada", EL SISTEMA enviará un aviso a cada organizador y administrador activo.
- **RF-13 (No deseado).** SI no hay organizadores ni administradores activos, ENTONCES EL SISTEMA no enviará el aviso y no reportará error.
- **RF-14 (No deseado).** SI falla un aviso de competencia, ENTONCES EL SISTEMA mantendrá el estado de la competencia e informará que el envío no se pudo confirmar.
- **RF-15 (Ubicuo).** EL SISTEMA no enviará avisos por el paso de una competencia al estado "En curso".
- **RF-16 (Ubicuo).** EL SISTEMA enviará como máximo un correo por destinatario y por cambio de estado, incluida la creación ya en ese estado.
- **RF-17 (Ubicuo).** EL SISTEMA redactará todos los correos en español con asunto, motivo y datos relevantes del hecho.
- **RF-18 (Ubicuo).** EL SISTEMA identificará en cada correo el nombre "Athelon" y el remitente configurado.
- **RF-19 (Ubicuo).** EL SISTEMA responderá a la operación del usuario sin esperar más de 2 segundos por el envío del correo.

### Internacionalización

- **RF-20 (Ubicuo).** EL SISTEMA mostrará la interfaz del frontend en español o inglés.
- **RF-21 (Evento).** CUANDO una persona abra la aplicación sin preferencia guardada y su navegador esté en inglés, EL SISTEMA usará inglés.
- **RF-22 (Evento).** CUANDO una persona abra la aplicación sin preferencia guardada y su navegador no esté en inglés, EL SISTEMA usará español.
- **RF-23 (Evento).** CUANDO el usuario cambie el idioma desde el selector, EL SISTEMA actualizará todos los textos visibles sin recargar la página.
- **RF-24 (Opcional).** DONDE el navegador permita almacenamiento local, EL SISTEMA recordará el idioma elegido entre sesiones y visitas.
- **RF-25 (Ubicuo).** EL SISTEMA ofrecerá el selector de idioma en el inicio de sesión y en la barra de usuario.
- **RF-26 (Ubicuo).** EL SISTEMA traducirá etiquetas, botones, ayudas, validaciones del cliente, mensajes de estado, avisos y textos accesibles.
- **RF-27 (Ubicuo).** EL SISTEMA traducirá en el frontend los mensajes conocidos provenientes del backend.
- **RF-28 (Ubicuo).** EL SISTEMA mantendrá en español los documentos PDF.
- **RF-29 (No deseado).** SI un texto no tiene traducción definida, ENTONCES EL SISTEMA mostrará el texto correspondiente en español.
- **RF-30 (Ubicuo).** EL SISTEMA conservará el idioma activo al navegar entre páginas.
- **RF-31 (Ubicuo).** EL SISTEMA expondrá el selector de idioma con nombre accesible y operable por teclado.
- **RF-32 (No deseado).** SI el usuario cambia el idioma con un formulario abierto, ENTONCES EL SISTEMA conservará los valores y los errores escritos.

### Adaptación a móvil

- **RF-33 (Ubicuo).** EL SISTEMA será usable en anchos de 320 px a 1920 px sin desplazamiento horizontal de la página.
- **RF-34 (Estado).** MIENTRAS el ancho visible sea menor a 768 px, EL SISTEMA mostrará el menú lateral como gaveta colapsada.
- **RF-35 (Estado).** MIENTRAS el menú esté en modo gaveta, EL SISTEMA no reservará su ancho en el contenido principal.
- **RF-36 (Evento).** CUANDO una tabla no quepa en el ancho disponible, EL SISTEMA permitirá desplazamiento horizontal dentro de la tabla.
- **RF-37 (Estado).** MIENTRAS una tabla tenga desplazamiento horizontal, EL SISTEMA mantendrá visible la primera columna.
- **RF-38 (Ubicuo).** EL SISTEMA mostrará la tabla completa sin desplazamiento forzado cuando el ancho disponible lo permita.
- **RF-39 (Ubicuo).** EL SISTEMA mantendrá formularios, modales y mensajes dentro del área visible sin desbordar.
- **RF-40 (Ubicuo).** EL SISTEMA ofrecerá controles interactivos de al menos 44 por 44 píxeles CSS.
- **RF-41 (Ubicuo).** EL SISTEMA mantendrá visible el encabezado de las tablas al desplazarlas verticalmente.
- **RF-42 (Ubicuo).** EL SISTEMA conservará la usabilidad al rotar el dispositivo y con zoom del navegador al 200 % cuando el ancho efectivo resultante sea de al menos 320 píxeles CSS.
- **RF-43 (Ubicuo).** EL SISTEMA ofrecerá en móvil todas las acciones disponibles en escritorio.
- **RF-44 (Estado).** MIENTRAS el teclado virtual esté abierto, EL SISTEMA mantendrá alcanzables el campo activo y el botón de envío del formulario.

### Calidad y verificación

- **RF-45 (Ubicuo).** EL SISTEMA incluirá pruebas de backend del envío, los destinatarios, el fallo no bloqueante y la ausencia de secretos en logs.
- **RF-46 (Ubicuo).** EL SISTEMA incluirá pruebas de frontend de detección, cambio y persistencia del idioma.
- **RF-47 (Ubicuo).** EL PROYECTO mantendrá en verde el lint, las pruebas y el build de backend y frontend.
- **RF-48 (Ubicuo).** EL SISTEMA no modificará reglas de negocio ni el esquema de la base de datos.
- **RF-49 (Ubicuo).** EL PROYECTO mantendrá el código y los commits en español.

## Requisitos no funcionales

- La cuenta remitente será una cuenta Gmail dedicada con verificación en dos pasos y contraseña de aplicación revocable.
- La contraseña de aplicación se configurará solo por variables de entorno y se revocará al terminar la entrega.
- Los correos usarán codificación UTF-8 y texto legible en móvil.
- El envío no demorará la operación del usuario más de 2 segundos; pasado ese plazo se informa que el envío no se pudo confirmar, sin revertir.
- El cambio de idioma no recargará la página y se aplicará de inmediato.
- La preferencia de idioma se conservará mientras el navegador permita almacenamiento local.
- La interfaz será usable de 320 px a 1920 px, con zoom al 200 % sobre anchos efectivos de al menos 320 px y en ambas orientaciones.
- Los controles interactivos medirán al menos 44 × 44 píxeles CSS.
- No habrá errores nuevos en la consola del navegador.
- Compatibilidad con las versiones actuales de Chrome, Edge y Firefox.
- La internacionalización no modificará el backend: el frontend traducirá sus mensajes conocidos y los PDF seguirán en español.
- Los correos no se usarán como canal para transmitir contraseñas ni datos sensibles.

## Casos límite

- Servidor SMTP caído, lento o con credenciales inválidas: la operación se completa y se informa que el envío no se pudo confirmar.
- Envío no confirmado dentro de los 2 segundos: se avisa y la operación no se revierte.
- Correo de cuenta con mayúsculas o acentos: se envía correctamente en UTF-8.
- Alta de cuenta sin organizadores ni administradores activos: no hay error.
- Varias transiciones de estado seguidas: no se duplican avisos por destinatario y transición.
- Competencia que ya estaba finalizada: no se reenvía el aviso si no hay una nueva transición.
- Competencia creada ya en "Programada": se envía el aviso como cualquier paso a ese estado.
- Cuenta inactiva: no recibe avisos de competencia.
- Idioma del navegador no soportado: se usa español.
- Preferencia de idioma guardada inválida: se usa español.
- Almacenamiento local bloqueado: se usa español y el selector funciona durante la sesión.
- Cambio de idioma con un modal o formulario abierto: no se cierran ni pierden datos.
- Textos en inglés más largos que en español: no desbordan.
- Tabla ancha con zoom al 200 %: se desplaza dentro de su contenedor y conserva la primera columna.
- Zoom al 200 % en una pantalla menor de 640 px: no se exige reflujo de página.
- Menú abierto y navegación a otra página: el menú se cierra.
- Rotación del dispositivo con un modal abierto: el modal sigue visible y usable.
- Teclado virtual abierto en un formulario largo: el campo activo y el botón de envío siguen alcanzables.

## Fuera de alcance

- Traducir en el backend los mensajes de la API, los PDF, los correos o los datos del catálogo.
- Idiomas distintos de español e inglés.
- Idioma codificado en la URL o enlaces compartibles por idioma.
- Recuperación de contraseña autoservicio mediante enlace por correo.
- Enlaces o URL de la aplicación dentro de los correos.
- Correos a atletas o entrenadores, que no tienen correo registrado.
- Historial, bandeja o reenvío manual de correos.
- Reintentos automáticos con cola persistente.
- Plantillas de correo editables o HTML enriquecido.
- Avisos por el estado "En curso", notificaciones push, SMS o mensajería instantánea.
- Integración con proveedores distintos de Gmail, aunque el remitente sea configurable.
- Rediseño visual, modo oscuro, PWA, funcionamiento sin conexión o aplicación nativa.
- Pruebas automatizadas de layout con un navegador real.
- Cambios en reglas de negocio, endpoints existentes o esquema de la base de datos.

## Criterios de finalización

1. Los cinco correos de los cuatro tipos de aviso se envían con Gmail a los destinatarios correctos y sin contraseñas.
2. El alta, el restablecimiento, el cambio propio y el cambio de estado se completan aunque falle el correo, informando que el envío no se pudo confirmar.
3. Se confirma que no hay credenciales en el repositorio, la interfaz, las respuestas de la API ni los logs.
4. Español e inglés funcionan, se detectan, se recuerdan cuando hay almacenamiento local y cambian sin recargar; el faltante cae en español.
5. El frontend traduce los mensajes conocidos del backend; los no traducidos y los PDF siguen en español.
6. Toda la aplicación es usable de 320 px a 1920 px, sin desplazamiento horizontal de página, con menú gaveta, tablas desplazables con primera columna fija, controles de 44 px, zoom al 200 % con ancho efectivo de al menos 320 px y ambas orientaciones.
7. Las pruebas nuevas de backend y frontend están en verde.
8. Lint, pruebas y build de backend y frontend finalizan en verde.
9. La constitución se actualiza en su punto 3 para reflejar la internacionalización del frontend.

## Decisiones de cierre

- **Enlaces:** los correos no incluyen enlaces ni URL de la aplicación; solo texto informativo.
- **Cuentas inactivas:** el restablecimiento por el administrador sí aplica a cuentas inactivas y envía el aviso a su correo.
- **Autor del cambio:** el organizador que realiza el cambio de estado recibe el aviso como cualquier organizador activo.
- **Custodia de Gmail:** la cuenta dedicada y su contraseña de aplicación son custodiadas por el equipo responsable de la entrega; no se comparten, no se versionan y se revocan al finalizar.
