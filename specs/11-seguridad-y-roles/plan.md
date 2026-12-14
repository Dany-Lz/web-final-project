# Plan de Implementación — 11 Seguridad, autenticación y roles

## 1. Resumen y principios

- Se implementa autenticación y autorización en **backend (autoridad de validación)** y **frontend (login, rutas protegidas y acciones según rol)**, reutilizando los patrones existentes de servicios, DTOs y manejo de errores.
- Se respeta la Constitución: validación en servidor, errores `{mensaje}` en español sin SQL ni stacktraces, tests obligatorios, lint/tests/build en verde y sin copiar `/legacy`.
- Se usa **Spring Security + JWT** con expiración deslizante de 30 minutos para cumplir la inactividad, **BCrypt** para contraseñas y una tabla nueva `usuario` creada por Hibernate. No se modifican las tablas existentes.
- Los roles son un enum `CONSULTOR`, `ORGANIZADOR`, `ADMINISTRADOR`; las reglas de acceso se declaran en `SecurityConfig` y se refuerzan en el servicio para las protecciones del último administrador.
- Los secretos (BD, firma JWT y administrador inicial) se leen de configuración externa. El `.env` local queda ignorado por git y se usa un `.env.example` con marcadores.
- El administrador inicial se crea una sola vez al arrancar, solo si existen las variables externas y no hay administrador.
- Toda la UI y los mensajes quedan en español.

## 2. Decisiones técnicas

- **Autenticación:** `POST /api/auth/login` con usuario y contraseña; respuesta con token y datos de la cuenta. Sin sesiones de servidor ni cookies.
- **Token:** JWT firmado con HS256, expiración de 30 minutos. En cada petición autenticada el backend emite un token renovado en la cabecera `X-Token-Renovado`; el frontend lo guarda. Si no hay peticiones durante 30 minutos, el token expira.
- **Inactividad en UI:** temporizador de 30 minutos en el frontend que reinicia con interacción del usuario y cierra sesión al vencer, complementando la expiración del token.
- **Contraseñas:** BCrypt con factor por defecto. Nunca se serializan ni se registran.
- **Tabla nueva `usuario`:** creada por `ddl-auto=update`. Las tablas existentes no se alteran.
- **Configuración externa:** `.env` en la raíz del proyecto, ignorado por git, importado con `spring.config.import=optional:file:.env[.properties]`. También se admiten variables del IDE o del sistema.
- **Autorización:** reglas por método HTTP y por ruta; `GET /api/**` para los tres roles, escrituras de datos para `ORGANIZADOR`/`ADMINISTRADOR`, y `/api/usuarios/**` solo `ADMINISTRADOR`.
- **Manejo de errores:** 401 para no autenticado, 403 para acceso denegado, 400 para validación y 404 para cuenta inexistente, con `{mensaje}` en español.
- **Pruebas:** MockMvc con el filtro de seguridad y tests unitarios de servicios; Vitest + RTL para login, rutas, roles e inactividad.

## 3. Módulos afectados y responsabilidades

### 3.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Rol | `model/Rol.java` (nuevo) | Enum `CONSULTOR`, `ORGANIZADOR`, `ADMINISTRADOR` | RF-12 |
| Entidad usuario | `model/Usuario.java` (nuevo) | Cuenta: id, usuario, correo, claveHash, rol, activo, fechaCreacion | RF-21–RF-33 |
| Repositorio | `repository/UsuarioRepository.java` (nuevo) | Buscar por usuario/correo, existencia y conteo de administradores activos | RF-19–RF-32, RF-36 |
| DTOs de autenticación | `dto/LoginRequestDTO.java`, `dto/LoginResponseDTO.java` (nuevos) | Credenciales y respuesta de login | RF-02 |
| DTOs de cuenta | `dto/UsuarioRequestDTO.java`, `dto/UsuarioResponseDTO.java` (nuevos) | Crear/editar rol/estado/resetear | RF-21–RF-32 |
| DTOs de clave | `dto/CambioClaveRequestDTO.java`, `dto/ResetClaveRequestDTO.java` (nuevos) | Cambio propio y reseteo del admin | RF-32–RF-35 |
| Servicio de cuentas | `service/UsuarioService.java` (nuevo) | Crear, listar, cambiar rol, activar/desactivar, resetear, cambiar clave, proteger último admin | RF-19–RF-35 |
| Servicio JWT | `security/JwtService.java` (nuevo) | Generar, validar y renovar tokens | RF-02, RF-08–RF-10 |
| Detalles de usuario | `security/UsuarioDetailsService.java` (nuevo) | Adaptar `Usuario` a `UserDetails` | RF-02, RF-26 |
| Filtro JWT | `security/JwtAuthenticationFilter.java` (nuevo) | Leer `Authorization: Bearer`, autenticar y renovar token | RF-01–RF-11 |
| Configuración de seguridad | `security/SecurityConfig.java` (nuevo) | Reglas de acceso, BCrypt, stateless, CORS | RF-12–RF-18, RF-40–RF-41 |
| Autenticación | `controller/AuthController.java` (nuevo) | Login, logout y cambio de clave | RF-02–RF-09, RF-33–RF-35 |
| Cuentas | `controller/UsuarioController.java` (nuevo) | Endpoints de gestión de cuentas | RF-19–RF-32 |
| Administrador inicial | `config/DataInitializer.java` (nuevo) | Crear el admin inicial desde variables externas | RF-36–RF-39 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | 401/403 y excepciones de cuentas en español | RF-40–RF-43 |
| Excepción de dominio | `exceptions/ValidacionUsuarioException.java`, `exceptions/ConflictoUsuarioException.java` (nuevos) | Errores de validación y conflicto de cuentas | RF-22–RF-35 |
| Configuración | `src/main/resources/application.properties` (modificar) | Importar `.env`, usar variables para BD y JWT | RF-38 |

### 3.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Sesión | `src/auth/AuthContext.jsx` (nuevo) | Token, usuario, correo, rol, login/logout | RF-01–RF-09 |
| Inactividad | `src/auth/useInactividad.js` (nuevo) | Temporizador de 30 minutos con eventos de usuario | RF-08–RF-10 |
| Cliente HTTP | `src/api/http.js` (nuevo) | `fetchAutenticado` con `Authorization`, renovación, 401/403 | RF-01, RF-40–RF-41 |
| API de auth | `src/api/authApi.js` (nuevo) | Login, logout, cambio de clave | RF-02, RF-33–RF-35 |
| API de cuentas | `src/api/usuarioApi.js` (nuevo) | Listar, crear, rol, estado y reset | RF-19–RF-32 |
| Login | `src/pages/Login.jsx` (nuevo) | Formulario y mensaje genérico | RF-02–RF-04 |
| Ruta protegida | `src/components/RutaProtegida.jsx` (nuevo) | Redirigir sin sesión y validar rol | RF-01, RF-06, RF-11, RF-18 |
| Acceso denegado | `src/pages/AccesoDenegado.jsx` (nuevo) | Página 403 | RF-41 |
| Usuarios | `src/pages/ListadoUsuarios.jsx` + `src/components/ModalUsuario.jsx` (nuevos) | Gestión de cuentas solo admin | RF-19–RF-32 |
| Cambio de clave | `src/pages/CambiarClave.jsx` o modal (nuevo) | Cambio propio | RF-33–RF-35 |
| Utilidades de rol | `src/utils/roles.js` (nuevo) | `puedeGestionar`, `esAdmin` | RF-13–RF-18 |
| Rutas | `src/App.jsx` (modificar) | `AuthProvider`, `/login`, `/usuarios`, `/acceso-denegado` | RF-01, RF-06, RF-18 |
| Menú | `src/components/Sidebar.jsx` (modificar) | Usuario, rol, logout, enlace Usuarios si admin | RF-05, RF-18 |
| Configuración de API | `src/config.js` (nuevo) | `API_BASE` desde `VITE_API_URL` con valor por defecto `/api` | Habilitante de RF-01, RF-40–RF-41 |
| Entorno frontend | `frontend/.env`, `frontend/.env.example` (nuevos) | `VITE_API_URL`; `.env` local ignorado por git | Configuración |
| Clientes existentes | `src/api/*.js` (modificar) | Usar `fetchAutenticado` y `API_BASE` | RF-01, RF-40–RF-41 |
| Listados existentes | `src/pages/Listado*.jsx` (modificar) | Ocultar alta/edición/borrado a `CONSULTOR` | RF-16, RF-18 |

## 4. Modelo de datos y contratos

### 4.1 Tabla nueva `usuario` (sin tocar las existentes)

| Columna | Tipo | Restricciones |
|---|---|---|
| `id` | `bigint` | PK, autoincremental |
| `usuario` | `varchar(50)` | `NOT NULL`, único (comparación sin mayúsculas) |
| `correo` | `varchar(254)` | `NOT NULL`, único (comparación sin mayúsculas) |
| `clave_hash` | `varchar(255)` | `NOT NULL` |
| `rol` | `varchar(20)` | `NOT NULL`, valores `CONSULTOR`, `ORGANIZADOR`, `ADMINISTRADOR` |
| `activo` | `boolean` | `NOT NULL`, por defecto `true` |
| `fecha_creacion` | `timestamp` | `NOT NULL` |

- La tabla se crea con `ddl-auto=update`; las tablas `atleta`, `competencia`, `inscripcion`, `marca`, `entrenador`, `sede`, `ciudad`, `pais` y `tipo_prueba` no se modifican.
- `usuario` no es palabra reservada en PostgreSQL; se mantiene el nombre para claridad.

### 4.2 Entidades y DTOs

- `Rol`: enum con `CONSULTOR`, `ORGANIZADOR`, `ADMINISTRADOR`.
- `Usuario`: `@Entity @Table(name="usuario")`; `@Id @GeneratedValue(strategy=IDENTITY) Long id`; `usuario` (`varchar(50)`, único), `correo` (`varchar(254)`, único), `claveHash` (`clave_hash`, `varchar(255)`), `rol` (`@Enumerated(EnumType.STRING)`), `activo`, `fechaCreacion`; `@PrePersist` inicializa `activo=true` y `fechaCreacion=now()` si faltan.
- `LoginRequestDTO`: `{ usuario, clave }` con `@NotBlank`.
- `LoginResponseDTO`: `{ token, usuario, correo, rol }`.
- `UsuarioRequestDTO`: `{ usuario, correo, clave, rol }`; en creación `clave` obligatoria.
- `UsuarioResponseDTO`: `{ id, usuario, correo, rol, activo }`.
- `CambioClaveRequestDTO`: `{ claveActual, claveNueva }`.
- `ResetClaveRequestDTO`: `{ claveNueva }`.
- `RolRequestDTO`: `{ rol }`.
- `EstadoRequestDTO`: `{ activo }`.
- Fechas y datos sensibles: nunca se devuelve `claveHash`.

### 4.3 Contrato de API

| Método | Ruta | Acceso | Respuesta | RF |
|---|---|---|---|---|
| POST | `/api/auth/login` | Público | `200` `LoginResponseDTO`; `401` `{mensaje}` | RF-02–RF-04 |
| POST | `/api/auth/logout` | Autenticado | `204` (el cliente descarta el token) | RF-05 |
| POST | `/api/auth/cambiar-clave` | Autenticado | `204`; `400` `{mensaje}` | RF-33–RF-35 |
| GET | `/api/usuarios` | ADMINISTRADOR | `200` `UsuarioResponseDTO[]` | RF-31 |
| POST | `/api/usuarios` | ADMINISTRADOR | `201` `UsuarioResponseDTO`; `400`/`409` | RF-19–RF-24 |
| PUT | `/api/usuarios/{id}/rol` | ADMINISTRADOR | `200` `UsuarioResponseDTO`; `400`/`404` | RF-25, RF-29 |
| PUT | `/api/usuarios/{id}/estado` | ADMINISTRADOR | `200` `UsuarioResponseDTO`; `400`/`404` | RF-26–RF-29 |
| POST | `/api/usuarios/{id}/reset-clave` | ADMINISTRADOR | `204`; `400`/`404` | RF-32, RF-35 |

- Todos los errores usan `{ "mensaje": "..." }` en español.
- `401` para falta o invalidez de token; `403` para rol insuficiente.
- El login devuelve el rol para que la UI ajuste las acciones, pero el backend siempre revalida.

### 4.4 Reglas de seguridad

Orden de coincidencia en `SecurityConfig`:

1. `POST /api/auth/login` → `permitAll`.
2. `/api/auth/**` → `authenticated`.
3. `/api/usuarios/**` → `hasRole("ADMINISTRADOR")`.
4. `GET /api/**` → `authenticated` (incluye reportes para los tres roles).
5. `POST/PUT/PATCH/DELETE /api/**` → `hasAnyRole("ORGANIZADOR","ADMINISTRADOR")`.
6. Cualquier otra ruta → `denyAll` o `authenticated` según el resto de la app.

- `sessionManagement` stateless; CSRF deshabilitado por no usar cookies.
- `JwtAuthenticationFilter` antes de `UsernamePasswordAuthenticationFilter`.
- `PasswordEncoder` BCrypt.
- `AuthenticationManager` con `UsuarioDetailsService`.
- CORS para `http://localhost:5173` en desarrollo; el proxy de Vite hace que la mayoría de llamadas sean del mismo origen.

### 4.5 Configuración externa y secretos

- `.env` en la raíz del proyecto, **ignorado por git**, con:
  - `DB_URL`, `DB_USUARIO`, `DB_CLAVE`
  - `JWT_SECRETO` (al menos 32 caracteres)
  - `ADMIN_INICIAL_USUARIO`, `ADMIN_INICIAL_CLAVE`, `ADMIN_INICIAL_CORREO`
- `src/main/resources/application.properties`:
  - `spring.config.import=optional:file:.env[.properties]`
  - `spring.datasource.url=${DB_URL}`, `username=${DB_USUARIO}`, `password=${DB_CLAVE}`
  - `spring.jpa.hibernate.ddl-auto=update`
  - `app.jwt.secreto=${JWT_SECRETO}`
  - `app.jwt.duracion-minutos=30`
- `.env.example` con marcadores, versionado; `.env` real no se versiona.
- Si se prefiere, las mismas variables se configuran en la ejecución del IDE o del sistema; la app las lee igual.
- Los valores concretos del administrador inicial se configuran localmente y no se documentan en el repositorio.
- Frontend (`frontend/`):
  - `frontend/.env` local, **ignorado por git**, con `VITE_API_URL=/api`.
  - `frontend/.env.example` versionado con `VITE_API_URL=/api`, acompañado de un comentario que aclara que es configuración y no un secreto.
  - `.gitignore` cubre `frontend/.env` y `frontend/.env.local`.
  - `src/config.js` centraliza `API_BASE` desde `import.meta.env.VITE_API_URL` con valor por defecto `/api` y sin barra final; todos los `src/api/*.js` lo usan.
  - Las variables `VITE_*` se incrustan en el bundle del navegador: no ocultan nada. El valor relativo `/api` es el recomendado por defecto para no exponer el host ni depender de CORS.

### 4.6 Administrador inicial

- `DataInitializer` (`CommandLineRunner`) lee `ADMIN_INICIAL_USUARIO`, `ADMIN_INICIAL_CLAVE` y `ADMIN_INICIAL_CORREO`.
- Si los tres están presentes, la clave cumple el mínimo y no existe ningún administrador, crea una cuenta `ADMINISTRADOR` activa con BCrypt.
- Si faltan variables o ya existe un administrador, no crea nada; registra una advertencia si no hay administrador.
- No actualiza la contraseña de un administrador existente; eso se hace desde la aplicación.

## 5. Reglas de negocio derivadas

- **Usuario:** obligatorio, 3–50 caracteres, sin espacios, letras/dígitos/punto/guion/guion bajo; se normaliza a minúsculas para comparar unicidad y se conserva el valor original para mostrar.
- **Correo:** obligatorio, formato válido, máximo 254 caracteres; unicidad sin distinguir mayúsculas.
- **Clave:** obligatoria al crear y al resetear; mínimo 8, máximo 72 (límite de BCrypt); no se recorta.
- **Rol:** obligatorio y válido; al crear, por defecto `CONSULTOR` si no se envía.
- **Estado:** al crear, `activo=true`.
- **Protecciones:**
  - No se puede desactivar la propia cuenta.
  - No se puede desactivar, cambiar de rol ni dejar inactivo al único administrador activo.
  - No se elimina ninguna cuenta.
- **Cambio de clave propio:** exige la clave actual; la nueva debe tener mínimo 8; la sesión actual sigue activa.
- **Reset del admin:** no exige la clave actual del afectado; no cierra la sesión activa del afectado; la nueva clave se usa en el siguiente login.
- **Login:** usuario y clave obligatorios; cuenta activa; mensaje genérico ante cualquier fallo.
- **Atomicidad:** creación, cambio de rol, cambio de estado y reset se ejecutan en transacción.

## 6. Frontend

- **AuthContext:** guarda `token`, `usuario`, `correo` y `rol` en `localStorage`; expone `login`, `logout`, `actualizarToken` y `estaAutenticado`. Al iniciar, restaura la sesión si hay token.
- **http.js:** `fetchAutenticado` agrega `Authorization: Bearer`; lee `X-Token-Renovado` y actualiza la sesión; en `401` limpia y redirige a `/login`; en `403` redirige a `/acceso-denegado`.
- **Configuración de API:** `src/config.js` expone `API_BASE` desde `VITE_API_URL` con fallback `/api`; los clientes existentes y nuevos lo importan. `frontend/.env` es local e ignorado; `frontend/.env.example` documenta el valor por defecto.
- **RutaProtegida:** sin token redirige a `/login`; con `roles` permitidos, si el rol no está autorizado muestra `/acceso-denegado`.
- **Inactividad:** `useInactividad` escucha `mousemove`, `keydown`, `click`, `scroll` y `touchstart`; reinicia un temporizador de 30 minutos; al vencer llama a `logout` y redirige a `/login`. Se desactiva al cerrar sesión.
- **Login:** usuario y contraseña; muestra el mensaje genérico del backend; al entrar redirige siempre a `/atletas`, sin reutilizar el último módulo visitado.
- **Sidebar:** muestra usuario y rol; botón de cerrar sesión; enlace “Usuarios” solo para `ADMINISTRADOR`; acceso a “Cambiar contraseña”.
- **Listados existentes:** `CONSULTOR` no ve botones de alta, edición ni borrado; `ORGANIZADOR` y `ADMINISTRADOR` sí. El backend revalida aunque la UI oculte.
- **Usuarios:** tabla con usuario, correo, rol y estado; formulario de alta con rol; acciones de cambiar rol, activar/desactivar y resetear clave; protección visual para no ofrecer acciones inválidas (propia cuenta/último admin).
- **Reportes:** al integrarse la vista de reportes, queda protegida por sesión y disponible para los tres roles.

## 7. Pruebas

### Backend

- `AuthControllerTest` (MockMvc): login correcto, credenciales inválidas, cuenta inactiva, sin token `401`, `CONSULTOR` escribiendo `403`, `ORGANIZADOR` escribiendo permitido, `ADMINISTRADOR` en cuentas permitido.
- `UsuarioControllerTest`: crear cuenta, duplicados de usuario/correo, correo inválido, clave corta, cambiar rol, desactivar/reactivar, reset, protección del último admin y de la propia cuenta.
- `UsuarioServiceTest`: BCrypt, normalización de unicidad, reglas de protección y atomicidad.
- `JwtServiceTest`: firma, expiración y renovación.
- `DataInitializerTest`: crea una vez, no crea si existe un admin, no crea si faltan variables.
- `GlobalExceptionHandlerTest`: 401/403/400/404 con `{mensaje}` en español.
- Integración con BD para la tabla `usuario`, con limpieza/rollback; no se alteran las tablas existentes.

### Frontend

- `AuthContext.test.jsx`: login, restauración desde `localStorage`, logout.
- `Login.test.jsx`: éxito, error genérico, campos vacíos.
- `RutaProtegida.test.jsx`: sin sesión redirige, rol incorrecto muestra acceso denegado.
- `ListadoUsuarios.test.jsx`: listar, crear, cambiar rol/estado, reset, errores.
- `useInactividad.test.jsx`: cierre a los 30 minutos y reinicio con actividad (fake timers).
- Pruebas de visibilidad de acciones por rol en los listados.

## 8. Riesgos y notas

- **Spring Boot 4 / Spring Security 7:** la API de configuración cambió; compilar y ajustar el DSL (`authorizeHttpRequests`, `csrf`, `sessionManagement`) antes de avanzar.
- **Tabla nueva:** `ddl-auto=update` crea `usuario`. Si el profesor prohíbe cualquier cambio de esquema, la alternativa es mantener usuarios en configuración (menos completa y no cumple la gestión de cuentas).
- **Secreto JWT:** debe tener al menos 32 caracteres; si es corto, HS256 falla. Documentarlo en `.env.example`.
- **`.env` no es nativo de Spring:** se importa con `spring.config.import`; la ruta es relativa al directorio desde donde se ejecuta `mvnw`. Alternativa: variables en el IDE o el sistema.
- **Inactividad:** el token expira a los 30 minutos y la UI cierra sesión por temporizador. Probar ambos caminos.
- **Renovación deslizante:** actualizar el token solo cuando llegue `X-Token-Renovado`; evitar bucles y carreras entre peticiones simultáneas.
- **Privacidad:** no registrar contraseñas ni tokens en logs; no devolver `claveHash`.
- **`VITE_API_URL` no es un secreto:** Vite incrusta las variables `VITE_*` en el bundle; se usa para configuración, no para ocultar. El valor por defecto `/api` evita exponer el host y problemas de CORS.
- **Compatibilidad con el resto de módulos:** al cambiar `src/api/*.js`, verificar que los errores existentes sigan mostrándose igual.
- **Pruebas:** usar variables/propiedades de test para no depender del `.env` real ni de secretos.

## 9. Orden de implementación

1. Dependencias y configuración externa.
2. Entidad, repositorio y DTOs.
3. Servicio de cuentas y JWT.
4. Seguridad, filtro y controladores.
5. Administrador inicial y manejo de errores.
6. Frontend de sesión, rutas y roles.
7. Gestión de usuarios y cambio de clave.
8. Inactividad y página de acceso denegado.
9. Pruebas y verificación final.

Las tareas concretas, con sus RF y criterios verificables, están en `tasks.md`.
