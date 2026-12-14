# Plan de Implementación — 12 Mejora estética y de usabilidad

## 1. Resumen y principios

- El cambio es **solo de frontend**: no se toca backend, API, base de datos, autenticación, JWT ni la lógica de sesiones.
- Se renombra la marca visible a **Athelon**, se incorpora un logo propio de corredor, se usa una tipografía display libre y se mejora el inicio de sesión con la imagen ya disponible.
- Se añade mostrar/ocultar contraseña en los **seis campos** existentes, sin alterar valores, validaciones ni envío de formularios.
- Se corrigen el recorte y el ancho del menú lateral, y se aplican mejoras rápidas de tablas, transiciones, SweetAlert, estados vacíos y metadatos.
- Se mantiene todo el texto en español y se respeta `prefers-reduced-motion`.
- No se añaden dependencias nuevas: se reutilizan `lucide-react`, React y SweetAlert2.

## 2. Decisiones confirmadas

- **Nombre:** `Athelon` (A mayúscula, sin espacios).
  - Wordmark: `Athelon` solo, sin descriptor al lado.
  - El descriptor “Gestión de Competencias de Atletismo” se usa como subtítulo del login y en la meta descripción.
  - Título de pestaña: `Athelon | Gestión de Competencias`.
- **Fondo del login:** ya existe en `frontend/public/fondo-login.jpg`.
  - Medidas verificadas: 1920×1280, 439.752 bytes (429 KB), por debajo del límite de 500 KB.
  - URL de uso: `/fondo-login.jpg`. No se descarga otra imagen.
- **Logo:** silueta minimalista de corredor en el naranja de marca (`#ea580c`), sin texto.
  - Se usa la misma geometría en login, sidebar y favicon.
- **Tipografía:** se descarta TORQ porque su licencia gratuita es **Non-Commercial** y el repositorio es público.
  - Se usará **Racing Sans One** (Google Fonts, SIL Open Font License 1.1): display sans bold, inclinada, deportiva y automotriz, la alternativa libre más cercana al estilo de TORQ.
  - Se autohospeda en `frontend/src/assets/fonts/`.
  - Fallback: `'Segoe UI', system-ui, sans-serif`.
  - No se aplica a párrafos, tablas ni títulos de página, para no afectar legibilidad ni acentos.
- **Sesiones:** no se renombra ninguna clave ni evento.
  - `CLAVE_SESION` sigue siendo `sportapp-sesion`.
  - Se mantienen `sportapp-sesion-cerrada` y `sportapp-token-renovado`.
  - No se toca `AuthContext`, `useInactividad`, JWT ni el backend.
  - El cambio de nombre es solo visual.
- **Alcance de mejoras rápidas:** todos los listados y reportes, no solo atletas/competencias/inscripciones/marcas.
- **“Competencias”:** conserva su icono `Trophy`; solo cambia el logo de marca.

## 3. Identidad de marca

### 3.1 Logo de corredor

- Crear `frontend/src/components/LogoAthelon.jsx`.
  - SVG inline con `viewBox="0 0 48 48"`.
  - Silueta de corredor en carrera, formas llenas, extremos redondeados y estilo minimalista.
  - Props: `size`, `className`, `title`.
  - Usa `currentColor` para heredar el naranja desde CSS.
  - Si no recibe `title`, se marca `aria-hidden="true"`; si lo recibe, expone `role="img"` y `<title>`.
- Usarlo en:
  - `frontend/src/pages/Login.jsx` en lugar de `Trophy`.
  - `frontend/src/components/Sidebar.jsx` en el encabezado.
- Mantener `Trophy` únicamente en el ítem “Competencias” del menú.

### 3.2 Favicon

- Reemplazar el contenido de `frontend/public/favicon.svg` por la misma silueta.
  - Fondo: cuadrado redondeado azul oscuro de marca (`#0f172a`).
  - Corredor: naranja (`#ea580c`).
- Actualizar `frontend/index.html`:
  - `<link rel="icon" type="image/svg+xml" href="/favicon.svg" />`
  - Eliminar la referencia a `/favicon.png`; el archivo puede quedar sin uso.

### 3.3 Tipografía Racing Sans One

- Descargar `RacingSansOne-Regular.woff2` desde Google Fonts.
- Añadir `frontend/src/assets/fonts/RacingSansOne-Regular.woff2`.
- Añadir `frontend/src/assets/fonts/OFL-RacingSansOne.txt` con la licencia OFL 1.1 y el aviso de copyright de Pablo Impallari y Rodrigo Fuenzalida.
- Declarar en `frontend/src/index.css`:

```css
@font-face {
  font-family: 'Racing Sans One';
  src: url('./assets/fonts/RacingSansOne-Regular.woff2') format('woff2');
  font-weight: 400;
  font-style: normal;
  font-display: swap;
}

:root {
  --fuente-marca: 'Racing Sans One', 'Segoe UI', system-ui, sans-serif;
}
```

- Aplicar `font-family: var(--fuente-marca)` solo a:
  - `.login__nombre`
  - `.sidebar__titulo`
- Usar `font-weight: 400` (la familia solo tiene ese peso), `letter-spacing` y `line-height` para que el wordmark respire bien.
- Verificar que el wordmark “Athelon” quepa completo en el sidebar expandido; si hace falta, ajustar el tamaño sin usar elipsis en el nombre de marca.

### 3.4 Nombre y metadatos

- `frontend/index.html`:
  - `<html lang="es">`
  - `<title>Athelon | Gestión de Competencias</title>`
  - `<meta name="description" content="Athelon — Gestión de Competencias de Atletismo." />`
  - `<meta name="theme-color" content="#0f172a" />`
  - `<meta name="application-name" content="Athelon" />`
- Reemplazar `SportApp` por `Athelon` en:
  - `frontend/src/pages/Login.jsx`
  - `frontend/src/components/Sidebar.jsx`
  - `frontend/index.html`
- Verificar que no quede `SportApp` en la UI. La única aparición de `sportapp` permitida será la clave interna de sesión y sus eventos.

## 4. Inicio de sesión

### 4.1 Fondo y tarjeta

- Modificar `frontend/src/pages/Login.css`:

```css
.login {
  background-color: #0f172a;
  background-image:
    linear-gradient(rgba(15, 23, 42, 0.72), rgba(15, 23, 42, 0.72)),
    url('/fondo-login.jpg');
  background-position: center;
  background-size: cover;
  background-repeat: no-repeat;
  min-height: 100vh;
  min-height: 100dvh;
  padding: clamp(1rem, 4vw, 2rem);
  overflow-y: auto;
}
```

- La capa `linear-gradient` funciona además como respaldo si la imagen no carga.
- Mantener la tarjeta blanca para asegurar contraste de texto y controles.
- Usar `width: min(100%, 420px)` y `margin: auto` para que no se recorte con zoom alto.
- Añadir animación de entrada de 220 ms:
  - `opacity` de 0 a 1.
  - `translateY(8px)` a 0.
  - Desactivarla con `@media (prefers-reduced-motion: reduce)`.
- Ajustar placeholders a un gris con contraste suficiente (`#64748b`).
- No cambiar validación, mensajes, redirección ni cierre por inactividad.

### 4.2 Marca en el login

- Sustituir el bloque actual de `Trophy` + `SportApp` por:

```jsx
<div className="login__marca">
  <LogoAthelon size={44} title="Athelon" />
  <span className="login__nombre">Athelon</span>
</div>
```

- El logo va en naranja; el wordmark en azul oscuro.
- Mantener el subtítulo actual o ajustarlo a “Gestión de Competencias de Atletismo”.

## 5. Visibilidad de contraseña

### 5.1 Componente reutilizable

- Crear `frontend/src/components/CampoClave.jsx`.
- API propuesta:

```jsx
<CampoClave
  id="login-clave"
  name="clave"
  label="Contraseña"
  value={clave}
  onChange={handleChange}
  autoComplete="current-password"
  maxLength={72}
  error={error}
  className="login__campo"
/>
```

- Comportamiento:
  - Estado local `visible`, inicializado en `false` en cada montaje.
  - `type={visible ? 'text' : 'password'}`.
  - Botón `type="button"` para no enviar el formulario.
  - Iconos `Eye` / `EyeOff` de `lucide-react`.
  - `aria-label` dinámico: “Mostrar contraseña” / “Ocultar contraseña”.
  - `aria-pressed={visible}`.
  - `aria-controls={id}`.
  - No modifica `value`, `name`, `onChange` ni validaciones.
  - Cada instancia tiene su propio estado, por lo que son independientes.
  - Al desmontarse y volver a abrirse el formulario, vuelve a ocultarse.

### 5.2 Integración en los seis campos

| Formulario | Archivo | Campos |
|---|---|---|
| Inicio de sesión | `frontend/src/pages/Login.jsx` | `clave` |
| Cambio de contraseña | `frontend/src/pages/CambiarClave.jsx` | `claveActual`, `claveNueva`, `confirmacion` |
| Alta de usuario | `frontend/src/components/ModalUsuario.jsx` | `clave` |
| Reseteo de contraseña | `frontend/src/components/ModalResetClave.jsx` | `claveNueva` |

- Mantener los `name`, `id`, `autoComplete`, `maxLength`, `onBlur` y clases de error existentes.
- Asociar cada `<label htmlFor>` con el `id` del input para no romper `getByLabelText`.
- En el login, conservar `autoComplete="current-password"`.
- En creación/reseteo, usar `autoComplete="new-password"`.
- En cambio de contraseña:
  - `claveActual`: `current-password`.
  - `claveNueva` y `confirmacion`: `new-password`.

### 5.3 Estilos y accesibilidad

- Añadir estilos en `frontend/src/components/CampoClave.css` o en `index.css`:

```css
.campo-clave__control {
  position: relative;
  display: flex;
  align-items: center;
}

.campo-clave__control input {
  width: 100%;
  padding-right: 2.75rem;
}

.campo-clave__toggle {
  position: absolute;
  right: 0.25rem;
  width: 2.5rem;
  height: 2.5rem;
  display: flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: #64748b;
  cursor: pointer;
}
```

- Añadir `:hover` y `:focus-visible` con el naranja de marca.
- Respetar `prefers-reduced-motion`.
- El botón debe ser operable con teclado y tener foco visible.
- No usar `aria-live` adicional: el cambio de `aria-label` y `aria-pressed` comunica el estado.

## 6. Menú lateral

- Modificar `frontend/src/components/Sidebar.css`:
  - `.sidebar { width: 250px; min-width: 250px; flex-shrink: 0; }`
  - `.sidebar--cerrado { width: 70px; min-width: 70px; }`
  - `.main-content { min-width: 0; overflow: auto; }`
- Corregir el encabezado:
  - `min-height: 64px` en lugar de altura fija.
  - `padding: 0.75rem 1rem`.
  - `gap` suficiente entre logo y nombre.
  - Logo con `flex-shrink: 0`.
  - `.sidebar__titulo` con `white-space: nowrap` y tamaño ajustado para que “Athelon” quepa completo a 250 px.
  - Cuando el menú está contraído, ocultar el texto y centrar solo el logo.
- Añadir elipsis a textos largos del menú:
  - `.sidebar__texto { min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }`
  - Añadir `title={label}` en los enlaces para mostrar el texto completo al pasar el ratón.
- Sustituir el icono de marca por `LogoAthelon`.
- Mantener `Trophy` en “Competencias”.

## 7. Mejoras rápidas

### 7.1 Tablas

- Envolver las tablas de los listados en un contenedor `.tabla-scroll`:

```jsx
<div className="tabla-scroll">
  <table className="tabla-datos">...</table>
</div>
```

- Aplicar en:
  - `ListadoAtletas.jsx`
  - `ListadoPaises.jsx`
  - `ListadoCiudades.jsx`
  - `ListadoSedes.jsx`
  - `ListadoEntrenadores.jsx`
  - `ListadoCompetencias.jsx`
  - `ListadoInscripciones.jsx`
  - `ListadoMarcas.jsx`
  - `ListadoUsuarios.jsx`
- En `Reportes`, conservar los wrappers existentes `.reportes-tabla-wrapper`.
- Añadir en `ListadoAtletas.css`:

```css
.tabla-scroll {
  max-height: 65vh;
  overflow: auto;
}

.tabla-datos thead th {
  position: sticky;
  top: 0;
  z-index: 2;
  background-color: var(--color-sidebar);
}

.tabla-datos tbody tr:nth-child(even) {
  background-color: #f8fafc;
}
```

- Mantener el hover actual; debe prevalecer sobre la fila alterna.
- Añadir filas alternas también a `.reportes-tabla tbody tr:nth-child(even)`.
- Verificar que el sidebar conserva su ancho con tablas anchas y que el scroll horizontal queda dentro del contenido.

### 7.2 Transiciones de página

- En `frontend/src/App.jsx`, envolver las rutas en un contenedor con clave por ruta:

```jsx
<div key={location.pathname} className="pagina-animada">
  <Routes>...</Routes>
</div>
```

- Añadir en `index.css` o `App.css`:
  - Animación de 180–220 ms, `opacity` + `translateY(6px)`.
  - `@media (prefers-reduced-motion: reduce) { .pagina-animada { animation: none; } }`

### 7.3 SweetAlert con naranja de marca

- Crear `frontend/src/utils/tema.js`:

```js
export const COLOR_PRIMARIO = '#ea580c';
export const COLOR_CANCELAR = '#64748b';
```

- Reemplazar los `confirmButtonColor` explícitos en:
  - `ListadoAtletas.jsx`
  - `ListadoCiudades.jsx`
  - `ListadoCompetencias.jsx`
  - `ListadoEntrenadores.jsx`
  - `ListadoInscripciones.jsx`
  - `ListadoMarcas.jsx`
  - `ListadoPaises.jsx`
  - `ListadoSedes.jsx`
  - `ListadoUsuarios.jsx`
- Usar `COLOR_PRIMARIO` en todos los botones de confirmación, incluidas las acciones de activar/desactivar y eliminar.
- Añadir una regla global para los SweetAlert sin color explícito:

```css
.swal2-styled.swal2-confirm {
  background-color: var(--color-primario) !important;
}

.swal2-styled.swal2-confirm:focus {
  box-shadow: 0 0 0 3px rgba(234, 88, 12, 0.35) !important;
}
```

### 7.4 Estados vacíos

- Crear `frontend/src/components/EstadoVacio.jsx`.
- Props:
  - `icono`: componente de `lucide-react`.
  - `mensaje`: texto exacto actual.
  - `detalle`: texto secundario opcional.
  - `colSpan`: si se usa dentro de una tabla.
- Renderiza un icono representativo y el mensaje en español.
- Conservar los textos exactos para no romper pruebas existentes:
  - “No se encontraron atletas.”
  - “No hay países registrados.”
  - “No se encontraron competencias”
  - “No se encontraron inscripciones”
  - “No se encontraron marcas”
  - “No se encontraron sedes”
  - “No hay cuentas registradas.”
  - Y los mensajes de vacío de reportes.
- Aplicar en todos los listados y en los estados vacíos de:
  - `MedalleroReporte.jsx`
  - `PodioReporte.jsx`
  - `ProgresionReporte.jsx`
- Iconos sugeridos: `Users`, `Globe`, `Building2`, `Trophy`, `ClipboardList`, `Activity`, `MapPin`, `UserCheck`, `ShieldCheck`, `FileText`.
- Añadir estilos `.estado-vacio` en `index.css` para que estén disponibles en listados y reportes.

### 7.5 Metadatos

- Completar `frontend/index.html` con los valores indicados en 3.4.
- Verificar que el favicon y el título se actualizan en el navegador tras `npm run build`.

## 8. Pruebas

### 8.1 Pruebas nuevas

- `frontend/src/components/CampoClave.test.jsx`:
  - Se renderiza oculto por defecto.
  - Al pulsar “Mostrar contraseña” cambia a texto y el botón pasa a “Ocultar contraseña”.
  - Al volver a pulsar se oculta.
  - Dos campos en el mismo formulario son independientes.
  - El botón no envía el formulario.
  - El valor escrito no cambia al alternar.
  - El botón es accesible por nombre y `aria-pressed`.
- `frontend/src/pages/CambiarClave.test.jsx`:
  - Los tres campos están ocultos al abrir.
  - Cada uno se muestra/oculta de forma independiente.
  - Alternar no borra valores ni dispara el submit.
  - La validación existente sigue funcionando.
- `frontend/src/components/ModalUsuario.test.jsx`:
  - Campo oculto por defecto.
  - Mostrar/ocultar no altera el formulario.
  - Al cerrar y reabrir, vuelve a estar oculto.
- `frontend/src/components/ModalResetClave.test.jsx`:
  - Campo oculto por defecto.
  - Mostrar/ocultar funciona y no envía.
- `frontend/src/components/EstadoVacio.test.jsx`:
  - Renderiza el mensaje y el icono.
  - En modo tabla usa el `colSpan` correcto.

### 8.2 Pruebas existentes a actualizar

- `frontend/src/pages/Login.test.jsx`:
  - Mantener las pruebas de login.
  - Añadir la visibilidad de contraseña.
  - Verificar que el nombre visible es “Athelon”.
- `frontend/src/components/Sidebar.test.jsx`:
  - Verificar “Athelon” y el logo.
  - Verificar que el menú contraído no muestra el texto.
  - Mantener las pruebas de navegación y logout.
- Las pruebas de listados deben seguir pasando sin cambios de texto en los estados vacíos.

### 8.3 Verificación final

- `cd frontend`
- `npm run lint`
- `npm run test:run`
- `npm run build`
- Comprobar que no hay cambios en backend, API ni base de datos.

## 9. Riesgos y notas

- **Licencia de la tipografía:** TORQ no se usará porque su versión gratuita es Non-Commercial y el repositorio es público. Racing Sans One se distribuye bajo SIL OFL 1.1, que permite incrustarla y redistribuirla con el proyecto conservando el aviso de licencia.
- **Sesiones:** no renombrar `sportapp-sesion` ni los eventos `sportapp-*`. Aunque el nombre visible cambie a Athelon, las sesiones abiertas deben seguir funcionando.
- **Imagen de fondo:** 1920×1280 y 429 KB; `background-size: cover` evita deformación. La capa de gradiente sirve de respaldo si la imagen falla.
- **Sticky header:** el encabezado se fija dentro de `.tabla-scroll`; si se usa `overflow` incorrecto en `.tabla-card`, el sticky deja de funcionar. Mantener el scroll en el wrapper.
- **Acentos:** Racing Sans One se usa solo en el wordmark “Athelon”; no se aplica a títulos con acentos.
- **Sin dependencias nuevas:** la fuente se sirve como asset local; no se modifica `package.json` por la tipografía.
- **Pruebas de SweetAlert:** algunas pruebas pueden simular `Swal.fire`; al centralizar colores no deben cambiar los mensajes ni el flujo.

## 10. Orden de implementación

1. Añadir Racing Sans One, licencia, logo, favicon y metadatos.
2. Crear `CampoClave` con sus estilos y pruebas.
3. Integrar `CampoClave` en login, cambio de clave, alta y reseteo.
4. Rediseñar el fondo y la marca del login.
5. Corregir sidebar y ancho del layout.
6. Aplicar tablas, estados vacíos, SweetAlert y transiciones.
7. Actualizar pruebas existentes y ejecutar lint/tests/build.
8. Revisión visual manual en escritorio y móvil.

## 11. Verificación manual

1. Abrir el login en escritorio y en 320 px.
2. Probar mostrar/ocultar en los seis campos: login, cambio de contraseña (3), alta de usuario y reseteo.
3. Expandir y contraer el sidebar; verificar que el logo y “Athelon” no se recortan.
4. Abrir una tabla con muchas columnas y confirmar que el menú conserva su ancho.
5. Confirmar que el fondo se ve bien y que los textos mantienen contraste.
6. Verificar que “SportApp” no aparece en la interfaz.
7. Verificar que el título de la pestaña y el favicon son de Athelon.
8. Activar `prefers-reduced-motion` y confirmar que no hay animaciones.
9. Comprobar que una sesión abierta antes del cambio sigue vigente.
10. Ejecutar `npm run lint`, `npm run test:run` y `npm run build`.
