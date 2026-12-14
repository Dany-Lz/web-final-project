# Tareas — 11 Seguridad, autenticación y roles

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Contrato y configuración

- [x] **T01 — Spec, plan y tareas**
  RF: todos
  Hecho cuando: existen `spec.md`, `plan.md` y `tasks.md` con alcance, RF en EARS, plan técnico y tareas verificables.

- [x] **T02 — Dependencias de seguridad y JWT**
  RF: RF-02, RF-08, RF-40, RF-41
  Hecho cuando: `pom.xml` incluye `spring-boot-starter-security` y `jjwt` (api, impl, jackson) y `.\mvnw.cmd -q compile` finaliza sin errores.

- [x] **T03 — Enum de roles, entidad y repositorio**
  RF: RF-12, RF-19, RF-21–RF-32, RF-36
  Hecho cuando: `Rol`, `Usuario` y `UsuarioRepository` mapean la tabla `usuario`, el proyecto compila y la tabla se crea sin alterar las tablas existentes.

- [x] **T04 — Configuración externa y secretos**
  RF: RF-38
  Hecho cuando: `application.properties` importa `.env` y usa `${DB_URL}`, `${DB_USUARIO}`, `${DB_CLAVE}` y `${JWT_SECRETO}`; existe `.env.example` con marcadores; `.env` está en `.gitignore`; el `.env` local se crea con las credenciales acordadas y no se versiona.

- [x] **T05 — DTOs de autenticación y cuentas**
  RF: RF-02, RF-19–RF-35
  Hecho cuando: existen DTOs de login, creación, edición de rol/estado, reset y cambio de clave; ninguno expone `claveHash`.

## Fase 1 — Servicios y seguridad

- [x] **T06 — `UsuarioService`: creación y unicidad**
  RF: RF-19–RF-24
  Hecho cuando: crea cuentas activas, hashea con BCrypt, valida usuario/correo/clave, normaliza unicidad sin distinguir mayúsculas y reporta duplicados y formatos inválidos.

- [x] **T07 — `UsuarioService`: rol, estado, reset y protecciones**
  RF: RF-25–RF-35
  Hecho cuando: cambia rol, activa/desactiva, resetea clave y cambia la propia clave; impide desactivar la propia cuenta y dejar el sistema sin administrador activo; todo en transacción.

- [x] **T08 — `JwtService`: firma, expiración y renovación**
  RF: RF-02, RF-08–RF-10
  Hecho cuando: emite tokens HS256 con expiración de 30 minutos, valida firma/expiración y puede renovar un token vigente; un secreto corto falla de forma controlada.

- [x] **T09 — `UsuarioDetailsService` y filtro JWT**
  RF: RF-01–RF-11, RF-26
  Hecho cuando: el filtro lee `Authorization: Bearer`, carga la cuenta, rechaza cuentas inactivas, autentica y agrega `X-Token-Renovado` en peticiones válidas.

- [x] **T10 — `SecurityConfig`**
  RF: RF-12–RF-18, RF-40, RF-41
  Hecho cuando: login público; `/api/usuarios/**` solo admin; `GET /api/**` autenticado; escrituras de datos para organizador/admin; sesión stateless; BCrypt configurado; CORS de desarrollo permitido.

## Fase 2 — Controladores y administrador inicial

- [x] **T11 — `AuthController`**
  RF: RF-02–RF-09, RF-33–RF-35
  Hecho cuando: login devuelve token y datos de la cuenta, credenciales inválidas devuelven el mensaje genérico, logout responde `204` y el cambio de clave exige la actual y aplica el mínimo de 8.

- [x] **T12 — `UsuarioController`**
  RF: RF-19–RF-32
  Hecho cuando: expone listar, crear, cambiar rol, cambiar estado y resetear clave; responde `400`/`404`/`409` con `{mensaje}` y nunca devuelve `claveHash`.

- [x] **T13 — `DataInitializer` del administrador inicial**
  RF: RF-36–RF-39
  Hecho cuando: crea el admin solo si existen las tres variables y no hay administrador; no duplica; advierte si no hay administrador ni credenciales; no actualiza claves existentes.

- [x] **T14 — errores 401/403 y excepciones de cuenta**
  RF: RF-40–RF-43
  Hecho cuando: `GlobalExceptionHandler` responde 401/403/400/404 con `{mensaje}` en español, sin SQL ni stacktrace; las excepciones de cuentas están mapeadas.

## Fase 3 — Frontend: sesión y navegación

- [x] **T15 — `AuthContext` y `http.js`**
  RF: RF-01–RF-09, RF-40, RF-41
  Hecho cuando: la sesión se guarda/restaura en `localStorage`, `fetchAutenticado` agrega el token, actualiza con `X-Token-Renovado`, limpia y redirige en 401 y redirige en 403.

- [x] **T16 — `authApi` y `Login`**
  RF: RF-02–RF-04, RF-33–RF-35
  Hecho cuando: el login funciona, muestra el error genérico, valida campos vacíos y redirige a la vista inicial al autenticarse.

- [x] **T17 — `RutaProtegida`, rutas y acceso denegado**
  RF: RF-01, RF-06, RF-11, RF-18, RF-41
  Hecho cuando: `App.jsx` envuelve las rutas en `AuthProvider` y `RutaProtegida`, `/login` es pública, `/acceso-denegado` existe y un rol insuficiente es redirigido o ve la página 403.

- [x] **T18 — inactividad, sidebar y logout**
  RF: RF-05, RF-08–RF-10, RF-18
  Hecho cuando: `useInactividad` cierra la sesión tras 30 minutos y reinicia con actividad; el sidebar muestra usuario/rol, cierra sesión y enlaza “Cambiar contraseña”.

## Fase 4 — Frontend: roles y cuentas

- [x] **T19 — adaptar clientes API existentes**
  RF: RF-01, RF-40, RF-41
  Hecho cuando: todos los `src/api/*.js` usan `fetchAutenticado` y los mensajes de error existentes siguen funcionando.

- [x] **T19b — URL base de la API configurable**
  RF: habilitante de RF-01, RF-40, RF-41
  Hecho cuando: existe `frontend/.env.example` con `VITE_API_URL=/api`, el `frontend/.env` local queda ignorado por git, `.gitignore` cubre `frontend/.env` y `frontend/.env.local`, `src/config.js` expone `API_BASE` con fallback `/api` y todos los `src/api/*.js` lo usan; la app funciona igual sin la variable.

- [x] **T20 — ocultar acciones por rol en los listados**
  RF: RF-13–RF-18
  Hecho cuando: `CONSULTOR` no ve alta, edición ni borrado en los listados; `ORGANIZADOR` y `ADMINISTRADOR` sí; el backend sigue rechazando aunque se fuerce la petición.

- [x] **T21 — gestión de usuarios**
  RF: RF-19–RF-32
  Hecho cuando: el admin lista, crea, cambia rol, activa/desactiva y resetea claves; los errores se muestran en español; el enlace solo aparece para admin.

- [x] **T22 — cambio de contraseña propio**
  RF: RF-33–RF-35
  Hecho cuando: el usuario autenticado cambia su clave pidiendo la actual, la nueva exige mínimo 8 y los errores del servidor se muestran correctamente.

## Fase 5 — Pruebas

- [x] **T23 — pruebas backend de autenticación y roles**
  RF: RF-44
  Hecho cuando: pasan login correcto/incorrecto, cuenta inactiva, 401 sin token, 403 de consultor al escribir, 200 de organizador al escribir y 403 de organizador en cuentas.

- [x] **T24 — pruebas backend de cuentas y admin inicial**
  RF: RF-44, RF-45
  Hecho cuando: pasan creación, duplicados, correo inválido, clave corta, cambio de rol/estado, reset, protección del último admin y del propio usuario; el admin inicial se crea una sola vez y solo cuando corresponde.

- [x] **T25 — pruebas frontend**
  RF: RF-44
  Hecho cuando: pasan `AuthContext`, `Login`, `RutaProtegida`, `ListadoUsuarios`, `useInactividad` y visibilidad de acciones por rol.

## Fase 6 — Verificación

- [x] **T26 — verificación final**
  RF: RF-42, RF-43, RF-46
  Hecho cuando: `.\mvnw.cmd test`, `.\mvnw.cmd package`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la demo con los tres roles funciona; la app funciona con y sin `VITE_API_URL`; no se modificaron las tablas existentes; no se copió lógica de `/legacy`; toda la interfaz está en español.
