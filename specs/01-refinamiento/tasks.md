# Tareas — Refinamiento 01: Paginación del listado de atletas

Tareas de menos de 30 minutos, ordenadas por dependencia. Cada una indica los RF que cubre y una condición verificable de finalización.

## Fase 0 — Build

- [x] **T01 · Reparar `frontend/package.json`** — RF-27 · (sin dependencias)
  Hecho cuando: `Get-Content -Raw frontend\package.json | ConvertFrom-Json` no lanza error y existe un único bloque `scripts` con `test`, `test:run`, `test:coverage`, `lint`, `build` y `dev`.

## Fase 1 — Backend

- [x] **T02 · Crear `PaginaAtletasDTO`** — RF-01, RF-06, RF-11 · (depende de T01)
  Hecho cuando: existe la clase/record con `content/page/size/totalElements/totalPages` y `.\mvnw.cmd -q -DskipTests compile` termina sin errores.

- [x] **T03 · Consulta paginada en `AtletaRepository`** — RF-04, RF-05, RF-06 · (depende de T02)
  Hecho cuando: el repositorio expone un método paginado con filtro por nombre/apellidos/país, orden apellidos→nombre y carga de `pais` sin consultas adicionales; compila.

- [x] **T04 · Crear `AtletaService`** — RF-02, RF-05, RF-06, RF-09, RF-10 · (depende de T02, T03)
  Hecho cuando: con `busqueda` vacía usa size 10; normaliza el término (sin acentos/minúsculas); una página fuera de rango devuelve `content` vacío con `totalElements/totalPages` reales; sin coincidencias devuelve totales en 0.

- [x] **T05 · Paginar `GET /api/atletas` en el controlador** — RF-01, RF-02, RF-07, RF-08 · (depende de T04)
  Hecho cuando: el endpoint acepta `page/size/busqueda`, aplica `@Min(0)` a `page` y `@Min(1) @Max(100)` a `size`, y responde las cinco claves del DTO.

- [x] **T06 · Manejo 400 de parámetros inválidos** — RF-08, RF-12 · (depende de T05)
  Hecho cuando: `page=-1`, `page=abc`, `size=0` y `size=101` responden HTTP 400 con JSON `{mensaje}` en español (no 500).

- [x] **T07 · Tests de `AtletaService`** — RF-25 (RF-02, RF-05, RF-06, RF-09, RF-10) · (depende de T04)
  Hecho cuando: `.\mvnw.cmd test -Dtest=AtletaServiceTest` pasa y cubre default 10, normalización, fuera de rango y totales en 0.

- [x] **T08 · Tests de `AtletaController`** — RF-25 (RF-01, RF-07, RF-08, RF-12) · (depende de T05, T06)
  Hecho cuando: `.\mvnw.cmd test -Dtest=AtletaControllerTest` pasa y verifica 200 con DTO y los cuatro casos 400 con `mensaje`.

- [x] **T09 · Tests de `AtletaRepository`** — RF-25 (RF-04, RF-05, RF-06) · (depende de T03)
  Hecho cuando: `.\mvnw.cmd test -Dtest=AtletaRepositoryTest` pasa y verifica filtro con acentos, orden apellidos/nombre y paginación real con >10 filas en transacción revertida.

## Fase 2 — Cliente API

- [x] **T10 · Paginar/buscar en `atletaApi.js`** — RF-13, RF-17, RF-18, RF-22 · (depende de T05)
  Hecho cuando: `obtenerAtletas({page,size,busqueda})` construye la query correcta y propaga el `mensaje` del backend en los errores.

- [x] **T11 · Tests de `atletaApi`** — RF-26 (RF-13, RF-17, RF-18, RF-22) · (depende de T10)
  Hecho cuando: `npm run test:run -- atletaApi` pasa y verifica la query y la propagación de error.

## Fase 3 — UI

- [x] **T12 · Crear componente `Paginacion.jsx`** — RF-14, RF-15, RF-16, RF-24 · (depende de T10)
  Hecho cuando: renderiza "Mostrando X–Y de Z" y controles; "anterior" deshabilitado en página 0 y "siguiente" en la última.

- [x] **T13 · Tests de `Paginacion`** — RF-26 (RF-14, RF-15, RF-16) · (depende de T12)
  Hecho cuando: `npm run test:run -- Paginacion` pasa y verifica indicador, números y estados `disabled` en límites.

- [x] **T14 · Estado y fetch en `ListadoAtletas.jsx`** — RF-13, RF-21, RF-22, RF-23 · (depende de T10)
  Hecho cuando: al montar solicita página 0 con size 10; muestra carga; distingue error de "No se encontraron atletas".

- [x] **T15 · Integrar paginación y eliminar la falsa** — RF-14, RF-15, RF-16, RF-24 · (depende de T12, T14)
  Hecho cuando: no quedan los botones 1/2/3 estáticos y los controles reales cambian de página y actualizan la tabla.

- [x] **T16 · Búsqueda con debounce, reinicio y cancelación** — RF-17, RF-18 · (depende de T14)
  Hecho cuando: tras 500 ms de inactividad vuelve a página 0 y consulta con `busqueda`; respuestas obsoletas no sobrescriben el resultado.

- [x] **T17 · Sincronizar mutaciones y borrado de última página** — RF-19, RF-20 · (depende de T14, T15)
  Hecho cuando: crear/editar/eliminar recarga la página actual conservando búsqueda; borrar el último elemento de la última página navega a la anterior.

- [x] **T18 · Estilos de paginación real** — RF-16, RF-24 · (depende de T15)
  Hecho cuando: los botones `disabled` no muestran hover ni puntero de acción y la página activa se resalta.

- [x] **T19 · Tests de `ListadoAtletas`** — RF-26 (RF-13, RF-17–RF-24) · (depende de T14–T18)
  Hecho cuando: `npm run test:run -- ListadoAtletas` pasa y cubre carga inicial, cambio de página, búsqueda con fake timers, mutaciones, borrado de última página, carga, error/vacío y ausencia de botones estáticos.

## Fase 4 — Verificación

- [x] **T20 · Suite backend completa** — RF-25 · (depende de T07, T08, T09)
  Hecho cuando: `.\mvnw.cmd test` termina en verde.

- [x] **T21 · Suite frontend + lint + build** — RF-26, RF-27 · (depende de T01, T11, T13, T19)
  Hecho cuando: `npm run test:run`, `npm run lint` y `npm run build` terminan en verde.

- [x] **T22 · Verificación manual de paginación/búsqueda** — RF-01, RF-13–RF-19, RF-21, RF-24 · (depende de T20, T21)
  Hecho cuando: con >10 atletas se navega entre páginas, el indicador de rango coincide con el total y la búsqueda filtra en servidor.

- [x] **T23 · Verificación manual de casos límite** — RF-08, RF-09, RF-10, RF-12, RF-20, RF-22, RF-23 · (depende de T22)
  Hecho cuando: `page=-1`/`size=101` → 400 en español; página fuera de rango → vacío con totales reales; sin coincidencias → "No se encontraron atletas"; borrar el último de la última página → página anterior.
