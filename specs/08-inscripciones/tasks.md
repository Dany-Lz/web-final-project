# Tareas — 08 Gestión de Inscripciones

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Contrato backend

- [x] **T01 — Clave compuesta y entidad `Inscripcion`**
  RF: RF-16, RF-17, RF-19, RF-20, RF-21, RF-23, RF-25, RF-26, RF-27, RF-29, RF-30, RF-36
  Hecho cuando: `InscripcionId` es `Serializable` con `equals`/`hashCode`; la entidad mapea las columnas exactas, `esta_completa` es de solo lectura y el proyecto compila sin alterar el esquema.

- [x] **T02 — DTOs de entrada, salida y página**
  RF: RF-01, RF-13, RF-14, RF-16, RF-18, RF-19, RF-20, RF-21, RF-23, RF-24, RF-27, RF-28, RF-30, RF-34, RF-42, RF-60, RF-61
  Hecho cuando: los DTOs deserializan/serializan los campos de la spec, ignoran desconocidos, el detalle incluye `marcasAsociadas`, el listado no, y los tests de DTOs pasan.

- [x] **T03 — Repositorio: listado, filtros, orden y conteo de marcas**
  RF: RF-05, RF-06, RF-07, RF-08, RF-09, RF-10, RF-11, RF-13, RF-14, RF-16, RF-30, RF-36, RF-61
  Hecho cuando: la consulta pagina, busca por nombre/apellidos/CI sin acentos, filtra por competencia/estado/resultado/completada, ordena por fecha DESC NULLS LAST → nombre atleta → nombre competencia → IDs y cuenta marcas.

- [x] **T04 — Excepción y handler global**
  RF: RF-04, RF-12, RF-25, RF-33, RF-34
  Hecho cuando: `ValidacionInscripcionException` y los errores de `inscripcion_pkey`/checks/triggers responden `400 {mensaje}` con los textos de la spec, sin SQL ni stacktrace.

## Fase 1 — Validación

- [x] **T05 — `ValidadorInscripcion` completo**
  RF: RF-04, RF-09, RF-10, RF-11, RF-12, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-24, RF-28, RF-32, RF-34
  Hecho cuando: valida cuerpo, atleta, competencia, fecha de inicio en rango, fecha de fin/estado, resultado con defaults, medallas, entrenador y filtros; reporta solo el primer error con mensajes exactos.

## Fase 2 — Servicio y controlador

- [x] **T06 — Servicio: listado, filtros y detalle**
  RF: RF-01, RF-02, RF-03, RF-04, RF-05, RF-06, RF-07, RF-08, RF-09, RF-10, RF-11, RF-12, RF-13, RF-14, RF-15, RF-16, RF-36, RF-61
  Hecho cuando: aplica defaults 0/10, rechaza parámetros y filtros inválidos, devuelve metadatos reales, detalle con `marcasAsociadas`, `404` y datos heredados sin corregir.

- [x] **T07 — Servicio: alta y edición**
  RF: RF-17, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-24, RF-25, RF-26, RF-27, RF-28, RF-29, RF-32, RF-35
  Hecho cuando: el alta exige atleta/competencia "Programada" y reglas de fecha/resultado/medallas/entrenador; la edición ignora la identidad del cuerpo, aplica reglas contra el estado actual, detecta duplicado y refresca `estaCompleta`.

- [x] **T08 — Servicio: borrado**
  RF: RF-30, RF-31, RF-35
  Hecho cuando: elimina una inscripción existente con `204`, la BD elimina sus marcas en cascada y una inexistente responde `404` sin cambios.

- [x] **T09 — Controlador REST completo**
  RF: RF-01, RF-02, RF-03, RF-04, RF-13, RF-14, RF-15, RF-16, RF-17, RF-26, RF-30, RF-31, RF-32, RF-33
  Hecho cuando: `InscripcionControllerTest` verifica listado, detalle, `POST`/`PUT`/`DELETE`, `200`, `204`, `400`, `404` y el contrato `{mensaje}`.

## Fase 3 — Cliente API y reglas UI

- [x] **T10 — `inscripcionApi` completo**
  RF: RF-01, RF-02, RF-03, RF-04, RF-05, RF-06, RF-08, RF-09, RF-10, RF-11, RF-13, RF-14, RF-16, RF-17, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-24, RF-25, RF-26, RF-27, RF-28, RF-29, RF-30, RF-31, RF-35, RF-41, RF-48, RF-60, RF-61, RF-63
  Hecho cuando: cubre listado con filtros, detalle, alta, edición y borrado; propaga `{mensaje}` y traduce red/`AbortError`; `inscripcionApi.test.js` pasa.

- [x] **T11 — Catálogos de competencias y entrenadores**
  RF: RF-38, RF-39, RF-53, RF-54, RF-55, RF-58
  Hecho cuando: `obtenerCompetenciasProgramadas` y `obtenerTodosLosEntrenadores` paginan de a 100 y sus tests cubren una y varias páginas.

- [x] **T12 — Reglas UI `validacionesInscripcion.js`**
  RF: RF-19, RF-20, RF-21, RF-22, RF-23, RF-24, RF-56, RF-57, RF-59
  Hecho cuando: `validacionesInscripcion.test.js` cubre fechas/rango, reglas según estado, resultado/medallas y mensajes en español.

## Fase 4 — Interfaz

- [x] **T13 — Modal: estructura, catálogos y precarga**
  RF: RF-51, RF-52, RF-53, RF-54, RF-55
  Hecho cuando: muestra todos los campos, carga atletas/competencias programadas/entrenadores con carga/error/vacío y al elegir competencia precarga y limita la fecha de inicio.

- [x] **T14 — Modal: reglas por estado, validación y envío**
  RF: RF-56, RF-57, RF-58, RF-59, RF-60
  Hecho cuando: en "Programada" deshabilita fin y restringe resultado, en edición fija atleta/competencia, valida inline, asocia `400` al campo, cierra y recarga al guardar y permanece abierto ante fallo.

- [x] **T15 — Listado: tabla, paginación, búsqueda y estados**
  RF: RF-41, RF-42, RF-43, RF-44, RF-47, RF-48
  Hecho cuando: renderiza columnas, fechas `dd/mm/aaaa`, "Mostrando X–Y de Z", debounce de 500 ms y estados carga/vacío/error con respuestas obsoletas ignoradas.

- [x] **T16 — Listado: filtros, recarga y retroceso**
  RF: RF-45, RF-46, RF-49, RF-50
  Hecho cuando: los filtros reinician a página 0, se conservan al paginar y tras mutar se recarga la página actual o se retrocede si queda vacía.

- [x] **T17 — Listado: confirmación y borrado**
  RF: RF-61, RF-62, RF-63
  Hecho cuando: la confirmación muestra atleta, CI, competencia y marcas, advierte la cascada, maneja `404`, red y `500` conservando la fila.

- [x] **T18 — Ruta, sidebar y estilos**
  RF: RF-41, RF-42, RF-45, RF-68
  Hecho cuando: `/inscripciones` está registrada y enlazada desde el sidebar, y el CSS nuevo aplica toolbar/distintivos sin romper `npm run lint`.

## Fase 5 — Pruebas

- [x] **T19 — Tests backend: validador, servicio y controlador**
  RF: RF-64
  Hecho cuando: `ValidadorInscripcionTest`, `InscripcionServiceTest` e `InscripcionControllerTest` pasan completos.

- [x] **T20 — Tests backend: handler, DTOs y repositorio**
  RF: RF-64
  Hecho cuando: `GlobalExceptionHandlerTest`, los tests de DTOs e `InscripcionRepositoryTest` pasan completos.

- [x] **T21 — Test de integración con BD real**
  RF: RF-65
  Hecho cuando: `InscripcionServiceIntegrationTest` cubre alta en `C003`, edición/fin en `C004`, duplicado, rechazo en "Programada" y cascada de marcas, todo con rollback.

- [x] **T22 — Tests frontend: API, validaciones y modal**
  RF: RF-66
  Hecho cuando: `inscripcionApi`, `validacionesInscripcion`, `competenciaApi`, `entrenadorApi` y `ModalInscripcion` pasan con `npm run test:run`.

- [x] **T23 — Tests frontend: listado y App**
  RF: RF-66, RF-41
  Hecho cuando: `ListadoInscripciones.test.jsx` y `App.test.jsx` pasan y cubren tabla, filtros, paginación, borrado, ruta y navegación.

## Fase 6 — Verificación

- [x] **T24 — Verificación final**
  RF: RF-67, RF-68
  Hecho cuando: `.\mvnw.cmd test`, `.\mvnw.cmd package`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la BD no fue modificada, no se copió lógica de `/legacy` y toda la interfaz está en español.

## Fase 7 — Refinamiento UX de inscripciones

- [x] **T25 — Spec y tareas del refinamiento**
  RF: RF-45, RF-51, RF-52, RF-53, RF-56, RF-57, RF-58
  Hecho cuando: la spec refleja autocompletado asíncrono de atleta/competencia, Resultado y Medallas de solo lectura en alta y en competencia "Programada", y filtros sin Resultado.

- [x] **T26 — Componente `SelectorBuscable`**
  RF: RF-52, RF-53
  Hecho cuando: el autocompletado busca al servidor con debounce, cancela respuestas obsoletas, permite seleccionar/limpiar con teclado y ratón, y muestra estados de carga, error con reintento, sin resultados y sin catálogo.

- [x] **T27 — Integración de atleta y competencia en el modal**
  RF: RF-52, RF-53, RF-55
  Hecho cuando: el alta usa `SelectorBuscable` para atletas y competencias programadas, sin cargar catálogos completos, y al elegir competencia precarga la fecha y limita el rango.

- [x] **T28 — Resultado y medallas de solo lectura**
  RF: RF-51, RF-56, RF-57, RF-58
  Hecho cuando: en alta y en edición con competencia "Programada" ambos campos están deshabilitados con valores informativos; en edición "En curso"/"Finalizada" siguen editables y el payload conserva los valores.

- [x] **T29 — Filtros del listado**
  RF: RF-45
  Hecho cuando: no existe el filtro Resultado y el filtro de finalización muestra "Todas las inscripciones", "Completadas" y "Pendientes" con un `aria-label` inequívoco.

- [x] **T30 — Tests de modal y listado**
  RF: RF-66
  Hecho cuando: pasan los tests de `SelectorBuscable`, `ModalInscripcion` y `ListadoInscripciones` para los nuevos comportamientos, sin depender de cargas completas ni del filtro Resultado.

- [x] **T31 — Verificación final del refinamiento**
  RF: RF-67, RF-68
  Hecho cuando: `npm run test:run`, `npm run lint`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` pasan y la interfaz permanece en español.
