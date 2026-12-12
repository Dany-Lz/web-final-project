# Tareas — 06 Gestión de Entrenadores

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Contrato backend

- [x] **T01 — Modelo `Entrenador` y DTOs**
  RF: RF-01, RF-11, RF-12, RF-13, RF-14, RF-26, RF-39
  Hecho cuando: el proyecto compila, la entidad mapea las columnas exactas y una prueba de serialización confirma `{ci, nombre, apellidos, direccion, inscripcionesAsociadas}` y `{content, page, size, totalElements, totalPages}`.

- [x] **T02 — Repositorio: paginado, orden y búsqueda**
  RF: RF-05, RF-06, RF-07, RF-08, RF-09, RF-10
  Hecho cuando: un test de repositorio demuestra orden apellidos→nombre→CI, búsqueda parcial por CI/nombre/apellidos sin acentos ni mayúsculas (con `ñ`/`ü`) y búsqueda vacía sin filtro.

- [x] **T03 — Repositorio: conteo y desasignación**
  RF: RF-11, RF-16, RF-18, RF-39
  Hecho cuando: un test de repositorio confirma `COUNT` de inscripciones por CI y que `desasignarInscripciones` deja `ci_entren` en NULL.

- [x] **T04 — `ValidacionEntrenadorException` y handler global**
  RF: RF-10, RF-25, RF-26
  Hecho cuando: la excepción responde `400 {mensaje}`, el duplicado `entrenador_pkey` responde el mensaje de CI duplicado y el body malformado responde `400`, sin exponer SQL ni stacktrace.

## Fase 1 — Validación

- [x] **T05 — Validación de CI (obligatorio, formato y fecha)**
  RF: RF-19, RF-24, RF-25
  Hecho cuando: `ValidadorEntrenadorTest` con `Clock` fijo cubre nulo, vacío, 10/11/12 dígitos, no numérico, fecha válida/inválida/futura, frontera de siglo y los mensajes exactos.

- [x] **T06 — Validación de nombre, apellidos y dirección**
  RF: RF-21, RF-22, RF-23, RF-24, RF-25
  Hecho cuando: `ValidadorEntrenadorTest` cubre nombre/apellidos 1/2/50/51, sin letras, guion/apóstrofo, acentos/`ñ`/`ü`, colapso, dirección nula/vacía/200/201 y el primer error del alta y la edición.

## Fase 2 — Servicio y controlador

- [x] **T07 — Servicio: listado paginado y consulta**
  RF: RF-01, RF-02, RF-03, RF-04, RF-08, RF-09, RF-11, RF-27
  Hecho cuando: `EntrenadorServiceTest` verifica defaults 0/10, parámetros inválidos→mensaje exacto, página fuera de rango con totales reales, consulta normalizada con `inscripcionesAsociadas` y `404`.

- [x] **T08 — Servicio: alta y edición**
  RF: RF-12, RF-13, RF-14, RF-15, RF-20, RF-24
  Hecho cuando: tests cubren alta válida, CI duplicado, edición válida, `ci` del body ignorado, `404` y el orden de validaciones definido.

- [x] **T09 — Servicio: borrado atómico**
  RF: RF-16, RF-17, RF-18, RF-39
  Hecho cuando: tests cubren desasignar+eliminar en una transacción, `404` si no existe y conservación del entrenador y asignaciones si falla.

- [x] **T10 — Controlador: listado y consulta**
  RF: RF-01, RF-02, RF-03, RF-04, RF-10, RF-11, RF-27
  Hecho cuando: `EntrenadorControllerTest` verifica `200` con página, defaults, `400` exacto, `200`/`404` de `GET /{ci}` y CI de ruta normalizado.

- [x] **T11 — Controlador: mutaciones CRUD**
  RF: RF-12, RF-13, RF-14, RF-15, RF-16, RF-17, RF-26
  Hecho cuando: tests cubren `POST`/`PUT` `200`, `DELETE 204`, `400` por validación/duplicado/body malformado, `404` y `ci` del body ignorado.

## Fase 3 — Cliente API y reglas UI

- [x] **T12 — Cliente API `entrenadorApi.js`**
  RF: RF-11, RF-12, RF-13, RF-14, RF-16, RF-27, RF-40
  Hecho cuando: `entrenadorApi.test.js` cubre query params, `200`/`404`, `POST`/`PUT`, `DELETE 204`, propagación de `{mensaje}` y fallo de red en español.

- [x] **T13 — Reglas UI `validacionesEntrenador.js`**
  RF: RF-35, RF-36
  Hecho cuando: `validacionesEntrenador.test.js` cubre CI, fecha, nombre/apellidos, dirección y primer error del formulario con mensajes en español.

## Fase 4 — Interfaz

- [x] **T14 — Modal: estructura, precarga y validaciones inline**
  RF: RF-34, RF-35
  Hecho cuando: `ModalEntrenador.test.jsx` verifica campos, alta sin precarga, edición con CI deshabilitado, errores inline y Guardar deshabilitado con errores.

- [x] **T15 — Modal: pre-chequeo de CI y guardado**
  RF: RF-36, RF-37, RF-38
  Hecho cuando: tests cubren consulta al salir del CI, duplicado, estado pendiente, respuestas obsoletas, fallo de red no bloqueante, cancelar, éxito que cierra y recarga y fallo que mantiene abierto.

- [x] **T16 — Listado: tabla, paginación, búsqueda y estados**
  RF: RF-28, RF-29, RF-30, RF-31, RF-33
  Hecho cuando: `ListadoEntrenadores.test.jsx` verifica tabla, indicador de rango, límites, debounce 500 ms, reinicio a página 0, conservación de búsqueda, respuestas obsoletas y estados carga/vacío/error.

- [x] **T17 — Listado: mutaciones, página vacía y confirmación**
  RF: RF-32, RF-33, RF-39, RF-40
  Hecho cuando: tests cubren recarga conservando búsqueda, retroceso tras mutación, página vacía con `totalElements>0`, confirmación con CI/nombre/apellidos/conteo y manejo de `404`/red/`500`.

- [x] **T18 — Ruta `/entrenadores` y Sidebar**
  RF: RF-28, RF-41
  Hecho cuando: `App.test.jsx` confirma que el ítem “Entrenadores” navega a `/entrenadores`, renderiza el listado y toda la interfaz está en español.

## Fase 5 — Pruebas

- [x] **T19 — Tests unitarios backend (validador y servicio)**
  RF: RF-42
  Hecho cuando: `ValidadorEntrenadorTest` y `EntrenadorServiceTest` pasan completos.

- [x] **T20 — Tests web y repositorio backend**
  RF: RF-42
  Hecho cuando: `EntrenadorControllerTest`, `GlobalExceptionHandlerTest` y `EntrenadorRepositoryTest` pasan con códigos, mensajes, orden, búsqueda y desasignación.

- [x] **T21 — Test de integración con BD real**
  RF: RF-43
  Hecho cuando: `EntrenadorServiceIntegrationTest` pasa en transacción con rollback, incluido el borrado de `75031000001` con desasignación y sin cambios persistentes.

- [x] **T22 — Suites frontend completas**
  RF: RF-44
  Hecho cuando: `npm run test:run` pasa con `entrenadorApi`, `validacionesEntrenador`, `ModalEntrenador`, `ListadoEntrenadores` y `App`.

## Fase 6 — Verificación

- [x] **T23 — Verificación final**
  RF: RF-45
  Hecho cuando: `.\mvnw.cmd test`, `.\mvnw.cmd package`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la BD no fue modificada y no se copió lógica de `/legacy`.
