# Plan de Implementación — 13 Correo, internacionalización y adaptación a móvil

## 1. Resumen y principios

- Se implementan tres frentes independientes pero coordinados: **avisos por correo**, **i18n del frontend** y **responsive**.
- **No se modifica la base de datos, el esquema, las reglas de negocio, los endpoints existentes ni el contrato de errores.** Solo se añade un header opcional de aviso.
- **Backend:** se usa Gmail por SMTP con credenciales en `.env`; el envío se dispara **después** de confirmar la transacción de negocio, con un plazo total de 2 s; un fallo de correo nunca revierte la operación.
- **Frontend:** i18n propio sin dependencias nuevas, con el español como texto fuente y un diccionario ES→EN; el faltante cae en español.
- **Responsive:** CSS y un menú gaveta; no se añaden librerías de UI ni de layout.
- Se respeta la constitución: código, commits y mensajes del backend en español; UI en español por defecto e inglés opcional; la BD existente no se toca.
- La spec `specs/13-correo-i18n-responsive/spec.md` ya incorpora las decisiones de cierre: sin enlaces, reseteo de inactivas, autor incluido y custodia de Gmail.

## 2. Decisiones confirmadas

### 2.1 Correo

- Cuenta Gmail dedicada con verificación en dos pasos y contraseña de aplicación revocable.
- Variables: `CORREO_USUARIO`, `APLICATION_PASSWORD` (typo real del `.env`, se conserva) y `CORREO_REMITENTE_NOMBRE` (por defecto `Athelon`).
- Remitente visible: `Athelon <CORREO_USUARIO>`.
- Sin enlaces, sin contraseñas, sin claves, sin HTML enriquecido y sin adjuntos.
- Cuatro tipos de aviso (alta, reseteo, cambio propio y competencia) y cinco correos (competencia Programada y Finalizada se envían por separado).
- Destinatarios de competencia: todos los organizadores y administradores **activos**, incluido el actor del cambio.
- Cuenta inactiva: puede recibir el reseteo por administrador; no recibe avisos de competencia.
- Sin destinatarios activos: no se envía nada y no se reporta error.
- Fallo o demora: la operación se conserva; se informa “envío no confirmado” a los 2 s.
- Sin reintentos automáticos ni cola persistente.

### 2.2 Arquitectura de envío

- **Los controladores notifican después de que el servicio transaccional retorna.** En Spring, la transacción del servicio se confirma antes de volver al controlador; por tanto:
  - Si la operación falla, no se envía correo.
  - Si el correo falla, la operación ya está confirmada y no se revierte.
- `CorreoService` envía de forma síncrona con un **plazo total configurable** (`app.correo.tiempo-espera-ms`, por defecto 2000). El envío real se ejecuta en un executor con hilos daemon; si no termina en el plazo, devuelve `NO_CONFIRMADO` y el envío puede continuar en segundo plano.
- El controlador traduce el resultado a un header `X-Aviso-Correo: no-confirmado` solo cuando corresponde. El frontend lo lee y muestra un aviso global.
- No se usan eventos `@TransactionalEventListener` ni colas: el controlador es el orquestador explícito y testeable.

### 2.3 Internacionalización

- Sin `i18next` ni dependencias nuevas.
- El **texto en español es la clave** del diccionario; `en.js` mapea español→inglés.
- `t(texto, params)` interpola `{param}` y cae en el texto original si no hay traducción.
- Idioma inicial: inglés si `navigator.language(s)[0]` empieza por `en`; español en cualquier otro caso.
- Persistencia en `localStorage` con la clave `athelon-idioma`; si el almacenamiento está bloqueado, se usa español y el cambio funciona solo en la sesión.
- El proveedor actualiza `document.documentElement.lang` y `document.title`.
- Los mensajes conocidos del backend y los mensajes de validación del cliente se traducen con el mismo `t()` en la capa de presentación.
- Los PDF y los textos no traducidos quedan en español.

### 2.4 Responsive

- Punto de corte: **768 px**. Por debajo, el menú lateral pasa a gaveta colapsada y el contenido no reserva su ancho.
- Barra superior móvil con botón de menú, marca y selector de idioma.
- Tablas: scroll dentro de `.tabla-scroll`, encabezado fijo y primera columna fija solo cuando hay desbordamiento.
- Modales con altura máxima y scroll interno; controles de al menos 44×44 px CSS; inputs de 16 px en móvil para evitar el zoom de iOS.
- Sin cambios de lógica: solo presentación y estado de UI.

## 3. Backend: correo

### 3.1 Dependencia y configuración

- Añadir en `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

- Añadir en `src/main/resources/application.properties`:

```properties
# Correo (Gmail)
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${CORREO_USUARIO:}
spring.mail.password=${APLICATION_PASSWORD:}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.properties.mail.smtp.starttls.required=true
spring.mail.properties.mail.smtp.connectiontimeout=2000
spring.mail.properties.mail.smtp.timeout=2000
spring.mail.properties.mail.smtp.writetimeout=2000
app.correo.remitente-nombre=${CORREO_REMITENTE_NOMBRE:Athelon}
app.correo.tiempo-espera-ms=${CORREO_TIEMPO_ESPERA_MS:2000}
```

- Añadir en `.env.example` (sin secretos reales):

```properties
CORREO_USUARIO=cuenta-dedicada@gmail.com
APLICATION_PASSWORD=clave-de-aplicacion-de-gmail
CORREO_REMITENTE_NOMBRE=Athelon
CORREO_TIEMPO_ESPERA_MS=2000
```

- En el `.env` local se añade `CORREO_USUARIO` con la cuenta dedicada. El `.env` sigue ignorado por git y no se versiona.
- No se registra `spring.mail.password` ni el contenido de los correos en logs.

### 3.2 Servicio de correo

Crear `src/main/java/com/danilocs/web_final_project/service/CorreoService.java`:

- Inyecta `JavaMailSender`, `UsuarioRepository` y los valores de `@Value`.
- Expone:

```java
public enum ResultadoCorreo {
    ENVIADO,
    NO_CONFIRMADO,
    SIN_DESTINATARIOS
}

ResultadoCorreo avisarAlta(UsuarioResponseDTO cuenta);
ResultadoCorreo avisarReseteo(UsuarioResponseDTO cuenta);
ResultadoCorreo avisarCambioClave(UsuarioResponseDTO cuenta);
ResultadoCorreo avisarCompetencia(CompetenciaResponseDTO competencia);
```

- `avisarCompetencia` obtiene los destinatarios con el nuevo método de repositorio:

```java
List<Usuario> findAllByRolInAndActivoTrue(Collection<Rol> roles);
```

  Se invoca con `List.of(Rol.ORGANIZADOR, Rol.ADMINISTRADOR)`. La consulta ya excluye inactivos e incluye al actor.
- Cada método:
  1. Verifica que `spring.mail.username` y `spring.mail.password` no estén vacíos. Si faltan, registra “Configuración de correo incompleta” y devuelve `NO_CONFIRMADO`.
  2. Compone el mensaje con `PlantillasCorreo` y `MimeMessageHelper` (texto plano, UTF-8, remitente con nombre visible).
  3. Envía dentro de un `ExecutorService` con hilos daemon y espera como máximo `tiempo-espera-ms`.
  4. Devuelve `ENVIADO` si termina a tiempo, `NO_CONFIRMADO` si falla o vence el plazo, y `SIN_DESTINATARIOS` si la lista está vacía.
- Si hay varios destinatarios, se envía uno por uno. Un fallo individual no impide intentar el resto; el resultado global es `NO_CONFIRMADO`.
- `@PreDestroy` cierra el executor.
- Logs: tipo de aviso, identificador/nombre de usuario y causa de la excepción. Nunca correo completo, cuerpo, contraseña ni credenciales.
- El executor se crea con un `ThreadFactory` que marca los hilos como daemon para no bloquear el apagado.

Crear `src/main/java/com/danilocs/web_final_project/service/PlantillasCorreo.java`:

- Métodos estáticos que devuelven asunto y cuerpo.
- Formato de fechas `dd/MM/yyyy`.
- Sin enlaces ni datos sensibles.

| Aviso | Asunto | Contenido |
|---|---|---|
| Alta | `Bienvenido a Athelon` | Usuario, rol asignado y aviso de que la cuenta fue creada. |
| Reseteo | `Contraseña restablecida en Athelon` | Usuario y aviso de que un administrador restableció la contraseña. |
| Cambio propio | `Contraseña actualizada en Athelon` | Usuario y confirmación del cambio. |
| Programada | `Competencia programada: {nombre}` | Nombre, estado, fechas y sede. |
| Finalizada | `Competencia finalizada: {nombre}` | Nombre, estado, fechas y sede. |

### 3.3 Disparadores en controladores

- Crear `src/main/java/com/danilocs/web_final_project/controller/CorreoAvisoHttp.java`:

```java
public final class CorreoAvisoHttp {
    public static final String HEADER = "X-Aviso-Correo";
    public static final String NO_CONFIRMADO = "no-confirmado";

    public static void aplicar(HttpServletResponse response, ResultadoCorreo resultado) {
        if (resultado == ResultadoCorreo.NO_CONFIRMADO) {
            response.setHeader(HEADER, NO_CONFIRMADO);
        }
    }
}
```

- `UsuarioController`:
  - Inyecta `CorreoService` y recibe `HttpServletResponse` en `crear` y `resetearClave`.
  - `crear`: guarda la cuenta, llama a `avisarAlta`, aplica el header y devuelve 201 con el DTO.
  - `resetearClave`: el servicio devuelve el `UsuarioResponseDTO` de la cuenta; llama a `avisarReseteo`, aplica el header y devuelve 204.
- `AuthController`:
  - Inyecta `CorreoService`.
  - `cambiarClave`: `UsuarioService.cambiarClavePropia` devuelve el `UsuarioResponseDTO`; llama a `avisarCambioClave`, aplica el header y devuelve 204.
- `CompetenciaController`:
  - Inyecta `CorreoService` y recibe `HttpServletResponse` en `crear` y `cambiarEstadoCompetencia`.
  - `crear`: la competencia siempre nace `Programada`; tras el servicio llama a `avisarCompetencia` y aplica el header.
  - `cambiarEstado`: si el estado devuelto es `Programada` o `Finalizada`, llama a `avisarCompetencia`; si es `En curso`, no llama. Aplica el header.
  - No se notifica en `actualizar` ni en `eliminar`.

### 3.4 Cambios internos de servicio

- `UsuarioService.resetearClave` pasa de `void` a `UsuarioResponseDTO` (misma lógica; solo retorna `aRespuesta(cuenta)`).
- `UsuarioService.cambiarClavePropia` pasa de `void` a `UsuarioResponseDTO`.
- No cambian validaciones, transacciones ni mensajes.
- `UsuarioRepository` añade `findAllByRolInAndActivoTrue`.
- No se modifica `GlobalExceptionHandler` ni el formato de error.

### 3.5 Comportamiento ante fallos

| Situación | Resultado | Header | Operación |
|---|---|---|---|
| SMTP responde y envía | `ENVIADO` | No | Confirmada |
| SMTP falla, credenciales inválidas o timeout | `NO_CONFIRMADO` | `no-confirmado` | Confirmada |
| Configuración incompleta | `NO_CONFIRMADO` | `no-confirmado` | Confirmada |
| Competencia sin organizadores/admins activos | `SIN_DESTINATARIOS` | No | Confirmada |
| Falla uno de varios destinatarios | `NO_CONFIRMADO` | `no-confirmado` | Confirmada |

## 4. Frontend: internacionalización

### 4.1 Archivos nuevos

- `frontend/src/i18n/idiomaActual.js`
- `frontend/src/i18n/traducir.js`
- `frontend/src/i18n/textos/en.js`
- `frontend/src/i18n/I18nContext.jsx`
- `frontend/src/i18n/useI18n.js`
- `frontend/src/i18n/SelectorIdioma.jsx`
- `frontend/src/i18n/SelectorIdioma.css`

### 4.2 Detección y persistencia

`idiomaActual.js`:

- Clave `athelon-idioma`.
- `detectarIdioma()`: usa `navigator.languages?.[0] ?? navigator.language`; devuelve `en` si empieza por `en`; en otro caso `es`. Protegido para entornos sin `navigator`.
- `leerIdiomaGuardado()`: `try/catch` sobre `localStorage`; solo acepta `es` o `en`.
- `guardarIdioma(idioma)`: `try/catch`; si falla, no rompe la aplicación.
- `idiomaInicial()`: guardado válido o detección.
- `obtenerIdiomaActual()` / `establecerIdiomaActual()`: variable de módulo para que `http.js` traduzca fuera de React.

### 4.3 Traducción

`traducir.js`:

- `interpolar(texto, params)` reemplaza `{clave}` por el valor.
- `traducir(texto, params, idioma = obtenerIdiomaActual())`:
  - Si `idioma === 'en'`, busca `EN[texto]`; si no existe, usa `texto`.
  - Si `idioma === 'es'`, usa `texto`.
- `en.js`: objeto `{ 'texto en español': 'English text', ... }`.
- Cobertura mínima:
  - Navegación y títulos de página.
  - Login, cambio de contraseña, usuarios.
  - Botones, placeholders, ayudas, `aria-label`, `title`.
  - Mensajes de validación del cliente.
  - Mensajes de estado, vacíos, confirmaciones y SweetAlert.
  - Mensajes conocidos del backend.
  - Roles: `CONSULTOR`, `ORGANIZADOR`, `ADMINISTRADOR`.
  - Textos de reportes y PDF solo en la UI; los PDF no se traducen.
- El español no necesita diccionario: es el texto fuente.

### 4.4 Proveedor y selector

`I18nContext.jsx`:

- Estado `idioma` inicializado con `idiomaInicial()`.
- `cambiarIdioma(nuevoIdioma)`:
  - Valida `es|en`.
  - Actualiza estado, `establecerIdiomaActual`, `document.documentElement.lang` y `localStorage` (si se puede).
  - No recarga la página.
- `t(texto, params)` usa `traducir`.
- Valor por defecto del contexto en español e identidad, para que componentes renderizados sin proveedor (pruebas aisladas) sigan funcionando.
- En `main.jsx`, envolver `<App />` con `<I18nProvider>`; el proveedor debe quedar por fuera de `AuthProvider` y de `BrowserRouter`.

`SelectorIdioma.jsx`:

- `<select>` nativo con opciones `Español` y `English`.
- `aria-label={t('Idioma')}`, `title={t('Idioma')}` y `value={idioma}`.
- Variantes visuales para login y sidebar/barra móvil mediante `className`.
- Operable por teclado y con foco visible.
- Al cambiar, llama a `cambiarIdioma` sin perder el estado del formulario.

### 4.5 Integración en la UI

- `Login.jsx`: selector visible en la tarjeta; todos los textos, placeholders, errores y `aria-label` pasan por `t()`.
- `Sidebar.jsx`: etiquetas del menú, rol, cambio de clave, cerrar sesión y textos de los botones pasan por `t()`. Añadir el selector en el pie del sidebar (modo expandido) y en la barra móvil.
- `App.jsx`: montar `AvisoCorreo` y `BarraMovil`; el título de la pestaña se actualiza desde el proveedor.
- Páginas y modales: reemplazar literales visibles por `t('...')`. Los validadores de `frontend/src/utils/validaciones*.js` **no se modifican**: siguen devolviendo mensajes en español y la vista los pasa por `t()` al mostrarlos.
- `Swal.fire`: títulos, textos y botones pasan por `t()`.
- Fechas y números: se conserva el formato actual; solo se traducen las etiquetas y los textos de “sin fecha”.
- `frontend/index.html`: se mantiene `lang="es"` como valor inicial; el proveedor lo actualiza.

### 4.6 Mensajes del backend y aviso de correo

- `frontend/src/api/http.js`:
  - `leerMensajeError` aplica `traducir()` al mensaje recibido.
  - Los mensajes de 401, 403 y red también se traducen.
  - Tras cualquier respuesta, lee `X-Aviso-Correo`; si vale `no-confirmado`, dispara:

```js
window.dispatchEvent(new CustomEvent('athelon:aviso-correo', {
  detail: { tipo: 'no-confirmado' },
}));
```

  - No lanza error ni altera el flujo de la operación.
- `AvisoCorreo.jsx` escucha el evento y muestra un SweetAlert de advertencia:
  - Título: `Envío no confirmado`.
  - Texto: `La operación se guardó, pero el correo no se pudo confirmar.`
  - Botón de confirmación con el color primario.
  - Se monta una sola vez en `App.jsx`.

## 5. Frontend: adaptación a móvil

### 5.1 Layout y menú gaveta

- Crear `frontend/src/hooks/useEsMovil.js` con `matchMedia('(max-width: 767px)')`; devuelve `false` si no hay `window.matchMedia`.
- Crear `frontend/src/components/BarraMovil.jsx` y `BarraMovil.css`:
  - Solo visible por debajo de 768 px y con sesión iniciada.
  - Botón hamburguesa con `aria-label`, `aria-expanded` y `aria-controls`.
  - Marca `Athelon` y `SelectorIdioma`.
  - Altura 56–64 px, `padding-top: env(safe-area-inset-top)`.
- `App.jsx`:
  - Estado `menuMovilAbierto`.
  - Renderiza `BarraMovil`, overlay y `Sidebar` con props `esMovil`, `abiertoMovil`, `onCerrarMovil`.
  - Cierra la gaveta al cambiar de ruta y al pulsar el overlay.
  - Añade `padding-top` al contenido en móvil para no quedar debajo de la barra.
- `Sidebar.jsx`:
  - En escritorio conserva el colapso actual.
  - En móvil ignora el colapso de ancho y usa `sidebar--movil-abierto`.
  - El botón de menú cierra la gaveta; los enlaces también.
- CSS en `Sidebar.css`:

```css
@media (max-width: 767px) {
  .sidebar {
    position: fixed;
    inset: 0 auto 0 0;
    z-index: 50;
    width: min(85vw, 300px);
    min-width: 0;
    transform: translateX(-100%);
    transition: transform 0.25s ease;
  }

  .sidebar--movil-abierto {
    transform: translateX(0);
  }

  .sidebar--cerrado {
    width: min(85vw, 300px);
    min-width: 0;
  }
}
```

- El overlay usa `position: fixed; inset: 0; background: rgba(15, 23, 42, 0.5); z-index: 40`.
- Respetar `prefers-reduced-motion`.

### 5.2 Tablas

- Mantener y completar `.tabla-scroll` en todos los listados. Aplicar las mismas reglas a `.reportes-tabla-wrapper`.
- En `frontend/src/pages/ListadoAtletas.css` (estilos compartidos por los listados):

```css
.tabla-scroll {
  max-height: 65vh;
  overflow: auto;
  -webkit-overflow-scrolling: touch;
}

.tabla-datos thead th,
.reportes-tabla thead th {
  position: sticky;
  top: 0;
  z-index: 2;
  background-color: var(--color-sidebar);
}

.tabla-datos th:first-child,
.tabla-datos td:first-child,
.reportes-tabla th:first-child,
.reportes-tabla td:first-child {
  position: sticky;
  left: 0;
  background-color: var(--color-blanco);
}

.tabla-datos thead th:first-child,
.reportes-tabla thead th:first-child {
  z-index: 3;
  background-color: var(--color-sidebar);
}

.tabla-datos tbody tr:nth-child(even) td:first-child,
.reportes-tabla tbody tr:nth-child(even) td:first-child {
  background-color: #f8fafc;
}

.tabla-datos tbody tr:hover td:first-child,
.reportes-tabla tbody tr:hover td:first-child {
  background-color: #f9fafb;
}
```

- No se fija un ancho mínimo global: el scroll aparece solo si el contenido excede el ancho disponible.
- Verificar que el sticky funciona dentro del wrapper y que `.tabla-card` no rompe el scroll.

### 5.3 Modales, formularios y controles

- En `frontend/src/components/ModalAtleta.css` (compartido por todos los modales):

```css
.modal-overlay {
  padding: 1rem;
  overflow-y: auto;
  align-items: flex-start;
}

.modal-content {
  max-height: calc(100dvh - 2rem);
  width: min(100%, 600px);
}
```

- En `frontend/src/index.css`:

```css
@media (max-width: 767px) {
  .main-content {
    padding: 1rem;
    padding-top: calc(64px + 1rem);
  }

  .page-header,
  .tabla-toolbar,
  .paginacion,
  .acciones,
  .form-row {
    flex-wrap: wrap;
  }

  .page-title {
    font-size: clamp(1.5rem, 6vw, 2rem);
  }

  .buscador-container {
    max-width: 100%;
  }

  input,
  select,
  textarea {
    font-size: 16px;
  }
}

button,
input,
select,
textarea,
.sidebar__link,
.sidebar__toggle,
.btn-accion,
.btn-pagina {
  min-height: 44px;
}

.btn-accion,
.modal-close,
.sidebar__toggle {
  min-width: 44px;
}
```

- Revisar que los botones de acción de las tablas no se solapen; el contenedor `.acciones` debe envolver.
- Mantener el foco visible en botones, enlaces y campos.
- Añadir `overflow-wrap: anywhere` a títulos y celdas largas para evitar desbordes con inglés.
- En reportes, permitir scroll horizontal en `.reportes-tabs` y pasar los filtros a una columna en móvil.

## 6. Contratos y configuración

- **API:** sin endpoints nuevos. Respuestas exitosas de alta, reseteo, cambio propio y competencias pueden incluir `X-Aviso-Correo: no-confirmado`. Los cuerpos y códigos HTTP no cambian.
- **Errores:** sin cambios; `GlobalExceptionHandler` sigue devolviendo el mismo JSON 400.
- **BD:** sin cambios de tablas, columnas, triggers ni datos.
- **Variables nuevas:** `CORREO_USUARIO`, `APLICATION_PASSWORD`, `CORREO_REMITENTE_NOMBRE`, `CORREO_TIEMPO_ESPERA_MS`.
- **Secretos:** solo en `.env` local; `.env.example` con placeholders; nunca en git, API, UI o logs.
- **i18n:** sin cambios en backend, PDF ni datos del catálogo.
- **Header:** el frontend lo lee en el mismo origen a través del proxy de Vite; no se requiere CORS.

## 7. Pruebas

### 7.1 Backend

- `service/CorreoServiceTest`:
  - Alta: asunto, destinatario, usuario y rol; sin contraseña.
  - Reseteo: asunto y destinatario; sin clave nueva.
  - Cambio propio: asunto y destinatario.
  - Competencia Programada: destinatarios activos, incluido el actor; sin inactivos.
  - Competencia Finalizada: asunto y datos.
  - Sin organizadores/admins activos: `SIN_DESTINATARIOS` y sin envío.
  - Fallo de `JavaMailSender`: `NO_CONFIRMADO` y la operación no lanza.
  - Configuración incompleta: `NO_CONFIRMADO`.
  - Timeout con `tiempo-espera-ms` bajo: `NO_CONFIRMADO`.
  - Remitente visible `Athelon` y codificación UTF-8.
  - Logs sin credenciales, sin cuerpo y sin contraseña (usar un `ListAppender` de Logback).
- `controller/UsuarioControllerTest`:
  - Alta 201 y `avisarAlta` invocado.
  - Alta con fallo: 201 y header `X-Aviso-Correo: no-confirmado`.
  - Reseteo 204 y `avisarReseteo` invocado.
  - Reseteo de cuenta inactiva: se envía.
  - Reseteo con fallo: 204 y header.
- `controller/AuthControllerTest`:
  - Cambio propio 204 y `avisarCambioClave` invocado.
  - Fallo: 204 y header.
- `controller/CompetenciaControllerTest`:
  - Crear: `avisarCompetencia` invocado.
  - Cambiar a `En curso`: no se invoca.
  - Cambiar a `Finalizada`: se invoca.
  - Fallo: estado conservado y header.
- `repository/UsuarioRepositoryTest`:
  - `findAllByRolInAndActivoTrue` devuelve solo organizadores y administradores activos.
- `service/UsuarioServiceTest`:
  - Ajustar las pruebas de `resetearClave` y `cambiarClavePropia` al nuevo retorno DTO.

### 7.2 Frontend

- `i18n/i18n.test.jsx`:
  - Navegador en inglés → inglés.
  - Navegador en español/no inglés → español.
  - Preferencia guardada válida e inválida.
  - Almacenamiento bloqueado: español sin excepción.
  - `t` conocido, desconocido e interpolado.
  - `document.documentElement.lang` actualizado.
  - Cambio de idioma sin recarga.
- `i18n/SelectorIdioma.test.jsx`:
  - Nombre accesible y operable por teclado.
  - Cambio de valor llama a `cambiarIdioma`.
- `api/http.test.js`:
  - `X-Aviso-Correo` dispara `athelon:aviso-correo`.
  - Mensaje de backend conocido se traduce.
  - Mensaje desconocido cae en español.
  - Sin header no hay evento.
- `components/AvisoCorreo.test.jsx`:
  - Evento → SweetAlert con título/texto traducidos.
- `components/Sidebar.test.jsx`:
  - Etiquetas traducidas; selector presente.
  - En móvil, abrir/cerrar y cierre al navegar.
- `pages/Login.test.jsx`:
  - Selector y textos en ES/EN.
  - Cambio de idioma conserva usuario y contraseña escritos.
- `App.test.jsx`:
  - Barra móvil visible solo en móvil.
  - Navegación cierra la gaveta.
- Pruebas existentes:
  - El contexto por defecto en español mantiene los textos actuales; solo se ajustan las que montan el proveedor o verifican el header.
  - Los tests de validadores no cambian.

### 7.3 Verificación final

- Backend: `.\mvnw.cmd test`
- Frontend: `npm run lint`, `npm run test:run`, `npm run build`
- No debe haber errores nuevos en consola.

## 8. Matriz de trazabilidad

| RF | Módulo / archivo | Prueba |
|---|---|---|
| RF-01, RF-02, RF-03 | `pom.xml`, `application.properties`, `.env.example`, `CorreoService` | `CorreoServiceTest` (config incompleta, logs sin secretos) |
| RF-04, RF-05, RF-06 | `UsuarioController.crear`, `CorreoService.avisarAlta`, `PlantillasCorreo`, `ModalUsuario` | `UsuarioControllerTest`, `CorreoServiceTest` |
| RF-07, RF-08 | `UsuarioService.resetearClave`, `UsuarioController.resetearClave`, `CorreoService.avisarReseteo`, `ModalResetClave` | `UsuarioControllerTest`, `UsuarioServiceTest`, `CorreoServiceTest` |
| RF-09, RF-10 | `UsuarioService.cambiarClavePropia`, `AuthController.cambiarClave`, `CorreoService.avisarCambioClave`, `CambiarClave` | `AuthControllerTest`, `UsuarioServiceTest`, `CorreoServiceTest` |
| RF-11, RF-12, RF-13 | `CompetenciaController.crear/cambiarEstado`, `CorreoService.avisarCompetencia`, `UsuarioRepository` | `CompetenciaControllerTest`, `UsuarioRepositoryTest`, `CorreoServiceTest` |
| RF-14, RF-15, RF-16 | `CompetenciaController`, `CorreoAvisoHttp`, `ValidadorCompetencia` | `CompetenciaControllerTest` (En curso sin aviso, header, sin duplicados) |
| RF-17, RF-18 | `PlantillasCorreo`, `CorreoService`, `CORREO_REMITENTE_NOMBRE` | `CorreoServiceTest` (contenido, remitente, UTF-8) |
| RF-19 | `CorreoService` (executor y plazo), `app.correo.tiempo-espera-ms` | `CorreoServiceTest` (timeout) |
| RF-20, RF-21, RF-22, RF-23 | `I18nContext`, `idiomaActual`, `traducir`, `SelectorIdioma` | `i18n.test.jsx`, `SelectorIdioma.test.jsx` |
| RF-24 | `idiomaActual` (`localStorage` con try/catch) | `i18n.test.jsx` (persistencia y bloqueo) |
| RF-25, RF-26, RF-27 | `Login`, `Sidebar`, `BarraMovil`, `SelectorIdioma`, `en.js`, `http.js` | `Login.test.jsx`, `Sidebar.test.jsx`, `http.test.js` |
| RF-28, RF-29 | `en.js`, `traducir`, PDF sin cambios | `i18n.test.jsx`, tests de PDF existentes |
| RF-30, RF-31, RF-32 | `I18nProvider`, `SelectorIdioma`, `App`, modales | `i18n.test.jsx`, `SelectorIdioma.test.jsx`, `Login.test.jsx` |
| RF-33, RF-34, RF-35 | `App`, `BarraMovil`, `Sidebar`, `useEsMovil`, CSS | `App.test.jsx`, `Sidebar.test.jsx`, verificación manual |
| RF-36, RF-37, RF-38 | `.tabla-scroll`, `ListadoAtletas.css`, `Reportes.css` | Verificación manual + revisión de wrappers |
| RF-39, RF-40, RF-41 | `ModalAtleta.css`, `index.css`, tablas | Verificación manual + revisión CSS |
| RF-42, RF-43, RF-44 | CSS responsive, gaveta, barra móvil, formularios | Verificación manual + `App.test.jsx`/`Sidebar.test.jsx` |
| RF-45, RF-46 | Suite JUnit y Vitest/RTL | `.\mvnw.cmd test`, `npm run test:run` |
| RF-47, RF-48, RF-49 | Lint, build, git, revisión de esquema | `npm run lint`, `npm run build`, `git diff` |

## 9. Riesgos y notas

- **Gmail:** la cuenta debe tener verificación en dos pasos y contraseña de aplicación. La cuota diaria puede agotarse; se informa “no confirmado”, sin reintentos.
- **Timeout:** el envío en segundo plano puede completarse después de responder. El mensaje “no confirmado” sigue siendo correcto; no se reintenta.
- **Transacciones:** la notificación ocurre en el controlador, después del commit del servicio. No mover el envío dentro de la transacción.
- **Header:** si en el futuro el frontend y el backend quedan en orígenes distintos, habrá que exponer `X-Aviso-Correo` por CORS. Hoy el proxy de Vite lo permite.
- **i18n con texto español como clave:** un cambio de texto en la UI puede dejar una traducción huérfana; el faltante cae en español. No se traducen PDF ni datos del catálogo.
- **Validadores:** se mantienen en español para no romper sus pruebas; la traducción se aplica al mostrar el mensaje.
- **Tablas sticky:** requieren un contenedor con scroll y fondos opacos en la primera columna; revisar en todos los listados y reportes.
- **Zoom 200 %:** se prueba con ancho efectivo ≥320 px; no se exige reflujo por debajo de ese ancho.
- **Sin dependencias nuevas de frontend:** no se modifica `package.json`; en backend solo se añade `spring-boot-starter-mail`.
- **`.env`:** no se versiona; el valor real de `CORREO_USUARIO` se agrega localmente. El typo `APLICATION_PASSWORD` se conserva.
- **Constitución:** no se cambia el idioma del backend, los commits ni los PDF.

## 10. Orden de implementación

1. Añadir `spring-boot-starter-mail`, configuración SMTP y variables de `.env.example`.
2. Crear `ResultadoCorreo`, `PlantillasCorreo` y `CorreoService` con sus pruebas.
3. Añadir la consulta de destinatarios y ajustar los retornos de `UsuarioService`.
4. Integrar los disparadores y el header en los tres controladores; actualizar pruebas.
5. Crear el núcleo i18n, el selector y el proveedor; integrar login y sidebar.
6. Traducir páginas, modales, mensajes de validación y mensajes del backend.
7. Implementar el aviso global de correo y la lectura del header.
8. Implementar barra móvil, gaveta, overlay y cierre al navegar.
9. Aplicar estilos responsive a tablas, modales, formularios, reportes y controles.
10. Actualizar pruebas, ejecutar lint/test/build y hacer la verificación manual.

## 11. Verificación manual

1. Configurar `.env` con la cuenta Gmail y la contraseña de aplicación; reiniciar el backend.
2. Crear una cuenta y confirmar el correo de bienvenida.
3. Restablecer la contraseña de una cuenta activa y de una inactiva; confirmar ambos correos.
4. Cambiar la contraseña propia; confirmar el correo.
5. Crear una competencia (Programada) y confirmar el aviso a organizadores y administradores activos, incluido el actor.
6. Pasar una competencia a “En curso”: no debe llegar correo. Pasarla a “Finalizada”: debe llegar.
7. Desactivar todos los organizadores y administradores y crear una competencia: no debe haber error ni correo.
8. Provocar un fallo de correo (credenciales inválidas o sin red): la operación debe completarse y aparecer “envío no confirmado” en el frontend.
9. Revisar logs: sin contraseña, sin credenciales y sin cuerpo del correo.
10. Abrir el login en inglés y español; cambiar idioma y comprobar que no se recarga ni se pierden los campos.
11. Navegar entre páginas y confirmar que el idioma se conserva; recargar y comprobar la persistencia.
12. Renderizar un formulario con errores y cambiar idioma: los valores y errores deben conservarse.
13. Probar en 320, 375, 768, 1024 y 1920 px; menú gaveta, cierre al navegar, overlay y barra móvil.
14. Abrir tablas anchas y verificar scroll interno, encabezado fijo y primera columna fija.
15. Abrir modales en móvil y con teclado virtual; confirmar que el campo activo y el botón de envío son alcanzables.
16. Probar zoom al 200 % en un ancho efectivo ≥320 px y ambas orientaciones.
17. Verificar controles de al menos 44×44 px y foco visible.
18. Ejecutar `.\mvnw.cmd test`, `npm run lint`, `npm run test:run` y `npm run build`.
