# Plan de Implementación — 10 Reportes de Competencias

## 1. Resumen y principios

- Se implementan los tres reportes en **backend (autoridad de cálculo y validación)** y **frontend (página `/reportes` con pestañas, filtros, estados y PDF)**.
- El backend solo expone consultas de lectura: medallero, podio, progresión y competencias elegibles. No se crean, editan ni eliminan datos.
- El PDF se genera en el navegador con `jsPDF` y `jspdf-autotable`, porque así se cumple de forma natural la hora local del usuario, los acentos, los encabezados repetidos y la descarga directa, y se puede testear con Vitest mediante mocks.
- Se respeta la Constitución: validación en servidor, errores `{mensaje}` en español, sin SQL ni stacktraces, BD intocable, tests obligatorios, lint/tests/build en verde y sin copiar lógica de `/legacy`.
- No se modifica el esquema, los datos, los triggers ni los scripts de BD. No se añaden entidades ni columnas: se reutilizan `Pais`, `Atleta`, `Competencia`, `Inscripcion`, `Marca` y `TipoPrueba`.
- Los reportes no paginan: devuelven listas completas y ordenadas de forma determinista.
- Se asume que el PDF **no** lleva logo ni encabezado institucional, a la espera de la única duda abierta de la spec.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| DTO medallero | `dto/MedalleroDTO.java` (nuevo) | `idPais`, `nombrePais`, `totalMedallas` | RF-08 |
| Proyección medallas | `repository/MedallasPaisProjection.java` (nuevo) | `idPais`, `totalMedallas` de la agregación | RF-06 |
| DTO podio | `dto/PodioGrupoDTO.java` y `dto/PodioMarcaDTO.java` (nuevos) | Grupo por prueba y fila de podio | RF-15, RF-16 |
| DTO progresión | `dto/ProgresionDTO.java` y `dto/ProgresionMarcaDTO.java` (nuevos) | Cabecera del atleta/prueba y fila con variación y tendencia | RF-26, RF-27 |
| DTO competencia | `dto/CompetenciaElegibleDTO.java` (nuevo) | `idComp`, `nombreComp`, `estado`, `fechaInicio` para selectores | RF-35 |
| Validador | `service/ValidadorReporte.java` (nuevo) | Trim, obligatoriedad, formato, existencia, estado y mensajes exactos | RF-02–RF-05, RF-10–RF-12, RF-22–RF-24, RF-37 |
| Calculadora | `service/CalculadoraProgresion.java` (nuevo) | Variación actual − anterior, tendencia por unidad, primera marca | RF-29–RF-31, RF-33 |
| Servicio | `service/ReporteService.java` (nuevo) | Medallero, podio, progresión, competencias elegibles y DTOs; `@Transactional(readOnly = true)` | RF-01–RF-40 |
| Controlador | `controller/ReporteController.java` (nuevo) | Endpoints REST de solo lectura | RF-01–RF-40 |
| Repositorio países | `repository/PaisRepository.java` (modificar) | `findAllByOrderByNombreAscIdAsc()` para incluir todos los países | RF-07, RF-09 |
| Repositorio inscripciones | `repository/InscripcionRepository.java` (modificar) | Suma de `cant_medallas` por país con filtro opcional y estados elegibles | RF-01, RF-02, RF-06 |
| Repositorio marcas | `repository/MarcaRepository.java` (modificar) | Consultas de podio y progresión con orden completo | RF-13–RF-20, RF-25–RF-28 |
| Repositorio competencias | `repository/CompetenciaRepository.java` (modificar) | Competencias "En curso" o "Finalizada" ordenadas | RF-35, RF-43 |
| Excepción | `exceptions/ValidacionReporteException.java` (nuevo) | `400` de validación de reportes | RF-04, RF-05, RF-11, RF-12, RF-23, RF-24, RF-37 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar solo para añadir un `@ExceptionHandler`) | Mapear `ValidacionReporteException` a `400 {mensaje}` | RF-36–RF-38 |
| Reutilización | `AtletaRepository`, `TipoPruebaRepository`, `CompetenciaRepository.findById` | Existencia y metadatos de atleta, tipo y competencia | RF-23, RF-24, RF-35 |
| Modelo | Sin cambios | No se añaden entidades, columnas ni asociaciones nuevas | — |

> El archivo `GlobalExceptionHandler.java` ya tiene cambios en el árbol de trabajo; el plan solo añade el nuevo handler, sin reescribir el resto.

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API | `api/reporteApi.js` (nuevo) | Medallero, podio, progresión y competencias elegibles; propaga `{mensaje}` y traduce fallos de red | RF-01–RF-40 |
| Formato | `utils/formatoReportes.js` (nuevo) | Fechas, valores con coma, medallas, variación con signo, puestos, etiquetas de filtros | RF-54, RF-58, RF-60 |
| PDF | `utils/pdfReportes.js` (nuevo) | Construcción del PDF de cada reporte con título, filtros, fecha local, encabezados y todas las filas | RF-56, RF-58–RF-60 |
| Página | `pages/Reportes.jsx` (nuevo) | Pestañas Medallero, Podio y Progresión; paneles montados para conservar estado | RF-41, RF-49, RF-50 |
| Estilos | `pages/Reportes.css` (nuevo) | Pestañas, toolbar de filtros, tablas agrupadas y estados | RF-41, RF-53 |
| Medallero | `components/MedalleroReporte.jsx` (nuevo) | Selector de competencia, tabla País/Medallas, estados y PDF | RF-42, RF-43, RF-51–RF-57 |
| Podio | `components/PodioReporte.jsx` (nuevo) | Competencia obligatoria, tabla agrupada por prueba, estados y PDF | RF-44, RF-45, RF-51–RF-57 |
| Progresión | `components/ProgresionReporte.jsx` (nuevo) | Autocompletado de atleta, selector de prueba, tabla de evolución y PDF | RF-46–RF-48, RF-51–RF-57 |
| Botón PDF | `components/BotonDescargaPdf.jsx` (nuevo) | Descarga, bloqueo por estado y mensaje de error del PDF | RF-56, RF-57, RF-61 |
| Autocompletado | `components/SelectorBuscable.jsx` (reutilizar) | Búsqueda de atletas por nombre, apellidos o CI | RF-48 |
| APIs existentes | `api/atletaApi.js`, `api/tipoPruebaApi.js` (reutilizar) | Opciones de atleta y tipos de prueba | RF-35, RF-48 |
| Ruta | `App.jsx` (modificar) | Registrar `/reportes` y montar la página | RF-41 |
| Menú | `components/Sidebar.jsx` (verificar; ya contiene el ítem "Reportes") | Enlace desde el sidebar | RF-41 |
| Formato base | `utils/textUtils.js` (reutilizar si hace falta) | Normalización de textos | — |

### 2.3 Dependencias nuevas del frontend (explícitas)

El proyecto **no** tiene ninguna librería de PDF. Se añaden exactamente dos dependencias de producción al `package.json` del frontend:

| Paquete | Versión instalada | Uso |
|---|---|---|
| `jspdf` | `^4.2.1` | Documento PDF, fuentes Helvetica/WinAnsi, descarga |
| `jspdf-autotable` | `^5.0.9` | Tablas multipágina con encabezados repetidos |

`jspdf-autotable@5` declara compatibilidad `jspdf: ^2 || ^3 || ^4`, por lo que la combinación es válida.

**Instalación manual (desde la raíz del repositorio):**

```powershell
cd frontend
npm install jspdf@^4.2.1 jspdf-autotable@^5.0.9
```

Si PowerShell bloquea `npm.ps1` por la política de ejecución (como ocurre en este equipo), usar:

```powershell
cd frontend
npm.cmd install jspdf@^4.2.1 jspdf-autotable@^5.0.9
```

Esto actualiza `frontend/package.json` y `frontend/package-lock.json`. Otro desarrollador que clone el repositorio solo necesita:

```powershell
cd frontend
npm ci
```

No se añade ninguna dependencia Maven: `pom.xml` no cambia. No se modifican los scripts de `package.json`.

## 3. Modelo de datos y contratos

### 3.1 Esquema existente (sin cambios)

- `pais`: `id_pais varchar(255)` PK, `nombre_pais varchar(255) NOT NULL`.
- `atleta`: `id_atleta varchar(11)` PK, `nombre_atl`, `apellidos_atl`, `id_pais NOT NULL`, `fecha_nacimiento NOT NULL`.
- `competencia`: `id_comp varchar(5)` PK, `nombre_comp`, `estado` con check `Programada | En curso | Finalizada`, `fecha_inicio_comp`, `fecha_fin_prevista`, `id_sede`.
- `inscripcion`: PK `(id_atleta, id_comp)`, `cant_medallas integer` nullable con check `>= 0`, `resultado`, fechas.
- `marca`: `id_marca varchar(5)` PK, `id_atleta`, `id_comp`, `valor_marca numeric(10,2)` nullable con check `> 0`, `puesto integer` nullable con check `>= 1`, `fecha_reg_marca date`, `id_tipo_prueba NOT NULL`.
- `tipo_prueba`: `id_tipo_prueba integer` PK, `nombre varchar(100) UNIQUE`, `unidad_medida` con check `segundos | metros | minutos | puntos`.
- Semilla relevante: competencias `C004` y `C005` "En curso", `C006`, `C001` y `C002` "Finalizada", `C003` "Programada"; países `CUB`, `MEX`, `ESP`; tipos 1–5.

### 3.2 DTOs y proyecciones

- `MedalleroDTO(String idPais, String nombrePais, Long totalMedallas)`.
- `MedallasPaisProjection`: `String getIdPais(); Long getTotalMedallas();`.
- `PodioMarcaDTO(String idMarca, Integer puesto, String idAtleta, String nombreAtleta, String apellidosAtleta, String idPais, String nombrePais, BigDecimal valorMarca, String unidadMedida)`.
- `PodioGrupoDTO(Integer idTipoPrueba, String nombrePrueba, String unidadMedida, List<PodioMarcaDTO> marcas)`.
- `ProgresionMarcaDTO(String idMarca, String idComp, String nombreComp, LocalDate fechaInicioComp, LocalDate fechaRegMarca, BigDecimal valorMarca, Integer puesto, BigDecimal variacion, String tendencia)`.
- `ProgresionDTO(String idAtleta, String nombreAtleta, String apellidosAtleta, String ciAtleta, Integer idTipoPrueba, String nombrePrueba, String unidadMedida, List<ProgresionMarcaDTO> marcas)`.
- `CompetenciaElegibleDTO(String idComp, String nombreComp, String estado, LocalDate fechaInicio)`.
- Todos como `record`, siguiendo `MarcaResponseDTO` y `TipoPruebaDTO`. Fechas en ISO `AAAA-MM-DD`; la UI y el PDF las formatean a `dd/mm/aaaa`.

### 3.3 Contrato de API

| Método | Ruta | Parámetros | Respuesta correcta | Errores | RF |
|---|---|---|---|---|---|
| GET | `/api/reportes/medallero` | `idComp` opcional | `200` con `MedalleroDTO[]` | `400 {mensaje}` | RF-01–RF-09 |
| GET | `/api/reportes/podio` | `idComp` obligatorio | `200` con `PodioGrupoDTO[]` | `400 {mensaje}` | RF-10–RF-21 |
| GET | `/api/reportes/progresion` | `idAtleta`, `idTipoPrueba` obligatorios | `200` con `ProgresionDTO` | `400 {mensaje}` | RF-22–RF-33 |
| GET | `/api/reportes/competencias` | ninguno | `200` con `CompetenciaElegibleDTO[]` | `500` genérico | RF-35, RF-43 |

Ejemplos compactos:

```json
// GET /api/reportes/medallero?idComp=C004
[
  { "idPais": "CUB", "nombrePais": "Cuba", "totalMedallas": 4 },
  { "idPais": "MEX", "nombrePais": "México", "totalMedallas": 0 },
  { "idPais": "ESP", "nombrePais": "España", "totalMedallas": 0 }
]
```

```json
// GET /api/reportes/podio?idComp=C004
[
  {
    "idTipoPrueba": 1,
    "nombrePrueba": "100m planos",
    "unidadMedida": "segundos",
    "marcas": [
      { "idMarca": "M002", "puesto": 1, "idAtleta": "95051200123",
        "nombreAtleta": "Juan", "apellidosAtleta": "Pérez Rodríguez",
        "idPais": "CUB", "nombrePais": "Cuba", "valorMarca": 9.92,
        "unidadMedida": "segundos" }
    ]
  }
]
```

```json
// GET /api/reportes/progresion?idAtleta=95051200123&idTipoPrueba=1
{
  "idAtleta": "95051200123", "nombreAtleta": "Juan",
  "apellidosAtleta": "Pérez Rodríguez", "ciAtleta": "95051200123",
  "idTipoPrueba": 1, "nombrePrueba": "100m planos", "unidadMedida": "segundos",
  "marcas": [
    { "idMarca": "M002", "idComp": "C004", "nombreComp": "Juegos Nacionales",
      "fechaInicioComp": "2024-06-01", "fechaRegMarca": "2024-06-04",
      "valorMarca": 9.92, "puesto": 1, "variacion": null,
      "tendencia": "Primera marca" }
  ]
}
```

- Todos los parámetros se reciben como `String` y se validan en `ValidadorReporte`, para distinguir vacío de inválido y emitir el mensaje exacto.
- `idComp` vacío o solo espacios en medallero equivale a "Todas"; en podio es obligatorio.
- No se usa `404` para filtros de reporte: se documenta como `400`, coherente con la spec 09 y la decisión de la spec 10.

### 3.4 Orden de validación

| Caso | Orden | RF |
|---|---|---|
| Medallero | `idComp` trim → si no está vacío: existencia → estado elegible | RF-02–RF-05 |
| Podio | `idComp` obligatorio → existencia → estado elegible | RF-10–RF-12 |
| Progresión | `idAtleta` obligatorio → existencia; `idTipoPrueba` obligatorio → formato → existencia | RF-22–RF-24, RF-37 |
| Competencias elegibles | Sin parámetros | RF-35 |

- Solo se reporta el primer error, con el mensaje exacto de la spec.
- Mensajes:
  - `La competencia es obligatoria.`
  - `La competencia indicada no existe.`
  - `Solo se pueden generar reportes de competencias en estado "En curso" o "Finalizada".`
  - `El atleta es obligatorio.`
  - `El atleta indicado no existe.`
  - `El tipo de prueba es obligatorio.`
  - `El tipo de prueba indicado no existe.`
  - `Los parámetros del reporte no son válidos.` para `idTipoPrueba` no entero o menor que 1.
  - `Ocurrió un error inesperado en el servidor.` para `500`.

### 3.5 Reglas de negocio derivadas

- **Medallero:**
  - Universo: inscripciones cuya competencia esté "En curso" o "Finalizada"; con `idComp`, solo esa competencia.
  - Suma `cant_medallas`; `NULL` cuenta como 0.
  - Se parte de `findAllByOrderByNombreAscIdAsc()` y se hace un `sorted` estable por `totalMedallas` descendente. Los empates conservan el orden nombre ascendente y luego ID ascendente.
  - Aparecen todos los países del catálogo, incluidos los de 0 medallas.
- **Podio:**
  - Solo marcas de la competencia con `puesto` no nulo y entre 1 y 3.
  - Se agrupan por `idTipoPrueba` con `LinkedHashMap`, conservando el orden de la consulta.
  - Orden de grupos: `nombrePrueba ASC`, `idTipoPrueba ASC`.
  - Orden de marcas: `puesto ASC`, `apellidos ASC`, `nombre ASC`, `idAtleta ASC`, `idMarca ASC`.
  - Los empates no se recortan; si hay más de tres filas en un puesto, se muestran todas.
  - `valorMarca` nulo se conserva y se muestra como "—".
- **Progresión:**
  - Solo marcas del atleta y tipo indicados, de competencias elegibles, con `valorMarca` no nulo.
  - Orden: `fechaInicioComp ASC NULLS LAST`, `fechaRegMarca ASC NULLS LAST`, `idComp ASC`, `idMarca ASC`.
  - Primera marca: `variacion = null`, `tendencia = "Primera marca"`.
  - Siguientes: `variacion = actual − anterior`, `BigDecimal` con escala 2 y `HALF_UP`, con signo.
  - Tendencia: `segundos`/`minutos` → menor es "Mejora", mayor "Empeora"; `metros`/`puntos` → mayor es "Mejora", menor "Empeora"; iguales → "Igual". Si apareciera una unidad heredada distinta de las cuatro, se asume mayor es mejor para no romper el reporte.
  - Se conserva `puesto` nulo sin corregirlo.
- **Competencias elegibles:** `estado IN ('En curso','Finalizada')`, orden `fechaInicio DESC NULLS LAST`, `nombreComp ASC`, `idComp ASC`.
- **Solo lectura:** métodos de servicio con `@Transactional(readOnly = true)` y controlador sin `POST`, `PUT` ni `DELETE`.

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | Separar `ValidadorReporte`, `CalculadoraProgresion` y `ReporteService` | Todo en un servicio | Permite probar mensajes exactos y cálculos puros por separado |
| D2 | Medallero en dos consultas: países ordenados + suma por país, y mezcla en memoria | `LEFT JOIN` agregado con `ON` complejo o SQL nativo | Evita joins de entidad frágiles y garantiza que aparezcan países sin medallas |
| D3 | Orden estable de Java sobre una lista previamente ordenada por nombre e ID | Volver a ordenar por nombre en memoria | Aprovecha la colación de PostgreSQL para nombres y conserva desempates |
| D4 | Podio y progresión con JPQL y joins explícitos | Consultas nativas | Reutiliza entidades y `@EntityGraph`; el orden queda legible y testeable |
| D5 | DTOs como `record` | Clases con getters/setters | Coherente con `MarcaResponseDTO` y `TipoPruebaDTO` |
| D6 | Parámetros de query como `String` | `Integer`/`@RequestParam` tipados | Distingue vacío de malformado y controla el mensaje exacto |
| D7 | `400` para filtros inexistentes | `404` | Decisión explícita de la spec 10 y precedente de la spec 09 |
| D8 | Endpoint propio `/api/reportes/competencias` | Reutilizar `/api/competencias` con dos llamadas | Devuelve solo competencias elegibles, sin paginar ni arrastrar sede/ciudad |
| D9 | Reutilizar `/api/atletas` y `/api/tipos-prueba` para los selectores | Endpoints nuevos de atletas y tipos | Ya existen, están probados y cubren la búsqueda requerida |
| D10 | `Sum` calculado en BD y agregación final en el servicio | Calcular todo en Java leyendo inscripciones | Menos datos transferidos y más simple |
| D11 | Variación con `BigDecimal` y escala 2 | `double` | Evita errores de coma flotante |
| D12 | PDF en frontend con `jsPDF` + `jspdf-autotable` | Backend con OpenPDF o PDF artesanal | Hora local real, acentos, tablas multipágina y tests con mocks; sin dependencias Maven |
| D13 | Paneles de las tres pestañas siempre montados y ocultos con `hidden` | Desmontar al cambiar de pestaña | Conserva filtros y resultados durante la misma visita sin repetir consultas |
| D14 | `AbortController` + bandera de solicitud activa en cada panel | Solo `AbortController` | Cubre también respuestas que llegan justo antes del aborto |
| D15 | Utilidades de formato puras y compartidas por pantalla y PDF | Duplicar formateo | Garantiza el mismo formato y permite tests unitarios |
| D16 | Un solo componente `BotonDescargaPdf` | Repetir el botón en cada panel | Centraliza el estado deshabilitado y el mensaje de error |
| D17 | Sin paginación en los reportes | Paginar tablas | La spec exige el reporte completo y el PDF con todas las filas |
| D18 | Tests de integración con BD real y rollback | Mocks o BD separada | Constitución y RF-64; no dejan datos persistentes |
| D19 | No tocar `pom.xml` | Añadir OpenPDF | El PDF se genera en el cliente |
| D20 | Mantener el ítem "Reportes" del sidebar y añadir solo la ruta | Reordenar el menú | El enlace ya existe y cumple RF-41 |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...`; frontend con `.test.js` / `.test.jsx` junto al módulo.

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorReporteTest` | Unitario puro con repositorios mockeados | Trim de `idComp`; vacío/solo espacios; obligatoriedad; competencia inexistente; estado "Programada"; atleta obligatorio/inexistente; tipo vacío/no numérico/menor que 1/inexistente; primer error y mensajes exactos | RF-02–RF-05, RF-10–RF-12, RF-22–RF-24, RF-37 |
| `CalculadoraProgresionTest` | Unitario puro | Primera marca; valores iguales; mejora/empeora en segundos, minutos, metros y puntos; signo y dos decimales; empates consecutivos; puesto nulo conservado | RF-29–RF-31, RF-33 |
| `ReporteServiceTest` | Unitario con repositorios mockeados | Medallero con países en 0 y orden estable; podio agrupado y ordenado; progresión con cabecera y lista vacía; competencias elegibles; DTOs | RF-01–RF-33, RF-35, RF-39, RF-40 |
| `ReporteControllerTest` | `@WebMvcTest(ReporteController.class)` + servicio mockeado | Rutas y parámetros; `200` con JSON esperado; `400` con `{mensaje}`; contrato de error | RF-01–RF-40 |
| `ReporteRepositoryTest` | `@DataJpaTest` con BD real y rollback | Suma por país excluyendo "Programada"; países en 0; `cant_medallas` nulo; filtro por competencia; podio con empates, `puesto` nulo/4 y `valorMarca` nulo; progresión con `valor` nulo, fechas nulas y empates; orden determinista; competencias elegibles | RF-01–RF-09, RF-13–RF-21, RF-25–RF-28, RF-35, RF-39 |
| `ReporteServiceIntegrationTest` | `@DataJpaTest` + `@AutoConfigureTestDatabase(replace = NONE)` + `@Import`, transacción revertida | Medallero completo del seed (Cuba 4, México 3, España 0), filtro por `C004`; podio de `C004` y `C006`; progresión con marcas sembradas por SQL nativo; variación y tendencia reales | RF-06–RF-09, RF-13–RF-33, RF-39, RF-40 |
| `ReporteDTOsTest` | Unitario de DTOs | Serialización/estructura de los cinco DTOs | RF-08, RF-15, RF-16, RF-26, RF-27, RF-35 |
| `GlobalExceptionHandlerTest` | Unitario del handler (ampliar el existente) | `ValidacionReporteException` → `400 {mensaje}`; `500` genérico; sin stacktraces | RF-36–RF-38 |

Notas:
- Los tests de repositorio e integración usan la BD real configurada y rollback; no ejecutan creación ni restauración.
- Para casos no presentes en el seed (empates, fechas nulas, marcas sucesivas) se insertan filas con SQL nativo dentro de la transacción y se revierten.
- La progresión multi-marca se prueba añadiendo una marca al atleta `97010100456` en `C001` y otra en `C005`, con fechas y desempates controlados.
- Se verifica que `cant_medallas` nulo no rompe la suma y que una competencia "Programada" nunca aporta.

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `reporteApi.test.js` | `api/reporteApi.test.js` | URLs y query params; `idComp` omitido si está vacío; errores `{mensaje}`; red; `AbortError` | RF-01–RF-40 |
| `formatoReportes.test.js` | `utils/formatoReportes.test.js` | Fecha `dd/mm/aaaa` y nula "—"; valores con coma y dos decimales; medallas enteras; variación con signo; etiquetas de filtros | RF-54, RF-58, RF-60 |
| `pdfReportes.test.js` | `utils/pdfReportes.test.js` | Título, filtros, fecha local, columnas y filas; `showHead: 'everyPage'`; acentos y `ñ`; nombre de archivo por reporte | RF-56, RF-58–RF-60 |
| `MedalleroReporte.test.jsx` | `components/MedalleroReporte.test.jsx` | Carga inicial "Todas"; opciones del selector; cambio de filtro; tabla; carga/vacío/error; PDF deshabilitado y reintento | RF-42, RF-43, RF-51–RF-57 |
| `PodioReporte.test.jsx` | `components/PodioReporte.test.jsx` | Mensaje sin selección y sin consulta; selección; agrupación por prueba; empates; valor "—"; vacío; sin competencias; error de selector; PDF deshabilitado | RF-44, RF-45, RF-51–RF-57 |
| `ProgresionReporte.test.jsx` | `components/ProgresionReporte.test.jsx` | Autocompletado con `SelectorBuscable`; selector de prueba; exige ambos; tabla; variación/tendencia; vacío; sin atletas/tipos; respuesta obsoleta; PDF deshabilitado | RF-46–RF-57 |
| `Reportes.test.jsx` | `pages/Reportes.test.jsx` | Pestañas y ARIA; Medallero activa por defecto; cambio de pestaña conserva filtros y resultados sin repetir consultas | RF-41, RF-49, RF-50 |
| `BotonDescargaPdf.test.jsx` | `components/BotonDescargaPdf.test.jsx` | Genera el PDF; deshabilitado; error con `Swal` y mensaje exacto | RF-56, RF-57, RF-61 |
| `App.test.jsx` | Existente (ampliar) | Enlace "Reportes" y ruta `/reportes`; mocks de `reporteApi` | RF-41 |

Notas:
- `reporteApi`, `atletaApi`, `tipoPruebaApi`, `SelectorBuscable` y `sweetalert2` se mockean en las pruebas de componentes.
- `pdfReportes.test.js` mockea `jspdf` y `jspdf-autotable`; no se genera un archivo real en jsdom.
- Las pruebas usan `hidden` de los paneles: `getByRole` no ve el panel inactivo, y las consultas de texto se acotan con `within`.
- Para la persistencia se verifica que `obtenerMedallero` se llamó una sola vez tras ir a Podio y volver.

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint`, `npm run build` y `.\mvnw.cmd package` en verde.
- Prueba manual:
  - `/reportes` abre con Medallero y muestra todos los países.
  - Filtro por `C004` y por `C003` (debe dar `400`).
  - Podio de `C004` y `C006`; empate sembrado y marca sin valor.
  - Progresión de `95051200123` + tipo 1; atleta sin marcas; tipo sin marcas.
  - PDF de cada pestaña con muchas filas, acentos y `ñ`; fecha local; encabezados repetidos.
  - Cambio de pestaña con consulta pendiente y respuesta obsoleta ignorada.
  - Botón de PDF deshabilitado sin datos, cargando, con error o sin opciones.

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01 | `InscripcionRepository` + `ReporteService` + `ReporteController` | `ReporteServiceTest`, `ReporteRepositoryTest`, `ReporteControllerTest` |
| RF-02 | `ValidadorReporte` + `InscripcionRepository` | `ValidadorReporteTest`, `ReporteServiceTest` |
| RF-03 | `ValidadorReporte` | `ValidadorReporteTest` |
| RF-04 | `ValidadorReporte` + `GlobalExceptionHandler` | `ValidadorReporteTest`, `ReporteControllerTest` |
| RF-05 | `ValidadorReporte` + `GlobalExceptionHandler` | `ValidadorReporteTest`, `ReporteControllerTest` |
| RF-06 | `InscripcionRepository` + `ReporteService` | `ReporteRepositoryTest`, `ReporteServiceIntegrationTest` |
| RF-07 | `PaisRepository` + `ReporteService` | `ReporteRepositoryTest`, `ReporteServiceTest` |
| RF-08 | `MedalleroDTO` + `ReporteService` + `ReporteController` | `ReporteServiceTest`, `ReporteControllerTest`, `ReporteDTOsTest` |
| RF-09 | `ReporteService` | `ReporteServiceTest`, `ReporteRepositoryTest` |
| RF-10 | `ValidadorReporte` + `ReporteController` | `ValidadorReporteTest`, `ReporteControllerTest` |
| RF-11 | `ValidadorReporte` + `GlobalExceptionHandler` | `ValidadorReporteTest`, `ReporteControllerTest` |
| RF-12 | `ValidadorReporte` | `ValidadorReporteTest` |
| RF-13 | `MarcaRepository.buscarPodio` | `ReporteRepositoryTest` |
| RF-14 | `MarcaRepository.buscarPodio` | `ReporteRepositoryTest` |
| RF-15 | `ReporteService` + `PodioGrupoDTO` | `ReporteServiceTest`, `ReporteDTOsTest` |
| RF-16 | `PodioMarcaDTO` + `ReporteService` | `ReporteServiceTest`, `ReporteDTOsTest` |
| RF-17 | `MarcaRepository.buscarPodio` + `ReporteService` | `ReporteRepositoryTest`, `ReporteServiceTest` |
| RF-18 | `MarcaRepository.buscarPodio` | `ReporteRepositoryTest` |
| RF-19 | `MarcaRepository.buscarPodio` + `ReporteService` | `ReporteRepositoryTest`, `ReporteServiceIntegrationTest` |
| RF-20 | `MarcaRepository.buscarPodio` + `PodioMarcaDTO` | `ReporteRepositoryTest`, `ReporteDTOsTest` |
| RF-21 | `ReporteService` + `ReporteController` | `ReporteServiceTest`, `ReporteControllerTest` |
| RF-22 | `ValidadorReporte` + `ReporteController` | `ValidadorReporteTest`, `ReporteControllerTest` |
| RF-23 | `ValidadorReporte` + `GlobalExceptionHandler` | `ValidadorReporteTest`, `ReporteControllerTest` |
| RF-24 | `ValidadorReporte` + `GlobalExceptionHandler` | `ValidadorReporteTest`, `ReporteControllerTest` |
| RF-25 | `MarcaRepository.buscarProgresion` | `ReporteRepositoryTest`, `ReporteServiceIntegrationTest` |
| RF-26 | `ProgresionDTO` + `ReporteService` | `ReporteServiceTest`, `ReporteDTOsTest` |
| RF-27 | `ProgresionMarcaDTO` + `CalculadoraProgresion` | `ReporteServiceTest`, `CalculadoraProgresionTest` |
| RF-28 | `MarcaRepository.buscarProgresion` | `ReporteRepositoryTest` |
| RF-29 | `CalculadoraProgresion` | `CalculadoraProgresionTest` |
| RF-30 | `CalculadoraProgresion` | `CalculadoraProgresionTest` |
| RF-31 | `CalculadoraProgresion` | `CalculadoraProgresionTest` |
| RF-32 | `ReporteService` + `ReporteController` | `ReporteServiceTest`, `ReporteControllerTest` |
| RF-33 | `CalculadoraProgresion` + `ProgresionMarcaDTO` | `CalculadoraProgresionTest`, `ReporteServiceIntegrationTest` |
| RF-34 | `ReporteService` (`readOnly`) + `ReporteController` | `ReporteServiceTest`, `ReporteControllerTest` |
| RF-35 | `CompetenciaRepository.buscarElegibles` + `ReporteController` + `/api/atletas` + `/api/tipos-prueba` | `ReporteControllerTest`, `ReporteRepositoryTest` |
| RF-36 | `GlobalExceptionHandler` | `GlobalExceptionHandlerTest`, `ReporteControllerTest` |
| RF-37 | `ValidadorReporte` + `GlobalExceptionHandler` | `ValidadorReporteTest`, `ReporteControllerTest` |
| RF-38 | `GlobalExceptionHandler` | `GlobalExceptionHandlerTest` |
| RF-39 | `ReporteService` + repositorios | `ReporteRepositoryTest`, `ReporteServiceTest` |
| RF-40 | `ReporteService` + `CalculadoraProgresion` | `ReporteServiceIntegrationTest`, `CalculadoraProgresionTest` |
| RF-41 | `pages/Reportes.jsx` + `App.jsx` + `Sidebar.jsx` | `Reportes.test.jsx`, `App.test.jsx` |
| RF-42 | `MedalleroReporte.jsx` | `MedalleroReporte.test.jsx` |
| RF-43 | `MedalleroReporte.jsx` + `reporteApi.js` | `MedalleroReporte.test.jsx`, `reporteApi.test.js` |
| RF-44 | `PodioReporte.jsx` | `PodioReporte.test.jsx` |
| RF-45 | `PodioReporte.jsx` | `PodioReporte.test.jsx` |
| RF-46 | `ProgresionReporte.jsx` | `ProgresionReporte.test.jsx` |
| RF-47 | `ProgresionReporte.jsx` | `ProgresionReporte.test.jsx` |
| RF-48 | `ProgresionReporte.jsx` + `SelectorBuscable.jsx` + `atletaApi.js` + `tipoPruebaApi.js` | `ProgresionReporte.test.jsx` |
| RF-49 | Los tres componentes de reporte | `MedalleroReporte.test.jsx`, `PodioReporte.test.jsx`, `ProgresionReporte.test.jsx` |
| RF-50 | `pages/Reportes.jsx` | `Reportes.test.jsx` |
| RF-51 | `PodioReporte.jsx` + `ProgresionReporte.jsx` | `PodioReporte.test.jsx`, `ProgresionReporte.test.jsx` |
| RF-52 | Los tres componentes de reporte | `MedalleroReporte.test.jsx`, `PodioReporte.test.jsx`, `ProgresionReporte.test.jsx` |
| RF-53 | Los tres componentes de reporte + `Reportes.css` | `MedalleroReporte.test.jsx`, `PodioReporte.test.jsx`, `ProgresionReporte.test.jsx` |
| RF-54 | `utils/formatoReportes.js` | `formatoReportes.test.js` |
| RF-55 | Toda la UI | Suites Vitest/RTL y prueba manual |
| RF-56 | `BotonDescargaPdf.jsx` + `utils/pdfReportes.js` | `BotonDescargaPdf.test.jsx`, `pdfReportes.test.js` |
| RF-57 | Los tres componentes + `BotonDescargaPdf.jsx` | `MedalleroReporte.test.jsx`, `PodioReporte.test.jsx`, `ProgresionReporte.test.jsx`, `BotonDescargaPdf.test.jsx` |
| RF-58 | `utils/pdfReportes.js` | `pdfReportes.test.js` |
| RF-59 | `utils/pdfReportes.js` | `pdfReportes.test.js` |
| RF-60 | `utils/pdfReportes.js` + `utils/formatoReportes.js` | `pdfReportes.test.js`, `formatoReportes.test.js` |
| RF-61 | `BotonDescargaPdf.jsx` | `BotonDescargaPdf.test.jsx` |
| RF-62 | Backend `readOnly` + frontend sin escrituras | `ReporteServiceTest`, prueba manual |
| RF-63 | Suites JUnit del backend | `ValidadorReporteTest`, `CalculadoraProgresionTest`, `ReporteServiceTest`, `ReporteControllerTest` |
| RF-64 | Integración con BD real y rollback | `ReporteRepositoryTest`, `ReporteServiceIntegrationTest` |
| RF-65 | Suites Vitest/RTL del frontend | `reporteApi.test.js`, `formatoReportes.test.js`, `pdfReportes.test.js`, `MedalleroReporte.test.jsx`, `PodioReporte.test.jsx`, `ProgresionReporte.test.jsx`, `Reportes.test.jsx`, `BotonDescargaPdf.test.jsx` |
| RF-66 | Verificación global | Comandos de lint, test, build y package |

## 7. Orden de implementación

1. **Fase 0 — Dependencias y contrato:** instalar `jspdf` y `jspdf-autotable`; crear DTOs, proyección y `ValidacionReporteException` (RF-08, RF-15, RF-16, RF-26, RF-27, RF-35).
2. **Fase 1 — Consultas:** métodos en `PaisRepository`, `InscripcionRepository`, `MarcaRepository` y `CompetenciaRepository` (RF-01–RF-09, RF-13–RF-21, RF-25–RF-28, RF-35).
3. **Fase 2 — Reglas:** `ValidadorReporte` y `CalculadoraProgresion` (RF-02–RF-05, RF-10–RF-12, RF-22–RF-24, RF-29–RF-31, RF-37).
4. **Fase 3 — Servicio y controlador:** `ReporteService`, `ReporteController` y handler de excepción (RF-01–RF-40).
5. **Fase 4 — Cliente y formato:** `reporteApi.js`, `formatoReportes.js` y `pdfReportes.js` (RF-48, RF-54, RF-56, RF-58–RF-60).
6. **Fase 5 — UI:** `Reportes.jsx`, `Reportes.css`, los tres componentes de reporte y `BotonDescargaPdf.jsx` (RF-41–RF-57, RF-61).
7. **Fase 6 — Integración:** ruta `/reportes` en `App.jsx` y verificación del ítem del sidebar (RF-41).
8. **Fase 7 — Tests:** JUnit, integración, Vitest/RTL y ampliación de `App.test.jsx` (RF-63–RF-65).
9. **Fase 8 — Verificación:** comandos y casos manuales (RF-62, RF-66).

## 8. Riesgos y supuestos

- **Dependencias npm:** requieren red en la primera instalación; el `package-lock.json` debe commitearse para que otro desarrollador use `npm ci`. En PowerShell con scripts bloqueados hay que usar `npm.cmd`.
- **jsPDF en jsdom:** `doc.save()` no descarga realmente en tests; se mockea la librería. La descarga real se valida manualmente.
- **Acentos y `ñ`:** se usan las fuentes estándar Helvetica con codificación WinAnsi, que cubren los caracteres latinos del proyecto. No se esperan emojis ni símbolos fuera de Latin-1.
- **Paneles ocultos:** el CSS debe incluir `.reporte-panel[hidden] { display: none; }` para que una regla de `display` no anule el atributo `hidden`.
- **Proyección JPQL:** `SUM` con alias e interfaz de proyección funciona en Spring Data; si Hibernate 7 diera problemas con el alias, se usaría `List<Object[]>` como respaldo sin cambiar el contrato externo.
- **Orden del medallero:** el `sorted` estable de Java conserva el orden nombre/ID de la consulta base; es determinista y no depende de la colación de Java.
- **Fechas nulas:** el orden se resuelve con `CASE WHEN ... IS NULL`; la UI y el PDF muestran "—".
- **Datos heredados:** marcas duplicadas, `puesto` nulo, `valorMarca` nulo y fechas nulas se muestran tal cual; no se deduplican ni corrigen.
- **`idComp` con espacios:** se recorta antes de decidir si filtra; solo espacios equivale a vacío.
- **Rendimiento:** los reportes no paginan y el PDF se genera en memoria; el volumen esperado del proyecto es pequeño. Si creciera, habría que replantear la paginación, fuera de alcance.
- **Duda abierta de la spec:** el PDF no incluye logo ni encabezado institucional. Si se confirma que debe incluirlo, se añade una imagen al encabezado de `pdfReportes.js` sin cambiar el resto del plan.
- **`GlobalExceptionHandler`:** se añade solo el nuevo `@ExceptionHandler`; no se reescriben los cambios existentes del archivo.
- **Sin cambios** en esquema, datos, triggers, `pom.xml`, `/legacy` ni autenticación.
