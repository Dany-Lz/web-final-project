# Tareas — 04 CRUD de Ciudades

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Contrato backend

- [x] **T01 — Modelo `Ciudad` y DTOs**
  RF: RF-10, RF-11, RF-12, RF-20, RF-22
  Hecho cuando: el proyecto compila y una prueba de serialización confirma `{id, nombre, idPais, nombrePais}` y que `CiudadRequestDTO` ignora campos desconocidos.

- [x] **T02 — `CiudadRepository` con paginado, búsqueda y unicidad**
  RF: RF-05, RF-06, RF-07, RF-08, RF-17, RF-22
  Hecho cuando: un test de repositorio demuestra orden país→ciudad→ID, búsqueda parcial por ID/nombre/país sin acentos y unicidad por país con y sin exclusión.

- [x] **T03 — `BusquedaNormalizada` compartida**
  RF: RF-06
  Hecho cuando: `BusquedaNormalizada.construirPatron("  Bogotá ")` devuelve `%bogota%` y `AtletaService` sigue pasando sus tests.

- [x] **T04 — `ValidacionCiudadException` y handler global**
  RF: RF-19, RF-20, RF-21
  Hecho cuando: `ValidacionCiudadException` responde 400 `{mensaje}`, `RecursoNoEncontradoException` responde 404 y el duplicado `ciudad_pkey` responde el mensaje de ID duplicado.

## Fase 1 — Validación

- [x] **T05 — `ValidadorCiudad`**
  RF: RF-14, RF-15, RF-16, RF-18, RF-23
  Hecho cuando: `ValidadorCiudadTest` cubre ID 2/3/5/6, nombre 1/2/100/101, colapso de espacios, letra obligatoria, caracteres permitidos y país 2/3/4; todos pasan.

## Fase 2 — Servicio y controlador

- [x] **T06 — Servicio: listado paginado**
  RF: RF-01, RF-02, RF-03, RF-04, RF-07, RF-08, RF-09
  Hecho cuando: `CiudadServiceTest` verifica defaults 0/10, página fuera de rango con totales reales y 400 con `Los parámetros de paginación no son válidos.`.

- [x] **T07 — Servicio: consulta, alta y edición**
  RF: RF-10, RF-11, RF-12, RF-14, RF-15, RF-16, RF-17, RF-18
  Hecho cuando: tests de servicio cubren alta válida, ID duplicado, nombre duplicado por país, nombre permitido en otro país, país inexistente, edición con cambio de país e `id` de body ignorado.

- [x] **T08 — Servicio: borrado y traducción de FK**
  RF: RF-13, RF-21
  Hecho cuando: test de servicio confirma 404 si no existe, 204 si no tiene sedes y mensaje específico si `sede_id_ciudad_fkey` bloquea el borrado.

- [x] **T09 — Servicio: unicidad y pre-chequeo de ID**
  RF: RF-22, RF-23, RF-24
  Hecho cuando: la verificación de nombre devuelve `existe=true/false`, excluye la propia ciudad, lanza 404 si `idExcluir` no existe, y la consulta de ID reutiliza `obtener` con 200/404.

- [x] **T10 — Controlador CRUD**
  RF: RF-10, RF-11, RF-12, RF-13, RF-24
  Hecho cuando: `CiudadControllerTest` pasa para GET/POST/PUT/DELETE con 200/204/404/400, normalización de ID de ruta e `id` de body ignorado.

- [x] **T11 — Controlador: paginación y `/unicidad`**
  RF: RF-01, RF-02, RF-03, RF-04, RF-22, RF-23
  Hecho cuando: `CiudadControllerTest` verifica `page`/`size` vacíos→defaults, inválidos→400 exacto y `/unicidad` con/sin `idExcluir`.

## Fase 3 — Cliente API y reglas UI

- [x] **T12 — Cliente API `ciudadApi.js`**
  RF: RF-10, RF-11, RF-12, RF-13, RF-22, RF-23, RF-24, RF-28, RF-29, RF-34, RF-35, RF-37
  Hecho cuando: `ciudadApi.test.js` pasa cubriendo query params, 200/404, unicidad, POST/PUT/DELETE y propagación de `{mensaje}`.

- [x] **T13 — Reglas UI `validacionesCiudad.js`**
  RF: RF-33, RF-34, RF-35, RF-39
  Hecho cuando: `validacionesCiudad.test.js` pasa con ID 2/3/5/6, nombre 1/2/100/101, sin letra, colapso de espacios, país 2/3/4 y mensajes en español.

## Fase 4 — Interfaz

- [x] **T14 — Modal `ModalCiudad.jsx`**
  RF: RF-31, RF-32, RF-33, RF-34, RF-35, RF-36, RF-38, RF-39
  Hecho cuando: `ModalCiudad.test.jsx` pasa para países carga/error/reintento/vacío, ID deshabilitado en edición, pre-chequeos, estado pendiente, fallo de red, duplicados inline y Guardar deshabilitado.

- [x] **T15 — Página `ListadoCiudades.jsx`**
  RF: RF-25, RF-26, RF-27, RF-28, RF-29, RF-30, RF-37, RF-39
  Hecho cuando: `ListadoCiudades.test.jsx` pasa para tabla, rango, paginación, debounce 500 ms, reinicio/preservación, respuestas obsoletas, página vacía con total>0, estados y borrado.

- [x] **T16 — Ruta `/ciudades` y enlace en Sidebar**
  RF: RF-25, RF-39
  Hecho cuando: un test confirma que el ítem “Ciudades” del sidebar navega a `/ciudades` y renderiza `ListadoCiudades`.

## Fase 5 — Pruebas

- [x] **T17 — Tests unitarios backend**
  RF: RF-40
  Hecho cuando: `.\mvnw.cmd test` pasa con `ValidadorCiudadTest` y `CiudadServiceTest` completos.

- [x] **T18 — Tests web, repositorio e integración backend**
  RF: RF-40, RF-41
  Hecho cuando: pasan `CiudadControllerTest`, `CiudadRepositoryTest` y `CiudadServiceIntegrationTest`, incluido el borrado de `HAB` bloqueado por `COLHB` con rollback.

- [x] **T19 — Suites frontend completas**
  RF: RF-42
  Hecho cuando: `npm run test:run` pasa con todas las suites Vitest/RTL de ciudades (`ciudadApi`, `validacionesCiudad`, `ModalCiudad`, `ListadoCiudades`).

## Fase 6 — Verificación

- [x] **T20 — Verificación final**
  RF: RF-43
  Hecho cuando: `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la BD no fue modificada y no se copió lógica de `/legacy`.
