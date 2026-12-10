# Plan de Implementación — 05 CRUD de Sedes

## 1. Resumen y principios

- Se implementa el CRUD completo de sedes en **backend (autoridad de validación)** y **frontend (página `/sedes`)**, reutilizando el patrón de Ciudades.
- Se respeta la Constitución: validación en servidor (art. 6), errores `{mensaje}` en español sin SQL ni stacktraces (art. 7), BD intocable (art. 5), tests obligatorios (art. 8), lint/tests/build en verde (arts. 9 y 10) y sin copiar `/legacy` (art. 11).
- No se modifica el esquema, los datos, los triggers ni los scripts de BD. La unicidad de nombre por ciudad y la existencia de ciudad se validan en la aplicación.
- Listado y búsqueda en servidor; pre-chequeos de ID y nombre; borrado delegado a la FK de `competencia` y traducido a mensaje específico.
- Se aplican las decisiones cerradas: `id` del body en PUT ignorado siempre; página vacía con `totalElements > 0` según disparador; mensajes exactos enumerados; desplegable simple de ciudades con todo el catálogo; tests de integración con rollback; equivalencia `ñ`/`ü`; verificación con `.\mvnw.cmd package`.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Modelo | `model/Sede.java` (nuevo) | Entidad `SEDE` con `id`, `nombre`, `idCiudad` y asociación de lectura a `Ciudad`; sin cambios de esquema | — |
| DTO de entrada | `DTO/SedeRequestDTO.java` (nuevo) | Deserializar `{id, nombre, idCiudad}`; ignorar campos desconocidos | RF-11, RF-12, RF-20 |
| DTO de salida | `DTO/SedeResponseDTO.java` (nuevo) | Contrato plano `{id, nombre, idCiudad, nombreCiudad, nombrePais}` | RF-10, RF-11, RF-12 |
| DTO de página | `DTO/PaginaSedesDTO.java` (nuevo) | `content`, `page`, `size`, `totalElements`, `totalPages` | RF-01, RF-07, RF-08 |
| DTO de unicidad | `DTO/UnicidadSedeDTO.java` (nuevo) | Respuesta `{ "existe": true|false }` | RF-22 |
| Validador | `service/ValidadorSede.java` (nuevo) | ID 3–5 A-Z, nombre 2–100 con colapso de espacios, al menos una letra y caracteres permitidos, ciudad 3–5 A-Z; orden y primer error | RF-14–RF-18, RF-23, RF-25 |
| Servicio | `service/SedeService.java` (nuevo) | Listado paginado, consulta, alta, edición, borrado, unicidad, pre-chequeos y traducción de FK | RF-01–RF-25 |
| Controlador | `controller/SedeController.java` (nuevo) | Endpoints REST; normaliza ID de ruta y delega en el servicio | RF-01–RF-13, RF-22–RF-24 |
| Repositorio | `repository/SedeRepository.java` (nuevo) | Paginado ordenado país→ciudad→sede→ID, búsqueda normalizada y unicidad por ciudad | RF-05–RF-08, RF-17, RF-22 |
| Ciudad | `repository/CiudadRepository.java` (reutilizar) | Verificar existencia de ciudad y obtener `nombreCiudad`/`nombrePais` | RF-16, RF-23 |
| Búsqueda | `service/BusquedaNormalizada.java` (reutilizar) | Patrón `LIKE` sin acentos ni mayúsculas, incluyendo `ñ`/`ü` | RF-06 |
| Excepciones | `exceptions/ValidacionSedeException.java` (nuevo) + `RecursoNoEncontradoException` y `ParametrosInvalidosException` (reutilizar) | 400 de validación/negocio y 404 de recurso inexistente | RF-04, RF-10, RF-13, RF-19–RF-23 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | Mapear `ValidacionSedeException`→400; `sede_pkey` duplicado y `competencia_id_sede_fkey` como respaldo | RF-19–RF-21, RF-25 |

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API | `api/sedeApi.js` (nuevo) | Listado, consulta, existencia, unicidad, alta, edición y borrado; propaga `{mensaje}` | RF-10–RF-13, RF-22–RF-24, RF-29, RF-35–RF-39 |
| Reglas puras | `utils/validacionesSede.js` (nuevo) | ID 3–5 A-Z, nombre 2–100, ciudad 3–5 A-Z, trim, mayúsculas, colapso y normalización | RF-34–RF-36 |
| Página | `pages/ListadoSedes.jsx` (nuevo) | Tabla ID/Nombre/Ciudad/País/Acciones, paginación real, debounce, estados, recarga y retroceso | RF-26–RF-31, RF-39, RF-40 |
| Modal | `components/ModalSede.jsx` (nuevo) | Alta/edición, ID deshabilitado en edición, desplegable simple de ciudades con carga/error/reintento, pre-chequeos, validaciones inline y errores del servidor | RF-32–RF-39 |
| Paginación | `components/Paginacion.jsx` (reutilizar) | Indicador “Mostrando X–Y de Z” y límites | RF-27, RF-28 |
| Ruta | `App.jsx` (modificar) | Registrar `/sedes` | RF-26 |
| Menú | `components/Sidebar.jsx` | Sin cambios: ya existe el enlace “Sedes” a `/sedes` | RF-26 |
| Estilos | `pages/ListadoAtletas.css` y `components/ModalAtleta.css` (reutilizar) | Tabla, toolbar, botones, overlay y errores | RF-27, RF-32, RF-39 |
| Ciudades | `api/ciudadApi.js` (modificar) | `obtenerTodasLasCiudades()`: carga el catálogo completo paginando internamente en el cliente, para el desplegable del modal | RF-33 |

## 3. Modelo de datos y contratos

### 3.1 Esquema existente (sin cambios)

- `sede`: `id_sede varchar(5)` PK, `nombre_sede varchar(100) NOT NULL`, `check_sede_nombre` (no vacío), `id_ciudad varchar(5) NOT NULL`, FK `sede_id_ciudad_fkey → ciudad(id_ciudad)`.
- `competencia`: FK `competencia_id_sede_fkey → sede(id_sede)` sin cascada; es la única dependencia de borrado.
- **No hay trigger específico** para `sede`; el borrado se apoya en la FK de `competencia`.
- Datos existentes: 6 sedes con IDs de 5 letras; `ESTHB`, `ESTSC` y `ESTCM` tienen competencias. No se migran ni corrigen.

### 3.2 Entidad y DTOs

- `Sede`: `@Id id_sede`, `nombre_sede`, `id_ciudad` y `@ManyToOne Ciudad` de solo lectura sobre `id_ciudad`; constructor `(id, nombre, Ciudad)`.
- `SedeRequestDTO`: `{ id, nombre, idCiudad }`; `@JsonIgnoreProperties(ignoreUnknown = true)`.
- `SedeResponseDTO`: `{ id, nombre, idCiudad, nombreCiudad, nombrePais }`.
- `PaginaSedesDTO`: `{ content: SedeResponseDTO[], page, size, totalElements, totalPages }`.
- `UnicidadSedeDTO`: `{ existe }`.

### 3.3 Contrato de API

| Método | Ruta | Respuesta | RF |
|---|---|---|---|
| GET | `/api/sedes?page=&size=&busqueda=` | `200` con `PaginaSedesDTO` | RF-01–RF-09 |
| GET | `/api/sedes/unicidad?nombre=&idCiudad=&idExcluir=` | `200` con `{existe}` | RF-22, RF-23 |
| GET | `/api/sedes/{id}` | `200` con `SedeResponseDTO` o `404` `{mensaje}` | RF-10, RF-24 |
| POST | `/api/sedes` | `200` con `SedeResponseDTO` | RF-11 |
| PUT | `/api/sedes/{id}` | `200` con `SedeResponseDTO`; `id` del body ignorado siempre | RF-12 |
| DELETE | `/api/sedes/{id}` | `204`, `404` o `400` con `{mensaje}` | RF-13, RF-21 |

- `page` base 0 y `size` 10 por defecto; vacíos usan el valor por defecto; no numéricos, negativos, decimales o fuera de rango responden `400` con `Los parámetros de paginación no son válidos.` (RF-02–RF-04).
- Orden determinista: país → ciudad → sede → ID, ascendente (RF-05).
- Búsqueda parcial sobre ID de sede, nombre de sede, nombre de ciudad y nombre de país, sin acentos ni mayúsculas, con `ñ`→`n` y `ü`→`u` (RF-06). No se busca por ID de ciudad ni de país.
- El ID de ruta se normaliza con trim y mayúsculas; formato inválido o inexistente responde `404` (RF-10, RF-12, RF-13).
- La ruta literal `/unicidad` tiene precedencia sobre `/{id}` por la resolución de Spring MVC; se cubre con test de controlador.
- Contrato de error `{ "mensaje": "..." }` con los textos exactos de la spec (RF-19, RF-25).

### 3.4 Orden de validación

| Caso | Orden | RF |
|---|---|---|
| Alta | body → ID obligatorio/formato → ID duplicado → nombre obligatorio/longitud/caracteres/letra → ciudad obligatoria/formato → ciudad existente → nombre duplicado en la ciudad | RF-11, RF-14–RF-18 |
| Edición | existencia de la sede (404) → body → nombre → ciudad → ciudad existente → nombre duplicado excluyendo la propia sede | RF-12, RF-14–RF-18 |
| Pre-chequeo de nombre | nombre válido → ciudad válida → ciudad existente → existencia de `idExcluir` si se envía → unicidad | RF-22, RF-23 |
| Borrado | existencia (404) → borrado → traducción de FK de competencias (400) | RF-13, RF-21 |

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | Entidad `Sede` con `idCiudad` escribible y asociación `Ciudad` de solo lectura | Exponer la entidad con asociaciones anidadas | Mantiene el contrato plano y evita escrituras inconsistentes |
| D2 | `SedeService` como capa de negocio | Controlador usando repositorios directamente | Aísla validación, unicidad, paginación y traducción de FK; facilita tests |
| D3 | `SedeRequestDTO` con `ignoreUnknown=true` | Bindear la entidad `Sede` | Permite ignorar campos desconocidos y el `id` del body en PUT |
| D4 | `ValidadorSede` dedicado con orden explícito | Bean Validation sobre el DTO | El primer mensaje, el orden y las reglas de nombre/ciudad se prueban mejor |
| D5 | Unicidad por ciudad con `translate(lower(...))` | Restricción `UNIQUE` o extensión `unaccent` | BD intocable; patrón ya usado en Atletas/Ciudades/Países |
| D6 | Borrado delegado a la FK y traducción de la excepción | Pre-chequeo con `count` o cascada | La FK es la autoridad; el pre-chequeo añade carrera y la cascada está fuera de alcance |
| D7 | Cambio de ciudad permitido aunque existan competencias | Bloquear el cambio de ciudad | RF-16 lo permite; las competencias siguen apuntando a la sede |
| D8 | Pre-chequeo de ID reutilizando `GET /api/sedes/{id}` | Endpoint nuevo de existencia | La spec define `200` = existe y `404` = libre |
| D9 | Endpoint dedicado `GET /api/sedes/unicidad` | Filtrar el listado paginado | Respuesta booleana estable y testeable |
| D10 | Página vacía: retroceso tras mutación y última página en consulta normal | Un único comportamiento para ambos casos | RF-30 y RF-31 lo distinguen por disparador; se evita perder contexto tras mutar |
| D11 | Mensajes exactos centralizados en validador/servicio y handler | Mensajes genéricos por código HTTP | RF-25 exige textos verificables |
| D12 | Desplegable simple de ciudades que carga el catálogo completo | Selector con búsqueda y paginación propias | Coherencia con los selectores de País/Ciudad y simplicidad visual; el catálogo actual es manejable |
| D13 | Tests de integración con BD real en transacciones con rollback | BD de test separada o mocks | Constitución #5 y RF-42; no dejan cambios persistentes |
| D14 | `idExcluir` vacío equivale a ausente; malformado o inexistente responde `404` | Tratar vacío como error | Coherencia con Ciudades y con RF-23 |
| D15 | `page`/`size` decimales responden `400` | Aceptar truncamiento | RF-03 exige enteros y el parseo controlado ya existe |
| D16 | Verificación con `.\mvnw.cmd package` además de tests/lint/build | Considerar `mvnw test` como build | Constitución #10 exige build de backend y frontend |
| D17 | `POST`/`PUT` responden `200` con el objeto | `201 Created` | Consistencia con Atletas/Países/Ciudades |
| D18 | Reutilizar `Paginacion`, CSS, `textUtils` y el patrón de `<select>` de País/Ciudad | Duplicar componentes/estilos o mantener un selector propio con búsqueda | Coherencia visual y menor mantenimiento |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...`; frontend con `.test.js`/`.test.jsx` junto al módulo.

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorSedeTest` | Unitario puro | ID nulo/vacío/2/3/5/6/minúsculas/no letras/trim/mayúsculas; nombre nulo/vacío/1/2/100/101, sin letra, caracteres inválidos, acentos/`ñ`/`ü`, colapso; ciudad nula/2/3/5/6/minúsculas; primer mensaje | RF-14–RF-18, RF-23, RF-25 |
| `SedeServiceTest` | Unitario con repositorios mockeados | Paginación por defecto/inválida; orden delegado; consulta normalizada/404; alta válida, ID duplicado, nombre duplicado por ciudad, mismo nombre en otra ciudad, ciudad inexistente; edición con cambio de ciudad, exclusión e `id` del body ignorado; borrado exitoso/404/FK traducida; unicidad válida/duplicada/excluida/`idExcluir` inexistente | RF-01–RF-25 |
| `SedeControllerTest` | `@WebMvcTest` + servicio mockeado | `GET` lista/uno; `POST`/`PUT` válidos; `400` por validación/duplicado/body malformado/tipos/campos desconocidos; `404`; `DELETE` 204/404/400; ID de ruta normalizado; precedencia de `/unicidad` | RF-01–RF-25 |
| `SedeRepositoryTest` | `@DataJpaTest` con BD real y rollback | Orden país→ciudad→sede→ID; búsqueda por ID/nombre/ciudad/país con acentos/`ñ`/`ü`; unicidad por ciudad; exclusión del propio ID | RF-05–RF-08, RF-17, RF-22 |
| `SedeServiceIntegrationTest` | `@DataJpaTest` + BD real, transacción revertida | Alta/edición/consulta reales; unicidad por ciudad; borrado de sede temporal sin competencias; borrado de `ESTHB` bloqueado por competencia; cambio de ciudad de una sede con competencia; ID inexistente | RF-10–RF-13, RF-16, RF-17, RF-21 |
| `GlobalExceptionHandlerTest` | Unitario del handler | `ValidacionSedeException`→400, `RecursoNoEncontradoException`→404, duplicado `sede_pkey`, FK `competencia_id_sede_fkey`, JSON malformado | RF-19–RF-21, RF-25 |

Notas:
- Los tests de integración usan PostgreSQL real con `@Transactional` y rollback; no ejecutan creación/restauración ni dejan datos persistentes.
- El caso de borrado bloqueado y el cambio de ciudad con competencia usan `REQUIRES_NEW`/transacción revertida como en `CiudadServiceIntegrationTest`; la sede y la competencia quedan intactas al finalizar.
- Se generan IDs temporales de 5 letras para evitar colisiones con datos existentes.

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `sedeApi.test.js` | `api/sedeApi.test.js` | Query params del listado; `obtenerSede` 200/404; existencia 200/404/red; unicidad con y sin `idExcluir`; POST/PUT; `DELETE 204`; propagación de `{mensaje}` | RF-10–RF-13, RF-22–RF-24, RF-29, RF-35–RF-39 |
| `validacionesSede.test.js` | `utils/validacionesSede.test.js` | ID 2/3/5/6, minúsculas, no letras, trim→mayúsculas; nombre 1/2/100/101, sin letra, acentos/`ñ`/`ü`, guion/apóstrofo/punto, colapso; ciudad 2/3/5/6; formulario y primer error | RF-34–RF-36 |
| `ciudadApi.test.js` | `api/ciudadApi.test.js` (modificar) | `obtenerTodasLasCiudades`: primera página y concatenación cuando hay varias | RF-33 |
| `ModalSede.test.jsx` | `components/ModalSede.test.jsx` | Desplegable simple con todas las ciudades y `Ciudad (País)`; carga/error/reintento/vacío; precarga e ID deshabilitado en edición; alta sin ciudad preseleccionada; validaciones inline; pre-chequeo de ID y nombre; pendiente; respuestas obsoletas; fallo de red no bloquea; duplicados `400` inline; cancelar/éxito/error; guardado deshabilitado | RF-32–RF-39 |
| `ListadoSedes.test.jsx` | `pages/ListadoSedes.test.jsx` | Render y tabla; indicador de rango; navegación y límites; debounce, reinicio, conservación y respuestas obsoletas; recarga y retroceso tras mutación; consulta normal vacía → última página; estados carga/vacío/error; confirmación de borrado; bloqueo por competencias/404/error genérico; ruta y enlace | RF-26–RF-31, RF-39, RF-40 |
| `App.test.jsx` | Existente (modificar) | Ruta `/sedes` registrada | RF-26 |

Notas:
- `sedeApi` se mockea en `ModalSede` y `ListadoSedes`; `obtenerTodasLasCiudades` se mockea en `ModalSede`.
- Se reutilizan `Paginacion`, `normalizarTexto` y los CSS de Atletas/Ciudades.
- El desplegable carga el catálogo completo una vez al abrir el modal; no tiene búsqueda ni paginación propias.

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint`, `npm run build` y `.\mvnw.cmd package` en verde (RF-44).
- Prueba manual: alta con ID inválido/duplicado, nombre inválido/duplicado con acentos y `ñ`/`ü`, cambio de ciudad en edición, pre-chequeos, borrado de `ESTHB` (bloqueado por competencia), borrado de sede temporal, búsqueda y estados de UI.

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01–RF-04 | `SedeController` + `SedeService` + `PaginaSedesDTO` | `SedeControllerTest`, `SedeServiceTest` |
| RF-05–RF-08 | `SedeRepository` + `SedeService` | `SedeRepositoryTest`, `SedeServiceTest` |
| RF-09 | `GlobalExceptionHandler` + DTOs | `SedeControllerTest` |
| RF-10–RF-13 | `SedeController` + `SedeService` | `SedeControllerTest`, `SedeServiceIntegrationTest` |
| RF-14–RF-18 | `ValidadorSede` + `SedeService` | `ValidadorSedeTest`, `SedeServiceTest` |
| RF-19–RF-25 | `GlobalExceptionHandler` + `SedeService` + `SedeController` | `SedeControllerTest`, `GlobalExceptionHandlerTest`, `SedeServiceTest` |
| RF-26–RF-31 | `ListadoSedes.jsx` + `Paginacion.jsx` + `App.jsx` | `ListadoSedes.test.jsx`, `App.test.jsx` |
| RF-32–RF-39 | `ModalSede.jsx` + `validacionesSede.js` + `sedeApi.js` + `ciudadApi.js` | `ModalSede.test.jsx`, `validacionesSede.test.js`, `sedeApi.test.js`, `ciudadApi.test.js` |
| RF-40 | Toda la UI | Suites Vitest/RTL anteriores |
| RF-41 | Backend | Suites JUnit anteriores |
| RF-42 | Integración BD real | `SedeRepositoryTest`, `SedeServiceIntegrationTest` |
| RF-43 | Frontend | Suites Vitest/RTL anteriores |
| RF-44 | Configuración/build | `mvnw test`, `mvnw package`, `npm run test:run`, `lint` y `build` |

## 7. Orden de implementación

1. **Fase 0 — Contrato backend:** `Sede`, DTOs, `SedeRepository`, `ValidacionSedeException` y handler global (RF-01, RF-10–RF-13, RF-19, RF-20, RF-22).
2. **Fase 1 — Validación:** `ValidadorSede` y reutilización de `BusquedaNormalizada` (RF-06, RF-14–RF-18, RF-23, RF-25).
3. **Fase 2 — Servicio/controlador:** listado paginado, consulta, alta, edición, borrado, unicidad y traducción de FK (RF-01–RF-25).
4. **Fase 3 — Cliente API y reglas UI:** `sedeApi.js` y `validacionesSede.js` (RF-10–RF-13, RF-22–RF-24, RF-34–RF-37).
5. **Fase 4 — UI:** `ModalSede.jsx`, `ListadoSedes.jsx` y ruta `/sedes` en `App.jsx` (RF-26–RF-40).
6. **Fase 5 — Tests JUnit, integración y Vitest/RTL** (RF-41–RF-43).
7. **Fase 6 — Verificación:** tests, lint, builds y casos manuales (RF-44).

## 8. Riesgos y supuestos

- **Mensaje de FK de PostgreSQL:** el error de `competencia_id_sede_fkey` puede venir en inglés; el servicio debe inspeccionar el nombre de la constraint y el texto “competencias asociadas”, y el handler actúa como respaldo.
- **Unicidad de nombre:** la BD no la impone; altas concurrentes pueden colisionar. Se acepta como fuera de alcance, igual que en Ciudades.
- **Datos existentes:** los IDs de 5 letras son válidos; no se migran ni corrigen duplicados. `ESTHB` se usa en tests de bloqueo con rollback.
- **Desplegable de ciudades:** carga el catálogo completo usando `GET /api/ciudades` con `size=100` y concatenando páginas. Es adecuado para el catálogo actual; si crece demasiado, habría que volver a un combobox con búsqueda.
- **Pre-chequeos:** son orientativos; un fallo de red no bloquea el guardado y el backend decide.
- **Cancelación con pre-chequeo en vuelo:** se invalidan solicitudes con contadores y no se actualiza estado tras cerrar el modal.
- **Página vacía:** tras mutación se retrocede como máximo hasta la página 0; en consulta normal se pasa a la última página. Se evita el bucle no repitiendo la misma página.
- **Dudas de la spec resueltas técnicamente:** `/unicidad` tiene precedencia por ruta literal; `idExcluir` vacío = ausente y malformado/inexistente = 404; `page`/`size` decimales = 400; `PUT 404` mantiene el modal abierto y muestra el mensaje; la concurrencia de borrado la decide la FK; un cambio solo de mayúsculas/acentos se permite al excluir la propia sede.
- **Sin cambios** en esquema, datos, triggers, `pom.xml`, `package.json`, `/legacy` ni autenticación. El sidebar ya enlaza `/sedes`; solo falta la ruta en `App.jsx`.
