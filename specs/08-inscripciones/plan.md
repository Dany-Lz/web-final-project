# Plan de Implementación — 08 Gestión de Inscripciones

## 1. Resumen y principios

- Se implementa el CRUD de inscripciones en **backend (autoridad de validación)** y **frontend (página `/inscripciones`)**, reutilizando los patrones de Competencias, Entrenadores y Atletas.
- Se respeta la Constitución: validación en servidor (art. 6), errores `{mensaje}` en español sin SQL ni stacktraces (art. 7), BD intocable (art. 5), tests obligatorios (art. 8), lint/tests/build en verde (arts. 9 y 10) y sin copiar `/legacy` (art. 11).
- No se modifica el esquema, los datos, los triggers ni los scripts de BD. Las entidades replican nombres, longitudes y nulabilidad existentes para que `ddl-auto=update` no altere columnas.
- La clave compuesta `(id_atleta, id_comp)` se modela con `@EmbeddedId`; atleta y competencia quedan fijos tras el alta.
- La BD sigue siendo el último resguardo: triggers de estado, fechas, resultado y `esta_completa` se respetan; la app valida antes para dar mensajes deterministas.
- `esta_completa` es de solo lectura en la entidad: la mantiene el trigger de BD y la app la refresca tras escribir.
- El atleta se elige con el listado existente `/api/atletas` (solo lectura, sin CRUD nuevo). Las competencias del alta se obtienen del listado existente filtrado por `Programada`. Los entrenadores, del listado existente.
- Se reutilizan `BusquedaNormalizada`, `Paginacion`, CSS de Atletas/Competencias y los clientes API existentes.
- Se aplican las decisiones cerradas en la spec: fin opcional, resultado por defecto "Participante", medallas 0, borrado con confirmación y cascada de marcas, edición permitida con competencia "Finalizada", datos heredados sin corregir.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Clave compuesta | `model/InscripcionId.java` (nuevo) | `id_atleta` + `id_comp` con `equals`/`hashCode` | RF-16, RF-25, RF-27 |
| Modelo | `model/Inscripcion.java` (nuevo) | Entidad `INSCRIPCION` con fechas, resultado, `estaCompleta` de solo lectura, medallas, `ciEntren` y asociaciones de solo lectura a Atleta/Competencia y escritura de Entrenador | RF-16–RF-30, RF-36 |
| DTO de entrada | `DTO/InscripcionRequestDTO.java` (nuevo) | Deserializar `{idAtleta, idComp, fechaInicioInsc, fechaFinReal, resultado, cantMedallas, ciEntrenador}`; ignorar desconocidos e identidad del cuerpo en edición | RF-17–RF-34 |
| DTO de detalle | `DTO/InscripcionResponseDTO.java` (nuevo) | Contrato de RF-16, incluido `marcasAsociadas` | RF-16, RF-30, RF-61 |
| DTO de listado | `DTO/InscripcionListadoDTO.java` (nuevo) | Fila de tabla sin conteo de marcas, evitando N+1 | RF-01–RF-13, RF-42 |
| DTO de página | `DTO/PaginaInscripcionesDTO.java` (nuevo) | `content`, `page`, `size`, `totalElements`, `totalPages` | RF-01–RF-14 |
| Validador | `service/ValidadorInscripcion.java` (nuevo) | Cuerpo, fechas, estado, resultado, medallas, entrenador, filtros y constantes de mensajes | RF-04, RF-09–RF-12, RF-18–RF-24, RF-28, RF-32, RF-34 |
| Servicio | `service/InscripcionService.java` (nuevo) | Listado/filtros, detalle, alta, edición, borrado, orden de validación y DTOs | RF-01–RF-36 |
| Controlador | `controller/InscripcionController.java` (nuevo) | Endpoints REST de inscripciones | RF-01–RF-04, RF-13–RF-17, RF-26, RF-30, RF-31 |
| Repositorio | `repository/InscripcionRepository.java` (nuevo) | Paginado con búsqueda/filtros, orden determinista, conteo de marcas y verificación de duplicado | RF-05–RF-14, RF-16, RF-25, RF-30 |
| Excepción | `exceptions/ValidacionInscripcionException.java` (nuevo) | 400 de validación/negocio | RF-04, RF-12, RF-18–RF-25, RF-28, RF-33, RF-34 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | Mapear `ValidacionInscripcionException`→400 y errores de BD/triggers de `inscripcion` a mensajes en español | RF-25, RF-33, RF-34 |
| Búsqueda | `service/BusquedaNormalizada.java` (reutilizar) | Patrón sin acentos ni mayúsculas con `ñ`/`ü` | RF-06, RF-07 |
| Atletas | `AtletaController` + `AtletaService` + `AtletaRepository` (reutilizar, sin cambios) | Consulta de solo lectura para el selector | RF-37, RF-40 |
| Competencias | `CompetenciaController` + `CompetenciaService` (reutilizar, sin cambios) | Listado filtrado `Programada` y detalle para rango de fechas | RF-38 |
| Entrenadores | `EntrenadorController` + `EntrenadorService` (reutilizar, sin cambios) | Consulta de solo lectura para el selector | RF-39 |

> La carpeta física es `DTO/` pero el paquete Java es `com.danilocs.web_final_project.dto` (minúsculas), como en los DTO existentes.

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API | `api/inscripcionApi.js` (nuevo) | Listado con filtros, detalle, alta, edición y borrado; propaga `{mensaje}` y traduce fallos de red | RF-01–RF-36, RF-41–RF-63 |
| Atletas | `api/atletaApi.js` (reutilizar) | `obtenerAtletas` para el buscador del modal | RF-37, RF-52 |
| Competencias | `api/competenciaApi.js` (modificar) | Añadir `obtenerCompetenciasProgramadas` paginando de a 100 con `estado=Programada`; reutilizar `obtenerCompetencia` en edición | RF-38, RF-53, RF-55, RF-58 |
| Entrenadores | `api/entrenadorApi.js` (modificar) | Añadir `obtenerTodosLosEntrenadores` paginando de a 100 | RF-39, RF-54 |
| Reglas puras | `utils/validacionesInscripcion.js` (nuevo) | Fechas, resultado, medallas, entrenador, normalización y reglas según estado | RF-19–RF-24, RF-56, RF-57, RF-59 |
| Página | `pages/ListadoInscripciones.jsx` (nuevo) | Tabla, paginación real, búsqueda con debounce, filtros, estados, recarga, retroceso y borrado | RF-41–RF-50, RF-61–RF-63 |
| Estilos propios | `pages/ListadoInscripciones.css` (nuevo) | Toolbar de filtros y distintivos; sin rediseño | RF-42, RF-45 |
| Modal | `components/ModalInscripcion.jsx` (nuevo) | Alta/edición, buscador de atletas, selectores, precarga de fecha, reglas por estado y validación inline | RF-51–RF-60 |
| Ruta | `App.jsx` (modificar) | Registrar `/inscripciones` | RF-41 |
| Menú | `components/Sidebar.jsx` (modificar) | Añadir ítem "Inscripciones" con icono `ClipboardList` | RF-41 |
| Paginación | `components/Paginacion.jsx` (reutilizar) | Indicador "Mostrando X–Y de Z" y límites | RF-42, RF-47 |
| Estilos base | `pages/ListadoAtletas.css` y `components/ModalAtleta.css` (reutilizar) | Tabla, toolbar, botones, overlay y errores | RF-42, RF-51–RF-60 |

## 3. Modelo de datos y contratos

### 3.1 Esquema existente (sin cambios)

- `inscripcion`: `id_atleta varchar(11) NOT NULL`, `id_comp varchar(5) NOT NULL`, `fecha_inicio_insc date` nullable, `fecha_fin_real date` nullable, `resultado varchar(50) DEFAULT 'Participante'`, `esta_completa boolean` nullable, `cant_medallas integer` nullable, `ci_entren varchar(11)` nullable.
- PK compuesta `inscripcion_pkey (id_atleta, id_comp)`.
- Checks: `check_inscripcion_fechas`, `check_inscripcion_medallas`, `check_inscripcion_resultado`, `check_resultado_valido`.
- FKs: atleta y competencia con `ON DELETE CASCADE`; entrenador sin cascada; marcas `marca_id_atleta_id_comp_fkey` con `ON DELETE CASCADE`.
- Triggers: `trigger_check_competencia_estado`, `trigger_validar_inscripcion_estado` y `validar_inscripcion_competencia` (solo "Programada" al insertar); `trigger_validar_fechas_inscripcion` y `trigger_validar_fecha_fin_inscripcion` (rango y estado para `fecha_fin_real`); `trigger_update_esta_completa` (deriva `esta_completa` de `fecha_fin_real`); `validar_inscripcion` (rango y resultado).
- Seed: 16 inscripciones. `C003` es la única "Programada" (2026-10-05 a 2026-10-10). `C004`/`C005` están "En curso" con fechas de 2024. `C006` está "Finalizada". Hay marcas en `C004`, `C005` y `C006`.

### 3.2 Entidad, clave y DTOs

- `InscripcionId`: `@Embeddable` con `@Column(name="id_atleta", length=11)` y `@Column(name="id_comp", length=5)`; `Serializable`, `equals`/`hashCode` por ambos campos.
- `Inscripcion`: `@Id @EmbeddedId InscripcionId id`; `fechaInicioInsc` (`fecha_inicio_insc`, `LocalDate`), `fechaFinReal` (`fecha_fin_real`, `LocalDate`), `resultado` (`resultado`, 50), `estaCompleta` (`esta_completa`, `Boolean`, **insertable=false, updatable=false**), `cantMedallas` (`cant_medallas`, `Integer`), `ciEntren` (`ci_entren`, 11) y:
  - `@ManyToOne(fetch=LAZY) @JoinColumn(name="id_atleta", referencedColumnName="id_atleta", insertable=false, updatable=false)` `atleta`.
  - `@ManyToOne(fetch=LAZY) @JoinColumn(name="id_comp", referencedColumnName="id_comp", insertable=false, updatable=false)` `competencia`.
  - `@ManyToOne(fetch=LAZY) @JoinColumn(name="ci_entren", referencedColumnName="ci_entren")` `entrenador`; `setEntrenador` actualiza también `ciEntren`.
- `InscripcionRequestDTO`: `{ idAtleta, idComp, fechaInicioInsc, fechaFinReal, resultado, cantMedallas, ciEntrenador }`; `@JsonIgnoreProperties(ignoreUnknown = true)`. No incluye `estaCompleta`.
- `InscripcionResponseDTO`: `{ idAtleta, nombreAtleta, idComp, nombreComp, estadoComp, fechaInicioInsc, fechaFinReal, resultado, estaCompleta, cantMedallas, ciEntrenador, nombreEntrenador, marcasAsociadas }`.
- `InscripcionListadoDTO`: los mismos campos **sin** `marcasAsociadas`.
- `PaginaInscripcionesDTO`: `content: InscripcionListadoDTO[]`, `page`, `size`, `totalElements`, `totalPages`.
- Fechas como `LocalDate` (JSON ISO `AAAA-MM-DD`); la UI las muestra `dd/mm/aaaa`.
- Nulabilidad y longitudes de `@Column` deben coincidir con la BD; `estaCompleta` nunca se escribe desde JPA.

### 3.3 Contrato de API

| Método | Ruta | Respuesta | RF |
|---|---|---|---|
| GET | `/api/inscripciones?page=&size=&busqueda=&idComp=&estadoComp=&resultado=&completada=` | `200` con `PaginaInscripcionesDTO` | RF-01–RF-14 |
| GET | `/api/inscripciones/{idAtleta}/{idComp}` | `200` con `InscripcionResponseDTO` o `404` `{mensaje}` | RF-16, RF-61 |
| POST | `/api/inscripciones` | `200` con `InscripcionResponseDTO` | RF-17–RF-25 |
| PUT | `/api/inscripciones/{idAtleta}/{idComp}` | `200` con `InscripcionResponseDTO`; identidad del body ignorada | RF-26–RF-29 |
| DELETE | `/api/inscripciones/{idAtleta}/{idComp}` | `204`; `404` si no existe | RF-30, RF-31 |

- `page` base 0 y `size` 10 por defecto; vacíos usan el valor por defecto; no numéricos, negativos o `size` fuera de 1–100 responden `400` con `Los parámetros de paginación no son válidos.` (RF-02–RF-04).
- Filtros vacíos o ausentes no filtran; `idComp`, `estadoComp` y `resultado` se validan con trim y valores exactos; `completada` solo acepta `true`/`false`; valor inválido responde `400` con `Los filtros indicados no son válidos.` (RF-08–RF-12).
- `completada` filtra por existencia/ausencia de `fecha_fin_real`, no por la bandera `esta_completa`, para respetar datos heredados (RF-11, RF-36).
- Orden determinista: `fecha_inicio_insc DESC NULLS LAST → nombre_atleta ASC → nombre_comp ASC → id_atleta ASC → id_comp ASC` (RF-05).
- Búsqueda parcial sobre `nombre_atl`, `apellidos_atl` e `id_atleta`, sin acentos ni mayúsculas, con `ñ`→`n` y `ü`→`u`; vacía o solo espacios no filtra (RF-06, RF-07).
- Todos los filtros se combinan con AND (RF-12).
- Contrato de error `{ "mensaje": "..." }` con los textos exactos de la spec (RF-33).
- `marcasAsociadas` solo en el detalle, con `COUNT` sobre `marca` (RF-16, RF-61).

### 3.4 Orden de validación

| Caso | Orden | RF |
|---|---|---|
| Listado | `page`/`size` → `idComp` → `estadoComp` → `resultado` → `completada` | RF-02–RF-04, RF-08–RF-12 |
| Alta | cuerpo → atleta (obligatorio/existente) → competencia (obligatoria/existente/“Programada”) → fecha de inicio (obligatoria/en rango) → fecha fin/estado → resultado → medallas → entrenador → duplicado | RF-18–RF-25, RF-32 |
| Edición | existencia (404) → cuerpo → fecha de inicio → fecha fin/estado → resultado → medallas → entrenador | RF-26–RF-28, RF-32 |
| Borrado | existencia (404) | RF-31, RF-32 |

- Solo se reporta el primer error, con el mensaje exacto de la spec (RF-32, RF-33).
- Alta y edición se ejecutan en una transacción; el borrado también (RF-35).

### 3.5 Reglas de negocio derivadas

- Fecha de inicio obligatoria y dentro de `[fecha_inicio_comp, fecha_fin_prevista]`, ambas inclusive (RF-19). Si la competencia heredada tuviera fechas nulas, se omite la comparación correspondiente y se documenta como dato heredado.
- `fecha_fin_real` opcional; si existe: competencia distinta de "Programada", `fecha_fin_real >= fecha_inicio_insc` y `fecha_fin_real <= fecha_fin_prevista` (RF-20).
- Resultado por defecto `Participante` si llega nulo o vacío; solo `Participante`, `Finalista` o `Ganador`; `Ganador`/`Finalista` exigen `fecha_fin_real` (RF-21, RF-22).
- Medallas por defecto 0; entero ≥ 0 (RF-23).
- Entrenador opcional; si llega, debe existir (RF-24).
- Duplicado por clave compuesta: pre-chequeo y captura de `inscripcion_pkey` (RF-25).
- `estaCompleta` se lee de la BD y se refresca tras `flush`; nunca se escribe desde la app (RF-29).
- Borrado: la FK de `marca` elimina en cascada; el servicio no borra marcas manualmente (RF-30).

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | `@EmbeddedId InscripcionId` | `@IdClass` o clave sustituta | Refleja la PK real sin añadir columnas ni secuencias |
| D2 | Atleta y competencia mapeados de solo lectura; entrenador escribible | Entidades independientes sin asociaciones | Permite obtener nombres/estado sin duplicar consultas y evita cascadas accidentales |
| D3 | `estaCompleta` de solo lectura y `refresh` tras escribir | Calcularla en Java y persistirla | El trigger es la fuente de verdad; evita incoherencias con datos heredados |
| D4 | DTO de listado sin `marcasAsociadas` y detalle con conteo | Un único DTO con `COUNT` por fila | Evita N+1; el conteo solo se usa al borrar |
| D5 | Reutilizar `/api/atletas` para el selector | Endpoint nuevo o duplicar consulta | Ya existe búsqueda paginada con acentos y no se toca el CRUD de atletas |
| D6 | Competencias del alta desde `GET /api/competencias?estado=Programada` paginando | Endpoint nuevo de catálogo | Reutiliza el filtro ya probado y respeta el contrato existente |
| D7 | En edición, obtener el detalle de la competencia para el rango de fechas | Añadir fechas de competencia al DTO de inscripción | Evita ampliar el contrato de RF-16 y usa un endpoint existente |
| D8 | `resultado` como `String` con constantes | `enum` con `@Enumerated` | Preserva valores exactos y el check de BD |
| D9 | `page`/`size` como `String` con parseo controlado | `int` con `@Min/@Max` | Distingue vacío (default) de inválido y emite el mensaje exacto |
| D10 | Filtro `completada` por `fecha_fin_real` | Filtrar por `esta_completa` | Tolera datos heredados incoherentes y cumple RF-11 |
| D11 | Pre-chequeo de duplicado + captura de PK | Confiar solo en la PK | Mensaje legible y protección ante carreras |
| D12 | Conteo de marcas con consulta nativa | Crear entidad `Marca` | Las marcas están fuera de alcance; solo se necesita contar y confiar en la cascada |
| D13 | Orden con `CASE WHEN fecha IS NULL` | `Sort` de Spring Data | La consulta ya incluye orden y filtros; se mantiene determinista |
| D14 | Validación centralizada y ordenada en `ValidadorInscripcion`/servicio | Bean Validation sobre el DTO | Permite probar el primer error y los mensajes exactos |
| D15 | Errores de triggers mapeados en `GlobalExceptionHandler` | Dejar que el handler genérico devuelva `500` | La BD es el último resguardo; el usuario recibe un `400` legible |
| D16 | Reutilizar `BusquedaNormalizada`, `Paginacion` y CSS existentes | Duplicar lógica/estilos | Coherencia con el resto del proyecto |
| D17 | `POST`/`PUT` responden `200` con el recurso; `DELETE` responde `204` | `201 Created` o `204` en mutaciones | Consistencia con Competencias, Sedes y Entrenadores |
| D18 | Frontend con `AbortController`, debounce y bandera de mutación | Recargas simples sin control de respuestas obsoletas | Cumple RF-44, RF-46, RF-49 y RF-50 |
| D19 | Tests de integración con BD real y rollback | Mocks o BD separada | Constitución #5 y RF-65; no dejan cambios persistentes |
| D20 | Sin cambios en `pom.xml` ni `package.json` | Añadir librerías | El stack actual cubre los requisitos |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...`; frontend con `.test.js`/`.test.jsx` junto al módulo.

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorInscripcionTest` | Unitario puro | Cuerpo nulo; fechas obligatorias/rango/invertidas; estado "Programada" con fin; resultado por defecto/válido/inválido; Ganador/Finalista sin fin; medallas nulas/negativas/0; entrenador opcional; filtros válidos/inválidos; primer error | RF-04, RF-09–RF-12, RF-18–RF-24, RF-28, RF-32, RF-34 |
| `InscripcionServiceTest` | Unitario con repositorios mockeados | Paginación/filtros; detalle/404; alta con `estaCompleta` refrescada; edición con identidad del body ignorada; duplicado; borrado/404; orden de validación; DTOs | RF-01–RF-36 |
| `InscripcionControllerTest` | `@WebMvcTest` + servicio mockeado | Listado con parámetros y filtros; detalle; `POST`/`PUT`; `DELETE` 204/404; `400` por validación/body; contrato `{mensaje}` | RF-01–RF-04, RF-13–RF-17, RF-26, RF-30–RF-34 |
| `InscripcionRepositoryTest` | `@DataJpaTest` con BD real y rollback | Orden por fecha→nombre→ID; búsqueda por nombre/apellidos/CI con acentos/`ñ`/`ü`; filtros por competencia/estado/resultado/completada; página fuera de rango; conteo de marcas | RF-05–RF-14, RF-16 |
| `InscripcionServiceIntegrationTest` | `@DataJpaTest` + `@AutoConfigureTestDatabase(replace=NONE)`, transacción revertida | Alta real en `C003`; edición de inscripción de `C004` con fecha fin; derivación de `estaCompleta`; duplicado real; rechazo de fin en "Programada"; borrado con cascada de marcas; datos heredados intactos | RF-16–RF-30, RF-35, RF-36, RF-65 |
| `InscripcionRequestDTOTest` / `PaginaInscripcionesDTOTest` | Unitario de DTOs | Serialización/deserialización, campos desconocidos, `estaCompleta` ignorada y estructura de página | RF-01, RF-14, RF-16, RF-34 |
| `GlobalExceptionHandlerTest` | Unitario del handler | `ValidacionInscripcionException`→400; `inscripcion_pkey`; checks y mensajes de triggers; JSON malformado | RF-25, RF-33, RF-34 |

Notas:
- Los tests de integración usan PostgreSQL real con `@Transactional` y rollback; no ejecutan creación/restauración ni dejan datos persistentes.
- Se importan `InscripcionService`, `ValidadorInscripcion` y repositorios con `@Import`, como en `CompetenciaServiceIntegrationTest`.
- `C003` es la única competencia "Programada" del seed y ya tiene dos inscripciones; el alta usa un atleta libre (p. ej. `95051200123`) y `C003`.
- La edición con fecha fin usa una inscripción existente de `C004` (estado "En curso"); el borrado con cascada usa una inscripción con marcas (p. ej. `95051200123` + `C004`, con `M002`).
- Se verifica que el seed de inscripciones y marcas queda intacto al finalizar.

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `inscripcionApi.test.js` | `api/inscripcionApi.test.js` | Query params del listado; detalle; POST/PUT; DELETE 204/404; propagación de `{mensaje}`; red y `AbortError` | RF-01–RF-36, RF-41–RF-63 |
| `competenciaApi.test.js` | Existente (ampliar) | `obtenerCompetenciasProgramadas` con una y varias páginas | RF-38, RF-53 |
| `entrenadorApi.test.js` | Existente (ampliar) | `obtenerTodosLosEntrenadores` con una y varias páginas | RF-39, RF-54 |
| `validacionesInscripcion.test.js` | `utils/validacionesInscripcion.test.js` | Fechas obligatorias/rango; fin con "Programada"; fin antes/después; resultado por defecto/Ganador sin fin; medallas; normalización | RF-19–RF-24, RF-56, RF-57, RF-59 |
| `ModalInscripcion.test.jsx` | `components/ModalInscripcion.test.jsx` | Campos; buscador de atletas (carga/error/vacío); competencias solo "Programada"; precarga de fecha; entrenador opcional; reglas por estado; validación inline; `400` mapeados; cancelar/éxito/error | RF-51–RF-60 |
| `ListadoInscripciones.test.jsx` | `pages/ListadoInscripciones.test.jsx` | Render/tabla; rango y paginación; debounce 500 ms; filtros; respuestas obsoletas; recarga y retroceso; `content` vacío con `totalElements>0`; carga/vacío/error; confirmación de borrado con y sin marcas; 404/red/500 | RF-41–RF-50, RF-61–RF-63 |
| `App.test.jsx` | Existente (modificar) | Mock de `inscripcionApi`; ruta `/inscripciones` y navegación desde el sidebar | RF-41 |

Notas:
- `inscripcionApi`, `competenciaApi`, `entrenadorApi` y `atletaApi` se mockean en modal, página y App; `fetch` se mockea en los clientes API.
- Se reutilizan `Paginacion`, `formatFecha` y los CSS de Atletas; el nuevo CSS solo añade la toolbar de filtros.
- El modal usa `key` para reiniciar el estado entre alta y edición.
- Las fechas se comparan como cadenas ISO (`AAAA-MM-DD`) provistas por `input type="date"`.

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint`, `npm run build` y `.\mvnw.cmd package` en verde (RF-67).
- Prueba manual: alta en `C003` con atleta, fecha de inicio y entrenador; edición de una inscripción de `C004` con fecha fin, resultado "Finalista" y medallas; intento de fecha fin en "Programada" rechazado; Ganador sin fecha rechazado; duplicado rechazado; búsqueda por nombre/CI y filtros combinados; borrado con marcas advierte y elimina en cascada; datos heredados se muestran tal cual.

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01 | `InscripcionController` + `InscripcionService` + `PaginaInscripcionesDTO` | `InscripcionControllerTest`, `InscripcionServiceTest`, `PaginaInscripcionesDTOTest` |
| RF-02 | `InscripcionController` + `InscripcionService` | `InscripcionControllerTest`, `InscripcionServiceTest` |
| RF-03 | `InscripcionService` + `InscripcionController` | `InscripcionServiceTest`, `InscripcionControllerTest` |
| RF-04 | `InscripcionService` + `GlobalExceptionHandler` | `InscripcionServiceTest`, `GlobalExceptionHandlerTest` |
| RF-05 | `InscripcionRepository` | `InscripcionRepositoryTest` |
| RF-06 | `InscripcionRepository` + `BusquedaNormalizada` | `InscripcionRepositoryTest`, `BusquedaNormalizadaTest` |
| RF-07 | `InscripcionRepository` + `BusquedaNormalizada` | `InscripcionRepositoryTest` |
| RF-08 | `InscripcionRepository` + `InscripcionService` | `InscripcionRepositoryTest`, `InscripcionServiceTest` |
| RF-09 | `InscripcionRepository` + `ValidadorInscripcion` | `InscripcionRepositoryTest`, `ValidadorInscripcionTest` |
| RF-10 | `InscripcionRepository` + `ValidadorInscripcion` | `InscripcionRepositoryTest`, `ValidadorInscripcionTest` |
| RF-11 | `InscripcionRepository` + `InscripcionService` | `InscripcionRepositoryTest`, `InscripcionServiceTest` |
| RF-12 | `ValidadorInscripcion` + `GlobalExceptionHandler` | `ValidadorInscripcionTest`, `GlobalExceptionHandlerTest` |
| RF-13 | `InscripcionService` + `PaginaInscripcionesDTO` | `InscripcionServiceTest`, `PaginaInscripcionesDTOTest` |
| RF-14 | `InscripcionService` + `InscripcionRepository` | `InscripcionServiceTest`, `InscripcionRepositoryTest` |
| RF-15 | DTOs + `GlobalExceptionHandler` | `GlobalExceptionHandlerTest`, `InscripcionControllerTest` |
| RF-16 | `InscripcionService` + `InscripcionResponseDTO` + `InscripcionRepository` | `InscripcionServiceTest`, `InscripcionRepositoryTest`, `InscripcionControllerTest` |
| RF-17 | `InscripcionService` + `InscripcionController` | `InscripcionServiceTest`, `InscripcionControllerTest`, `InscripcionServiceIntegrationTest` |
| RF-18 | `InscripcionService` + `ValidadorInscripcion` + repositorios | `ValidadorInscripcionTest`, `InscripcionServiceTest`, `InscripcionServiceIntegrationTest` |
| RF-19 | `ValidadorInscripcion` + `InscripcionService` | `ValidadorInscripcionTest`, `InscripcionServiceTest` |
| RF-20 | `ValidadorInscripcion` + `InscripcionService` | `ValidadorInscripcionTest`, `InscripcionServiceTest`, `InscripcionServiceIntegrationTest` |
| RF-21 | `ValidadorInscripcion` + `InscripcionService` | `ValidadorInscripcionTest`, `InscripcionServiceTest` |
| RF-22 | `ValidadorInscripcion` + `InscripcionService` | `ValidadorInscripcionTest`, `InscripcionServiceTest` |
| RF-23 | `ValidadorInscripcion` + `InscripcionService` | `ValidadorInscripcionTest`, `InscripcionServiceTest` |
| RF-24 | `ValidadorInscripcion` + `InscripcionService` + `EntrenadorRepository` | `ValidadorInscripcionTest`, `InscripcionServiceTest` |
| RF-25 | `InscripcionService` + `GlobalExceptionHandler` | `InscripcionServiceTest`, `InscripcionServiceIntegrationTest`, `GlobalExceptionHandlerTest` |
| RF-26 | `InscripcionService` + `InscripcionController` | `InscripcionServiceTest`, `InscripcionControllerTest`, `InscripcionServiceIntegrationTest` |
| RF-27 | `InscripcionService` + `InscripcionRequestDTO` | `InscripcionServiceTest`, `InscripcionRequestDTOTest` |
| RF-28 | `ValidadorInscripcion` + `InscripcionService` | `ValidadorInscripcionTest`, `InscripcionServiceTest` |
| RF-29 | `Inscripcion` + `InscripcionService` | `InscripcionServiceTest`, `InscripcionServiceIntegrationTest` |
| RF-30 | `InscripcionService` + `InscripcionRepository` | `InscripcionServiceTest`, `InscripcionServiceIntegrationTest` |
| RF-31 | `InscripcionService` + `InscripcionController` | `InscripcionServiceTest`, `InscripcionControllerTest` |
| RF-32 | `ValidadorInscripcion` + `InscripcionService` | `ValidadorInscripcionTest`, `InscripcionServiceTest` |
| RF-33 | `GlobalExceptionHandler` + `InscripcionService` | `GlobalExceptionHandlerTest`, `InscripcionControllerTest` |
| RF-34 | `GlobalExceptionHandler` + `InscripcionService` + DTOs | `InscripcionRequestDTOTest`, `InscripcionControllerTest` |
| RF-35 | `InscripcionService` (`@Transactional`) | `InscripcionServiceIntegrationTest` |
| RF-36 | `InscripcionRepository` + DTOs + `InscripcionService` | `InscripcionRepositoryTest`, `InscripcionServiceTest` |
| RF-37 | `AtletaController` + `AtletaService` + `AtletaRepository` + `atletaApi` | `AtletaControllerTest`, `AtletaServiceTest`, `atletaApi.test.js` |
| RF-38 | `CompetenciaController` + `CompetenciaService` + `competenciaApi` | `CompetenciaControllerTest`, `competenciaApi.test.js` |
| RF-39 | `EntrenadorController` + `EntrenadorService` + `entrenadorApi` | `EntrenadorControllerTest`, `entrenadorApi.test.js` |
| RF-40 | Sin cambios en controladores de Atleta/Competencia/Entrenador | `InscripcionControllerTest`, suites existentes |
| RF-41 | `ListadoInscripciones.jsx` + `App.jsx` + `Sidebar.jsx` | `ListadoInscripciones.test.jsx`, `App.test.jsx` |
| RF-42 | `ListadoInscripciones.jsx` + `Paginacion.jsx` | `ListadoInscripciones.test.jsx`, `Paginacion.test.jsx` |
| RF-43 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-44 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-45 | `ListadoInscripciones.jsx` + `ListadoInscripciones.css` | `ListadoInscripciones.test.jsx` |
| RF-46 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-47 | `ListadoInscripciones.jsx` + `Paginacion.jsx` | `ListadoInscripciones.test.jsx`, `Paginacion.test.jsx` |
| RF-48 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-49 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-50 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-51 | `ModalInscripcion.jsx` | `ModalInscripcion.test.jsx` |
| RF-52 | `ModalInscripcion.jsx` + `atletaApi.js` | `ModalInscripcion.test.jsx`, `atletaApi.test.js` |
| RF-53 | `ModalInscripcion.jsx` + `competenciaApi.js` | `ModalInscripcion.test.jsx`, `competenciaApi.test.js` |
| RF-54 | `ModalInscripcion.jsx` + `entrenadorApi.js` | `ModalInscripcion.test.jsx`, `entrenadorApi.test.js` |
| RF-55 | `ModalInscripcion.jsx` + `validacionesInscripcion.js` | `ModalInscripcion.test.jsx`, `validacionesInscripcion.test.js` |
| RF-56 | `ModalInscripcion.jsx` + `validacionesInscripcion.js` | `ModalInscripcion.test.jsx`, `validacionesInscripcion.test.js` |
| RF-57 | `ModalInscripcion.jsx` + `validacionesInscripcion.js` | `ModalInscripcion.test.jsx`, `validacionesInscripcion.test.js` |
| RF-58 | `ModalInscripcion.jsx` | `ModalInscripcion.test.jsx` |
| RF-59 | `validacionesInscripcion.js` + `ModalInscripcion.jsx` | `validacionesInscripcion.test.js`, `ModalInscripcion.test.jsx` |
| RF-60 | `ModalInscripcion.jsx` + `ListadoInscripciones.jsx` | `ModalInscripcion.test.jsx`, `ListadoInscripciones.test.jsx` |
| RF-61 | `ListadoInscripciones.jsx` + `inscripcionApi.js` | `ListadoInscripciones.test.jsx`, `inscripcionApi.test.js` |
| RF-62 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-63 | `ListadoInscripciones.jsx` + `inscripcionApi.js` | `ListadoInscripciones.test.jsx`, `inscripcionApi.test.js` |
| RF-64 | Backend JUnit | Suites `ValidadorInscripcionTest`, `InscripcionServiceTest`, `InscripcionControllerTest`, `InscripcionRepositoryTest` |
| RF-65 | Integración con BD real | `InscripcionServiceIntegrationTest` |
| RF-66 | Frontend Vitest + RTL | Suites de `inscripcionApi`, `validacionesInscripcion`, `ModalInscripcion`, `ListadoInscripciones`, `App` |
| RF-67 | Verificación global | Comandos de lint, test, build y package |
| RF-68 | Toda la UI y el backend | Suites JUnit, Vitest/RTL y prueba manual |

## 7. Orden de implementación

1. **Fase 0 — Contrato backend:** `InscripcionId`, `Inscripcion`, DTOs, `InscripcionRepository`, `ValidacionInscripcionException`, `GlobalExceptionHandler` y mapeos de triggers (RF-01, RF-05–RF-16, RF-25, RF-30, RF-33, RF-34).
2. **Fase 1 — Validación:** `ValidadorInscripcion` con fechas, estado, resultado, medallas, entrenador y filtros; reutilización de `BusquedaNormalizada` (RF-04, RF-06, RF-07, RF-09–RF-12, RF-18–RF-24, RF-28, RF-32).
3. **Fase 2 — Servicio y controlador:** listado, detalle, alta, edición, borrado, orden de validación, `estaCompleta` refrescada y DTOs (RF-01–RF-36).
4. **Fase 3 — Clientes API y reglas UI:** `inscripcionApi.js`, `validacionesInscripcion.js`, `obtenerCompetenciasProgramadas` y `obtenerTodosLosEntrenadores` (RF-37–RF-39, RF-51–RF-63).
5. **Fase 4 — UI:** `ModalInscripcion.jsx`, `ListadoInscripciones.jsx`, `ListadoInscripciones.css`, ruta `/inscripciones` y ítem del sidebar (RF-41–RF-63).
6. **Fase 5 — Tests JUnit, integración y Vitest/RTL** (RF-64–RF-66).
7. **Fase 6 — Verificación:** tests, lint, builds y casos manuales (RF-67, RF-68).

## 8. Riesgos y supuestos

- **`esta_completa` y JPA:** se mapea como solo lectura y se refresca tras `flush`; si Hibernate intentara escribirla, el trigger y el mapeo lo impiden.
- **Clave compuesta:** el mapeo con `@EmbeddedId` y asociaciones `insertable=false, updatable=false` debe replicar exactamente las columnas para no crear columnas extra ni alterar la PK.
- **Datos heredados:** hay inscripciones con `esta_completa` incoherente y fechas nulas; se muestran tal cual y `completada` filtra por `fecha_fin_real`. Editar una inscripción con fecha de inicio nula exige informar una válida.
- **Competencia "Programada" única en el seed:** `C003` es la única; las pruebas de alta usan un atleta libre y las de edición/borrado usan `C004`/`C005`/`C006`, todo con rollback.
- **Fechas de competencia nulas heredadas:** si existieran, se omite la comparación de rango correspondiente; no se corrigen datos.
- **Cascada de marcas:** la elimina la FK de BD; la app solo cuenta marcas para advertir y confía en la cascada. No se crea entidad `Marca`.
- **Duplicado concurrente:** la PK protege; una carrera extrema revierte la transacción y se informa `400` sin SQL. Queda fuera de alcance garantizarla.
- **Búsqueda de competencias programadas:** pagina de a 100; si hubiera más, el bucle cubre todas las páginas sin cambios de backend.
- **Atletas:** no se modifica su CRUD; solo se consume `GET /api/atletas` para el selector.
- **`ddl-auto=update`:** las anotaciones deben replicar nombres, longitudes y nulabilidad; `resultado`, `cant_medallas`, `ci_entren`, fechas y `esta_completa` son nullables en la BD.
- **Sin cambios** en esquema, datos, triggers, `pom.xml`, `package.json`, `/legacy` ni autenticación.
