# Tareas — 09 Gestión de Marcas y Puestos

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Contrato backend

- [x] **T01 — Entidades `Marca` y `TipoPrueba`**
  RF: RF-13, RF-15, RF-16, RF-25, RF-34, RF-35, RF-36
  Hecho cuando: ambas entidades mapean las columnas exactas (`numeric(10,2)`, longitudes, nulabilidad), las asociaciones son de solo lectura y el proyecto compila sin alterar el esquema.

- [x] **T02 — DTOs de marca, página y tipo**
  RF: RF-01, RF-13, RF-14, RF-27, RF-32, RF-34, RF-35
  Hecho cuando: los DTOs cubren el contrato de RF-13, ignoran campos desconocidos, exponen la página y el tipo de prueba.

- [x] **T03 — Repositorio de marcas**
  RF: RF-05, RF-06, RF-07, RF-08, RF-10, RF-21, RF-22, RF-23
  Hecho cuando: pagina, busca por atleta/CI/competencia sin acentos, filtra por tipo, ordena de forma determinista, verifica duplicados y calcula el máximo ID solo con `^M[0-9]{3}$`.

- [x] **T04 — Repositorio y API de tipos de prueba**
  RF: RF-09, RF-16, RF-35, RF-36
  Hecho cuando: `GET /api/tipos-prueba` lista ordenado por nombre/ID y no existe ningún endpoint de escritura de tipos.

- [x] **T05 — Excepción y handler global**
  RF: RF-04, RF-09, RF-17, RF-18, RF-19, RF-21, RF-23, RF-31, RF-32
  Hecho cuando: `ValidacionMarcaException` y los errores `marca_pkey`, checks y FKs de `marca` responden `400 {mensaje}` con los textos de la spec, sin SQL ni stacktrace.

## Fase 1 — Validación

- [x] **T06 — Validador: paginación, filtro, valor y puesto**
  RF: RF-02, RF-03, RF-04, RF-09, RF-18, RF-19, RF-32
  Hecho cuando: valida defaults 0/10, rango 1–999, filtro de tipo, cuerpo, valor (`>0`, 2 decimales, máximo) y puesto (`1–999`), reportando solo el primer error.

- [x] **T07 — Validador: estado, fecha y fecha heredada**
  RF: RF-17, RF-20, RF-26, RF-30
  Hecho cuando: exige "En curso"/"Finalizada" al crear, valida la fecha dentro del rango inclusive y conserva la fecha heredada no modificada en edición.

## Fase 2 — Servicio y controlador

- [x] **T08 — Servicio: listado y detalle**
  RF: RF-01, RF-02, RF-03, RF-04, RF-05, RF-06, RF-07, RF-08, RF-09, RF-10, RF-11, RF-12, RF-13, RF-29, RF-30
  Hecho cuando: aplica defaults, rechaza parámetros/filtros inválidos, devuelve metadatos reales y `404` para ID de ruta inválido o inexistente.

- [x] **T09 — Servicio: alta**
  RF: RF-14, RF-15, RF-16, RF-17, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-30, RF-33
  Hecho cuando: exige inscripción y tipo existentes, competencia habilitada, rechaza duplicados, valida valor/puesto/fecha, genera `Mnnn` y es atómica.

- [x] **T10 — Servicio: edición y borrado**
  RF: RF-24, RF-25, RF-26, RF-27, RF-28, RF-29, RF-30, RF-33
  Hecho cuando: la edición ignora identidad/inscripción/tipo del cuerpo, permite cualquier estado y conserva la fecha heredada; el borrado responde `404` si no existe.

- [x] **T11 — Controlador REST de marcas**
  RF: RF-01, RF-02, RF-03, RF-04, RF-13, RF-14, RF-15, RF-16, RF-17, RF-24, RF-25, RF-26, RF-27, RF-28, RF-29, RF-30, RF-31, RF-32
  Hecho cuando: expone listado, detalle, alta, edición y borrado con `200`, `204`, `400`, `404` y el contrato `{mensaje}`.

## Fase 3 — Cliente API y reglas UI

- [x] **T12 — Clientes `marcaApi` y `tipoPruebaApi`**
  RF: RF-01, RF-02, RF-03, RF-04, RF-08, RF-09, RF-10, RF-11, RF-13, RF-14, RF-15, RF-16, RF-17, RF-18, RF-19, RF-20, RF-21, RF-22, RF-23, RF-24, RF-25, RF-26, RF-27, RF-28, RF-29, RF-30, RF-31, RF-34, RF-45, RF-51, RF-53, RF-58, RF-59
  Hecho cuando: cubren listado con filtros, detalle, mutaciones y tipos; propagan `{mensaje}` y traducen red/`AbortError`.

- [x] **T13 — Reglas UI `validacionesMarca`**
  RF: RF-18, RF-19, RF-20, RF-39, RF-53, RF-56
  Hecho cuando: valida valor con coma/punto y 2 decimales, puesto, fecha opcional y fecha heredada sin cambios, expone `validarFormulario` y normaliza el payload.

## Fase 4 — Interfaz

- [x] **T14 — `ModalMarca`: alta, datos fijos y tipos**
  RF: RF-50, RF-51, RF-52
  Hecho cuando: muestra atleta/competencia de solo lectura, carga tipos con carga/error/reintento/vacío y limita la fecha al rango de la competencia.

- [x] **T15 — `ModalMarca`: validación, envío y edición**
  RF: RF-53, RF-54, RF-55, RF-56, RF-59
  Hecho cuando: valida inline, asocia `400` al campo, precarga la edición con atleta/competencia/tipo fijos, cierra e informa éxito y permanece abierto ante fallo.

- [x] **T16 — `ListadoMarcas`: tabla, paginación, búsqueda, filtro y estados**
  RF: RF-37, RF-38, RF-39, RF-40, RF-41, RF-42, RF-43, RF-44
  Hecho cuando: renderiza columnas, valor con coma y 2 decimales, fechas `dd/mm/aaaa`, "Mostrando X–Y de Z", debounce de 500 ms, filtro por tipo y estados carga/vacío/error.

- [x] **T17 — `ListadoMarcas`: recarga, retroceso, edición y borrado**
  RF: RF-45, RF-46, RF-55, RF-57, RF-58, RF-59
  Hecho cuando: recarga conservando filtros, retrocede si la página queda vacía, abre edición y confirma el borrado mostrando atleta/competencia/tipo/valor/puesto, manejando `404`, red y `500`.

- [x] **T18 — Acción "Añadir marca" en inscripciones**
  RF: RF-48, RF-49, RF-50
  Hecho cuando: cada fila ofrece la acción, queda oculta/deshabilitada en "Programada" y abre `ModalMarca` con atleta y competencia fijos.

- [x] **T19 — Ruta, sidebar, estilos y enlace guiado**
  RF: RF-37, RF-47, RF-64
  Hecho cuando: `/marcas` está registrada y enlazada desde el sidebar, ofrece acceso a `/inscripciones` para el alta y el CSS nuevo no rompe `npm run lint`.

## Fase 5 — Pruebas

- [x] **T20 — Tests backend: validador, servicio y controlador**
  RF: RF-60
  Hecho cuando: `ValidadorMarcaTest`, `MarcaServiceTest` y `MarcaControllerTest` pasan completos.

- [x] **T21 — Tests backend: repositorio, DTOs, handler y tipos**
  RF: RF-60
  Hecho cuando: `MarcaRepositoryTest`, los tests de DTOs, `GlobalExceptionHandlerTest` y `TipoPruebaControllerTest` pasan completos.

- [x] **T22 — Test de integración con BD real**
  RF: RF-61
  Hecho cuando: `MarcaServiceIntegrationTest` cubre alta, "Programada", duplicado, `M013`, fechas heredadas, borrado y datos heredados, todo con rollback.

- [x] **T23 — Suites frontend**
  RF: RF-62
  Hecho cuando: pasan `marcaApi`, `tipoPruebaApi`, `validacionesMarca`, `ModalMarca`, `ListadoMarcas`, las ampliaciones de `ListadoInscripciones` y `App`.

## Fase 6 — Verificación

- [x] **T24 — Verificación final**
  RF: RF-63, RF-64
  Hecho cuando: `.\mvnw.cmd test`, `.\mvnw.cmd package`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la BD no fue modificada, no se copió lógica de `/legacy` y toda la interfaz está en español.

## Fase 7 — Ajustes posteriores

- [x] **T25 — Búsqueda por nombre completo**
  RF: RF-06, RF-60
  Hecho cuando: el listado encuentra coincidencias por `nombre + apellidos`, mantiene los campos actuales y los tests de repositorio cubren nombre completo con acentos y sin distinguir mayúsculas.

- [x] **T26 — Puesto 1–999 en backend**
  RF: RF-19, RF-26, RF-60
  Hecho cuando: validador, servicio y controlador rechazan valores fuera de `1–999` con el mensaje actualizado y los tests unitarios cubren los límites.

- [x] **T27 — Puesto 1–999 en frontend**
  RF: RF-53, RF-56, RF-62
  Hecho cuando: la validación cliente y el input respetan `1–999`, los tests cubren los límites y la marca de agua de búsqueda no cambia.

- [x] **T28 — Verificación de ajustes**
  RF: RF-63, RF-64
  Hecho cuando: `.\mvnw.cmd test`, `.\mvnw.cmd package`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la BD no fue modificada.
