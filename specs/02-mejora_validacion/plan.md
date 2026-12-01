# Plan de Implementación — 02 Mejora de validación del CRUD de atletas

## 1. Resumen y principios

- Se endurece la validación de alta y edición de atletas en **backend (autoridad)** y **frontend (retroalimentación inmediata)**, con mensajes en español y sin sobrescribir registros existentes.
- Se respeta la constitución: reglas en servidor (art. 6), errores JSON 400 sin SQL ni stacktraces (art. 7), BD intocable (art. 5), tests obligatorios (art. 8), lint/build/tests en verde (arts. 9-10), sin copiar `/legacy` (art. 11).
- No se modifica el esquema ni los datos de la BD; no se implementa DELETE (fuera de alcance).

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| DTO de entrada | `dto/AtletaRequestDTO.java` (nuevo) | Deserializar el body de alta/edición; `numId` ignorado en edición; país anidado `pais.id` | RF-01, RF-15, RF-17, RF-19 |
| Validador | `service/ValidadorAtleta.java` (nuevo) | Reglas de campos, fecha YYMMDD, convención de siglo, edad, trim y **orden determinista** | RF-02–RF-13, RF-16 |
| Servicio | `service/AtletaService.java` (modificar) | Orquesta validación, unicidad, país, alta sin sobrescritura y edición con 404 | RF-01, RF-05, RF-12, RF-17–RF-20 |
| Controlador | `controller/AtletaController.java` (modificar) | `POST`/`PUT` delegan en el servicio; usan el ID de ruta; no persisten directo | RF-01, RF-17–RF-20 |
| Excepciones | `exceptions/ValidacionAtletaException.java`, `exceptions/RecursoNoEncontradoException.java` (nuevos) | Señalar 400 de validación y 404 de edición | RF-14, RF-18 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | 400 validación, 400 JSON malformado/tipo inválido, 404; `{mensaje}` en español | RF-14, RF-15, RF-18 |
| Repositorios | `repository/AtletaRepository.java`, `repository/PaisRepository.java` | `existsById`/`findById` para duplicado y existencia de país | RF-05, RF-12, RF-18 |
| Modelo | `model/Atleta.java`, `model/Pais.java` | Sin cambios de esquema; `edad` sigue calculada | — |
| Build | `pom.xml` | Sin dependencias nuevas: ya hay `starter-validation` y starters de test | RF-35 |

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Reglas puras | `utils/validacionesAtleta.js` (nuevo) | ID con fecha YYMMDD, edad 15–100, nombre/apellidos, contacto, categoría, sexo, país, trim y orden | RF-21, RF-23, RF-26–RF-28, RF-31, RF-32 |
| Modal | `components/ModalAtleta.jsx` (modificar) | Integra reglas, asterisco/obligatoriedad de categoría, botón deshabilitado, pre-chequeo de ID, edición con ID inmutable y manejo de error del servidor | RF-21–RF-32 |
| Estilos | `components/ModalAtleta.css` (modificar) | Marca de obligatorio y estados de error (mínimo necesario) | RF-21, RF-22 |
| Cliente API | `api/atletaApi.js` (modificar) | `consultarExistenciaAtleta(id)` (GET 200/404); conserva propagación de `mensaje` | RF-24, RF-25, RF-30 |
| Listado | `pages/ListadoAtletas.jsx` | Sin cambio funcional; solo compatibilidad de mocks/tests | — |
| Build | `frontend/package.json` | Sin cambios: scripts de test/lint/build ya existen | RF-35 |

## 3. Modelo de datos y contratos

- **Sin cambios de esquema.** Tablas reutilizadas:
  - `atleta`: `id_atleta` (PK, varchar), `nombre_atl`, `apellidos_atl`, `fecha_nacimiento` (NOT NULL), `sexo`, `contacto`, `categ_deport`, `id_pais` (FK).
  - `pais`: `id_pais` (PK), `nombre_pais`.
- Restricciones vigentes relevantes: `check_id_atleta_numeros` (`^[0-9]{11}$`), `check_atleta_categoria`, `check_atleta_contacto` (`^[0-9\-\(\)\s\+]{5,20}$`), `check_atleta_sexo` (`M`/`F`), `check_nombre_atl`/`check_apellidos_atl` (2–50 letras/espacios). **No hay** constraint de fecha del ID ni trigger sobre `atleta`; la BD permite `categ_deport`, `contacto` y `sexo` en `NULL`.
- `edad` **no es columna**: se calcula desde `fecha_nacimiento` en la entidad.
- **Contrato de entrada** (POST y PUT):

  ```json
  {
    "numId": "98010112345",
    "nombre": "Ana",
    "apellidos": "Pérez",
    "fechaNacimiento": "1998-01-01",
    "sexo": "F",
    "contacto": "555-1234",
    "categoria": "Amateur",
    "pais": { "id": "CU" }
  }
  ```

  En `PUT /api/atletas/{id}` el `numId` del body se **ignora**; manda el de la ruta.
- **Contrato de salida:** se mantiene la entidad `Atleta` (con `pais` y `edad` calculada) para no romper el listado ni los modales.
- **Contrato de error:** `{ "mensaje": "<texto en español>" }`; `400` para validación/body malformado, `404` para edición de ID inexistente; nunca SQL ni stacktraces.
- **Reglas de validación (orden determinista):**

| Orden | Campo | Regla | RF |
|---|---|---|---|
| 1 | ID (solo alta) | No nulo, exactamente 11 dígitos ASCII, sin espacios; 6 primeros = fecha YYMMDD válida y no futura | RF-02–RF-04 |
| 2 | Nombre | No nulo/vacío; tras trim 2–50, solo letras (acentos, `ñ`, `ü`) y espacios | RF-09, RF-13 |
| 3 | Apellidos | Igual que nombre | RF-10, RF-13 |
| 4 | Fecha nacimiento | No nula, no futura, edad 15–100 inclusive | RF-11 |
| 5 | Sexo | No nulo/vacío; tras trim y mayúscula `M`/`F` | RF-07, RF-13 |
| 6 | Contacto | No nulo/vacío; tras trim 5–20, solo dígitos/guiones/paréntesis/espacios/`+` y al menos un dígito | RF-08, RF-13 |
| 7 | Categoría | No nula/vacía; tras trim `Principiante`/`Amateur`/`Profesional` | RF-06, RF-13 |
| 8 | País | No nulo/vacío y existente en BD | RF-12 |

- **Convención de siglo:** `YY` → `20YY` si `20YY` no supera el año actual; en caso contrario `19YY` (p. ej. `26` → 2026, `27` → 1927, `99` → 1999). La regla “no futura” queda como salvaguarda.

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | Validador dedicado + DTO de entrada | Anotaciones Bean Validation sobre la entidad | El orden determinista, el primer mensaje, la fecha semántica del ID y la existencia de país no se expresan bien con anotaciones; un validador centraliza y es testeable |
| D2 | Alta con `EntityManager.persist` (o inserción explícita) | `repository.save` en el alta | Con ID asignado, `save` hace `merge` y **sobrescribe** al existente; `persist` garantiza inserción y que un duplicado falle |
| D3 | Validar fecha del ID en la aplicación | Constraint/trigger en PostgreSQL | La BD es intocable (constitución art. 5); la regla se implementa en backend y frontend |
| D4 | Convención de siglo `20YY`/`19YY` | Interpretar siempre `20YY` | Evita fechas futuras y cumple la spec; `300101` se lee como 1930, no como 2030 |
| D5 | Un único mensaje con orden determinista | Acumular todos los errores | La spec exige reportar el primer campo inválido (RF-16); simplifica contrato y tests |
| D6 | Duplicado: pre-chequeo frontend + verificación backend + PK | Solo backend | El frontend da feedback inmediato; el backend sigue siendo la garantía real (RF-05, RF-24) |
| D7 | Error de red en pre-chequeo **no** bloquea guardar | Bloquear ante fallo de red | Lo exige RF-25; la decisión final la toma el backend |
| D8 | 404 vía excepción + `GlobalExceptionHandler` | `ResponseEntity.notFound()` en el controlador | Mantiene el JSON uniforme `{mensaje}` en español (constitución art. 7) |
| D9 | Edición usa el ID de ruta e ignora el body | Usar `numId` del body | RF-19; evita cambiar la PK por accidente |
| D10 | País validado con `PaisRepository.findById` | `existsById` + `getReferenceById` | Una sola consulta, valida existencia y entrega entidad gestionada para asignar |
| D11 | Extraer `validacionesAtleta.js` | Reglas inline en `ModalAtleta.jsx` | Permite tests unitarios puros y evita duplicar lógica entre campos |
| D12 | `@ExceptionHandler(HttpMessageNotReadableException)` | Dejar el error por defecto de Spring | RF-15 exige 400 con `{mensaje}` en español para JSON/tipos inválidos |
| D13 | No auto-rellenar NULL heredados; exigir completarlos | Poner valores por defecto (p. ej. sexo `M`) | RF-32; el formulario debe forzar la corrección manual, no inventar datos |
| D14 | Mantener respuesta con la entidad `Atleta` (HTTP 200) | DTO de respuesta + `201 Created` | Minimiza cambios en frontend y en tests existentes; la spec no exige otro contrato |
| D15 | ID como `String` | ID numérico | Conserva ceros a la izquierda y coincide con `varchar` de la BD |
| D16 | Trim en backend y frontend | Trim solo en frontend | El servidor es la autoridad (RF-13); el frontend normaliza para el payload (RF-28) |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...` (convención Maven); frontend con `.test.js`/`.test.jsx` junto al módulo (convención de `AGENTS.md`).

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorAtletaTest` | Unitario puro | ID nulo/10/11/12/no numérico/con espacios; fecha YYMMDD inválida (mes 00/13, día 00/32, 29 feb bisiesto/no bisiesto), futura y convención de siglo (26/27/99); nombre y apellidos nulos/vacíos/espacios, 1/2/50/51, acentos/`ñ`/`ü`, guion/apóstrofo rechazados, trim; edad 14/15/100/101 y fecha futura; sexo nulo/vacío/`m`/`f`/inválido; contacto nulo/vacío/4/5/20/21/sin dígito/trim; categoría nula/vacía/inválida/válida; país nulo/inexistente; **orden y primer mensaje** | RF-02–RF-16 |
| `AtletaServiceTest` | Unitario con repositorios/`EntityManager` mockeados | Alta válida persiste; duplicado → error y **no** persiste; país inexistente → error; edición inexistente → 404; edición ignora `numId` del body; no sobrescritura | RF-01, RF-05, RF-12, RF-17–RF-20 |
| `AtletaServiceIntegrationTest` | `@SpringBootTest` + `@Transactional` (rollback) | Alta real con `persist`; segundo alta con mismo ID falla y el registro original queda intacto; edición actualiza solo el ID de ruta | RF-05, RF-19, RF-20 |
| `AtletaControllerTest` | `@WebMvcTest` + servicio mockeado | POST válido 200; POST inválido/duplicado 400 `{mensaje}`; body malformado o tipo inválido 400; PUT válido 200; PUT inexistente 404; PUT usa ID de ruta (verifica servicio) | RF-01, RF-14, RF-15, RF-17–RF-19 |
| `GlobalExceptionHandlerTest` | Unitario del handler (opcional) | Mapeo de `ValidacionAtletaException`→400, `RecursoNoEncontradoException`→404, `HttpMessageNotReadableException`→400, mensajes en español | RF-14, RF-15, RF-18 |
| `AtletaRepositoryTest` | `@DataJpaTest` existente | Sin cambios; se mantiene la cobertura de paginación/búsqueda | — |

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `validacionesAtleta.test.js` | `utils/validacionesAtleta.test.js` | Todas las reglas y fronteras: ID fecha/centuria, edad 14/15/100/101, nombre 1/2/50/51, contacto 4/5/20/21 y “al menos un dígito”, categoría/sexo/país, trim y orden | RF-21, RF-23, RF-26–RF-28, RF-31, RF-32 |
| `atletaApi.test.js` | `api/atletaApi.test.js` | `consultarExistenciaAtleta`: 200→`true`, 404→`false`, otro error→excepción, fallo de red→rechazo; `guardarAtleta` propaga `mensaje` | RF-24, RF-25, RF-30 |
| `ModalAtleta.test.jsx` | `components/ModalAtleta.test.jsx` | Categoría obligatoria con asterisco; error inline y botón deshabilitado; pre-chequeo 200 muestra duplicado y 404 no; fallo de red no bloquea; submit con trim; error del servidor mostrado, modal abierto y sin éxito; edición con ID deshabilitado sin validar formato/duplicado; campos heredados `NULL` obligatorios | RF-21–RF-32 |
| `ListadoAtletas.test.jsx` | `pages/ListadoAtletas.test.jsx` | Se actualiza el mock de `atletaApi` con la nueva exportación; se conservan las pruebas existentes | RF-30 (integración) |
| `Paginacion.test.jsx` | sin cambios | — | — |

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y builds de backend/frontend en verde (RF-35).
- Prueba manual: alta sin categoría, ID `99999976554`, ID duplicado, contacto vacío/sin dígito, edad 14/101, país inexistente, body malformado, edición de atleta heredado con `NULL` (RF-33, RF-34 y criterios de finalización).

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01–RF-04 | `AtletaService` + `ValidadorAtleta` | `AtletaServiceTest`, `ValidadorAtletaTest`, `AtletaControllerTest` |
| RF-05, RF-20 | `AtletaService` (`existsById` + `persist`) | `AtletaServiceTest`, `AtletaServiceIntegrationTest` |
| RF-06–RF-13, RF-16 | `ValidadorAtleta` | `ValidadorAtletaTest` |
| RF-14, RF-15 | `GlobalExceptionHandler` | `AtletaControllerTest`, `GlobalExceptionHandlerTest` |
| RF-17–RF-19 | `AtletaService` + `AtletaController` | `AtletaServiceTest`, `AtletaControllerTest` |
| RF-21, RF-22 | `ModalAtleta.jsx` + CSS | `ModalAtleta.test.jsx` |
| RF-23, RF-26–RF-28 | `validacionesAtleta.js` | `validacionesAtleta.test.js` |
| RF-24, RF-25 | `atletaApi.js` + `ModalAtleta.jsx` | `atletaApi.test.js`, `ModalAtleta.test.jsx` |
| RF-29, RF-30 | `ModalAtleta.jsx` | `ModalAtleta.test.jsx` |
| RF-31, RF-32 | `ModalAtleta.jsx` + `validacionesAtleta.js` | `ModalAtleta.test.jsx` |
| RF-33, RF-34 | Suites JUnit y Vitest/RTL | Todas las anteriores |
| RF-35 | Configuración/build | Ejecución de `mvn test`, `npm run test:run`, `lint` y builds |

## 7. Orden de implementación

1. **Fase 0 — Contratos:** crear `AtletaRequestDTO`, excepciones y método `consultarExistenciaAtleta` (RF-15, RF-19, RF-24).
2. **Fase 1 — Validación backend:** `ValidadorAtleta` con reglas, trim, fecha del ID, edad y orden (RF-02–RF-13, RF-16).
3. **Fase 2 — Servicio/controlador:** alta con `persist`, duplicado, país, edición con 404 e ID de ruta; handlers 400/404 (RF-01, RF-05, RF-12, RF-14, RF-15, RF-17–RF-20).
4. **Fase 3 — Frontend:** `validacionesAtleta.js`, integración en `ModalAtleta.jsx`, pre-chequeo y edición inmutable (RF-21–RF-32).
5. **Fase 4 — Tests:** JUnit y Vitest/RTL (RF-33, RF-34).
6. **Fase 5 — Verificación:** tests, lint, builds y casos manuales (RF-35).

## 8. Riesgos y supuestos

- **Carrera de duplicados:** el pre-chequeo es orientativo; `persist` + PK garantizan el rechazo. Si la PK falla, `DataIntegrityViolationException` se traduce a 400.
- **Reloj/zona horaria:** “fecha no futura” y edad usan la fecha del servidor; puede diferir del cliente.
- **Datos heredados:** los atletas con categoría/contacto/sexo `NULL` no se corrigen solos; se exige completarlos al editar.
- **Divergencia app/BD:** la aplicación puede ser más estricta que la BD (p. ej. guiones/apóstrofos en nombres); se acepta como política de validación.
- **Tests de integración:** usan la BD PostgreSQL existente en transacción revertida; no ejecutan scripts de creación/restauración.
- **Sin cambios** en DELETE, autenticación, otras entidades, contrato de paginación ni `/legacy`.
