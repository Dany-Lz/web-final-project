# Tareas — 07 Gestión de Competencias

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Contrato backend

- [x] **T01 — Modelo `Competencia` y DTOs**
  RF: RF-01, RF-13, RF-14, RF-17, RF-19, RF-21, RF-24, RF-27, RF-28, RF-29, RF-32
  Hecho cuando: el proyecto compila; la entidad mapea las columnas exactas sin alterar el esquema; y `CompetenciaRequestDTOTest`/`PaginaCompetenciasDTOTest` confirman fechas ISO, campos desconocidos ignorados, detalle con `inscripcionesAsociadas` y listado sin conteo.

- [x] **T02 — Repositorio: listado y utilidades de ID**
  RF: RF-05, RF-06, RF-07, RF-08, RF-10, RF-11, RF-15, RF-16, RF-24, RF-25, RF-52
  Hecho cuando: `CompetenciaRepositoryTest` verifica orden fecha→nombre→ID, búsqueda por nombre/sede/ciudad sin acentos (con `ñ`/`ü`), filtro por estado, totales, siguiente ID `Cnnn` y conteo de inscripciones.

- [x] **T03 — `ValidacionCompetenciaException` y handler global**
  RF: RF-09, RF-12, RF-16, RF-25, RF-30, RF-31, RF-32
  Hecho cuando: `GlobalExceptionHandlerTest` verifica `400 {mensaje}` para la excepción nueva, colisión `competencia_pkey`, checks `check_competencia_*` y JSON malformado, sin SQL ni stacktrace.

## Fase 1 — Validación

- [x] **T04 — `ValidadorCompetencia` completo**
  RF: RF-21, RF-22, RF-23, RF-27, RF-28, RF-29, RF-30
  Hecho cuando: `ValidadorCompetenciaTest` cubre nombre 0/1/100/101, fechas ausentes/iguales/invertidas/pasadas, sede vacía, los tres estados, transiciones permitidas y rechazos de mismo estado/retroceso/salto, con mensajes exactos y orden.

## Fase 2 — Servicio y controlador

- [x] **T05 — Servicio: listado y consulta**
  RF: RF-01, RF-02, RF-03, RF-04, RF-05, RF-06, RF-07, RF-08, RF-09, RF-10, RF-11, RF-12, RF-13, RF-34
  Hecho cuando: `CompetenciaServiceTest` verifica defaults 0/10, parámetros y estado inválidos, página fuera de rango, detalle con `inscripcionesAsociadas`, `404` y datos heredados sin recálculo.

- [x] **T06 — Servicio: alta y edición condicionada**
  RF: RF-14, RF-15, RF-16, RF-17, RF-18, RF-19, RF-20, RF-27, RF-28, RF-29, RF-30, RF-33
  Hecho cuando: tests cubren alta en `Programada` con ID automático, `id`/`estado` del body ignorados, overflow y colisión como `400`, edición completa en `Programada`, edición solo de nombre fuera de ella, rechazo de cambios y `404`.

- [x] **T07 — Servicio: transición y borrado**
  RF: RF-21, RF-22, RF-23, RF-24, RF-25, RF-26, RF-33
  Hecho cuando: tests cubren transiciones permitidas y rechazos, persistencia sin cálculo por fechas, borrado sin inscripciones, `400` con conservación si las hay, captura del trigger y `404`.

- [x] **T08 — Controlador completo**
  RF: RF-01, RF-02, RF-03, RF-04, RF-08, RF-09, RF-10, RF-11, RF-12, RF-13, RF-14, RF-15, RF-16, RF-17, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-24, RF-25, RF-26, RF-31, RF-32, RF-34
  Hecho cuando: `CompetenciaControllerTest` verifica listado, consulta, `POST`/`PUT`/`PUT /estado`, `DELETE` con `204`/`400`/`404`, defaults, body nulo/malformado/tipos/campos desconocidos y `id` del body ignorado.

## Fase 3 — Cliente API y reglas UI

- [x] **T09 — Cliente API y catálogo de sedes**
  RF: RF-13, RF-14, RF-15, RF-16, RF-17, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-24, RF-25, RF-26, RF-38, RF-39, RF-40, RF-41, RF-42, RF-43, RF-44, RF-45, RF-46, RF-47, RF-48, RF-49, RF-50, RF-51, RF-52, RF-53, RF-54, RF-55
  Hecho cuando: `competenciaApi.test.js` cubre query params, detalle, mutaciones, propagación de `{mensaje}`, red y `AbortError`; y `sedeApi.test.js` confirma `obtenerTodasLasSedes` con una y varias páginas.

- [x] **T10 — Reglas UI `validacionesCompetencia.js`**
  RF: RF-48
  Hecho cuando: `validacionesCompetencia.test.js` cubre nombre, fechas, sede, formulario en alta/`Programada`/otros estados, normalización y mensajes en español.

## Fase 4 — Interfaz

- [x] **T11 — Modal completo**
  RF: RF-45, RF-46, RF-47, RF-48, RF-55
  Hecho cuando: `ModalCompetencia.test.jsx` verifica campos, aviso de alta `Programada`, precarga, deshabilitación de sede/fechas fuera de `Programada`, sedes carga/error/vacío, errores inline, payload solo con nombre cuando corresponde, `400` del servidor, cancelar, éxito que cierra y recarga, y fallo que mantiene abierto.

- [x] **T12 — Listado: tabla, paginación, búsqueda y filtro**
  RF: RF-35, RF-36, RF-37, RF-38, RF-39, RF-40, RF-41, RF-42
  Hecho cuando: `ListadoCompetencias.test.jsx` verifica título, columnas, fechas `dd/mm/aaaa`, solicitud 0/10, debounce 500 ms, filtro por estado, conservación de filtros, respuestas obsoletas, límites de paginación y estados carga/vacío/error.

- [x] **T13 — Listado: recarga, página vacía y acciones de estado**
  RF: RF-43, RF-44, RF-49, RF-50, RF-51
  Hecho cuando: tests cubren recarga conservando filtros, retroceso tras mutación, consulta con `content` vacío y `totalElements>0`, visibilidad de Iniciar/Finalizar, confirmación, cancelación, éxito con recarga y fallo que conserva el estado.

- [x] **T14 — Listado: borrado con conteo**
  RF: RF-52, RF-53, RF-54
  Hecho cuando: tests cubren detalle con código/nombre/sede/ciudad/inscripciones, bloqueo sin enviar `DELETE` si hay inscripciones, borrado con 0, `404` con recarga y red/`500` conservando la fila.

- [x] **T15 — Ruta `/competencias` y estilos**
  RF: RF-35, RF-36, RF-37, RF-56
  Hecho cuando: `App.test.jsx` mockea `competenciaApi` y confirma que el ítem “Competencias” navega a `/competencias`, renderiza el listado y toda la interfaz está en español; el CSS nuevo aplica el filtro y los distintivos de estado sin romper `npm run lint`.

## Fase 5 — Pruebas

- [x] **T16 — Tests unitarios backend**
  RF: RF-57
  Hecho cuando: `ValidadorCompetenciaTest` y `CompetenciaServiceTest` pasan completos.

- [x] **T17 — Tests web, handler, DTOs y repositorio**
  RF: RF-57
  Hecho cuando: `CompetenciaControllerTest`, `GlobalExceptionHandlerTest`, `CompetenciaRequestDTOTest`, `PaginaCompetenciasDTOTest` y `CompetenciaRepositoryTest` pasan completos.

- [x] **T18 — Test de integración con BD real**
  RF: RF-58
  Hecho cuando: `CompetenciaServiceIntegrationTest` pasa con rollback, incluido alta con ID generado, transición, borrado de competencia temporal y bloqueo de `C001`, sin cambios persistentes.

- [x] **T19 — Suites frontend completas**
  RF: RF-59
  Hecho cuando: `npm run test:run` pasa con `competenciaApi`, `sedeApi`, `validacionesCompetencia`, `ModalCompetencia`, `ListadoCompetencias` y `App`.

## Fase 6 — Verificación

- [x] **T20 — Verificación final**
  RF: RF-60
  Hecho cuando: `.\mvnw.cmd test`, `.\mvnw.cmd package`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la BD no fue modificada y no se copió lógica de `/legacy`.
