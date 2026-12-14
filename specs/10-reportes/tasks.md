# Tareas — 10 Reportes de Competencias

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — Dependencias y contrato

- [x] **T01 — Instalar jsPDF y jspdf-autotable**
  RF: RF-56
  Hecho cuando: `frontend/package.json` y `package-lock.json` declaran `jspdf@^4.2.1` y `jspdf-autotable@^5.0.9`, y `npm run test:run` sigue en verde.

- [x] **T02 — DTOs y proyección del backend**
  RF: RF-06, RF-08, RF-15, RF-16, RF-20, RF-26, RF-27, RF-33, RF-35
  Hecho cuando: existen `MedalleroDTO`, `MedallasPaisProjection`, `PodioGrupoDTO`, `PodioMarcaDTO`, `ProgresionDTO`, `ProgresionMarcaDTO` y `CompetenciaElegibleDTO` con los campos del plan y el proyecto compila.

- [x] **T03 — Excepción de validación de reportes**
  RF: RF-04, RF-05, RF-11, RF-12, RF-23, RF-24, RF-37
  Hecho cuando: `ValidacionReporteException` existe y `GlobalExceptionHandler` la mapea a `400 {mensaje}` sin tocar los handlers previos.

## Fase 1 — Consultas

- [x] **T04 — Países ordenados por nombre e ID**
  RF: RF-07, RF-09
  Hecho cuando: `PaisRepository` expone la consulta ordenada y un test de repositorio devuelve todos los países del catálogo en ese orden.

- [x] **T05 — Suma de medallas por país**
  RF: RF-01, RF-02, RF-06
  Hecho cuando: la consulta suma `cant_medallas` con nulo como 0, excluye "Programada" y acepta `idComp` opcional, verificado en `@DataJpaTest`.

- [x] **T06 — Consulta de podio**
  RF: RF-13, RF-14, RF-17, RF-18, RF-20
  Hecho cuando: devuelve solo puestos 1–3, con `valorMarca` nulo incluido y el orden completo del RF-18, probado con empates.

- [x] **T07 — Consulta de progresión**
  RF: RF-25, RF-28, RF-33
  Hecho cuando: filtra por atleta, tipo y estado elegible, excluye `valorMarca` nulo y ordena por fecha de inicio, fecha de registro, `idComp` e `idMarca` con nulos al final.

- [x] **T08 — Competencias elegibles para selectores**
  RF: RF-35, RF-43
  Hecho cuando: la consulta devuelve solo "En curso"/"Finalizada" ordenadas por fecha de inicio descendente y nombre, y "Programada" nunca aparece.

## Fase 2 — Validación y cálculo

- [x] **T09 — Validador del medallero**
  RF: RF-02, RF-03, RF-04, RF-05
  Hecho cuando: recorta `idComp`, trata vacío/solo espacios como "Todas" y responde con los mensajes exactos ante competencia inexistente o no elegible.

- [x] **T10 — Validador del podio**
  RF: RF-10, RF-11, RF-12
  Hecho cuando: exige `idComp`, valida existencia y estado, y reporta solo el primer error con el texto de la spec.

- [x] **T11 — Validador de la progresión**
  RF: RF-22, RF-23, RF-24, RF-37
  Hecho cuando: exige atleta y tipo, distingue vacío de no numérico o menor que 1, valida existencia y usa los mensajes exactos.

- [x] **T12 — Cálculo de variación y tendencia**
  RF: RF-29, RF-30, RF-31
  Hecho cuando: la primera marca sale con variación nula y "Primera marca", las posteriores con diferencia a dos decimales y signo, y la tendencia respeta la unidad (menor mejor en segundos/minutos).

## Fase 3 — Servicio y controlador

- [x] **T13 — Servicio del medallero**
  RF: RF-01, RF-02, RF-03, RF-04, RF-05, RF-06, RF-07, RF-08, RF-09, RF-39
  Hecho cuando: mezcla países con medallas de forma estable por total descendente, nombre e ID ascendente, e incluye países en 0.

- [x] **T14 — Servicio del podio**
  RF: RF-15, RF-17, RF-19, RF-21, RF-39
  Hecho cuando: agrupa por prueba con `LinkedHashMap`, respeta el orden de grupos y marcas, no recorta empates y devuelve lista vacía con `200`.

- [x] **T15 — Servicio de la progresión**
  RF: RF-26, RF-27, RF-29, RF-30, RF-31, RF-32, RF-33, RF-39, RF-40
  Hecho cuando: arma la cabecera del atleta y prueba, aplica la calculadora y devuelve lista vacía cuando no hay marcas, conservando puestos nulos.

- [x] **T16 — Servicio de competencias y solo lectura**
  RF: RF-34, RF-35, RF-62
  Hecho cuando: todos los métodos usan `@Transactional(readOnly = true)` y no existe ningún método de escritura en el servicio de reportes.

- [x] **T17 — Controlador y contrato de errores**
  RF: RF-01, RF-10, RF-22, RF-34, RF-36, RF-37, RF-38
  Hecho cuando: los cuatro endpoints responden `200` con el JSON del plan y `400 {mensaje}` en los casos inválidos, sin stacktraces ni SQL.

## Fase 4 — Cliente API y utilidades

- [x] **T18 — Cliente `reporteApi`**
  RF: RF-01, RF-10, RF-22, RF-35, RF-48
  Hecho cuando: cubre los cuatro endpoints, omite `idComp` vacío, propaga `{mensaje}` y traduce red y `AbortError` al mensaje del proyecto.

- [x] **T19 — Utilidades de formato `formatoReportes`**
  RF: RF-54, RF-58, RF-60
  Hecho cuando: formatea fechas `dd/mm/aaaa` con "—" para nulas, valores con coma y dos decimales, medallas enteras y etiquetas de filtros del PDF.

- [x] **T20 — Generación de PDF con jsPDF**
  RF: RF-56, RF-58, RF-59, RF-60
  Hecho cuando: cada reporte produce un PDF con título, filtros, fecha local `dd/mm/aaaa hh:mm`, encabezados repetidos por página y todas las filas, con acentos y `ñ`.

## Fase 5 — Interfaz

- [x] **T21 — Página `Reportes` con pestañas**
  RF: RF-41, RF-49, RF-50
  Hecho cuando: Medallero queda activa por defecto, los tres paneles permanecen montados y ocultos con `hidden`, y volver a una pestaña no repite la consulta.

- [x] **T22 — Panel Medallero**
  RF: RF-42, RF-43, RF-52, RF-53, RF-57
  Hecho cuando: consulta "Todas" al abrir, ofrece "Todas" más competencias elegibles, muestra carga/vacío/error con reintento y deshabilita el PDF sin datos.

- [x] **T23 — Panel Podio**
  RF: RF-44, RF-45, RF-51, RF-52, RF-57
  Hecho cuando: sin competencia muestra el mensaje y no consulta, con competencia agrupa por prueba con empates y "—" en valores ausentes, y cubre vacío, sin opciones y error.

- [x] **T24 — Panel Progresión**
  RF: RF-46, RF-47, RF-48, RF-51, RF-52, RF-57
  Hecho cuando: exige atleta y prueba, usa `SelectorBuscable` y el selector de tipos, muestra la tabla con variación y tendencia, e ignora respuestas obsoletas.

- [x] **T25 — Botón "Descargar PDF"**
  RF: RF-56, RF-57, RF-61
  Hecho cuando: descarga el reporte completo filtrado, se deshabilita sin datos/cargando/error/sin opciones y muestra "No se pudo generar el PDF. Intente nuevamente." conservando la tabla.

- [x] **T26 — Ruta, estilos e integración**
  RF: RF-41, RF-53, RF-55
  Hecho cuando: `/reportes` está registrada en `App.jsx`, el enlace del sidebar navega, el CSS oculta paneles con `hidden`, no rompe el lint y toda la UI está en español.

## Fase 6 — Pruebas

- [x] **T27 — Backend: validador, calculadora, servicio y controlador**
  RF: RF-63
  Hecho cuando: `ValidadorReporteTest`, `CalculadoraProgresionTest`, `ReporteServiceTest` y `ReporteControllerTest` pasan completos, incluidos los mensajes exactos.

- [x] **T28 — Backend: repositorios e integración con BD real**
  RF: RF-63, RF-64
  Hecho cuando: `ReporteRepositoryTest` y `ReporteServiceIntegrationTest` cubren países en 0, medallas nulas, empates, valores nulos, fechas nulas y orden determinista, todo con rollback.

- [x] **T29 — Frontend: API, formato y PDF**
  RF: RF-65
  Hecho cuando: pasan `reporteApi.test.js`, `formatoReportes.test.js` y `pdfReportes.test.js` con `jspdf` mockeado.

- [x] **T30 — Frontend: paneles, página y botón**
  RF: RF-65
  Hecho cuando: pasan las suites de los tres paneles, `Reportes.test.jsx`, `BotonDescargaPdf.test.jsx` y la ampliación de `App.test.jsx`.

## Fase 7 — Verificación

- [x] **T31 — Verificación final**
  RF: RF-62, RF-66
  Hecho cuando: `.\mvnw.cmd test`, `.\mvnw.cmd package`, `npm run test:run`, `npm run lint` y `npm run build` pasan; la BD no cambia y no se copia lógica de `/legacy`.
