# Plan de Implementación — 06 Gestión de Entrenadores

## 1. Resumen y principios

- Se implementa el CRUD completo de entrenadores en **backend (autoridad de validación)** y **frontend (página `/entrenadores`)**, reutilizando el patrón de Ciudades y Sedes.
- Se respeta la Constitución: validación en servidor (art. 6), errores `{mensaje}` en español sin SQL ni stacktraces (art. 7), BD intocable (art. 5), tests obligatorios (art. 8), lint/tests/build en verde (arts. 9 y 10) y sin copiar `/legacy` (art. 11).
- No se modifica el esquema, los datos, los triggers ni los scripts de BD. El CI se valida en la aplicación; la desasignación de inscripciones se hace con una actualización acotada sobre la tabla existente.
- Listado y búsqueda en servidor; pre-chequeo de CI reutilizando `GET /api/entrenadores/{ci}`; borrado atómico que desasigna inscripciones y elimina el entrenador.
- Se aplican las decisiones cerradas: dirección opcional, CI inmutable en edición, desasignar inscripciones al eliminar, mensajes exactos, tests de integración con rollback y verificación con `.\mvnw.cmd package`.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Modelo | `model/Entrenador.java` (nuevo) | Entidad `ENTRENADOR` con `ci`, `nombre`, `apellidos` y `direccion`; sin relaciones ni cambios de esquema | RF-11–RF-14 |
| DTO de entrada | `DTO/EntrenadorRequestDTO.java` (nuevo) | Deserializar `{ci, nombre, apellidos, direccion}`; ignorar campos desconocidos | RF-12, RF-14, RF-26 |
| DTO de salida | `DTO/EntrenadorResponseDTO.java` (nuevo) | Contrato plano `{ci, nombre, apellidos, direccion, inscripcionesAsociadas}` | RF-11, RF-12, RF-14, RF-39 |
| DTO de página | `DTO/PaginaEntrenadoresDTO.java` (nuevo) | `content`, `page`, `size`, `totalElements`, `totalPages` | RF-01, RF-08, RF-09 |
| Validador | `service/ValidadorEntrenador.java` (nuevo) | CI 11 dígitos con fecha válida y no futura, nombre/apellidos 2–50 letras y espacios, dirección opcional ≤200, orden y primer error; `Clock` inyectable para tests | RF-19–RF-24 |
| Servicio | `service/EntrenadorService.java` (nuevo) | Listado paginado, consulta, alta, edición, borrado con desasignación, conteo de inscripciones y normalización de CI de ruta | RF-01–RF-18, RF-25–RF-27 |
| Controlador | `controller/EntrenadorController.java` (nuevo) | Endpoints REST; delega y normaliza el CI de ruta | RF-01–RF-14, RF-27 |
| Repositorio | `repository/EntrenadorRepository.java` (nuevo) | Paginado ordenado apellidos→nombre→CI, búsqueda normalizada, conteo de inscripciones y desasignación masiva | RF-05–RF-10, RF-11, RF-16, RF-18 |
| Búsqueda | `service/BusquedaNormalizada.java` (reutilizar) | Patrón `LIKE` sin acentos ni mayúsculas, con `ñ`/`ü` | RF-06, RF-07 |
| Excepciones | `exceptions/ValidacionEntrenadorException.java` (nuevo) + `RecursoNoEncontradoException` y `ParametrosInvalidosException` (reutilizar) | 400 de validación/negocio y 404 de recurso inexistente | RF-04, RF-11, RF-17, RF-25–RF-27 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | Mapear `ValidacionEntrenadorException`→400; duplicado `entrenador_pkey` y checks de respaldo | RF-25, RF-26 |

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API | `api/entrenadorApi.js` (nuevo) | Listado, consulta, existencia, alta, edición y borrado; propaga `{mensaje}` | RF-11–RF-14, RF-27, RF-36–RF-40 |
| Reglas puras | `utils/validacionesEntrenador.js` (nuevo) | CI 11 dígitos con fecha válida/no futura, nombre/apellidos, dirección, trim, colapso y normalización | RF-35, RF-36 |
| Página | `pages/ListadoEntrenadores.jsx` (nuevo) | Tabla CI/Nombre/Apellidos/Dirección/Acciones, paginación real, debounce, estados, recarga, retroceso y confirmación de borrado con conteo | RF-28–RF-33, RF-39, RF-40 |
| Modal | `components/ModalEntrenador.jsx` (nuevo) | Alta/edición, CI deshabilitado en edición, pre-chequeo de CI, validaciones inline y errores del servidor | RF-34–RF-38 |
| Paginación | `components/Paginacion.jsx` (reutilizar) | Indicador “Mostrando X–Y de Z” y límites | RF-29, RF-30 |
| Ruta | `App.jsx` (modificar) | Registrar `/entrenadores` | RF-28 |
| Menú | `components/Sidebar.jsx` (modificar) | Añadir ítem “Entrenadores” (icono `UserCheck`) | RF-28 |
| Utilidades | `utils/textUtils.js` (reutilizar) | Normalización para búsqueda visual | RF-31 |
| Estilos | `pages/ListadoAtletas.css` y `components/ModalAtleta.css` (reutilizar) | Tabla, toolbar, botones, overlay y errores; sin rediseño | RF-29, RF-34, RF-39 |

## 3. Modelo de datos y contratos

### 3.1 Esquema existente (sin cambios)

- `entrenador`: `ci_entren varchar(11)` PK, `nombre_entren varchar(100) NOT NULL`, `apellidos_entren varchar(100) NOT NULL`, `direccion_entren varchar(200)`; checks `check_ci_entren_numeros` (`^[0-9]{11}$`), `check_nombre_entren`/`check_apellidos_entren` (2–50 letras y espacios), `check_entrenador_nombre`/`check_entrenador_apellidos` (no vacío).
- `inscripcion.ci_entren varchar(11)` nullable, FK `inscripcion_ci_entren_fkey → entrenador(ci_entren)` sin cascada.
- **No hay trigger específico** para `entrenador`. El borrado se implementa desasignando (`ci_entren = NULL`) y luego eliminando.
- Datos existentes: 5 entrenadores; `75031000001` tiene inscripciones y se usará en el test de desasignación con rollback.

### 3.2 Entidad y DTOs

- `Entrenador`: `@Id @Column(name="ci_entren", length=11)`, `nombre_entren` (length 100), `apellidos_entren` (length 100), `direccion_entren` (length 200, nullable); constructor `(ci, nombre, apellidos, direccion)`.
- `EntrenadorRequestDTO`: `{ ci, nombre, apellidos, direccion }`; `@JsonIgnoreProperties(ignoreUnknown = true)`.
- `EntrenadorResponseDTO`: `{ ci, nombre, apellidos, direccion, inscripcionesAsociadas }`.
- `PaginaEntrenadoresDTO`: `{ content: EntrenadorResponseDTO[], page, size, totalElements, totalPages }`.
- Las longitudes de `@Column` deben coincidir con la BD para que `ddl-auto=update` no intente alterar el esquema.

### 3.3 Contrato de API

| Método | Ruta | Respuesta | RF |
|---|---|---|---|
| GET | `/api/entrenadores?page=&size=&busqueda=` | `200` con `PaginaEntrenadoresDTO` | RF-01–RF-09 |
| GET | `/api/entrenadores/{ci}` | `200` con `EntrenadorResponseDTO` o `404` `{mensaje}` | RF-11, RF-27 |
| POST | `/api/entrenadores` | `200` con `EntrenadorResponseDTO` | RF-12, RF-13 |
| PUT | `/api/entrenadores/{ci}` | `200` con `EntrenadorResponseDTO`; `ci` del body ignorado | RF-14, RF-15 |
| DELETE | `/api/entrenadores/{ci}` | `204`; `404` con `{mensaje}` | RF-16, RF-17 |

- `page` base 0 y `size` 10 por defecto; vacíos usan el valor por defecto; no numéricos, negativos, decimales o fuera de rango responden `400` con `Los parámetros de paginación no son válidos.` (RF-02–RF-04).
- Orden determinista: `apellidos → nombre → ci`, ascendente (RF-05).
- Búsqueda parcial sobre CI, nombre y apellidos, sin acentos ni mayúsculas, con `ñ`→`n` y `ü`→`u`; vacía o solo espacios no filtra (RF-06, RF-07).
- El CI de ruta se normaliza con trim; formato distinto de 11 dígitos o inexistente responde `404` (RF-11, RF-14, RF-16, RF-17).
- `inscripcionesAsociadas` se obtiene con un `COUNT` sobre `inscripcion` por `ci_entren` (RF-11, RF-39).
- Contrato de error `{ "mensaje": "..." }` con los textos exactos de la spec (RF-25).

### 3.4 Orden de validación

| Caso | Orden | RF |
|---|---|---|
| Alta | body → CI obligatorio → 11 dígitos → fecha válida/no futura → CI duplicado → nombre → apellidos → dirección | RF-12, RF-19–RF-24 |
| Edición | existencia del entrenador (404) → body → nombre → apellidos → dirección | RF-14, RF-19–RF-24 |
| Consulta/pre-chequeo | formato del CI de ruta (11 dígitos) → existencia (404 = libre) | RF-11, RF-27 |
| Borrado | existencia (404) → desasignar inscripciones → eliminar → `204` | RF-16–RF-18 |

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | Entidad `Entrenador` plana y DTO de respuesta plano | Devolver la entidad o crear relaciones anidadas | La tabla no tiene FK salientes; el DTO desacopla persistencia y respuesta |
| D2 | `EntrenadorService` como capa de negocio | Controlador usando repositorios directamente | Aísla validación, desasignación, conteo y paginación; facilita tests |
| D3 | `EntrenadorRequestDTO` con `ignoreUnknown=true` | Bindear la entidad | Permite ignorar campos desconocidos y el `ci` del body en PUT |
| D4 | `ValidadorEntrenador` dedicado con `Clock` inyectable | Bean Validation sobre el DTO | El orden, el primer mensaje y la fecha no futura se prueban de forma determinista |
| D5 | Convención de siglo del CI igual que el ID de atleta: `20YY` si no es futuro, si no `19YY` | Interpretar `YY` siempre como `20YY` | Resuelve la duda abierta y garantiza “fecha válida y no futura” coherente con Atletas |
| D6 | Desasignar con `UPDATE inscripcion SET ci_entren = NULL` vía consulta nativa en el repositorio | Crear una entidad `Inscripcion` o cascada | No hay entidad de inscripción; evita ampliar el modelo y respeta la BD |
| D7 | Contar inscripciones con `SELECT COUNT(*)` nativo | Cargar las inscripciones y contar en memoria | Evita traer filas y mantiene el contrato `inscripcionesAsociadas` |
| D8 | Borrado atómico: desasignar y eliminar en una sola transacción | Desasignar en una transacción y eliminar en otra | RF-18 exige que un fallo conserve entrenador y asignaciones |
| D9 | Pre-chequeo de CI reutilizando `GET /api/entrenadores/{ci}` | Endpoint nuevo de existencia | La spec define `200` = existe y `404` = libre |
| D10 | `page`/`size` como `String` con parseo controlado | `int` con `@Min/@Max` y `defaultValue` | Distingue vacío (default) de inválido y emite el mensaje exacto |
| D11 | Reutilizar `BusquedaNormalizada` y `translate(lower(...))` | Duplicar la normalización | Consistencia con Atletas/Ciudades/Sedes |
| D12 | Búsqueda solo por CI, nombre y apellidos | Incluir dirección | RF-06 enumera esos tres campos; la dirección queda fuera |
| D13 | Nombre y apellidos solo letras (incluidas acentuadas, `ñ`, `ü`) y espacios | Permitir guiones o apóstrofos | Coincide con los checks `check_nombre_entren`/`check_apellidos_entren` |
| D14 | Dirección opcional: trim, vacía→ausente, máximo 200 | Exigirla o imponer caracteres | La BD la admite nula y no restringe caracteres |
| D15 | `POST`/`PUT` responden `200` con el objeto | `201 Created` | Consistencia con Atletas/Países/Ciudades/Sedes |
| D16 | Confirmación de borrado obtiene el conteo con `GET /{ci}` | Incluir el conteo en cada fila del listado | Evita un `COUNT` por fila; el contrato ya expone `inscripcionesAsociadas` |
| D17 | Reutilizar `Paginacion`, CSS de Atletas y `textUtils` | Duplicar componentes/estilos | Coherencia visual y menor mantenimiento |
| D18 | Sin cambios en `pom.xml` ni `package.json` | Añadir librerías | El stack actual cubre los requisitos |
| D19 | Mensajes exactos centralizados en validador/servicio y handler | Mensajes genéricos por código HTTP | RF-25 exige textos verificables |
| D20 | Tests de integración con BD real en transacciones con rollback | Mocks o BD de test separada | Constitución #5 y RF-43; no dejan cambios persistentes |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...`; frontend con `.test.js`/`.test.jsx` junto al módulo.

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorEntrenadorTest` | Unitario puro con `Clock` fijo | CI nulo/vacío/10/11/12/no numérico; fecha válida, inválida y futura; frontera de siglo; nombre/apellidos 1/2/50/51, sin letras, acentos/`ñ`/`ü`, guion/apóstrofo; dirección nula/vacía/200/201; primer error | RF-19–RF-24 |
| `EntrenadorServiceTest` | Unitario con repositorios mockeados | Paginación por defecto/inválida; orden delegado; consulta normalizada/404; alta válida y CI duplicado; edición con `ci` del body ignorado; borrado con desasignación y 404; conteo de inscripciones | RF-01–RF-18, RF-25–RF-27 |
| `EntrenadorControllerTest` | `@WebMvcTest` + servicio mockeado | `GET` lista/uno; `POST`/`PUT` válidos; `400` por validación/duplicado/body malformado/tipos/campos desconocidos; `404`; `DELETE` 204/404; CI de ruta normalizado | RF-01–RF-27 |
| `EntrenadorRepositoryTest` | `@DataJpaTest` con BD real y rollback | Orden apellidos→nombre→CI; búsqueda por CI/nombre/apellidos con acentos/`ñ`/`ü`; búsqueda vacía; conteo de inscripciones; `desasignarInscripciones` deja `ci_entren` en NULL | RF-05–RF-11, RF-16 |
| `EntrenadorServiceIntegrationTest` | `@DataJpaTest` + `@AutoConfigureTestDatabase(replace=NONE)`, transacción revertida | Alta/edición/consulta reales; CI duplicado; borrado de entrenador con inscripciones (`75031000001`) desasigna y elimina; borrado de entrenador temporal sin inscripciones; 404 | RF-11–RF-18 |
| `GlobalExceptionHandlerTest` | Unitario del handler | `ValidacionEntrenadorException`→400; duplicado `entrenador_pkey`; JSON malformado | RF-25, RF-26 |

Notas:
- Los tests de integración usan PostgreSQL real con `@Transactional` y rollback; no ejecutan creación/restauración ni dejan datos persistentes.
- Se importan `EntrenadorService` y `ValidadorEntrenador` con `@Import`, como en `SedeServiceIntegrationTest`.
- El borrado de `75031000001` se verifica dentro de la transacción y se revierte al finalizar.
- Se generan CIs temporales de 11 dígitos con fecha válida para evitar colisiones.

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `entrenadorApi.test.js` | `api/entrenadorApi.test.js` | Query params del listado; `obtenerEntrenador` 200/404; existencia 200/404/red; POST/PUT; `DELETE 204`; propagación de `{mensaje}` | RF-11–RF-14, RF-27, RF-36–RF-40 |
| `validacionesEntrenador.test.js` | `utils/validacionesEntrenador.test.js` | CI 10/11/12, no numérico, fecha inválida/futura, trim; nombre/apellidos 1/2/50/51, sin letras, acentos/`ñ`/`ü`, guion/apóstrofo; dirección 200/201; formulario y primer error | RF-35, RF-36 |
| `ModalEntrenador.test.jsx` | `components/ModalEntrenador.test.jsx` | Campos; precarga y CI deshabilitado en edición; alta sin precarga; validaciones inline; pre-chequeo de CI; pendiente; respuestas obsoletas; fallo de red no bloquea; duplicado `400` inline; cancelar/éxito/error; Guardar deshabilitado | RF-34–RF-38 |
| `ListadoEntrenadores.test.jsx` | `pages/ListadoEntrenadores.test.jsx` | Render y tabla; indicador de rango; navegación y límites; debounce de 500 ms, reinicio y conservación; respuestas obsoletas; recarga y retroceso tras mutaciones; `content` vacío con `totalElements>0`; estados carga/vacío/error; confirmación con CI, nombre, apellidos y conteo; 404/red/500; enlace y ruta | RF-28–RF-33, RF-39, RF-40 |
| `App.test.jsx` | Existente (modificar) | Ruta `/entrenadores` registrada y enlace en sidebar | RF-28 |
| `Sidebar` | Cubierto por `App.test.jsx` | Ítem “Entrenadores” visible | RF-28 |

Notas:
- `entrenadorApi` se mockea en el modal y en la página; `fetch` se mockea en el cliente API.
- Se reutilizan `Paginacion`, `normalizarTexto` y los CSS de Atletas.
- El modal usa `key` para reiniciar el estado entre alta y edición.

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint`, `npm run build` y `.\mvnw.cmd package` en verde (RF-45).
- Prueba manual: alta con CI inválido/duplicado, fecha futura, nombre/apellidos inválidos, dirección larga, edición con CI inmutable, pre-chequeo, borrado de `75031000001` con conteo de inscripciones (verificado en entorno de test con rollback), búsqueda y estados de UI.

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01–RF-04 | `EntrenadorController` + `EntrenadorService` + `PaginaEntrenadoresDTO` | `EntrenadorControllerTest`, `EntrenadorServiceTest` |
| RF-05–RF-10 | `EntrenadorRepository` + `EntrenadorService` | `EntrenadorRepositoryTest`, `EntrenadorServiceTest` |
| RF-11–RF-18 | `EntrenadorController` + `EntrenadorService` + `EntrenadorResponseDTO` + `EntrenadorRepository` | `EntrenadorControllerTest`, `EntrenadorServiceTest`, `EntrenadorServiceIntegrationTest`, `EntrenadorRepositoryTest` |
| RF-19–RF-24 | `ValidadorEntrenador` + `EntrenadorService` | `ValidadorEntrenadorTest`, `EntrenadorServiceTest` |
| RF-25–RF-27 | `GlobalExceptionHandler` + `EntrenadorService` + `EntrenadorController` | `EntrenadorControllerTest`, `GlobalExceptionHandlerTest`, `EntrenadorServiceTest` |
| RF-28–RF-33 | `ListadoEntrenadores.jsx` + `Paginacion.jsx` + `App.jsx` + `Sidebar.jsx` | `ListadoEntrenadores.test.jsx`, `App.test.jsx` |
| RF-34–RF-41 | `ModalEntrenador.jsx` + `validacionesEntrenador.js` + `entrenadorApi.js` + `ListadoEntrenadores.jsx` | `ModalEntrenador.test.jsx`, `validacionesEntrenador.test.js`, `entrenadorApi.test.js`, `ListadoEntrenadores.test.jsx` |
| RF-42–RF-45 | Backend, integración, frontend y build | Suites JUnit, `EntrenadorServiceIntegrationTest`, suites Vitest/RTL, comandos de verificación |

## 7. Orden de implementación

1. **Fase 0 — Contrato backend:** `Entrenador`, DTOs, `EntrenadorRepository`, `ValidacionEntrenadorException` y handler global (RF-01, RF-11–RF-14, RF-25, RF-26).
2. **Fase 1 — Validación:** `ValidadorEntrenador` con `Clock` y reutilización de `BusquedaNormalizada` (RF-06, RF-07, RF-19–RF-24).
3. **Fase 2 — Servicio/controlador:** listado paginado, consulta, alta, edición, borrado con desasignación y conteo (RF-01–RF-18, RF-25–RF-27).
4. **Fase 3 — Cliente API y reglas UI:** `entrenadorApi.js` y `validacionesEntrenador.js` (RF-11–RF-14, RF-27, RF-35–RF-37).
5. **Fase 4 — UI:** `ModalEntrenador.jsx`, `ListadoEntrenadores.jsx`, ruta `/entrenadores` en `App.jsx` y enlace en `Sidebar.jsx` (RF-28–RF-41).
6. **Fase 5 — Tests JUnit, integración y Vitest/RTL** (RF-42–RF-44).
7. **Fase 6 — Verificación:** tests, lint, builds y casos manuales (RF-45).

## 8. Riesgos y supuestos

- **Convención de siglo del CI:** se resuelve como en Atletas (`20YY` si `20YY` no supera el año actual; si no, `19YY`), lo que hace la fecha no futura.
- **Búsqueda del listado:** solo CI, nombre y apellidos; la dirección no se busca (RF-06).
- **Edad del entrenador:** no se exige edad mínima ni máxima; solo que la fecha del CI sea válida y no futura.
- **Dirección heredada >200:** es imposible porque `varchar(200)` no la admitiría; no requiere tratamiento especial.
- **Desasignación:** cambia el histórico de las inscripciones (queda `ci_entren` nulo), aceptado por la spec; el borrado es atómico.
- **Borrado concurrente con una nueva inscripción:** puede provocar una violación de FK; queda fuera de alcance y el handler no expone SQL. La transacción revierte la desasignación.
- **`ddl-auto=update`:** las anotaciones `@Column` deben replicar exactamente nombres, longitudes y nulabilidad para que Hibernate no altere el esquema.
- **Dependencia de nombres de BD:** la consulta nativa usa `inscripcion.ci_entren`; son nombres existentes y no se modifican.
- **Altas concurrentes con el mismo CI:** el duplicado concurrente lo decide la PK; se acepta como fuera de alcance.
- **Sin cambios** en esquema, datos, triggers, `pom.xml`, `package.json`, `/legacy` ni autenticación.
