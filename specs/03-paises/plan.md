# Plan de Implementación — 03 CRUD de Países

## 1. Resumen y principios

- Se implementa el CRUD completo de países en **backend (autoridad de validación)** y **frontend (página `/paises` y retroalimentación)**, reutilizando el patrón ya establecido por atletas.
- Se respeta la constitución: validación en servidor (art. 6), errores JSON `{mensaje}` en español sin SQL ni stacktraces (art. 7), BD intocable (art. 5), tests obligatorios (art. 8), lint/build/tests en verde (arts. 9-10) y sin copiar `/legacy` (art. 11).
- No se modifica el esquema, los datos ni los triggers de la BD. No se pagina ni se busca en servidor: `GET /api/paises` sigue devolviendo el array completo ordenado para no romper el select del modal de atletas.
- `id_pais` es `varchar(255)` en la BD y solo exige nombre no vacío; la aplicación impone reglas más estrictas (ID de 3 letras, nombre 2–100 y caracteres permitidos). Se acepta como política de validación.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| DTO de entrada | `dto/PaisRequestDTO.java` (nuevo) | Deserializar `{id, nombre}`; `id` ignorado conceptualmente en edición; tolerante a campos extra | RF-04, RF-09, RF-11, RF-17 |
| Validador | `service/ValidadorPais.java` (nuevo) | Reglas de ID (solo alta), nombre, trim, mayúsculas y **orden determinista** | RF-05, RF-07, RF-16, RF-18, RF-19 |
| Servicio | `service/PaisService.java` (nuevo) | Orquesta listado, consulta, alta, edición y borrado; unicidad de ID/nombre; ID de ruta; traducción de dependencias | RF-01–RF-15, RF-18, RF-20 |
| Controlador | `controller/PaisController.java` (modificar) | `GET` lista/uno, `POST`, `PUT`, `DELETE`; delega en el servicio y usa el ID de ruta | RF-01–RF-04, RF-09–RF-15 |
| Repositorio | `repository/PaisRepository.java` (modificar) | Listado ordenado por nombre; existencia; unicidad de nombre normalizada (sin acentos/mayúsculas) | RF-01, RF-06, RF-08, RF-10, RF-12–RF-15 |
| Excepciones | `exceptions/ValidacionPaisException.java` (nuevo) + `RecursoNoEncontradoException` (reutilizar) | Señalar 400 de validación/negocio y 404 de recurso inexistente | RF-06, RF-08, RF-10, RF-13–RF-17 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | Mapear `ValidacionPaisException`→400; mapear `pais_pkey` duplicado a mensaje en español; conservar JSON uniforme | RF-06, RF-08, RF-14–RF-17, RF-20 |
| Modelo | `model/Pais.java` | Sin cambios de esquema; se mantiene `id`/`nombre` | — |
| Repositorio atletas | `repository/AtletaRepository.java` | Sin cambios obligatorios; la dependencia de atletas la valida el trigger (alternativa: pre-chequeo, ver D6) | RF-14 |
| Build | `pom.xml` | Sin dependencias nuevas: ya hay `starter-web`, `starter-data-jpa`, `starter-validation` y test | RF-37 |

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API | `api/paisApi.js` (modificar) | `obtenerPaises`, `obtenerPais`, `guardarPais` (POST/PUT), `eliminarPais`; propagar `{mensaje}` del servidor | RF-22–RF-24, RF-31–RF-33 |
| Reglas puras | `utils/validacionesPais.js` (nuevo) | ID 3 letras A-Z, nombre 2–100 y caracteres permitidos, trim, mayúsculas, orden y normalización del formulario | RF-28, RF-30, RF-34 |
| Página | `pages/ListadoPaises.jsx` (nuevo) | Tabla ID/nombre/acciones, búsqueda local sin mayúsculas ni acentos, estados carga/vacío/error, confirmación de borrado y recarga | RF-21–RF-27, RF-32–RF-34 |
| Modal | `components/ModalPais.jsx` (nuevo) | Alta/edición, errores inline, “Guardar” deshabilitado, ID de solo lectura en edición, error del servidor sin cerrar | RF-27–RF-31 |
| Estilos | `pages/ListadoAtletas.css` y `components/ModalAtleta.css` (reutilizar) | Reutiliza clases de tabla, toolbar, botones, overlay y errores; sin rediseño | RF-21, RF-22, RF-34 |
| Ruta | `App.jsx` (modificar) | Registrar `/paises` | RF-21 |
| Menú | `components/Sidebar.jsx` (modificar) | Añadir ítem “Países” (icono `Globe`) | RF-21 |
| Normalización | `utils/textUtils.js` (reutilizar) | Búsqueda local con `normalizarTexto` existente | RF-26 |
| Build | `frontend/package.json` | Sin cambios: `dev/build/lint/test/test:run/test:coverage` ya existen | RF-36, RF-37 |

## 3. Modelo de datos y contratos

- **Sin cambios de esquema.** Tablas implicadas:
  - `pais`: `id_pais` (PK, `varchar(255)`), `nombre_pais` (`NOT NULL`), `check_pais_nombre` (no vacío).
  - `atleta`: FK `id_pais → pais(id_pais)` (dependencia de borrado).
  - `ciudad`: FK `id_pais → pais(id_pais)` (dependencia de borrado).
  - Trigger `trigger_check_pais_dependencias` (`BEFORE DELETE`): comprueba **atletas y luego ciudades**; si hay ambas, prevalece atletas.
- **Contrato de entrada** (`POST`/`PUT`):

  ```json
  { "id": "CUB", "nombre": "Cuba" }
  ```

  En `PUT /api/paises/{id}` el `id` del body se **ignora**; manda el de la ruta.
- **Contrato de salida:** `GET` lista devuelve `[{ "id": "...", "nombre": "..." }]` ordenado por nombre ascendente; `GET/{id}`, `POST` y `PUT` devuelven un país; `DELETE` devuelve `204`.
- **Contrato de error:** `{ "mensaje": "<texto en español>" }`; `400` para validación, duplicados, body malformado y dependencias; `404` para consulta/edición/borrado de ID inexistente.
- **Reglas y orden determinista:**

| Orden | Campo | Regla | RF |
|---|---|---|---|
| 1 | ID (solo alta) | No nulo/vacío; tras trim y mayúsculas, exactamente 3 letras `A-Z`; luego `existsById` → 400 si duplicado | RF-05, RF-06, RF-18, RF-19 |
| 2 | Nombre (alta y edición) | No nulo/vacío; tras trim 2–100; letras (acentuadas, `ñ`, `ü`), espacios, guiones, apóstrofos y puntos; luego unicidad sin acentos/mayúsculas (excluyendo el propio país en edición) | RF-07, RF-08, RF-18, RF-19 |
| 3 | Edición | El ID de ruta debe existir (404) y es inmutable; no se valida formato ni unicidad del ID del body | RF-09–RF-11 |
| 4 | Borrado | 404 si no existe; si el trigger rechaza, se traduce a 400 con el mensaje exacto de atletas o ciudades | RF-12–RF-15 |

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | Crear `PaisService` como capa de negocio | Controlador usando `PaisRepository` directamente | Aísla unicidad, normalización y traducción de dependencias; permite tests unitarios sin contexto web (mismo patrón que atletas) |
| D2 | DTO `PaisRequestDTO` + `@JsonIgnoreProperties(ignoreUnknown=true)` | Bindear la entidad `Pais` en el body | Permite ignorar el `id` del body en edición y controlar el contrato sin acoplar la entidad |
| D3 | `ValidadorPais` dedicado con orden explícito | Anotaciones Bean Validation sobre el DTO | El orden determinista, el primer mensaje, trim/mayúsculas y el carácter semántico del ID se expresan mejor y son testeables en un validador |
| D4 | Unicidad de nombre con JPQL `function('translate', lower(...))` | Restricción `UNIQUE` en PostgreSQL / `unaccent` | La BD es intocable (art. 5); `unaccent` requiere extensión; `translate` ya se usa en `AtletaRepository` y no altera el esquema |
| D5 | Comprobación de duplicado de nombre en servicio, excluyendo el propio ID | Confiar solo en la PK | La BD no impone unicidad de nombre; se valida en aplicación con mensaje en español. Carrera de altas simultáneas se acepta (riesgo documentado en la spec) |
| D6 | Borrado delegado al trigger de la BD y traducción de su mensaje | Pre-chequeo de dependencias con `count`/nuevo `CiudadRepository`, o borrado en cascada | El trigger es la autoridad y respeta el orden atletas→ciudades; cascada/reasignación están fuera de alcance y el pre-chequeo duplica la regla y añade carrera |
| D7 | `ValidacionPaisException` + handler global | Reutilizar `ValidacionAtletaException` | Semántica correcta y mensajes claros; evita acoplar Países a Atletas |
| D8 | 404 con `RecursoNoEncontradoException` | `ResponseEntity.notFound()` en el controlador | Mantiene el JSON uniforme `{mensaje}` en español (art. 7) |
| D9 | `POST`/`PUT` responden `200` con el país | `201 Created` para el alta | La spec pide seguir el patrón de atletas y el frontend espera el objeto |
| D10 | `GET /api/paises` sin paginación, ordenado por nombre | Paginar o buscar en servidor | Catálogo pequeño y el modal de atletas necesita el array completo (contrato existente) |
| D11 | En edición manda el ID de ruta e ignora el del body | Permitir cambiar la PK | RF-11; evita corromper la clave y dependencias |
| D12 | Normalización trim (+ mayúsculas al ID) en backend y frontend | Normalizar solo en UI | El servidor es la autoridad (RF-19); la UI da feedback inmediato (RF-28) |
| D13 | Reutilizar `normalizarTexto`, `ListadoAtletas.css` y `ModalAtleta.css` | Crear utilidades/CSS duplicados | Mantiene coherencia visual y de búsqueda, evita divergencia y rediseño |
| D14 | ID y nombre se validan con regex explícitas en ambos lados | Validación solo en UI o solo en BD | Constitución art. 6 y RF-16/RF-20; la BD no conoce la regla de 3 letras |
| D15 | Errores de body malformado/tipos inválidos vía `HttpMessageNotReadableException` | Dejar el comportamiento por defecto de Spring | RF-17 exige 400 con `{mensaje}` en español |
| D16 | Sin dependencias nuevas en `pom.xml`/`package.json` | Añadir librerías de validación o UI | El stack actual cubre todos los requisitos |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...` (Maven); frontend con `.test.js`/`.test.jsx` junto al módulo (convención de `AGENTS.md`).

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorPaisTest` | Unitario puro | ID nulo/vacío/2/3/4/minúsculas/no letras/trim/mayúsculas; nombre nulo/vacío/1/2/100/101, acentos/`ñ`/`ü`, espacios, guion, apóstrofo, punto, caracteres inválidos, trim; **orden y primer mensaje** | RF-05, RF-07, RF-16, RF-18, RF-19 |
| `PaisServiceTest` | Unitario con repositorios mockeados | Listado ordenado delegado; consulta existente/inexistente; alta válida; ID duplicado sin sobrescritura; nombre duplicado sin acentos/mayúsculas; trim/mayúsculas; edición válida; edición inexistente; ID del body ignorado y unicidad excluyendo el propio país; borrado exitoso; borrado con atletas/ciudades/ambas mediante traducción del mensaje del trigger; borrado inexistente | RF-01–RF-15, RF-18, RF-20 |
| `PaisServiceIntegrationTest` | `@SpringBootTest` + `@Transactional` (rollback) | Alta/edición reales y consulta; borrado de un país temporal sin dependencias → 204; borrado de `CUB` (con atletas) → mensaje de atletas y registro intacto; ID inexistente → 404 | RF-01, RF-04, RF-06, RF-09, RF-10, RF-12–RF-15 |
| `PaisControllerTest` | `@WebMvcTest` + servicio mockeado | `GET` lista/uno 200; `GET` inexistente 404; `POST` válido 200 e inválido/duplicado 400 `{mensaje}`; `PUT` válido 200 usando ID de ruta; `PUT` inexistente 404; `DELETE` 204/404/400 por dependencias; body malformado/tipo inválido 400 | RF-01–RF-04, RF-09–RF-17, RF-20 |
| `PaisRepositoryTest` | `@DataJpaTest` (transacción con rollback) | Listado ordenado por nombre; `existsById`; unicidad de nombre ignorando acentos y mayúsculas; exclusión del propio ID | RF-01, RF-06, RF-08 |
| `GlobalExceptionHandlerTest` | Unitario del handler (opcional) | `ValidacionPaisException`→400, `RecursoNoEncontradoException`→404, JSON malformado→400, duplicado de `pais_pkey`→mensaje en español | RF-06, RF-14–RF-17, RF-20 |

Notas:
- Los tests de integración usan la BD PostgreSQL existente en transacción revertida; no ejecutan scripts de creación/restauración.
- El caso “solo ciudades” se cubre en unitarios traduciendo el mensaje del trigger; no se crean entidades nuevas de Ciudad.

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `paisApi.test.js` | `api/paisApi.test.js` | `obtenerPaises` devuelve array; `obtenerPais` 200/404; `guardarPais` usa POST en alta y PUT con ID en edición; `eliminarPais` 204; propagación de `{mensaje}` en 400/404 y error de red | RF-22–RF-24, RF-31–RF-33 |
| `validacionesPais.test.js` | `utils/validacionesPais.test.js` | ID 2/3/4, minúsculas, no letras, trim→mayúsculas; nombre 1/2/100/101, acentos/`ñ`/`ü`, guion/apóstrofo/punto, espacios, inválidos, trim; formulario válido/inválido y primer error | RF-28, RF-30, RF-34 |
| `ModalPais.test.jsx` | `components/ModalPais.test.jsx` | Errores inline, “Guardar” deshabilitado, trim/mayúsculas al enviar, ID deshabilitado en edición sin validar formato/duplicado, alta/edición correctas, error del servidor mostrado sin cerrar modal ni mostrar éxito | RF-27–RF-31 |
| `ListadoPaises.test.jsx` | `pages/ListadoPaises.test.jsx` | Render de tabla; búsqueda local por ID/nombre sin mayúsculas ni acentos; estados carga/vacío/error diferenciados; confirmación de borrado; mensajes de dependencia/inexistente; recarga tras alta/edición/borrado; enlace y página | RF-21–RF-26, RF-32–RF-34 |

Notas:
- Componentes con `../api/paisApi` mockeado; cliente con `global.fetch` mockeado.
- Se reutiliza `normalizarTexto` de `textUtils` para la búsqueda local.
- `ModalPais` se monta con `key` igual que `ModalAtleta` para reiniciar estado entre alta/edición.

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y builds de backend/frontend en verde (RF-37).
- Prueba manual: alta con ID inválido/duplicado, nombre inválido/duplicado con acentos, edición con ID de solo lectura, borrado de `CUB`/`MEX`/`ESP` (dependencias), borrado de país temporal sin dependencias, búsqueda local y estados de UI.

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01 | `PaisService` + `PaisRepository` + `PaisController` | `PaisControllerTest`, `PaisRepositoryTest`, `PaisServiceTest` |
| RF-02, RF-03 | `PaisController` + `PaisService` | `PaisControllerTest`, `PaisServiceTest` |
| RF-04 | `PaisController` + `PaisService` + `PaisRequestDTO` | `PaisControllerTest`, `PaisServiceTest` |
| RF-05 | `ValidadorPais` | `ValidadorPaisTest` |
| RF-06 | `PaisService` (`existsById`) + handler | `PaisServiceTest`, `PaisControllerTest` |
| RF-07 | `ValidadorPais` | `ValidadorPaisTest` |
| RF-08 | `PaisService` + `PaisRepository` | `PaisServiceTest`, `PaisRepositoryTest` |
| RF-09, RF-10, RF-11 | `PaisService` + `PaisController` | `PaisServiceTest`, `PaisControllerTest` |
| RF-12, RF-13 | `PaisService` + `PaisRepository` | `PaisServiceTest`, `PaisServiceIntegrationTest` |
| RF-14, RF-15 | `PaisService` (traducción del trigger) | `PaisServiceTest`, `PaisServiceIntegrationTest` |
| RF-16, RF-17 | `ValidadorPais` + `GlobalExceptionHandler` | `ValidadorPaisTest`, `PaisControllerTest` |
| RF-18, RF-19 | `ValidadorPais` + `PaisService` | `ValidadorPaisTest`, `PaisServiceTest` |
| RF-20 | `GlobalExceptionHandler` | `PaisControllerTest`, `GlobalExceptionHandlerTest` |
| RF-21 | `Sidebar.jsx` + `App.jsx` + `ListadoPaises.jsx` | `ListadoPaises.test.jsx` |
| RF-22–RF-26 | `ListadoPaises.jsx` + `paisApi.js` | `ListadoPaises.test.jsx`, `paisApi.test.js` |
| RF-27–RF-31 | `ModalPais.jsx` + `validacionesPais.js` + `paisApi.js` | `ModalPais.test.jsx`, `validacionesPais.test.js`, `paisApi.test.js` |
| RF-32, RF-33 | `ListadoPaises.jsx` + `paisApi.js` | `ListadoPaises.test.jsx`, `paisApi.test.js` |
| RF-34 | Toda la UI | Suites Vitest/RTL anteriores |
| RF-35 | Backend | Suites JUnit anteriores |
| RF-36 | Frontend | Suites Vitest/RTL anteriores |
| RF-37 | Configuración/build | `mvnw test`, `npm run test:run`, `lint` y builds |

## 7. Orden de implementación

1. **Fase 0 — Contrato backend:** `PaisRequestDTO`, `ValidacionPaisException` y métodos del repositorio (RF-04, RF-08, RF-11, RF-17).
2. **Fase 1 — Validación:** `ValidadorPais` con ID, nombre, trim, mayúsculas y orden (RF-05, RF-07, RF-16, RF-18, RF-19).
3. **Fase 2 — Servicio/controlador:** listado, consulta, alta, edición y borrado con traducción del trigger; handlers 400/404 (RF-01–RF-15, RF-20).
4. **Fase 3 — Cliente API y reglas UI:** `paisApi.js` y `validacionesPais.js` (RF-22–RF-24, RF-28, RF-30, RF-31).
5. **Fase 4 — UI:** `ListadoPaises.jsx`, `ModalPais.jsx`, ruta `/paises` y enlace en sidebar (RF-21–RF-34).
6. **Fase 5 — Tests JUnit y Vitest/RTL** (RF-35, RF-36).
7. **Fase 6 — Verificación:** tests, lint, builds y casos manuales (RF-37).

## 8. Riesgos y supuestos

- **Traducción del trigger:** un `RAISE EXCEPTION` de PL/pgSQL puede no llegar como `DataIntegrityViolationException`; el servicio debe capturar la excepción de persistencia (`DataAccessException`/`PersistenceException`), inspeccionar `getMostSpecificCause().getMessage()` y mapear “atletas asociados”/“ciudades asociadas”. Si el mensaje no coincide, se relanza y el handler responde 400 genérico sin exponer SQL.
- **Unicidad de nombre:** no la impone la BD; dos altas simultáneas podrían colisionar. Se acepta porque la PK sigue siendo la garantía fuerte y la spec lo documenta.
- **Países con solo ciudades:** el usuario no podrá resolver esa dependencia desde la aplicación (no hay CRUD de ciudades); la UI mostrará el mensaje del servidor explicándolo.
- **Datos existentes:** `CUB`, `MEX` y `ESP` ya cumplen las reglas; no se corrigen ni renombran automáticamente.
- **Contrato del modal de atletas:** `GET /api/paises` debe seguir devolviendo el array completo con `id` y `nombre`; cualquier cambio de contrato rompería el select.
- **Transacciones de test:** las pruebas de integración usan PostgreSQL real con rollback; no crean/restauran el esquema.
- **Sin cambios** en `/legacy`, autenticación, ciudades ni otras entidades.

## 9. Detalles adicionales (v1.1)

### 9.1 Decisiones

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D17 | Añadir `consultarExistenciaPais` (GET; 200 → existe, 404 → libre) y pre-chequear el ID en `ModalPais` al perder el foco, mostrando `"Ya existe un país con este ID."` y deshabilitando "Guardar" | Confiar solo en el 400 del submit | Paridad con atletas y retroalimentación inmediata; el backend sigue siendo la autoridad y el fallo de red no bloquea |
| D18 | Debounce de 500 ms en la búsqueda local de `ListadoPaises`, replicando `ListadoAtletas` (`busqueda` + `busquedaDebounced` + `useEffect` con `setTimeout` y cleanup) | Filtrar en cada pulsación | Misma UX y patrón que atletas; evita recálculos innecesarios |

### 9.2 Reglas

- El pre-chequeo se ejecuta solo en alta, solo con ID de formato válido, normalizando `trim + mayúsculas` antes del GET y descartando respuestas obsoletas.
- Si `consultarExistenciaPais` falla, se asume disponible y el backend decide al guardar.
- En edición no se consulta ni se valida el ID.
- El filtrado local usa `busquedaDebounced`, no el valor inmediato del input.

### 9.3 Tests y trazabilidad

| RF | Módulo | Test |
|---|---|---|
| RF-38 | `paisApi.js` + `ModalPais.jsx` | `paisApi.test.js` (200/404/500/red), `ModalPais.test.jsx` (existente, libre, fallo de red, edición) |
| RF-39 | `ListadoPaises.jsx` | `ListadoPaises.test.jsx` (filtra tras el debounce y no bloquea el input) |

### 9.4 Orden de implementación

8. **Fase 7 — Detalles adicionales:** pre-chequeo inline del ID y debounce local (RF-38, RF-39); verificación con `npm run test:run`, `npm run lint` y `npm run build`.
