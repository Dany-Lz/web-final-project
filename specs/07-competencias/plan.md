# Plan de Implementación — 07 Gestión de Competencias

## 1. Resumen y principios

- Se implementa el CRUD de competencias en **backend (autoridad de validación)** y **frontend (página `/competencias`)**, reutilizando los patrones de Sedes y Entrenadores.
- Se respeta la Constitución: validación en servidor (art. 6), errores `{mensaje}` en español sin SQL ni stacktraces (art. 7), BD intocable (art. 5), tests obligatorios (art. 8), lint/tests/build en verde (arts. 9 y 10) y sin copiar `/legacy` (art. 11).
- No se modifica el esquema, los datos, los triggers ni los scripts de BD. Se mapean las columnas exactamente como existen para que `ddl-auto=update` no intente alterarlas.
- El estado es manual y solo avanza (`Programada → En curso → Finalizada`); no se recalcula por fechas. Las competencias nuevas siempre nacen "Programada".
- Sede y fechas solo se editan en "Programada"; el nombre se edita siempre. Los datos heredados se muestran tal cual y se corrigen desde el SGBD, fuera del sistema.
- Listado y búsqueda en servidor; el detalle expone `inscripcionesAsociadas` para la confirmación de borrado. El borrado se bloquea si hay inscripciones.
- Se aplican las decisiones cerradas: ID automático `Cnnn`, nombres repetidos permitidos, fechas obligatorias sin regla de futuro, mensajes exactos y tests de integración con rollback.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Modelo | `model/Competencia.java` (nuevo) | Entidad `COMPETENCIA` con ID, nombre, estado, fechas, `idSede` y `ManyToOne` de solo lectura a `Sede`; sin cambios de esquema | RF-13–RF-23, RF-27–RF-29, RF-34 |
| DTO de entrada | `DTO/CompetenciaRequestDTO.java` (nuevo) | Deserializar `{nombre, fechaInicio, fechaFin, idSede}`; ignorar campos desconocidos (incluido `id`) | RF-14, RF-17–RF-20, RF-32 |
| DTO de detalle | `DTO/CompetenciaResponseDTO.java` (nuevo) | Contrato `{id, nombre, estado, fechaInicio, fechaFin, idSede, nombreSede, idCiudad, nombreCiudad, inscripcionesAsociadas}` | RF-13–RF-26, RF-49–RF-54 |
| DTO de listado | `DTO/CompetenciaListadoDTO.java` (nuevo) | Fila de tabla sin conteo, para evitar un `COUNT` por registro | RF-01–RF-11, RF-35–RF-37 |
| DTO de página | `DTO/PaginaCompetenciasDTO.java` (nuevo) | `content`, `page`, `size`, `totalElements`, `totalPages` | RF-01–RF-11 |
| Validador | `service/ValidadorCompetencia.java` (nuevo) | Nombre, fechas, estado y transición; constantes de estados y mensajes exactos; sin `Clock` (no hay regla de futuro) | RF-21–RF-23, RF-27–RF-30 |
| Servicio | `service/CompetenciaService.java` (nuevo) | Listado con búsqueda/filtro, consulta, alta con ID automático, edición condicionada, transición y borrado con conteo | RF-01–RF-34, RF-49–RF-54 |
| Controlador | `controller/CompetenciaController.java` (nuevo) | Endpoints REST; delega y normaliza ID y estado | RF-01–RF-26 |
| Repositorio | `repository/CompetenciaRepository.java` (nuevo) | Paginado ordenado, búsqueda normalizada con sede/ciudad, filtro por estado, siguiente ID y conteo de inscripciones | RF-05–RF-11, RF-15, RF-24–RF-26 |
| Búsqueda | `service/BusquedaNormalizada.java` (reutilizar) | Patrón `LIKE` sin acentos ni mayúsculas, con `ñ`/`ü` | RF-06, RF-07 |
| Sede | `repository/SedeRepository.java` (reutilizar) | Verificar existencia de la sede y obtener ciudad para la respuesta | RF-29 |
| Excepciones | `exceptions/ValidacionCompetenciaException.java` (nuevo) + `RecursoNoEncontradoException` y `ParametrosInvalidosException` (reutilizar) | 400 de validación/negocio y 404 de recurso inexistente | RF-04, RF-09, RF-13, RF-16, RF-22, RF-25–RF-31 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | Mapear `ValidacionCompetenciaException`→400; `competencia_pkey` y checks de respaldo | RF-12, RF-16, RF-31, RF-32 |

> Nota: la carpeta es `DTO/` pero el paquete Java es `com.danilocs.web_final_project.dto` (minúsculas), como en los DTO existentes.

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API | `api/competenciaApi.js` (nuevo) | Listado con filtros, detalle, alta, edición, transición y borrado; propaga `{mensaje}` y traduce fallos de red | RF-13–RF-26, RF-38–RF-55 |
| Catálogo de sedes | `api/sedeApi.js` (modificar) | Añadir `obtenerTodasLasSedes` paginando con `TAMANO_CATALOGO`, como `obtenerTodasLasCiudades` | RF-46 |
| Reglas puras | `utils/validacionesCompetencia.js` (nuevo) | Nombre 1–100, fechas obligatorias y orden, sede obligatoria, normalización y formulario según estado | RF-48 |
| Página | `pages/ListadoCompetencias.jsx` (nuevo) | Tabla, paginación real, búsqueda con debounce, filtro por estado, estados, recarga, retroceso, acciones de estado y borrado | RF-35–RF-44, RF-49–RF-54 |
| Estilos propios | `pages/ListadoCompetencias.css` (nuevo) | Selector de estado y distintivos de estado; sin rediseño | RF-36, RF-37 |
| Modal | `components/ModalCompetencia.jsx` (nuevo) | Alta/edición, precarga, deshabilitar sede/fechas fuera de "Programada", desplegable de sedes, validaciones inline y errores del servidor | RF-45–RF-48, RF-55 |
| Paginación | `components/Paginacion.jsx` (reutilizar) | Indicador "Mostrando X–Y de Z" y límites | RF-36, RF-41 |
| Ruta | `App.jsx` (modificar) | Registrar `/competencias` | RF-35 |
| Menú | `components/Sidebar.jsx` (sin cambios) | El ítem "Competencias" con icono `Trophy` ya existe; se verifica en tests | RF-35 |
| Estilos base | `pages/ListadoAtletas.css` y `components/ModalAtleta.css` (reutilizar) | Tabla, toolbar, botones, overlay y errores | RF-36, RF-45–RF-48 |

## 3. Modelo de datos y contratos

### 3.1 Esquema existente (sin cambios)

- `competencia`: `id_comp varchar(5) NOT NULL` PK, `nombre_comp varchar(100) NOT NULL`, `estado varchar(20)` nullable, `fecha_inicio_comp date` nullable, `fecha_fin_prevista date` nullable, `id_sede varchar(5) NOT NULL`.
- Checks: `check_competencia_estado` (`Programada`, `En curso`, `Finalizada`), `check_competencia_fechas` (`fecha_fin_prevista >= fecha_inicio_comp`), `check_competencia_nombre` (no vacío tras trim).
- FK `competencia_id_sede_fkey → sede(id_sede)` sin cascada.
- Trigger `trigger_check_competencia_inscripciones` (BEFORE DELETE): impide borrar si existen inscripciones.
- Trigger `trigger_check_competencia_estado` (BEFORE INSERT en `inscripcion`) y `validar_inscripcion_competencia`: solo permiten inscribir en "Programada"; fuera de alcance modificarlos.
- Datos: 6 competencias (`C001`–`C006`); **todas tienen al menos una inscripción**, así que el test de borrado exitoso creará una competencia temporal. `C001` servirá para el borrado bloqueado.

### 3.2 Entidad y DTOs

- `Competencia`: `@Id @Column(name="id_comp", length=5)`, `nombre` (`nombre_comp`, 100, `nullable=false`), `estado` (`estado`, 20, **nullable** como la BD), `fechaInicio` (`fecha_inicio_comp`, `LocalDate`, nullable), `fechaFin` (`fecha_fin_prevista`, `LocalDate`, nullable), `idSede` (`id_sede`, 5, `nullable=false`) y `@ManyToOne` `sede` (`insertable=false, updatable=false`) con `setSede` que actualiza `idSede`.
- `CompetenciaRequestDTO`: `{ nombre, fechaInicio, fechaFin, idSede }`; `@JsonIgnoreProperties(ignoreUnknown = true)`. No incluye `id` ni `estado`: el ID lo genera el servidor y el estado inicial es fijo.
- `CompetenciaResponseDTO`: `{ id, nombre, estado, fechaInicio, fechaFin, idSede, nombreSede, idCiudad, nombreCiudad, inscripcionesAsociadas }`.
- `CompetenciaListadoDTO`: los mismos campos **sin** `inscripcionesAsociadas`, para el listado.
- `PaginaCompetenciasDTO`: `content: CompetenciaListadoDTO[]`, `page`, `size`, `totalElements`, `totalPages`.
- Fechas como `LocalDate` (JSON ISO `AAAA-MM-DD`); la UI las muestra `dd/mm/aaaa`.
- Las longitudes y nulabilidades de `@Column` deben coincidir con la BD para no alterar el esquema.

### 3.3 Contrato de API

| Método | Ruta | Respuesta | RF |
|---|---|---|---|
| GET | `/api/competencias?page=&size=&busqueda=&estado=` | `200` con `PaginaCompetenciasDTO` | RF-01–RF-11 |
| GET | `/api/competencias/{id}` | `200` con `CompetenciaResponseDTO` o `404` `{mensaje}` | RF-13, RF-52 |
| POST | `/api/competencias` | `200` con `CompetenciaResponseDTO` (estado `Programada`) | RF-14–RF-16 |
| PUT | `/api/competencias/{id}` | `200` con `CompetenciaResponseDTO`; `id` del body ignorado | RF-17–RF-20 |
| PUT | `/api/competencias/{id}/estado` | `200` con `CompetenciaResponseDTO` | RF-21–RF-23 |
| DELETE | `/api/competencias/{id}` | `204`; `400` si tiene inscripciones; `404` si no existe | RF-24–RF-26 |

- `page` base 0 y `size` 10 por defecto; vacíos usan el valor por defecto; no numéricos, negativos, decimales o fuera de rango responden `400` con `Los parámetros de paginación no son válidos.` (RF-02–RF-04).
- `estado` vacío o ausente no filtra; en caso contrario debe ser exactamente uno de los tres valores, previo trim; si no, `400` con `El estado indicado no es válido.` (RF-08, RF-09).
- Orden determinista: `fechaInicio DESC → nombre ASC → id ASC` (RF-05).
- Búsqueda parcial sobre nombre de competencia, nombre de sede y nombre de ciudad, sin acentos ni mayúsculas, con `ñ`→`n` y `ü`→`u`; vacía o solo espacios no filtra (RF-06, RF-07).
- `estado` y `busqueda` se combinan con AND (RF-08, RF-10).
- ID de ruta: lookup directo; si no existe, `404` (RF-13, RF-26).
- `inscripcionesAsociadas` solo en el detalle, con `COUNT` sobre `inscripcion` (RF-13, RF-52).
- Contrato de error `{ "mensaje": "..." }` con los textos exactos de la spec (RF-31).

### 3.4 Orden de validación

| Caso | Orden | RF |
|---|---|---|
| Listado | `page`/`size` → `estado` | RF-02–RF-04, RF-08, RF-09 |
| Alta | body → nombre → fechas → sede → generar ID | RF-14–RF-16, RF-27–RF-30 |
| Edición en "Programada" | existencia (404) → body → nombre → fechas → sede | RF-17, RF-27–RF-30 |
| Edición fuera de "Programada" | existencia (404) → body → nombre → rechazo si cambian sede/fechas | RF-18–RF-20, RF-30 |
| Transición | existencia (404) → body → estado válido → transición permitida | RF-21–RF-23, RF-30 |
| Borrado | existencia (404) → conteo de inscripciones | RF-24–RF-26, RF-30 |

### 3.5 Máquina de estados

- Estados válidos: `Programada`, `En curso`, `Finalizada` (texto exacto, incluido el espacio).
- Transiciones permitidas: `Programada → En curso`, `En curso → Finalizada`.
- Mismo estado, retroceso, salto `Programada → Finalizada` o valor inválido: `400` con `La transición de estado solicitada no está permitida.` (valor inválido usa `El estado indicado no es válido.`).
- El estado nunca se deriva de las fechas; se persiste y solo cambia por la acción explícita (RF-23).

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | Entidad plana con `ManyToOne` de solo lectura a `Sede` | Consultar sede/ciudad por separado en el servicio | Reutiliza el patrón de `Sede.ciudad` y obtiene ciudad sin duplicar consultas |
| D2 | DTO de listado sin conteo y DTO de detalle con conteo | Un único DTO con `COUNT` por fila | Evita N+1 en el listado; el conteo solo se necesita para el borrado |
| D3 | `estado` como `String` con constantes y comparación exacta | `enum` con `@Enumerated` | Evita riesgos de ordinal y preserva etiquetas con espacio (`En curso`) y el check de BD |
| D4 | ID con consulta nativa `MAX(CAST(SUBSTRING(...))) + 1` y formato `C%03d` | Secuencia de BD o UUID | La BD es intocable y los IDs existentes son `Cnnn`; no se reutilizan huecos |
| D5 | Colisión de `competencia_pkey` mapeada a `400` con mensaje de código no disponible | Dejar que el handler genérico devuelva `500` | La concurrencia es fuera de alcance, pero el error debe ser legible |
| D6 | `ValidadorCompetencia` dedicado sin `Clock` | Bean Validation sobre el DTO | No hay regla de futuro; el orden y los mensajes exactos se prueban de forma determinista |
| D7 | `page`/`size` como `String` con parseo controlado | `int` con `@Min/@Max` | Distingue vacío (default) de inválido y emite el mensaje exacto |
| D8 | `estado` de filtro con trim y validación en servicio | `enum` como `@RequestParam` | Mantiene el contrato `400` con mensaje propio y acepta ausencia/vacío |
| D9 | En edición no "Programada", sede/fechas ausentes significan "sin cambio"; si vienen, deben coincidir | Exigir siempre el cuerpo completo y comparar | Permite que la UI envíe solo el nombre y evita rechazos artificiales |
| D10 | Borrado con pre-chequeo de conteo y captura del trigger como respaldo | Confiar solo en el trigger | Mensaje determinista y protegido ante carreras; la transacción revierte todo |
| D11 | Reutilizar `BusquedaNormalizada` y `translate(lower(...))` | Duplicar normalización | Consistencia con Atletas/Ciudades/Sedes/Entrenadores |
| D12 | Fechas `LocalDate` en backend y `dd/mm/aaaa` en UI | `String` o `Date` | Mapeo directo a `date` y comparación ISO segura |
| D13 | Nombres repetidos permitidos y sin pre-chequeo | Exigir unicidad en servidor | La BD no impone unicidad y la spec lo acordó |
| D14 | Sin transición automática por fechas | Calcular estado según hoy | La spec prioriza estabilidad y respeto a los datos heredados |
| D15 | `obtenerTodasLasSedes` en `sedeApi` paginando de a 100 | Endpoint nuevo o selector paginado | Mismo patrón que `obtenerTodasLasCiudades`, sin backend nuevo |
| D16 | Reutilizar `Paginacion`, CSS de Atletas y `textUtils` | Duplicar componentes/estilos | Coherencia visual y menor mantenimiento |
| D17 | Sin cambios en `pom.xml` ni `package.json` | Añadir librerías | El stack actual cubre los requisitos |
| D18 | Mensajes exactos centralizados en validador/servicio y handler | Mensajes genéricos por código HTTP | La spec exige textos verificables |
| D19 | Tests de integración con BD real en transacciones con rollback | Mocks o BD separada | Constitución #5 y RF-58; no dejan cambios persistentes |
| D20 | `POST`/`PUT`/transición responden `200` con el recurso | `201 Created` o `204` en transición | Consistencia con el resto del proyecto |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...`; frontend con `.test.js`/`.test.jsx` junto al módulo.

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorCompetenciaTest` | Unitario puro | Nombre vacío/1/100/101 y trim; fechas ausentes, iguales, fin anterior y fechas pasadas; sede ausente; estados válidos y transiciones permitidas/prohibidas | RF-21–RF-23, RF-27–RF-30 |
| `CompetenciaServiceTest` | Unitario con repositorios mockeados | Paginación por defecto/inválida; filtro por estado válido/inválido; orden delegado; alta con ID generado y estado `Programada`; overflow de ID; edición completa en `Programada`; edición solo nombre fuera de `Programada`; rechazo de cambios de sede/fechas; `id` del body ignorado; transiciones; borrado bloqueado/204/404; primer error | RF-01–RF-26, RF-30 |
| `CompetenciaControllerTest` | `@WebMvcTest` + servicio mockeado | Listado con `page/size/busqueda/estado`; detalle; `POST`/`PUT`/`PUT /estado`; `400` por validación/body malformado/tipos/campos desconocidos; `404`; `DELETE` 204/400/404 | RF-01–RF-26, RF-31, RF-32 |
| `CompetenciaRepositoryTest` | `@DataJpaTest` con BD real y rollback | Orden fecha→nombre→ID; búsqueda por nombre/sede/ciudad con acentos/`ñ`/`ü`; filtro por estado; búsqueda vacía; siguiente ID; conteo de inscripciones | RF-05–RF-11, RF-15, RF-24 |
| `CompetenciaServiceIntegrationTest` | `@DataJpaTest` + `@AutoConfigureTestDatabase(replace=NONE)`, transacción revertida | Alta real con ID `Cnnn` y estado `Programada`; edición en `Programada`; transición persistida; borrado de competencia temporal sin inscripciones; bloqueo al borrar `C001` con inscripciones; 404; sin cambios persistentes | RF-13–RF-26 |
| `CompetenciaRequestDTOTest` / `PaginaCompetenciasDTOTest` | Unitario de DTOs | Serialización/deserialización, campos desconocidos y estructura de página | RF-01, RF-13, RF-14, RF-32 |
| `GlobalExceptionHandlerTest` | Unitario del handler | `ValidacionCompetenciaException`→400; `competencia_pkey`; checks `check_competencia_*`; JSON malformado | RF-12, RF-16, RF-31, RF-32 |

Notas:
- Los tests de integración usan PostgreSQL real con `@Transactional` y rollback; no ejecutan creación/restauración ni dejan datos persistentes.
- Se importan `CompetenciaService`, `ValidadorCompetencia` y repositorios con `@Import`, como en `SedeServiceIntegrationTest`.
- Como todas las competencias del seed tienen inscripciones, el borrado exitoso usa una competencia temporal con ID generado; `C001` cubre el bloqueo.
- Se verifica que el seed (`C001`–`C006`) y sus inscripciones quedan intactos al finalizar.

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `competenciaApi.test.js` | `api/competenciaApi.test.js` | Query params de listado (page/size/busqueda/estado); detalle; POST/PUT; `PUT /estado`; `DELETE 204`; propagación de `{mensaje}`; red y `AbortError` | RF-13–RF-26, RF-38–RF-55 |
| `sedeApi.test.js` | Existente (ampliar) | `obtenerTodasLasSedes` con una y varias páginas | RF-46 |
| `validacionesCompetencia.test.js` | `utils/validacionesCompetencia.test.js` | Nombre 0/1/100/101; fechas ausentes/iguales/invertidas/pasadas; sede vacía; formulario en alta, `Programada` y otros estados; normalización | RF-48 |
| `ModalCompetencia.test.jsx` | `components/ModalCompetencia.test.jsx` | Campos e info "Programada"; sedes carga/error/vacío; precarga y deshabilitación fuera de `Programada`; validaciones inline; payload solo nombre fuera de `Programada`; `400` mapeados; cancelar/éxito/error | RF-45–RF-48, RF-55 |
| `ListadoCompetencias.test.jsx` | `pages/ListadoCompetencias.test.jsx` | Render/tabla; rango y paginación; debounce 500 ms; filtro por estado; respuestas obsoletas; recarga y retroceso; `content` vacío con `totalElements>0`; carga/vacío/error; confirmación Iniciar/Finalizar; borrado con conteo 0 y >0; 404/red/500 | RF-35–RF-44, RF-49–RF-54 |
| `App.test.jsx` | Existente (modificar) | Mock de `competenciaApi`; ruta `/competencias` y navegación desde el sidebar | RF-35 |

Notas:
- `competenciaApi` se mockea en modal, página y App; `fetch` se mockea en el cliente API.
- Se reutilizan `Paginacion`, `normalizarTexto` y los CSS de Atletas; el nuevo CSS solo añade el selector y los distintivos de estado.
- El modal usa `key` para reiniciar el estado entre alta y edición.
- Las fechas se comparan como cadenas ISO (`AAAA-MM-DD`) provistas por `input type="date"`.

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint`, `npm run build` y `.\mvnw.cmd package` en verde (RF-60).
- Prueba manual: alta con nombre/fechas/sede inválidos, ID automático y estado `Programada`; edición completa en `Programada`; edición de solo nombre en `En curso`/`Finalizada`; intento de cambiar sede/fechas rechazado; transición `Programada → En curso → Finalizada` y rechazos; filtro por estado y búsqueda por sede/ciudad; borrado bloqueado en `C001` y exitoso en una competencia temporal; datos heredados de 2024 se muestran sin recálculo.

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01–RF-04 | `CompetenciaController` + `CompetenciaService` + `PaginaCompetenciasDTO` | `CompetenciaControllerTest`, `CompetenciaServiceTest`, `PaginaCompetenciasDTOTest` |
| RF-05–RF-12 | `CompetenciaRepository` + `CompetenciaService` + `GlobalExceptionHandler` | `CompetenciaRepositoryTest`, `CompetenciaServiceTest`, `CompetenciaControllerTest`, `GlobalExceptionHandlerTest` |
| RF-13–RF-20 | `Competencia` + DTOs + `CompetenciaService` + `CompetenciaController` + `CompetenciaRepository` | `CompetenciaControllerTest`, `CompetenciaServiceTest`, `CompetenciaServiceIntegrationTest`, `CompetenciaRequestDTOTest` |
| RF-21–RF-23 | `ValidadorCompetencia` + `CompetenciaService` | `ValidadorCompetenciaTest`, `CompetenciaServiceTest`, `CompetenciaServiceIntegrationTest` |
| RF-24–RF-26 | `CompetenciaService` + `CompetenciaRepository` + `CompetenciaController` | `CompetenciaServiceTest`, `CompetenciaRepositoryTest`, `CompetenciaServiceIntegrationTest`, `CompetenciaControllerTest` |
| RF-27–RF-30 | `ValidadorCompetencia` + `CompetenciaService` | `ValidadorCompetenciaTest`, `CompetenciaServiceTest` |
| RF-31–RF-34 | `GlobalExceptionHandler` + `CompetenciaService` + `CompetenciaListadoDTO` | `GlobalExceptionHandlerTest`, `CompetenciaServiceTest`, `CompetenciaControllerTest` |
| RF-35–RF-44 | `ListadoCompetencias.jsx` + `ListadoCompetencias.css` + `Paginacion.jsx` + `App.jsx` + `Sidebar.jsx` | `ListadoCompetencias.test.jsx`, `App.test.jsx` |
| RF-45–RF-56 | `ModalCompetencia.jsx` + `validacionesCompetencia.js` + `competenciaApi.js` + `ListadoCompetencias.jsx` + `sedeApi.js` | `ModalCompetencia.test.jsx`, `validacionesCompetencia.test.js`, `competenciaApi.test.js`, `ListadoCompetencias.test.jsx`, `sedeApi.test.js` |
| RF-57–RF-60 | Backend, integración, frontend y build | Suites JUnit, `CompetenciaServiceIntegrationTest`, suites Vitest/RTL, comandos de verificación |

## 7. Orden de implementación

1. **Fase 0 — Contrato backend:** `Competencia`, `CompetenciaRequestDTO`, `CompetenciaResponseDTO`, `CompetenciaListadoDTO`, `PaginaCompetenciasDTO`, `CompetenciaRepository`, `ValidacionCompetenciaException` y handler global (RF-01, RF-05–RF-16, RF-24–RF-26, RF-31, RF-32).
2. **Fase 1 — Validación:** `ValidadorCompetencia` con estados, transiciones, nombre y fechas; reutilización de `BusquedaNormalizada` (RF-06, RF-07, RF-21–RF-23, RF-27–RF-30).
3. **Fase 2 — Servicio/controlador:** listado con filtro, detalle, alta con ID automático, edición condicionada, transición y borrado con conteo/bloqueo (RF-01–RF-34).
4. **Fase 3 — Cliente API y reglas UI:** `competenciaApi.js`, `validacionesCompetencia.js` y `obtenerTodasLasSedes` en `sedeApi.js` (RF-13–RF-26, RF-38–RF-55).
5. **Fase 4 — UI:** `ModalCompetencia.jsx`, `ListadoCompetencias.jsx`, `ListadoCompetencias.css` y ruta `/competencias` en `App.jsx` (RF-35–RF-56).
6. **Fase 5 — Tests JUnit, integración y Vitest/RTL** (RF-57–RF-59).
7. **Fase 6 — Verificación:** tests, lint, builds y casos manuales (RF-60).

## 8. Riesgos y supuestos

- **Datos heredados:** `C003` "Programada" con fechas pasadas y `C004`/`C005` "En curso" de 2024 se muestran tal cual; no se recalculan ni se corrigen desde la app.
- **Todas las competencias del seed tienen inscripciones:** el borrado exitoso se prueba con una competencia temporal; `C001` cubre el bloqueo por trigger.
- **Nombres repetidos:** permitidos por decisión; no hay endpoint de unicidad ni pre-chequeo.
- **ID automático:** se basa en el mayor sufijo existente; si se supera `C9999` (6 caracteres) se responde `400`. Altas concurrentes quedan fuera de alcance y una colisión de PK se traduce en `400` legible.
- **`ddl-auto=update`:** las anotaciones deben replicar exactamente nombres, longitudes y nulabilidad. En particular, `estado` y las fechas son nullables en la BD y no deben marcarse `nullable=false` para no alterar el esquema.
- **Estado nulo heredado:** no existe en el seed; si apareciera, se trata como no "Programada" para la edición y se muestra tal cual. No se añade corrección automática.
- **Fechas nulas heredadas:** no existen en el seed; el orden por fecha podría variar si aparecieran. No se modifica la BD.
- **Borrado concurrente con una nueva inscripción:** el pre-chequeo y el trigger protegen; una carrera extrema revierte la transacción y se informa sin exponer SQL. Queda fuera de alcance garantizarla.
- **`obtenerTodasLasSedes`:** pagina de a 100; si hubiera más de 100 sedes, el bucle cubre todas las páginas, sin cambiar el backend.
- **Sin cambios** en esquema, datos, triggers, `pom.xml`, `package.json`, `/legacy` ni autenticación.
