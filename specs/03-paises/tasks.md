# Tareas — 03 CRUD de Países

## Fase 1 — Contrato, persistencia y validación (backend)

- [x] **T01 — DTO de entrada de país**
  - RF: RF-04, RF-09, RF-11, RF-17
  - Hecho cuando: existe `dto/PaisRequestDTO` (`id`, `nombre`, `@JsonIgnoreProperties(ignoreUnknown=true)`) y compila; un body con campos extra no falla al deserializar.

- [x] **T02 — Excepción de validación y handler global**
  - RF: RF-06, RF-08, RF-14, RF-15, RF-16, RF-17, RF-20
  - Hecho cuando: `ValidacionPaisException` existe, `GlobalExceptionHandler` la mapea a 400 `{mensaje}` y un `pais_pkey` duplicado responde mensaje en español sin SQL ni stacktrace.

- [x] **T03 — Repositorio de países**
  - RF: RF-01, RF-06, RF-08, RF-10, RF-12, RF-13, RF-14, RF-15
  - Hecho cuando: `PaisRepository` expone listado ordenado por nombre ascendente, `existsById` y comprobación de nombre único ignorando acentos/mayúsculas con exclusión opcional de un ID; los tests de repositorio pasan.

- [x] **T04 — Validador de país**
  - RF: RF-05, RF-07, RF-16, RF-18, RF-19
  - Hecho cuando: `ValidadorPais` valida ID (3 letras A-Z solo en alta) y nombre (2–100 y caracteres permitidos), aplica trim/mayúsculas y devuelve el primer mensaje en el orden ID→nombre; `ValidadorPaisTest` pasa.

## Fase 2 — Casos de uso y API REST (backend)

- [x] **T05 — Servicio: listar, consultar y crear**
  - RF: RF-01, RF-02, RF-03, RF-04, RF-05, RF-06, RF-07, RF-08, RF-18, RF-19, RF-20
  - Hecho cuando: `PaisService` lista ordenado, consulta con 404, crea validando ID y nombre, rechaza ID/nombre duplicados sin sobrescribir y persiste con trim/mayúsculas; sus tests unitarios pasan.

- [x] **T06 — Servicio: editar con ID inmutable**
  - RF: RF-08, RF-09, RF-10, RF-11, RF-18, RF-19
  - Hecho cuando: `PaisService.actualizar` usa el ID de ruta, responde 404 si no existe, ignora el `id` del body, no valida formato/unicidad del ID y comprueba unicidad de nombre excluyendo el propio país; sus tests pasan.

- [x] **T07 — Servicio: eliminar y traducir dependencias del trigger**
  - RF: RF-12, RF-13, RF-14, RF-15, RF-20
  - Hecho cuando: borrar un país sin dependencias responde 204; ID inexistente → 404; con atletas/ciudades → 400 con el mensaje exacto del trigger (atletas prevalece) y el registro permanece; los tests unitarios e de integración pasan.

- [x] **T08 — Controlador REST de países**
  - RF: RF-01, RF-02, RF-03, RF-04, RF-09, RF-10, RF-12, RF-13, RF-14, RF-15
  - Hecho cuando: `PaisController` expone `GET /api/paises`, `GET/{id}`, `POST`, `PUT/{id}` y `DELETE/{id}` delegando en `PaisService`, con 200/204/404/400 según contrato; `PaisControllerTest` pasa.

## Fase 3 — Pruebas del backend

- [x] **T09 — Pruebas JUnit del backend**
  - RF: RF-35
  - Hecho cuando: existen y pasan `ValidadorPaisTest`, `PaisServiceTest`, `PaisServiceIntegrationTest`, `PaisControllerTest` y `PaisRepositoryTest`, cubriendo los casos listados en RF-35 (`.\mvnw.cmd test` en verde).

## Fase 4 — Cliente API y reglas del frontend

- [x] **T10 — Cliente API del frontend**
  - RF: RF-22, RF-23, RF-24, RF-31, RF-32, RF-33
  - Hecho cuando: `paisApi.js` exporta `obtenerPaises`, `obtenerPais`, `guardarPais` (POST alta/PUT edición) y `eliminarPais`, propagando `{mensaje}` en 400/404; `paisApi.test.js` pasa.

- [x] **T11 — Reglas de validación puras del frontend**
  - RF: RF-28, RF-30, RF-34
  - Hecho cuando: `validacionesPais.js` valida ID (3 A-Z, trim→mayúsculas) y nombre (2–100 y caracteres permitidos), omite el ID en edición, calcula el primer error y normaliza el payload; `validacionesPais.test.js` pasa.

## Fase 5 — Interfaz de usuario

- [x] **T12 — Modal de alta/edición**
  - RF: RF-27, RF-28, RF-29, RF-30, RF-31
  - Hecho cuando: `ModalPais.jsx` muestra errores inline, deshabilita “Guardar” con errores, aplica trim/mayúsculas, mantiene el ID de solo lectura en edición, muestra el error del servidor sin cerrar y sin mensaje de éxito; `ModalPais.test.jsx` pasa.

- [x] **T13 — Página de listado con búsqueda y borrado**
  - RF: RF-21, RF-22, RF-23, RF-24, RF-25, RF-26, RF-32, RF-33, RF-34
  - Hecho cuando: `ListadoPaises.jsx` muestra tabla ID/nombre/acciones, filtra localmente por ID/nombre sin mayúsculas ni acentos, diferencia carga/vacío/error, pide confirmación al borrar, muestra el mensaje del servidor y recarga tras mutaciones; `ListadoPaises.test.jsx` pasa.

- [x] **T14 — Ruta y enlace de menú**
  - RF: RF-21
  - Hecho cuando: `App.jsx` registra `/paises` y `Sidebar.jsx` muestra “Países”; al pulsarlo se navega y renderiza la página.

## Fase 6 — Pruebas del frontend y verificación final

- [x] **T15 — Pruebas frontend y verificación final**
  - RF: RF-36, RF-37
  - Hecho cuando: las suites Vitest/RTL de API, reglas, modal y página pasan; `npm run test:run`, `npm run lint`, `.\mvnw.cmd test` y los builds de backend/frontend terminan en verde.

## Fase 7 — Detalles adicionales

- [x] **T16 — Pre-chequeo inline de ID duplicado**
  - RF: RF-38
  - Hecho cuando: `paisApi.js` expone `consultarExistenciaPais` (200 → existe, 404 → libre, otros errores propagan mensaje) y `ModalPais.jsx` muestra inline “Ya existe un país con este ID.”, deshabilita “Guardar”, ignora la comprobación en edición y no bloquea ante fallo de red; `paisApi.test.js` y `ModalPais.test.jsx` pasan.

- [x] **T17 — Debounce de búsqueda local**
  - RF: RF-39
  - Hecho cuando: `ListadoPaises.jsx` actualiza el input al instante y filtra 500 ms después de la última pulsación, cancelando el temporizador al cambiar o desmontar; `ListadoPaises.test.jsx` verifica el debounce y pasa.
