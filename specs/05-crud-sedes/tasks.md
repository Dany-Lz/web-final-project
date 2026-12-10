# Tareas — 05 CRUD de Sedes

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Contrato backend

- [x] **T01 — Modelo `Sede` y DTOs**
  RF: RF-10, RF-11, RF-12, RF-20, RF-22
  Hecho cuando: el proyecto compila y una prueba de serialización confirma `{id, nombre, idCiudad, nombreCiudad, nombrePais}` y que `SedeRequestDTO` ignora campos desconocidos.

- [x] **T02 — `SedeRepository` con paginado, búsqueda y unicidad**
  RF: RF-05, RF-06, RF-07, RF-08, RF-17, RF-22
  Hecho cuando: un test de repositorio demuestra orden país→ciudad→sede→ID, búsqueda parcial por ID/nombre/ciudad/país sin acentos ni mayúsculas (incluida `ñ`/`ü`) y unicidad por ciudad con y sin exclusión.

- [x] **T03 — `ValidacionSedeException` y handler global**
  RF: RF-19, RF-20, RF-21, RF-25
  Hecho cuando: `ValidacionSedeException` responde 400 `{mensaje}`, `RecursoNoEncontradoException` responde 404, el duplicado `sede_pkey` responde el mensaje de ID duplicado y `competencia_id_sede_fkey` responde el mensaje de competencias asociadas.

## Fase 1 — Validación

- [x] **T04 — Validación del ID de sede**
  RF: RF-14, RF-18, RF-25
  Hecho cuando: `ValidadorSedeTest` cubre ID nulo, vacío, 2/3/5/6 caracteres, minúsculas y caracteres no A-Z, y confirma trim→mayúsculas y el mensaje exacto.

- [x] **T05 — Validación del nombre de sede**
  RF: RF-15, RF-18, RF-25
  Hecho cuando: `ValidadorSedeTest` cubre nombre nulo, vacío, 1/2/100/101 caracteres, sin letra, caracteres inválidos, acentos/`ñ`/`ü`, colapso de espacios y el mensaje exacto del primer error.

- [x] **T06 — Validación de ciudad**
  RF: RF-16, RF-18, RF-23, RF-25
  Hecho cuando: `ValidadorSedeTest` cubre ciudad nula, 2/3/5/6 caracteres y minúsculas, y confirma trim→mayúsculas y los mensajes exactos de obligatoria/formato.

## Fase 2 — Servicio y controlador

- [x] **T07 — Servicio: listado paginado y búsqueda**
  RF: RF-01, RF-02, RF-03, RF-04, RF-07, RF-08, RF-09
  Hecho cuando: `SedeServiceTest` verifica defaults 0/10, página fuera de rango con totales reales, búsqueda normalizada y `Los parámetros de paginación no son válidos.` para valores inválidos.

- [x] **T08 — Servicio: consulta y alta**
  RF: RF-10, RF-11, RF-14, RF-15, RF-16, RF-17, RF-18, RF-20
  Hecho cuando: tests de servicio cubren consulta normalizada con 404, alta válida, ID duplicado, nombre duplicado por ciudad, mismo nombre en otra ciudad, ciudad inexistente y orden de validaciones.

- [x] **T09 — Servicio: edición**
  RF: RF-12, RF-14, RF-15, RF-16, RF-17, RF-18, RF-20
  Hecho cuando: tests de servicio cubren edición válida con cambio de ciudad, exclusión de la propia sede en unicidad, `id` del body ignorado y 404 si la sede no existe.

- [x] **T10 — Servicio: borrado y traducción de FK**
  RF: RF-13, RF-21
  Hecho cuando: test de servicio confirma 204 si no tiene competencias, 404 si la sede no existe y el mensaje exacto si `competencia_id_sede_fkey` bloquea el borrado.

- [x] **T11 — Servicio: unicidad y pre-chequeo**
  RF: RF-22, RF-23, RF-24
  Hecho cuando: la verificación devuelve `existe=true/false`, excluye la propia sede, responde 400 con datos inválidos y 404 si `idExcluir` no existe; la consulta de ID reutiliza `obtener`.

- [x] **T12 — Controlador CRUD**
  RF: RF-10, RF-11, RF-12, RF-13, RF-24
  Hecho cuando: `SedeControllerTest` pasa para GET/POST/PUT/DELETE con 200/204/404/400, normalización de ID de ruta e `id` del body ignorado.

- [x] **T13 — Controlador: listado y `/unicidad`**
  RF: RF-01, RF-02, RF-03, RF-04, RF-22, RF-23
  Hecho cuando: `SedeControllerTest` verifica `page`/`size` vacíos→defaults, inválidos→400 exacto, `/unicidad` con/sin `idExcluir` y precedencia de la ruta literal sobre `/{id}`.

## Fase 3 — Cliente API y reglas UI

- [x] **T14 — Cliente API `sedeApi.js`**
  RF: RF-10, RF-11, RF-12, RF-13, RF-22, RF-23, RF-24, RF-29, RF-35, RF-36, RF-37, RF-38, RF-39
  Hecho cuando: `sedeApi.test.js` pasa cubriendo query params del listado, 200/404, unicidad con y sin `idExcluir`, POST/PUT/DELETE 204 y propagación de `{mensaje}`.

- [x] **T15 — Reglas UI `validacionesSede.js`**
  RF: RF-34, RF-35, RF-36, RF-37
  Hecho cuando: `validacionesSede.test.js` pasa con ID 2/3/5/6, nombre 1/2/100/101, sin letra, acentos/`ñ`/`ü`, colapso, ciudad 2/3/5/6, trim→mayúsculas y mensajes en español.

## Fase 4 — Interfaz

- [x] **T16 — Desplegable simple de ciudades en `ModalSede.jsx`**
  RF: RF-33
  Hecho cuando: `ModalSede.test.jsx` pasa para carga/error/reintento/vacío del catálogo completo, visualización `Ciudad (País)`, selección, alta sin preselección y edición con la ciudad actual; sin búsqueda ni paginación propias.

- [x] **T17 — Modal `ModalSede.jsx`: estructura y precarga**
  RF: RF-32
  Hecho cuando: el modal muestra ID, Nombre y Ciudad; en edición precarga y deshabilita el ID; en alta no preselecciona ciudad.

- [x] **T18 — Modal `ModalSede.jsx`: validaciones y pre-chequeos**
  RF: RF-34, RF-35, RF-36, RF-37
  Hecho cuando: los tests cubren errores inline, pre-chequeo de ID al salir, unicidad al salir del nombre o cambiar ciudad, estado pendiente de Guardar, respuestas obsoletas y fallo de red que no bloquea.

- [x] **T19 — Modal `ModalSede.jsx`: guardado y errores**
  RF: RF-32, RF-34, RF-37, RF-38
  Hecho cuando: los tests cubren cancelar sin guardar, éxito que cierra y recarga, fallo que mantiene abierto, duplicados `400` inline y Guardar deshabilitado con errores.

- [x] **T20 — Página `ListadoSedes.jsx`: tabla, paginación y búsqueda**
  RF: RF-26, RF-27, RF-28, RF-29, RF-31
  Hecho cuando: `ListadoSedes.test.jsx` pasa para tabla, indicador de rango, límites de paginación, debounce 500 ms, reinicio a página 0, conservación de búsqueda, respuestas obsoletas y estados carga/vacío/error.

- [x] **T21 — Página `ListadoSedes.jsx`: mutaciones y página vacía**
  RF: RF-30, RF-31, RF-39
  Hecho cuando: los tests cubren recarga conservando búsqueda, retroceso tras mutación, consulta normal vacía→última página, confirmación de borrado con ID y nombre, bloqueo por competencias, 404 y error genérico conservando la fila.

- [x] **T22 — Ruta `/sedes` y enlace en Sidebar**
  RF: RF-26, RF-40
  Hecho cuando: un test confirma que el ítem “Sedes” del sidebar navega a `/sedes` y renderiza `ListadoSedes`, con toda la interfaz en español.

## Fase 5 — Pruebas

- [x] **T23 — Tests unitarios backend**
  RF: RF-41
  Hecho cuando: `.\mvnw.cmd test` pasa con `ValidadorSedeTest` y `SedeServiceTest` completos.

- [x] **T24 — Tests web, repositorio e integración backend**
  RF: RF-41, RF-42
  Hecho cuando: pasan `SedeControllerTest`, `SedeRepositoryTest`, `SedeServiceIntegrationTest` y `GlobalExceptionHandlerTest`, incluidos unicidad con BD real, borrado de `ESTHB` bloqueado por competencia y cambio de ciudad con rollback.

- [x] **T25 — Suites frontend completas**
  RF: RF-43
  Hecho cuando: `npm run test:run` pasa con todas las suites Vitest/RTL de sedes (`sedeApi`, `ciudadApi`, `validacionesSede`, `ModalSede`, `ListadoSedes` y `App`).

## Fase 6 — Verificación

- [x] **T26 — Verificación final**
  RF: RF-44
  Hecho cuando: `.\mvnw.cmd test`, `.\mvnw.cmd package`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la BD no fue modificada y no se copió lógica de `/legacy`.
