# Plan de Implementación — 04 CRUD de Ciudades

## 1. Resumen y principios

- Se implementa el CRUD completo de ciudades en **backend (autoridad de validación)** y **frontend (página `/ciudades` y realimentación)**, reutilizando el patrón consolidado de Atletas y Países.
- Se respeta la Constitución: validación en servidor (art. 6), errores JSON `{mensaje}` en español sin SQL ni stacktraces (art. 7), BD intocable (art. 5), tests obligatorios (art. 8), lint/build/tests en verde (arts. 9-10) y sin copiar `/legacy` (art. 11).
- No se modifica el esquema, los datos, los triggers ni los scripts de la BD. La unicidad de nombre por país y la existencia de país se validan en la aplicación.
- La paginación y búsqueda se resuelven en servidor (patrón Atletas), mientras que la verificación de duplicados se expone con endpoints específicos de pre-chequeo.
- **Nota sobre Constitución #7:** ya contempla `400`, `404` y `204`; no requiere edición. El punto 12 del alcance de la spec se cumple por verificación, no por cambio de archivo.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Modelo | `model/Ciudad.java` (nuevo) | Entidad `CIUDAD` con `id`, `nombre` y `@ManyToOne Pais`; sin cambios de esquema | — |
| DTO de entrada | `DTO/CiudadRequestDTO.java` (nuevo) | Deserializar `{id, nombre, idPais}`; ignorar campos desconocidos y el `id` del body en edición | RF-11, RF-12, RF-20 |
| DTO de salida | `DTO/CiudadResponseDTO.java` (nuevo) | Contrato plano `{id, nombre, idPais, nombrePais}` | RF-10, RF-11, RF-12 |
| DTO de página | `DTO/PaginaCiudadesDTO.java` (nuevo) | `content`, `page`, `size`, `totalElements`, `totalPages` | RF-01, RF-07, RF-08 |
| DTO de unicidad | `DTO/UnicidadCiudadDTO.java` (nuevo) | Respuesta `{ "existe": true|false }` | RF-22 |
| Validador | `service/ValidadorCiudad.java` (nuevo) | ID 3–5 A-Z, nombre 2–100 con colapso de espacios, al menos una letra y caracteres permitidos, país 3 A-Z | RF-14, RF-15, RF-16, RF-18, RF-23 |
| Servicio | `service/CiudadService.java` (nuevo) | Listado paginado, consulta, alta, edición, borrado, pre-chequeos, unicidad por país y traducción de FK | RF-01–RF-24 |
| Controlador | `controller/CiudadController.java` (nuevo) | Endpoints REST; normaliza ID de ruta y delega en el servicio | RF-01–RF-13, RF-22–RF-24 |
| Repositorio | `repository/CiudadRepository.java` (nuevo) | Paginado con orden país→ciudad→ID, búsqueda normalizada, unicidad por país | RF-05–RF-08, RF-17, RF-22 |
| Búsqueda compartida | `service/BusquedaNormalizada.java` (nuevo) | Patrón `LIKE` sin acentos ni mayúsculas; refactor mínimo de `AtletaService` para reutilizarlo | RF-06 |
| Excepciones | `exceptions/ValidacionCiudadException.java` (nuevo) + `RecursoNoEncontradoException` y `ParametrosInvalidosException` (reutilizar) | 400 de validación/negocio y 404 de recurso inexistente | RF-04, RF-10, RF-13, RF-19–RF-23 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | Mapear `ValidacionCiudadException`→400; mapear `ciudad_pkey` duplicado y FK de sede como respaldo | RF-19, RF-20, RF-21 |
| Países | `repository/PaisRepository.java` (reutilizar) | Verificar existencia del país y obtener `nombrePais` | RF-16, RF-23 |

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API | `api/ciudadApi.js` (nuevo) | Listado paginado, consulta, pre-chequeo de ID, unicidad, alta, edición y borrado; propaga `{mensaje}` | RF-10–RF-13, RF-22–RF-24, RF-28–RF-37 |
| Reglas puras | `utils/validacionesCiudad.js` (nuevo) | ID 3–5 A-Z, nombre 2–100 con letra y caracteres permitidos, país 3 A-Z, trim, colapso de espacios y normalización | RF-33–RF-35 |
| Página | `pages/ListadoCiudades.jsx` (nuevo) | Tabla ID/Nombre/País/Acciones, paginación real, búsqueda con debounce, estados y recarga tras mutaciones | RF-25–RF-30, RF-37, RF-39 |
| Modal | `components/ModalCiudad.jsx` (nuevo) | Alta/edición, selector de países con carga/error/reintento, validaciones inline y pre-chequeos | RF-31–RF-39 |
| Paginación | `components/Paginacion.jsx` (reutilizar) | Indicador “Mostrando X–Y de Z” y límites de navegación | RF-26, RF-27 |
| Ruta | `App.jsx` (modificar) | Registrar `/ciudades` | RF-25 |
| Menú | `components/Sidebar.jsx` (modificar) | Añadir ítem “Ciudades” con icono de edificio/ciudad | RF-25 |
| Utilidades | `utils/textUtils.js` (reutilizar) | Normalización para búsqueda visual | RF-28 |
| Estilos | `pages/ListadoAtletas.css` y `components/ModalAtleta.css` (reutilizar) | Tabla, toolbar, botones, overlay y errores; sin rediseño | RF-26, RF-31, RF-39 |

## 3. Modelo de datos y contratos

### 3.1 Esquema existente (sin cambios)

- `ciudad`: `id_ciudad varchar(5)` PK, `nombre_ciudad varchar(100) NOT NULL`, `id_pais varchar(3) NOT NULL`, `check_ciudad_nombre` (no vacío), FK `ciudad_id_pais_fkey → pais(id_pais)`.
- `sede`: FK `sede_id_ciudad_fkey → ciudad(id_ciudad)`; es la única dependencia de borrado.
- `competencia`: FK `competencia_id_sede_fkey → sede(id_sede)`; se conserva indirectamente.
- **No hay trigger específico** para `ciudad`; el borrado se apoya en la FK de `sede`.
- Datos existentes con IDs de 3–4 letras (`HAB`, `SCU`, `CDMX`, `MAD`, `BCN`, `GDL`) son válidos.

### 3.2 Entidad y DTOs

- `Ciudad`: `@Id id_ciudad`, `nombre_ciudad`, `@ManyToOne Pais` con `@JoinColumn(name = "id_pais")`.
- `CiudadRequestDTO`: `{ id, nombre, idPais }`; `@JsonIgnoreProperties(ignoreUnknown = true)`.
- `CiudadResponseDTO`: `{ id, nombre, idPais, nombrePais }`.
- `PaginaCiudadesDTO`: `{ content: CiudadResponseDTO[], page, size, totalElements, totalPages }`.
- `UnicidadCiudadDTO`: `{ existe }`.

### 3.3 Contrato de API

| Método | Ruta | Respuesta | RF |
|---|---|---|---|
| GET | `/api/ciudades?page=&size=&busqueda=` | `200` con `PaginaCiudadesDTO` | RF-01–RF-09 |
| GET | `/api/ciudades/{id}` | `200` con `CiudadResponseDTO` o `404` `{mensaje}` | RF-10, RF-24 |
| POST | `/api/ciudades` | `200` con `CiudadResponseDTO` | RF-11 |
| PUT | `/api/ciudades/{id}` | `200` con `CiudadResponseDTO`; `id` del body ignorado | RF-12 |
| DELETE | `/api/ciudades/{id}` | `204` o `404`/`400` con `{mensaje}` | RF-13, RF-21 |
| GET | `/api/ciudades/unicidad?nombre=&idPais=&idExcluir=` | `200` con `{existe}` | RF-22, RF-23 |

- `page` base 0 y `size` 10 por defecto; vacíos usan el valor por defecto; no numéricos, negativos o fuera de rango responden `400` con `Los parámetros de paginación no son válidos.` (RF-02–RF-04).
- Orden determinista: `ORDER BY pais.nombre ASC, ciudad.nombre ASC, ciudad.id ASC` (RF-05).
- Búsqueda parcial sobre ID de ciudad, nombre de ciudad y nombre de país, sin acentos ni mayúsculas; no busca por ID de país (RF-06).
- El ID de ruta se normaliza con trim y mayúsculas; formato inválido o inexistente responde `404` (RF-10, RF-12, RF-13).
- Contrato de error uniforme `{ "mensaje": "..." }` (RF-19).

### 3.4 Orden de validación

| Caso | Orden | RF |
|---|---|---|
| Alta | body presente → ID obligatorio/formato → ID duplicado → nombre obligatorio/longitud/caracteres/letra → país obligatorio/formato/existencia → nombre duplicado en el país | RF-11, RF-14–RF-18 |
| Edición | existencia de la ciudad (404) → body → nombre → país → nombre duplicado excluyendo la propia ciudad | RF-12, RF-14–RF-18 |
| Pre-chequeo de nombre | nombre válido → país válido/existente → existencia de `idExcluir` si se envía → unicidad | RF-22, RF-23 |
| Borrado | existencia (404) → borrado → traducción de FK de sedes (400) | RF-13, RF-21 |

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | Crear entidad `Ciudad` y DTO plano de respuesta con `idPais`/`nombrePais` | Devolver la entidad con `pais` anidado | El contrato exige campos planos; el DTO desacopla persistencia y respuesta |
| D2 | `CiudadService` como capa de negocio | Controlador usando repositorios directamente | Aísla unicidad, normalización, orden de validación y traducción de FK; facilita tests |
| D3 | `CiudadRequestDTO` con `ignoreUnknown=true` | Bindear `Ciudad` o fallar ante campos extra | La spec exige ignorar campos desconocidos y el `id` del body en edición |
| D4 | `ValidadorCiudad` dedicado con orden explícito | Bean Validation sobre el DTO | El orden determinista, el primer mensaje, el colapso de espacios y las reglas de nombre se prueban mejor en un validador |
| D5 | Unicidad por país con JPQL `translate(lower(...))` | Restricción `UNIQUE` o extensión `unaccent` | BD intocable; `translate` ya se usa en Atletas/Países y no altera el esquema |
| D6 | País validado con `PaisRepository.findById` antes de persistir | Confiar en la FK `ciudad_id_pais_fkey` | Permite responder `El país indicado no existe.` en español y respetar el orden de validación |
| D7 | Borrado delegado a la FK y traducción de la excepción | Pre-chequeo con `SedeRepository.count` o cascada | La FK es la autoridad; el pre-chequeo duplica la regla y añade carrera; cascada está fuera de alcance |
| D8 | Detectar `sede_id_ciudad_fkey`/“sedes asociadas” en la causa de la excepción | Dejar que `DataIntegrityViolationException` devuelva 400 genérico | RF-21 exige el mensaje específico y conservar la fila |
| D9 | Parámetros `page`/`size` como `String` y parseo controlado | `int` con `@Min/@Max` y `defaultValue` | Permite distinguir vacío (default) de inválido y emitir el mensaje exacto `Los parámetros de paginación no son válidos.` |
| D10 | Extraer `BusquedaNormalizada` y reutilizarla en `AtletaService` | Duplicar `construirPatron` en `CiudadService` | Evita divergencia entre búsquedas y mantiene una sola regla de normalización |
| D11 | Pre-chequeo de ID reutilizando `GET /api/ciudades/{id}` | Endpoint nuevo de existencia | La spec lo define así; `200` = existe y `404` = libre |
| D12 | Endpoint dedicado `GET /api/ciudades/unicidad` | Filtrar el listado paginado por nombre y país | Evita cargar páginas y da una respuesta booleana estable y testeable |
| D13 | País editable aunque la ciudad tenga sedes | Bloquear el cambio de país si hay sedes | RF-16 lo permite explícitamente; las sedes siguen apuntando a la ciudad |
| D14 | ID de ruta inválido responde `404` | Responder `400` por formato | RF-10/RF-13 lo definen como inexistente a efectos de ruta |
| D15 | Normalización de nombre con trim y colapso de espacios en backend y frontend | Normalizar solo en la UI | El servidor es la autoridad; la UI da feedback inmediato |
| D16 | `ModalCiudad` carga el catálogo de países por sí mismo | Cargarlo en `ListadoCiudades` y pasarlo como prop | RF-38 exige estados de carga/error/reintento dentro del selector y el modal controla su propio ciclo |
| D17 | Reutilizar `Paginacion`, `ListadoAtletas.css`, `ModalAtleta.css` y `normalizarTexto` | Crear componentes/estilos/utilidades duplicadas | Coherencia visual y menor mantenimiento |
| D18 | `POST`/`PUT` responden `200` con el objeto | `201 Created` en el alta | Consistencia con Atletas/Países y con el contrato esperado por el frontend |
| D19 | Sin cambios en `pom.xml` ni `package.json` | Añadir librerías de validación o UI | El stack actual cubre los requisitos |
| D20 | Constitución #7 se verifica, no se edita | Reescribirla para añadir 404/204 | Ya contempla `404` y `204`; editarla sería un cambio innecesario |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...` (Maven); frontend con `.test.js`/`.test.jsx` junto al módulo.

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorCiudadTest` | Unitario puro | ID nulo/vacío/2/3/5/6/minúsculas/no letras/trim/mayúsculas; nombre nulo/vacío/1/2/100/101, sin letra, caracteres inválidos, acentos/`ñ`/`ü`, colapso de espacios; país nulo/2/3/4/minúsculas; primer mensaje | RF-14–RF-18, RF-23 |
| `CiudadServiceTest` | Unitario con repositorios mockeados | Paginación por defecto/inválida; orden delegado; consulta normalizada/404; alta válida, ID duplicado, nombre duplicado por país, nombre permitido en otro país, país inexistente; edición con cambio de país, exclusión de la propia ciudad e `id` del body ignorado; borrado exitoso/404/FK traducida; unicidad válida/duplicada/excluida/`idExcluir` inexistente | RF-01–RF-24 |
| `CiudadControllerTest` | `@WebMvcTest` + servicio mockeado | `GET` lista/uno; `POST`/`PUT` válidos; `400` por validación/duplicado/body malformado/tipos incorrectos/campos desconocidos; `404`; `DELETE` 204/404/400; ID de ruta normalizado e ignorado en body; `GET /unicidad` | RF-01–RF-24 |
| `CiudadRepositoryTest` | `@DataJpaTest` con BD real y rollback | Orden país→ciudad→ID; búsqueda por ID/nombre/país con acentos y texto vacío; unicidad por país sin mayúsculas/acentos; exclusión del propio ID | RF-05–RF-08, RF-17, RF-22 |
| `CiudadServiceIntegrationTest` | `@DataJpaTest` + BD real, transacción revertida | Alta/edición/consulta reales; unicidad por país; borrado de ciudad temporal sin sedes → 204; borrado de `HAB` (tiene sede `COLHB`) → mensaje de sedes y registro intacto; ID inexistente → 404 | RF-10–RF-13, RF-17, RF-21 |
| `GlobalExceptionHandlerTest` | Unitario del handler (opcional) | `ValidacionCiudadException`→400, `RecursoNoEncontradoException`→404, duplicado `ciudad_pkey` y FK de sede como respaldo | RF-19–RF-21 |

Notas:
- Las pruebas de integración usan PostgreSQL real con rollback; no ejecutan creación/restauración ni alteran datos permanentes.
- El caso de borrado bloqueado usa una transacción `REQUIRES_NEW` como en `PaisServiceIntegrationTest`.
- Se cubre búsqueda con datos reales (`Ciudad de México`, `Barcelona`, etc.).

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `ciudadApi.test.js` | `api/ciudadApi.test.js` | Query params de listado; `obtenerCiudad` 200/404; pre-chequeo `200/404/red`; unicidad con y sin `idExcluir`; POST/PUT y `DELETE 204`; propagación de `{mensaje}` | RF-10–RF-13, RF-22–RF-24, RF-28, RF-29, RF-34–RF-37 |
| `validacionesCiudad.test.js` | `utils/validacionesCiudad.test.js` | ID 2/3/5/6, minúsculas, no letras, trim→mayúsculas; nombre 1/2/100/101, sin letra, acentos/`ñ`/`ü`, guion/apóstrofo/punto, colapso de espacios; país 2/3/4 y obligatorio; formulario y primer error | RF-33–RF-35 |
| `ModalCiudad.test.jsx` | `components/ModalCiudad.test.jsx` | Carga/error/reintento/sin países; precarga e ID deshabilitado en edición; alta sin país preseleccionado; validaciones inline; pre-chequeo de ID y nombre; estado pendiente; respuestas obsoletas; fallo de red no bloquea; duplicados 400 inline; cancelar/éxito/error; Guardar deshabilitado | RF-31–RF-39 |
| `ListadoCiudades.test.jsx` | `pages/ListadoCiudades.test.jsx` | Render y tabla; indicador de rango; navegación y límites; debounce de 500 ms, reinicio a página 0, conservación y respuestas obsoletas; recarga y retroceso tras mutaciones; `content` vacío con `totalElements>0`; estados carga/vacío/error; confirmación de borrado; bloqueo por sedes/404/error genérico; enlace y ruta | RF-25–RF-30, RF-37, RF-39 |
| `Paginacion.test.jsx` | Existente | Sin cambios; se apoya en el componente probado | RF-26, RF-27 |

Notas:
- Componentes con `ciudadApi` mockeado y `paisApi.obtenerPaises` mockeado; cliente con `global.fetch` mockeado.
- `ListadoCiudades` reutiliza `normalizarTexto` y `Paginacion`; `ModalCiudad` usa `key` para reiniciar estado entre alta/edición.

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y builds de backend/frontend en verde (RF-43).
- Prueba manual: alta con ID inválido/duplicado, nombre inválido/duplicado con acentos, cambio de país en edición, pre-chequeos, borrado de `HAB` (bloqueado por sede), borrado de ciudad temporal, búsqueda y estados de UI.

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01–RF-04 | `CiudadController` + `CiudadService` + `PaginaCiudadesDTO` | `CiudadControllerTest`, `CiudadServiceTest` |
| RF-05–RF-08 | `CiudadRepository` + `CiudadService` | `CiudadRepositoryTest`, `CiudadServiceTest` |
| RF-09 | Handler + DTOs | `CiudadControllerTest` |
| RF-10–RF-13 | `CiudadController` + `CiudadService` | `CiudadControllerTest`, `CiudadServiceIntegrationTest` |
| RF-14–RF-18 | `ValidadorCiudad` + `CiudadService` | `ValidadorCiudadTest`, `CiudadServiceTest` |
| RF-19–RF-21 | `GlobalExceptionHandler` + `CiudadService` | `CiudadControllerTest`, `CiudadServiceIntegrationTest` |
| RF-22–RF-24 | `CiudadController` + `CiudadService` + `ciudadApi.js` | `CiudadControllerTest`, `CiudadServiceTest`, `ciudadApi.test.js` |
| RF-25–RF-30 | `ListadoCiudades.jsx` + `Paginacion.jsx` + `App.jsx` + `Sidebar.jsx` | `ListadoCiudades.test.jsx` |
| RF-31–RF-36 | `ModalCiudad.jsx` + `validacionesCiudad.js` + `ciudadApi.js` | `ModalCiudad.test.jsx`, `validacionesCiudad.test.js`, `ciudadApi.test.js` |
| RF-37–RF-39 | `ListadoCiudades.jsx` + `ModalCiudad.jsx` | `ListadoCiudades.test.jsx`, `ModalCiudad.test.jsx` |
| RF-40 | Backend | Suites JUnit anteriores |
| RF-41 | Integración BD real | `CiudadRepositoryTest`, `CiudadServiceIntegrationTest` |
| RF-42 | Frontend | Suites Vitest/RTL anteriores |
| RF-43 | Configuración/build | `mvnw test`, `npm run test:run`, `lint` y builds |

## 7. Orden de implementación

1. **Fase 0 — Contrato backend:** `Ciudad`, DTOs, `CiudadRepository`, `ValidacionCiudadException` y manejador global (RF-01, RF-10–RF-13, RF-19, RF-20, RF-22).
2. **Fase 1 — Validación:** `ValidadorCiudad` y `BusquedaNormalizada` (RF-06, RF-14–RF-18, RF-23).
3. **Fase 2 — Servicio/controlador:** listado paginado, consulta, alta, edición, borrado y unicidad; traducción de FK y mensajes de paginación (RF-01–RF-24).
4. **Fase 3 — Cliente API y reglas UI:** `ciudadApi.js` y `validacionesCiudad.js` (RF-10–RF-13, RF-22–RF-24, RF-33–RF-37).
5. **Fase 4 — UI:** `ListadoCiudades.jsx`, `ModalCiudad.jsx`, ruta `/ciudades` y enlace en sidebar (RF-25–RF-39).
6. **Fase 5 — Tests JUnit, integración y Vitest/RTL** (RF-40–RF-42).
7. **Fase 6 — Verificación:** tests, lint, builds y casos manuales (RF-43).

## 8. Riesgos y supuestos

- **Mensaje de FK de PostgreSQL:** el error de `sede_id_ciudad_fkey` puede venir en inglés si el servidor no está localizado. El servicio debe inspeccionar la causa por nombre de constraint (`sede_id_ciudad_fkey`) además del texto “sedes asociadas”; si no coincide, se relanza y el handler responde error genérico sin exponer SQL.
- **Unicidad de nombre:** no la impone la BD; dos altas simultáneas podrían colisionar. Se acepta y documenta como fuera de alcance, igual que en Países.
- **Datos existentes:** los IDs de 3–4 letras son válidos; no se migran ni corrigen duplicados preexistentes.
- **Borrado con sedes:** `HAB` tiene sede; no se elimina ni reasigna. La UI muestra el mensaje del servidor.
- **Cambio de país:** se permite aunque haya sedes; no se actualiza la jerarquía porque las sedes dependen de la ciudad, no del país directamente.
- **Pre-chequeos:** son orientativos; el backend sigue siendo la autoridad y un fallo de red no bloquea el guardado.
- **Sin cambios** en `/legacy`, autenticación, sedes, competencias ni otras entidades fuera del alcance.
- **Constitución #7:** ya permite 404/204; no se edita.
