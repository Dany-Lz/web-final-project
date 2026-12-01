# Tareas — Especificación 02: Mejora de validación del CRUD de atletas

Tareas ordenadas por dependencia. Cada una indica los RF que cubre y una condición verificable.

## Fase 0 — Contratos backend

- [x] **T01 · Crear `AtletaRequestDTO` y excepciones de dominio** — RF-15, RF-19 · (sin dependencias)
  Hecho cuando: `.\mvnw.cmd -q -DskipTests compile` termina sin errores y un test de `ObjectMapper` deserializa el JSON de ejemplo (incluido `pais.id`) y confirma que el `numId` del body es ignorable en edición.

- [x] **T02 · Implementar `ValidadorAtleta`** — RF-02–RF-13, RF-16, RF-33 · (depende de T01)
  Hecho cuando: `.\mvnw.cmd test -Dtest=ValidadorAtletaTest` pasa en verde y cubre fronteras de ID (10/11/12, fecha YYMMDD, siglo 26/27/99), nombre/apellidos (1/2/50/51), contacto (4/5/20/21), edad (14/15/100/101), sexo, categoría, país, trim y orden determinista.

## Fase 1 — Servicio y controlador backend

- [x] **T03 · Alta de atleta en `AtletaService`** — RF-01, RF-05, RF-12, RF-20, RF-33 · (depende de T02)
  Hecho cuando: `.\mvnw.cmd test -Dtest=AtletaServiceTest` pasa y verifica que un ID duplicado no llama a `persist`, que un país inexistente lanza validación y que un alta válida persiste.

- [x] **T04 · Edición de atleta en `AtletaService`** — RF-17, RF-18, RF-19, RF-33 · (depende de T03)
  Hecho cuando: `.\mvnw.cmd test -Dtest=AtletaServiceTest` pasa y verifica que un ID inexistente lanza `RecursoNoEncontradoException`, se usa el ID de ruta y se ignora el `numId` del body.

- [x] **T05 · Test de integración de no sobrescritura** — RF-05, RF-20, RF-33 · (depende de T03)
  Hecho cuando: `.\mvnw.cmd test -Dtest=AtletaServiceIntegrationTest` pasa en verde y demuestra que una segunda alta con el mismo ID falla dejando intacto el registro original (transacción revertida).

- [x] **T06 · Controlador POST/PUT y handlers 400/404** — RF-01, RF-14, RF-15, RF-17–RF-19, RF-33 · (depende de T04)
  Hecho cuando: `.\mvnw.cmd test -Dtest=AtletaControllerTest` pasa y verifica POST/PUT válidos 200, inválido/duplicado/malformado 400 con `{mensaje}` en español y PUT inexistente 404.

## Fase 2 — Frontend

- [x] **T07 · Crear `utils/validacionesAtleta.js`** — RF-21, RF-23, RF-26–RF-28, RF-31, RF-32 · (depende de T01)
  Hecho cuando: el módulo expone reglas puras (ID con fecha/centuria, nombre, contacto, categoría, sexo, fecha/edad, país, trim y orden) y `npm run lint` no reporta errores.

- [x] **T08 · Tests de `validacionesAtleta`** — RF-34 · (depende de T07)
  Hecho cuando: `npm run test:run -- validacionesAtleta` pasa y cubre todas las fronteras y el orden de validación.

- [x] **T09 · `consultarExistenciaAtleta` en `atletaApi.js`** — RF-24, RF-25, RF-30, RF-34 · (depende de T07)
  Hecho cuando: `npm run test:run -- atletaApi` pasa y verifica 200→`true`, 404→`false`, fallo de red→rechazo y propagación del `mensaje` del servidor.

- [x] **T10 · Validación, trim y categoría obligatoria en `ModalAtleta.jsx`** — RF-21, RF-22, RF-26–RF-29, RF-31, RF-32 · (depende de T07)
  Hecho cuando: categoría muestra asterisco y error inline, el botón "Guardar" queda deshabilitado con errores, se aplica trim al payload y los campos heredados `NULL` se exigen; `npm run lint` sin errores.

- [x] **T11 · Pre-chequeo de ID y manejo de errores en `ModalAtleta.jsx`** — RF-24, RF-25, RF-30, RF-31 · (depende de T09, T10)
  Hecho cuando: el pre-chequeo usa `GET /api/atletas/{id}` (200 muestra duplicado, 404 no), el fallo de red no bloquea, el error del servidor se muestra sin cerrar el modal y en edición el ID está deshabilitado sin validar formato/duplicado.

- [x] **T12 · Tests de `ModalAtleta` y actualización de mocks** — RF-34 · (depende de T10, T11)
  Hecho cuando: `npm run test:run -- ModalAtleta` pasa, cubre pre-chequeo 200/404/red, error del servidor, botón deshabilitado, trim y edición; y `ListadoAtletas` sigue en verde con el mock actualizado.

## Fase 3 — Verificación

- [x] **T13 · Suites completas, lint y builds** — RF-33, RF-34, RF-35 · (depende de T06, T08, T12)
  Hecho cuando: `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y los builds de backend y frontend terminan en verde.

- [x] **T14 · Verificación manual de criterios de finalización** — RF-35 · (depende de T13)
  Hecho cuando: se comprueban manualmente los 11 criterios de la spec (sin categoría, ID `99999976554`, duplicado, contacto vacío, edad 14/101, país inexistente, body malformado, edición de heredados) y no se modificó la BD.
