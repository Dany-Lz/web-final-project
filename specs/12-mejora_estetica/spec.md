# Spec 12 — Mejora estética y de usabilidad

## Acciones manuales del usuario (paso a paso)

Esta sección reúne lo que depende de ti. El resto lo resuelve la implementación.

1. **Confirmar el nombre.**
   - Valida que la aplicación se llamará **Athelon** (A mayúscula, sin espacios).
   - Si prefieres otra grafía o un descriptor, indícalo antes de implementar.

2. **Conseguir la imagen de fondo del inicio de sesión.**
   1. Entra a Pexels (pexels.com) o Unsplash (unsplash.com).
   2. Busca “athletics track”, “running track” o “athletics stadium”.
   3. Elige una foto horizontal de al menos 1920×1080, sin texto ni marcas de agua.
   4. Descárgala.
   5. Guárdala como `frontend/public/fondo-login.jpg`.
   6. Confirma que su licencia permite uso gratuito (Pexels y Unsplash lo permiten y no exigen atribución).
   - Si prefieres no buscarla, dime y la descargo yo de una fuente libre durante la implementación.

3. **Aprobar el estilo del logo.**
   - Confirma que será una **silueta minimalista de corredor** en el naranja de la marca, sin texto.
   - Si quieres otra pose o estilo, descríbelo.

4. **Decidir sobre las sesiones.**
   - Recomendado: mantener las claves actuales para que nadie tenga que volver a iniciar sesión.
   - Si quieres renombrarlas, avísame: eso cerrará las sesiones activas.

5. **Revisar el resultado después de implementar.**
   1. Abre el inicio de sesión en escritorio y en móvil.
   2. Prueba mostrar/ocultar en los seis campos: login, cambio de contraseña (3), alta de usuario y reseteo.
   3. Expande y contrae el menú lateral; verifica que el logo y “Athelon” no se recorten.
   4. Abre una tabla con muchas columnas y confirma que el menú conserva su ancho.
   5. Confirma que el fondo se ve bien y que los textos siguen siendo legibles.

## Contexto y objetivo

El sistema ya cumple sus funciones de gestión, pero su identidad visual es genérica: usa el nombre provisional “SportApp”, un icono de copa y el favicon del andamiaje; el inicio de sesión no transmite el dominio del atletismo; los campos de contraseña no permiten verificar lo escrito; y el encabezado del menú lateral recorta el logo y el nombre. Estos detalles afectan la percepción de calidad y la usabilidad diaria sin tocar la lógica de negocio.

**Objetivo:** renombrar la aplicación a **Athelon**, dotarla de un logo de corredor coherente, mejorar la estética del inicio de sesión con una imagen de fondo acorde, permitir mostrar u ocultar las contraseñas en todos los formularios y corregir el recorte del menú lateral, junto con mejoras visuales rápidas, preservando el comportamiento funcional y las sesiones activas.

**Decisiones acordadas:**
- Nombre de la aplicación: **Athelon**.
- Logo de marca: silueta de corredor propia, en el naranja de la marca.
- Fondo del inicio de sesión: fotografía libre de pista o estadio, con capa de contraste.
- Se mantienen las claves de sesión actuales para no cerrar sesiones.
- Se incluyen las mejoras rápidas de tablas, animaciones, mensajes emergentes, estados vacíos y metadatos.
- El icono de “Competencias” no cambia; solo cambia el logo de marca.

## Usuarios / actores

- **Visitante:** persona que llega al inicio de sesión y aún no se ha autenticado.
- **Usuario autenticado:** consultor, organizador o administrador que usa la interfaz a diario.

## Historias de usuario

- H1: Como visitante quiero una pantalla de inicio con identidad de atletismo para reconocer de inmediato la aplicación.
- H2: Como usuario quiero mostrar u ocultar mi contraseña para evitar errores al escribirla.
- H3: Como usuario quiero que la marca sea coherente en el login, el menú y el navegador para percibir un producto cuidado.
- H4: Como usuario quiero que el menú lateral muestre completos el logo y el nombre para no perder información.
- H5: Como usuario quiero una interfaz más pulida sin que cambie el comportamiento al que estoy acostumbrado.

## Requisitos funcionales (criterios de aceptación en EARS)

### Identidad de marca

- **RF-01 (Ubicuo).** EL SISTEMA mostrará el nombre “Athelon” en el inicio de sesión, en el encabezado del menú lateral y en el título de la pestaña del navegador.
- **RF-02 (Ubicuo).** EL SISTEMA usará una silueta de corredor como logo de marca en el inicio de sesión y en el menú lateral.
- **RF-03 (Ubicuo).** EL SISTEMA usará el mismo logo de corredor en el favicon del navegador.
- **RF-04 (Ubicuo).** EL SISTEMA conservará la paleta actual de azul oscuro y naranja como colores de marca.
- **RF-05 (Ubicuo).** EL SISTEMA conservará válidas las sesiones iniciadas antes de la actualización.

### Visibilidad de contraseña

- **RF-06 (Ubicuo).** EL SISTEMA mostrará todo campo de contraseña oculto por defecto.
- **RF-07 (Evento).** CUANDO el usuario active el control de visibilidad de un campo de contraseña, EL SISTEMA mostrará el texto de ese campo y cambiará el control a “Ocultar contraseña”.
- **RF-08 (Evento).** CUANDO el usuario desactive el control de visibilidad, EL SISTEMA volverá a ocultar el texto de ese campo y cambiará el control a “Mostrar contraseña”.
- **RF-09 (Ubicuo).** EL SISTEMA ofrecerá el control en todos los campos de contraseña: inicio de sesión, cambio de contraseña (actual, nueva y confirmación), alta de usuario y reseteo de contraseña.
- **RF-10 (Ubicuo).** EL SISTEMA operará cada control de visibilidad de forma independiente, sin afectar a los demás campos.
- **RF-11 (No deseado).** SI el usuario activa o desactiva la visibilidad, ENTONCES EL SISTEMA no enviará el formulario, no borrará el valor escrito y no alterará la validación.
- **RF-12 (Ubicuo).** EL SISTEMA expondrá el control con un nombre accesible que indique la acción y permitirá usarlo con teclado y foco visible.
- **RF-13 (Evento).** CUANDO se abra un formulario con campos de contraseña, EL SISTEMA los mostrará ocultos aunque se hubieran mostrado en una apertura anterior.

### Inicio de sesión

- **RF-14 (Ubicuo).** EL SISTEMA mostrará en el inicio de sesión una imagen de fondo acorde al atletismo, cubriendo el área visible y manteniéndose centrada.
- **RF-15 (Ubicuo).** EL SISTEMA aplicará una capa de contraste sobre la imagen para que los textos y controles del inicio de sesión sean legibles, con contraste mínimo de 4.5:1 para texto normal.
- **RF-16 (No deseado).** SI la imagen de fondo no está disponible o no carga, ENTONCES EL SISTEMA mostrará un fondo de respaldo y el inicio de sesión seguirá funcionando.
- **RF-17 (Ubicuo).** EL SISTEMA mantendrá la tarjeta de inicio de sesión centrada y usable en anchos desde 320 px.
- **RF-18 (Opcional).** DONDE el usuario no haya solicitado reducir el movimiento, EL SISTEMA mostrará una animación de entrada de 150–300 ms en la tarjeta de inicio de sesión.
- **RF-19 (Ubicuo).** EL SISTEMA conservará sin cambios el comportamiento actual del inicio de sesión: validación, mensajes de error, redirección y cierre por inactividad.

### Menú lateral

- **RF-20 (Ubicuo).** EL SISTEMA mostrará completos el logo y el nombre “Athelon” en el encabezado del menú lateral cuando esté expandido.
- **RF-21 (Estado).** MIENTRAS el menú lateral esté contraído, EL SISTEMA mostrará solo el logo, centrado.
- **RF-22 (Ubicuo).** EL SISTEMA mantendrá el ancho del menú lateral cuando el contenido principal sea más ancho, desplazando ese contenido en lugar de comprimir el menú.
- **RF-23 (Ubicuo).** EL SISTEMA mostrará los textos largos del menú con elipsis sin desbordar el ancho disponible.

### Mejoras rápidas

- **RF-24 (Ubicuo).** EL SISTEMA mostrará las filas de las tablas con alternancia de color y mantendrá visible el encabezado al desplazarse verticalmente.
- **RF-25 (Opcional).** DONDE el usuario no haya solicitado reducir el movimiento, EL SISTEMA mostrará una transición de entrada de 150–300 ms al cambiar de página.
- **RF-26 (Ubicuo).** EL SISTEMA usará el naranja de la marca en los botones de confirmación de los mensajes emergentes.
- **RF-27 (Evento).** CUANDO una tabla no tenga resultados, EL SISTEMA mostrará un mensaje en español con un icono representativo.
- **RF-28 (Ubicuo).** EL SISTEMA incluirá una descripción del sitio y el color de tema de la marca en los metadatos del documento.

### Calidad y verificación

- **RF-29 (Ubicuo).** EL SISTEMA incluirá pruebas automatizadas del control de visibilidad: oculto por defecto, mostrar, ocultar, independencia entre campos y no envío del formulario.
- **RF-30 (Ubicuo).** EL PROYECTO mantendrá el lint, las pruebas y el build del frontend en verde.
- **RF-31 (Ubicuo).** EL SISTEMA no modificará la lógica de negocio, las rutas, los contratos de la API ni la base de datos.
- **RF-32 (Ubicuo).** EL SISTEMA mostrará toda la interfaz y todos los mensajes en español.

## Requisitos no funcionales

- Contraste mínimo de 4.5:1 para texto normal y 3:1 para texto grande.
- Controles de visibilidad operables por teclado, con foco visible y nombre accesible.
- Se respeta `prefers-reduced-motion`: sin animaciones cuando el usuario lo solicite.
- Diseño usable en anchos de 320 px a 1920 px y con zoom de hasta 200 %.
- La imagen de fondo estará optimizada y no superará 500 KB.
- Sin errores nuevos en la consola del navegador.
- Sin cambios en backend, API ni base de datos.
- Compatibilidad con las versiones actuales de Chrome, Edge y Firefox.
- La revelación de una contraseña es solo visual y bajo acción del usuario; no se almacena ni se registra.

## Casos límite

- Imagen de fondo ausente, lenta o con error de carga: se usa el fondo de respaldo.
- Fotografía con zonas claras u oscuras: la capa de contraste mantiene la legibilidad.
- Inicio de sesión en 320 px o con zoom al 200 %: la tarjeta sigue centrada y usable.
- Menú lateral expandido y contraído: el logo y el nombre no se recortan en ningún estado.
- Etiqueta larga en el menú: se muestra con elipsis sin desbordar.
- Tabla más ancha que el área disponible: el menú conserva su ancho y el contenido se desplaza.
- Campo de contraseña vacío al activar la visibilidad: no se produce error ni se envía el formulario.
- Varios campos de contraseña en el mismo formulario: cada uno alterna de forma independiente.
- Error de validación visible: alternar la visibilidad no elimina el mensaje ni el estilo de error.
- Contraseña autocompletada por el navegador: el control sigue funcionando sin borrar el valor.
- Usuario con lector de pantalla: el control anuncia si la contraseña está visible u oculta.
- Formulario reabierto tras haberse mostrado una contraseña: vuelve a mostrarse oculta.
- Sesión iniciada antes de la actualización: sigue siendo válida después.
- Aviso de sesión expirada en el login: se mantiene visible y con el mismo comportamiento.

## Fuera de alcance

- Nuevas funcionalidades de negocio o cambios en reglas existentes.
- Rediseño de las páginas internas más allá de las mejoras rápidas listadas.
- Modo oscuro, selector de temas o cambio de paleta de marca.
- Ilustraciones adicionales distintas del logo de corredor.
- Fotografías de pago o gestión de licencias más allá de la foto libre elegida.
- Internacionalización o traducción a otros idiomas.
- Renombrar las claves de almacenamiento de sesión.
- Cambios en backend, API, base de datos o lógica de autenticación.
- Auditoría completa de accesibilidad o certificación WCAG.
- Soporte de navegadores antiguos.
- Cambiar el icono del ítem “Competencias”.

## Criterios de finalización

1. “Athelon” aparece en el login, el menú lateral y el título de la pestaña; “SportApp” no aparece en la interfaz.
2. El logo de corredor se muestra en login, sidebar y favicon.
3. Los seis campos de contraseña están ocultos por defecto y tienen control independiente, accesible y sin efectos secundarios sobre el formulario.
4. El login muestra la imagen de fondo con contraste suficiente, fondo de respaldo y buen comportamiento desde 320 px.
5. El sidebar muestra logo y nombre completos, no se recorta al expandir/contraer y no se comprime con tablas anchas.
6. Están presentes las mejoras rápidas: filas alternas, encabezado de tabla visible, transiciones respetando movimiento reducido, botones de SweetAlert con la marca, estados vacíos con icono y metadatos.
7. El comportamiento actual del login, la sesión y la navegación no cambia.
8. Existen y pasan las pruebas del control de visibilidad de contraseña.
9. Lint, pruebas y build del frontend finalizan en verde, sin cambios en backend ni base de datos.
10. El usuario completó la revisión visual manual descrita al inicio.

## Dudas abiertas

- [NECESITA ACLARACIÓN: ¿La foto de fondo la aportarás tú o autorizas que se descargue de una fuente libre durante la implementación?]
- [NECESITA ACLARACIÓN: ¿“Athelon” se muestra solo, o acompañado de un descriptor como “Gestión de Competencias”?]
- [NECESITA ACLARACIÓN: ¿Las mejoras de tablas y estados vacíos se aplican a todos los listados o solo a atletas, competencias, inscripciones y marcas?]
