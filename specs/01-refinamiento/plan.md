# Plan de Implementación — Refinamiento 01: Paginación del listado de atletas

## 1. Resumen y principios

- Se implementa paginación y búsqueda **en servidor** con contrato DTO estable, y se adapta el frontend para consumir metadatos y sincronizar página/búsqueda/mutaciones.
- Se respeta la constitución: reglas y validación en backend, errores 400 en español sin stacktraces/SQL, BD intocable, tests JUnit + Vitest/RTL, lint y builds en verde.
- No se modifica el esquema ni los datos de la BD; no se copia lógica de `/legacy`.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Contrato DTO | `dto/PaginaAtletasDTO.java` (nuevo) | Envoltorio `content/page/size/totalElements/totalPages` | RF-01, RF-06, RF-09, RF-10, RF-11 |
| Repositorio paginado | `repository/AtletaRepository.java` (modificar) | Consulta paginada con filtro y orden, sin N+1 sobre `pais` | RF-04, RF-05, RF-06 |
| Servicio | `service/AtletaService.java` (nuevo) | Normalización del término, armado de página, reglas de rango | RF-02, RF-05, RF-06, RF-09, RF-10 |
| Controlador | `controller/AtletaController.java` (modificar) | Recibe `page/size/busqueda`, valida y devuelve DTO | RF-01, RF-02, RF-07, RF-08 |
| Validación | `exceptions/ParametrosInvalidosException.java` (nuevo) + `exceptions/GlobalExceptionHandler.java` (modificar) | 400 con `{mensaje}` en español para parámetros inválidos | RF-08, RF-12 |
| Configuración | `pom.xml` | Sin cambios: ya incluye `starter-validation`, driver PostgreSQL y starters de test | — |

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API | `api/atletaApi.js` (modificar) | Construye query `page/size/busqueda`, devuelve DTO y errores legibles | RF-13, RF-17, RF-18, RF-22 |
| Página listado | `pages/ListadoAtletas.jsx` (modificar) | Estado de página/totales/búsqueda/carga/error y efectos de sincronización | RF-13, RF-17, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-24 |
| Componente paginación | `components/Paginacion.jsx` (nuevo) | Indicador "Mostrando X–Y de Z" y controles anterior/siguiente/números | RF-14, RF-15, RF-16, RF-24 |
| Estilos | `pages/ListadoAtletas.css` (modificar) | Estados `disabled` y página activa de los controles reales | RF-16, RF-24 |
| Build | `frontend/package.json` (modificar) | JSON válido con un único bloque `scripts` (dev/build/lint/test/test:run/test:coverage) | RF-27 |

## 3. Modelo de datos y contrato

- **Sin cambios de esquema.** Se reutilizan las tablas existentes:
  - `atleta`: `id_atleta` (PK), `nombre_atl` (NOT NULL), `apellidos_atl` (NOT NULL), `fecha_nacimiento` (NOT NULL), `sexo`, `contacto`, `categ_deport`, `id_pais` (FK).
  - `pais`: `id_pais` (PK), `nombre_pais` (NOT NULL).
  - Relación `Atleta @ManyToOne -> Pais`.
  - `edad` sigue siendo calculada en la entidad, no es columna.
- **Parámetros de entrada:** `page` (entero ≥ 0, base 0, default 0), `size` (entero 1–100, default 10), `busqueda` (texto opcional).
- **Contrato de respuesta:**
  - `content`: lista de atletas de la página (se mantiene la entidad `Atleta` actual para no romper modales ni el JSON existente).
  - `page`, `size`, `totalElements`, `totalPages`.
- **Contrato de error:** `{ "mensaje": "<texto en español>" }` con HTTP 400.
- **Orden:** `apellidos` ASC y luego `nombre` ASC (ambas columnas son NOT NULL, no requiere manejo de nulos).
- **Búsqueda:** sobre `nombre`, `apellidos` y `pais.nombre`, insensible a mayúsculas y acentos.
- **UI:** muestra páginas 1-based; envía `page = numeroVisible - 1`.

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | Paginación en servidor | Paginar en cliente sobre lista completa | No escala, ignora la BD y mantiene la carga masiva; el usuario eligió servidor |
| D2 | Búsqueda en servidor | Búsqueda en cliente sobre página visible | Con paginación real solo encontraría coincidencias de la página actual; el usuario eligió servidor |
| D3 | Tamaño fijo 10 en UI; backend `size` 1–100 default 10 | Selector configurable de tamaño | El usuario fijó 10; el backend queda flexible sin UI de selector |
| D4 | API con `page` base 0 y UI base 1 | API base 1 | Coincide con la convención de paginación de Spring y evita conversiones internas; solo la UI suma 1 |
| D5 | Búsqueda con SQL `translate(lower(col), 'áéíóúüñ', 'aeiouun') LIKE` | `unaccent` (extensión) / `ContainingIgnoreCase` | `unaccent` exige extensión (BD intocable); `ContainingIgnoreCase` no ignora acentos. `translate` no altera el esquema |
| D6 | `content` con la entidad `Atleta` actual | DTO resumido de atleta | Evita romper el modal y el JSON existente; menor riesgo y trabajo |
| D7 | Añadir `AtletaService` | Controlador accediendo directo al repositorio | Aísla normalización/reglas y permite tests unitarios sin levantar el contexto web |
| D8 | Extraer `Paginacion.jsx` | Renderizar la paginación inline en la página | Mejora testabilidad y legibilidad; reduce el tamaño del componente de página |
| D9 | Orden `apellidos`, `nombre` | Orden por `numId` o sin orden | El usuario eligió legibilidad; sin orden la paginación sería inconsistente |
| D10 | Página fuera de rango → 200 con `content` vacío y totales reales | 400 o `clamp` silencioso | El usuario lo eligió; el frontend corrige y navega a la última página |
| D11 | Parámetros inválidos → 400 vía `GlobalExceptionHandler` | Responder `ResponseEntity` en el controlador | Centraliza y cumple la constitución (JSON de error uniforme en español) |
| D12 | Validación con Bean Validation (`@Min/@Max`) + handlers de tipo/constraint | Validación manual en servicio | Menos duplicación y cubre `page` no numérico automáticamente |
| D13 | Tras mutación recargar la página actual | Actualización optimista local | Garantiza consistencia con orden/filtro/totales; menos lógica frágil |
| D14 | Borrar último elemento de la última página → ir a la anterior | Dejar página vacía | Evita un estado vacío confuso; el usuario lo pidió |
| D15 | Cancelar/ignorar respuestas obsoletas con `AbortController` | Sin cancelación | Evita resultados fuera de orden al cambiar rápido de página o búsqueda |
| D16 | Reparar `package.json` mínimamente (un solo `scripts`) | Dejarlo roto | Bloquea `npm run lint/test/build`, exigidos por la constitución (RF-27) |
| D17 | Consulta con `@EntityGraph("pais")` | `ManyToOne` EAGER por defecto | Evita N+1 en la página de 10 atletas sin cambiar el contrato |

## 5. Estrategia de tests

**Ubicación (Opción A — colocation):** en el backend los tests van en `src/test/java/...` (convención Maven); en el frontend cada `.test.jsx`/`.test.js` se coloca junto al módulo que valida (convención de `AGENTS.md`), sin carpeta dedicada de tests.

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `AtletaServiceTest` | Unitario con repositorio mockeado | default size 10, normalización del término (acentos/minúsculas), mapeo de metadatos, página fuera de rango, `totalPages` con 0 resultados | RF-02, RF-05, RF-06, RF-09, RF-10 |
| `AtletaControllerTest` | `@WebMvcTest` + servicio mockeado | 200 con DTO, `page` negativo → 400, `size` fuera de 1–100 → 400, `page` no numérico → 400, JSON `{mensaje}` en español | RF-01, RF-07, RF-08, RF-12 |
| `AtletaRepositoryTest` | `@DataJpaTest` con `@AutoConfigureTestDatabase(replace = NONE)` y transacción con rollback | filtro por nombre/apellidos/país insensible a acentos, orden apellidos/nombre, paginación real >10 filas (insertadas dentro de la transacción revertida) | RF-04, RF-05, RF-06 |

Notas:
- Los tests de repositorio usan la BD PostgreSQL existente **solo lectura/transacción revertida**; no ejecutan scripts de creación/restauración ni persisten datos. Alternativa Testcontainers descartada por infraestructura extra; H2 descartado porque no soporta `translate`.
- No se requieren dependencias nuevas en `pom.xml`.

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `atletaApi.test.js` | `api/atletaApi.test.js` | construcción de query con `page/size/busqueda`, propagación de `mensaje` de error | RF-13, RF-17, RF-18, RF-22 |
| `Paginacion.test.jsx` | `components/Paginacion.test.jsx` | indicador "Mostrando X–Y de Z", números según `totalPages`, `disabled` en primera/última | RF-14, RF-15, RF-16 |
| `ListadoAtletas.test.jsx` | `pages/ListadoAtletas.test.jsx` | carga inicial página 0 con size 10; cambio de página conserva búsqueda; búsqueda con debounce (fake timers) reinicia a 0; recarga tras crear/editar/eliminar; retroceso al borrar el último de la última página; carga deshabilita controles; error distinto de "No se encontraron atletas"; ausencia de botones estáticos | RF-13, RF-17, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-24 |

Notas:
- Los componentes se prueban mockeando `../api/atletaApi`; el cliente se prueba mockeando `global.fetch`.
- Se usan `vi.useFakeTimers()` para el debounce de 500 ms.
- Archivos `.test.*` colocados junto al módulo (convención de AGENTS.md).

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y builds de backend/frontend en verde.
- Verificación manual con >10 atletas para observar varias páginas (el seed tiene menos de 10; los tests cubren el caso con fixtures).

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01, RF-06, RF-09, RF-10, RF-11 | DTO + Controller + Service | `AtletaControllerTest`, `AtletaServiceTest` |
| RF-02, RF-03, RF-07 | Controller + Service | `AtletaServiceTest`, `AtletaControllerTest` |
| RF-04, RF-05 | Repository + Service | `AtletaRepositoryTest`, `AtletaServiceTest` |
| RF-08, RF-12 | ExceptionHandler | `AtletaControllerTest` |
| RF-13, RF-17, RF-18 | `atletaApi.js` + `ListadoAtletas.jsx` | `atletaApi.test.js`, `ListadoAtletas.test.jsx` |
| RF-14, RF-15, RF-16 | `Paginacion.jsx` + CSS | `Paginacion.test.jsx` |
| RF-19, RF-20, RF-21, RF-22, RF-23, RF-24 | `ListadoAtletas.jsx` + CSS | `ListadoAtletas.test.jsx` |
| RF-25 | Backend | Tests JUnit anteriores |
| RF-26 | Frontend | Tests Vitest anteriores |
| RF-27 | `frontend/package.json` | Ejecución de `npm run test:run`/`lint` |

## 7. Orden de implementación

1. **Fase 0 — Build:** reparar `package.json` (RF-27) para habilitar lint/test.
2. **Fase 1 — Backend:** DTO, query paginada, servicio, controlador y manejo 400 (RF-01–RF-12).
3. **Fase 2 — Cliente API:** `obtenerAtletas({page,size,busqueda})` (RF-13, RF-17, RF-18, RF-22).
4. **Fase 3 — UI:** `Paginacion.jsx`, estados y sincronización en `ListadoAtletas.jsx`, estilos (RF-13–RF-24).
5. **Fase 4 — Tests:** JUnit y Vitest/RTL (RF-25, RF-26).
6. **Fase 5 — Verificación:** tests, lint y builds; criterios de finalización de la spec.

## 8. Riesgos y supuestos

- El seed actual tiene menos de 10 atletas: la verificación manual de varias páginas depende de datos existentes; los tests usan fixtures en transacción revertida.
- `translate` depende de que la BD esté en UTF-8 (lo está); no requiere extensión.
- Los tests de repositorio apuntan a PostgreSQL real; requieren la BD disponible. Se mitiga con rollback y sin escritura persistente.
- `ddl-auto=update` está activo, pero no se agregan columnas ni entidades, por lo que no hay cambios de esquema.
- Sin cambios en `/legacy`, autenticación, accesibilidad ni otras entidades.
