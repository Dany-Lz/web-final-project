# Tareas — 12 Mejora estética y de usabilidad

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Base visual

- [x] **T01 — Fuente Racing Sans One y licencia**
  RF: RF-01, RF-04
  Hecho cuando: `frontend/src/assets/fonts/RacingSansOne-Regular.woff2` y `OFL-RacingSansOne.txt` existen; `index.css` declara `@font-face` y `--fuente-marca`; la paleta actual no cambia; no se añaden dependencias.

- [x] **T02 — Componente `LogoAthelon`**
  RF: RF-02, RF-03
  Hecho cuando: existe `LogoAthelon.jsx` con silueta SVG de corredor, color heredado, `size`, `className`, `title` y accesibilidad correcta; se usa en login y sidebar en tareas posteriores.

- [x] **T03 — Favicon y metadatos**
  RF: RF-01, RF-03, RF-28
  Hecho cuando: `public/favicon.svg` contiene la silueta de Athelon; `index.html` usa `lang="es"`, título `Athelon | Gestión de Competencias`, descripción, `theme-color` y enlace al SVG; no se referencia `favicon.png`.

- [x] **T04 — Nombre Athelon en Login y Sidebar**
  RF: RF-01, RF-02, RF-04, RF-05
  Hecho cuando: no aparece `SportApp` en la UI; login y sidebar muestran `Athelon` y el logo; “Competencias” conserva `Trophy`; `sportapp-sesion` y sus eventos no cambian.

## Fase 1 — Visibilidad de contraseña

- [x] **T05 — Pruebas de `CampoClave`**
  RF: RF-06–RF-13, RF-29
  Hecho cuando: existe `CampoClave.test.jsx` con casos de oculto por defecto, mostrar, ocultar, independencia entre campos, no envío del formulario, valor intacto, accesibilidad y reapertura oculta.

- [x] **T06 — Componente `CampoClave`**
  RF: RF-06–RF-08, RF-10–RF-13, RF-29
  Hecho cuando: el componente alterna `password`/`text` con botón `type="button"`, iconos `Eye`/`EyeOff`, `aria-label` dinámico, `aria-pressed`, foco visible y estado local independiente; las pruebas de T05 pasan.

- [x] **T07 — Integrar contraseña en Login**
  RF: RF-06–RF-09, RF-11–RF-13, RF-19, RF-29
  Hecho cuando: el campo del login está oculto por defecto, se muestra/oculta sin enviar ni borrar el valor, y las pruebas existentes de login siguen pasando.

- [x] **T08 — Integrar contraseña en CambiarClave**
  RF: RF-06–RF-13, RF-29
  Hecho cuando: los tres campos (`claveActual`, `claveNueva`, `confirmacion`) se alternan de forma independiente; alternar no envía ni altera la validación; existen pruebas específicas.

- [x] **T09 — Integrar contraseña en modales de usuario**
  RF: RF-06–RF-13, RF-29
  Hecho cuando: `ModalUsuario` y `ModalResetClave` usan `CampoClave`; cada campo es independiente; al cerrar y reabrir vuelve oculto; existen pruebas y no se envía el formulario al alternar.

## Fase 2 — Login y menú lateral

- [x] **T10 — Fondo y tarjeta del Login**
  RF: RF-14–RF-19
  Hecho cuando: `Login.css` usa `/fondo-login.jpg` con `cover`, capa de contraste y fondo de respaldo; la tarjeta queda centrada desde 320 px y con zoom; la animación dura 150–300 ms y se desactiva con `prefers-reduced-motion`; validación, errores y redirección no cambian.

- [x] **T11 — Encabezado y estados del Sidebar**
  RF: RF-20, RF-21, RF-23
  Hecho cuando: expandido muestra logo y “Athelon” completos; contraído muestra solo el logo centrado; los textos largos usan elipsis sin desbordar y el encabezado no recorta el logo.

- [x] **T12 — Ancho fijo del Sidebar con contenido ancho**
  RF: RF-22
  Hecho cuando: el sidebar tiene ancho mínimo y `flex-shrink: 0`; `main-content` tiene `min-width: 0` y scroll; una tabla ancha desplaza el contenido en lugar de comprimir el menú.

## Fase 3 — Mejoras rápidas

- [x] **T13 — Estilos de tablas**
  RF: RF-24
  Hecho cuando: `.tabla-scroll` permite scroll; el `thead` queda visible al desplazarse; las filas alternas se distinguen y el hover sigue funcionando; reportes también usa filas alternas.

- [x] **T14 — Envolver tablas de los listados**
  RF: RF-24
  Hecho cuando: atletas, países, ciudades, sedes, entrenadores, competencias, inscripciones, marcas y usuarios usan `.tabla-scroll`; no hay regresiones visuales ni de pruebas.

- [x] **T15 — Transiciones de página**
  RF: RF-25
  Hecho cuando: `App.jsx` anima el cambio de ruta con una clave por `pathname`; la transición dura 180–220 ms y se desactiva con `prefers-reduced-motion`.

- [x] **T16 — SweetAlert con naranja de marca**
  RF: RF-26
  Hecho cuando: existe `utils/tema.js`; todos los `confirmButtonColor` usan el naranja; los SweetAlert sin color explícito también lo heredan por CSS; los mensajes no cambian.

- [x] **T17 — Estados vacíos reutilizables**
  RF: RF-27
  Hecho cuando: existe `EstadoVacio.jsx` con icono y mensaje; se aplica en todos los listados y reportes; los textos exactos actuales se conservan para no romper pruebas.

## Fase 4 — Pruebas y verificación

- [x] **T18 — Actualizar pruebas existentes y añadir las nuevas**
  RF: RF-29, RF-30
  Hecho cuando: `Login.test.jsx` y `Sidebar.test.jsx` cubren Athelon y visibilidad; existe `EstadoVacio.test.jsx`; todas las pruebas de contraseña, listados y navegación pasan.

- [x] **T19 — Lint, pruebas y build**
  RF: RF-30–RF-32
  Hecho cuando: `npm run lint`, `npm run test:run` y `npm run build` terminan en verde; no hay cambios en backend, API ni base de datos; toda la interfaz sigue en español.

- [x] **T20 — Verificación manual y cierre**
  RF: RF-05, RF-19, RF-30–RF-32
  Hecho cuando: se revisa login en escritorio y 320 px, los seis campos, sidebar expandido/contraído, tabla ancha, contraste, `prefers-reduced-motion` y una sesión previa; no aparece `SportApp`; `git diff` no muestra cambios de backend.
