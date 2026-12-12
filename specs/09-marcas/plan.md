# Plan de Implementación — 09 Gestión de Marcas y Puestos

## 1. Resumen y principios

- Se implementa la gestión de marcas en **backend (autoridad de validación)** y **frontend (página `/marcas` + alta desde `/inscripciones`)**, reutilizando los patrones de Inscripciones, Competencias y Atletas.
- Se respeta la Constitución: validación en servidor, errores `{mensaje}` en español sin SQL ni stacktraces, BD intocable, tests obligatorios, lint/tests/build en verde y sin copiar `/legacy`.
- No se modifica el esquema, los datos, los triggers ni los scripts de BD. Las entidades replican nombres, longitudes, precisión y nulabilidad existentes para que `ddl-auto=update` no altere columnas.
- `marca` no tiene triggers ni restricción de unicidad `(id_atleta, id_comp, id_tipo_prueba)`: la app valida antes (duplicado, ID, rango de fechas) y la BD queda como último resguardo.
- El atleta y la competencia se derivan de la inscripción y quedan fijos; el tipo de prueba se elige de un nomenclador de solo lectura. El alta solo se ofrece desde una inscripción.
- Se reutilizan `BusquedaNormalizada`, `Paginacion`, CSS de Atletas/Inscripciones y los clientes API existentes.
- Los datos heredados incoherentes se muestran tal cual y solo se corrigen manualmente; al editar se exigen valor y puesto, y una fecha heredada fuera de rango se conserva si no se modifica.

## 2. Módulos afectados y responsabilidades

### 2.1 Backend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Modelo marca | `model/Marca.java` (nuevo) | Entidad `MARCA`: `idMarca`, `idAtleta`, `idComp`, `valorMarca`, `puesto`, `fechaRegMarca`, `idTipoPrueba`; asociaciones de solo lectura a Inscripción y TipoPrueba | RF-13–RF-34 |
| Modelo tipo | `model/TipoPrueba.java` (nuevo) | Entidad `TIPO_PRUEBA` de solo lectura (`idTipoPrueba`, `nombre`, `unidadMedida`) | RF-16, RF-35, RF-36 |
| DTO de entrada | `DTO/MarcaRequestDTO.java` (nuevo) | Deserializar `{idAtleta, idComp, idTipoPrueba, valorMarca, puesto, fechaRegMarca}`; ignorar desconocidos; en edición se ignoran identidad, inscripción y tipo | RF-14–RF-27, RF-32 |
| DTO de respuesta | `DTO/MarcaResponseDTO.java` (nuevo) | Contrato de RF-13 y fila de listado (mismos campos) | RF-13, RF-34, RF-38 |
| DTO de página | `DTO/PaginaMarcasDTO.java` (nuevo) | `content`, `page`, `size`, `totalElements`, `totalPages` | RF-01–RF-11 |
| DTO de tipo | `DTO/TipoPruebaDTO.java` (nuevo) | `idTipoPrueba`, `nombre`, `unidadMedida` | RF-35 |
| Validador | `service/ValidadorMarca.java` (nuevo) | Paginación, filtro de tipo, cuerpo, valor, puesto, fecha, estado y constantes de mensajes | RF-02–RF-04, RF-09, RF-17–RF-23, RF-26, RF-30, RF-32 |
| Servicio | `service/MarcaService.java` (nuevo) | Listado/filtros, detalle, alta, edición, borrado, duplicado, generación de ID y DTOs | RF-01–RF-34 |
| Servicio tipo | `service/TipoPruebaService.java` (nuevo) | Listado ordenado de tipos de prueba | RF-35, RF-36 |
| Controlador marcas | `controller/MarcaController.java` (nuevo) | Endpoints REST de marcas | RF-01–RF-04, RF-13–RF-34 |
| Controlador tipos | `controller/TipoPruebaController.java` (nuevo) | `GET /api/tipos-prueba` de solo lectura | RF-35, RF-36 |
| Repositorio marcas | `repository/MarcaRepository.java` (nuevo) | Paginado con búsqueda/filtro/orden, duplicado y máximo ID `Mnnn` | RF-05–RF-11, RF-21–RF-23 |
| Repositorio tipos | `repository/TipoPruebaRepository.java` (nuevo) | `findAll` ordenado y existencia | RF-09, RF-16, RF-35 |
| Excepción | `exceptions/ValidacionMarcaException.java` (nuevo) | 400 de validación/negocio | RF-04, RF-09, RF-17–RF-23, RF-31, RF-32 |
| Handler global | `exceptions/GlobalExceptionHandler.java` (modificar) | Mapear `ValidacionMarcaException` y errores de BD de `marca` a mensajes en español | RF-21, RF-23, RF-31, RF-32 |
| Búsqueda | `service/BusquedaNormalizada.java` (reutilizar) | Patrón sin acentos ni mayúsculas (`ñ`→`n`, `ü`→`u`) | RF-06, RF-07 |
| Inscripciones | `InscripcionRepository` / `Inscripcion` (reutilizar) | Verificar inscripción existente y obtener atleta/competencia | RF-15, RF-25 |
| Competencias | `CompetenciaRepository` / `Competencia` (reutilizar) | Estado y rango de fechas | RF-17, RF-20 |

> La carpeta física es `DTO/` pero el paquete Java es `com.danilocs.web_final_project.dto` (minúsculas), como en los DTO existentes.

### 2.2 Frontend

| Módulo | Archivo(s) | Responsabilidad | RF |
|---|---|---|---|
| Cliente API marcas | `api/marcaApi.js` (nuevo) | Listado con filtros, detalle, alta, edición y borrado; propaga `{mensaje}` y traduce fallos de red | RF-01–RF-34, RF-45, RF-53, RF-58, RF-59 |
| Cliente API tipos | `api/tipoPruebaApi.js` (nuevo) | `obtenerTiposPrueba` de solo lectura | RF-51 |
| Competencias | `api/competenciaApi.js` (reutilizar) | `obtenerCompetencia` para rango de fechas y estado en el modal | RF-52, RF-55 |
| Reglas puras | `utils/validacionesMarca.js` (nuevo) | Valor (coma/punto, 2 decimales, rango), puesto, fecha, normalización y validación de formulario | RF-18–RF-20, RF-53, RF-56 |
| Página | `pages/ListadoMarcas.jsx` (nuevo) | Tabla, búsqueda con debounce, filtro por tipo, paginación, estados, recarga, retroceso, edición y borrado | RF-37–RF-47, RF-55–RF-59 |
| Estilos propios | `pages/ListadoMarcas.css` (nuevo) | Toolbar y columna de valor; sin rediseño | RF-38, RF-41 |
| Modal | `components/ModalMarca.jsx` (nuevo) | Alta desde inscripción y edición; datos fijos de atleta/competencia/tipo, valor/puesto/fecha, validación inline y errores del servidor | RF-50–RF-56, RF-59 |
| Inscripciones | `pages/ListadoInscripciones.jsx` + `.css` (modificar) | Acción "Añadir marca" por fila, deshabilitada en "Programada"; abre `ModalMarca` | RF-48, RF-49 |
| Ruta | `App.jsx` (modificar) | Registrar `/marcas` | RF-37, RF-47 |
| Menú | `components/Sidebar.jsx` (modificar) | Ítem "Marcas" con icono `Activity` | RF-37 |
| Paginación | `components/Paginacion.jsx` (reutilizar) | Indicador "Mostrando X–Y de Z" y límites | RF-38, RF-43 |
| Estilos base | `pages/ListadoAtletas.css` y `components/ModalAtleta.css` (reutilizar) | Tabla, toolbar, overlay y errores | RF-38, RF-50–RF-59 |
| Utilidades | `utils/textUtils.js` / formateadores locales (reutilizar/compartir) | Fechas `dd/mm/aaaa` y valor `#,##` | RF-39 |

## 3. Modelo de datos y contratos

### 3.1 Esquema existente (sin cambios)

- `marca`: `id_marca varchar(5) NOT NULL` PK; `id_atleta varchar(11) NOT NULL`; `id_comp varchar(5) NOT NULL`; `valor_marca numeric(10,2)` nullable con `check (valor_marca IS NULL OR valor_marca > 0)`; `puesto integer` nullable con `check (puesto >= 1)`; `fecha_reg_marca date` nullable; `id_tipo_prueba integer NOT NULL`.
- FK compuesta `marca_id_atleta_id_comp_fkey (id_atleta, id_comp) → inscripcion` `ON DELETE CASCADE`; FK `marca_tipo_prueba_fkey → tipo_prueba`; sin triggers ni unicidad por `(id_atleta, id_comp, id_tipo_prueba)`.
- `tipo_prueba`: `id_tipo_prueba integer` PK con secuencia; `nombre varchar(100) NOT NULL UNIQUE`; `unidad_medida varchar(20) NOT NULL` con check (`segundos`, `metros`, `minutos`, `puntos`).
- Seed: marcas `M002, M004, M006, M008, M010, M012` en `C004/C005/C006`, todas con tipo 1; tipos 1–5. El próximo ID generado será `M013`.

### 3.2 Entidades y DTOs

- `Marca`: `@Id @Column(name="id_marca", length=5) String idMarca`; `idAtleta` (`id_atleta`, 11), `idComp` (`id_comp`, 5), `valorMarca` (`valor_marca`, `BigDecimal`, precision 10, scale 2), `puesto` (`puesto`, `Integer`), `fechaRegMarca` (`fecha_reg_marca`, `LocalDate`), `idTipoPrueba` (`id_tipo_prueba`, `Integer`, `nullable=false`).
  - `@ManyToOne(fetch=LAZY) @JoinColumns({id_atleta, id_comp})` a `Inscripcion`, **insertable=false, updatable=false**.
  - `@ManyToOne(fetch=LAZY) @JoinColumn(name="id_tipo_prueba", referencedColumnName="id_tipo_prueba", insertable=false, updatable=false)` a `TipoPrueba`.
- `TipoPrueba`: `@Id Integer idTipoPrueba`; `nombre` (100); `unidadMedida` (20). Sin setters de negocio; solo lectura.
- `MarcaRequestDTO`: `{ idAtleta, idComp, idTipoPrueba, valorMarca: BigDecimal, puesto: Integer, fechaRegMarca: LocalDate }` con `@JsonIgnoreProperties(ignoreUnknown = true)`.
- `MarcaResponseDTO`: `{ idMarca, idAtleta, nombreAtleta, apellidosAtleta, ciAtleta, idComp, nombreComp, estadoComp, idTipoPrueba, nombreTipoPrueba, unidadMedida, valorMarca, puesto, fechaRegMarca }`. Se usa tanto en detalle como en `content` del listado (los campos coinciden con RF-13).
- `PaginaMarcasDTO`: `content: MarcaResponseDTO[]`, `page`, `size`, `totalElements`, `totalPages`.
- `TipoPruebaDTO`: `{ idTipoPrueba, nombre, unidadMedida }`.
- Fechas como `LocalDate` (JSON ISO `AAAA-MM-DD`); la UI las muestra `dd/mm/aaaa`. `valorMarca` se serializa como número y la UI lo muestra con coma y dos decimales.

### 3.3 Contrato de API

| Método | Ruta | Respuesta | RF |
|---|---|---|---|
| GET | `/api/marcas?page=&size=&busqueda=&idTipoPrueba=` | `200` con `PaginaMarcasDTO` | RF-01–RF-12 |
| GET | `/api/marcas/{id}` | `200` con `MarcaResponseDTO` o `404` `{mensaje}` | RF-13, RF-29, RF-30 |
| POST | `/api/marcas` | `200` con `MarcaResponseDTO` | RF-14–RF-23 |
| PUT | `/api/marcas/{id}` | `200` con `MarcaResponseDTO`; identidad del body ignorada | RF-24–RF-27 |
| DELETE | `/api/marcas/{id}` | `204`; `404` si no existe o ID de ruta inválido | RF-28–RF-30 |
| GET | `/api/tipos-prueba` | `200` con `TipoPruebaDTO[]` | RF-35, RF-36 |

- `page` base 0 y `size` 10 por defecto; vacíos usan el valor por defecto; no numéricos, `page < 0` o `size` fuera de 1–100 responden `400` con `Los parámetros de paginación no son válidos.`
- `busqueda` vacía o solo espacios no filtra. `idTipoPrueba` vacío no filtra; no numérico, menor que 1 o inexistente responde `400` con `El filtro de tipo de prueba no es válido.`
- Orden determinista: `fecha_reg_marca DESC NULLS LAST → nombre_comp ASC → nombre_atleta ASC → apellidos_atleta ASC → nombre_tipo_prueba ASC → id_marca ASC`.
- Búsqueda parcial sobre `nombre_atl`, `apellidos_atl`, la concatenación `nombre_atl + ' ' + apellidos_atl` (nombre completo en orden natural), `id_atleta` y `nombre_comp`, con `BusquedaNormalizada`.
- Un ID de ruta válido es no vacío tras trim y de longitud exacta 5; si no, se responde `404` con `No existe una marca con el ID {id}.`
- Contrato de error `{ "mensaje": "..." }` con los textos exactos de la spec.

### 3.4 Orden de validación

| Caso | Orden | RF |
|---|---|---|
| Listado | `page`/`size` → `idTipoPrueba` (formato y existencia) | RF-02–RF-04, RF-08–RF-09 |
| Alta | cuerpo → inscripción (obligatoria/existente) → tipo (obligatorio/existente) → estado de competencia → valor → puesto → fecha → duplicado → generación de ID | RF-15–RF-23, RF-30, RF-32 |
| Edición | existencia/validez del ID de ruta (404) → cuerpo → valor → puesto → fecha (conservando la heredada no modificada) | RF-24–RF-27, RF-30 |
| Borrado | existencia/validez del ID de ruta (404) | RF-28–RF-30 |

- Solo se reporta el primer error, con el mensaje exacto de la spec.
- Alta, edición y borrado se ejecutan en una transacción (`@Transactional`); o se completa todo o no cambia nada.

### 3.5 Reglas de negocio derivadas

- **Inscripción:** `idAtleta` e `idComp` obligatorios; debe existir en `inscripcion`; si falta alguno → `La inscripción es obligatoria.`; si no existe → `La inscripción indicada no existe.`
- **Tipo:** `idTipoPrueba` obligatorio y existente; ausente → `El tipo de prueba es obligatorio.`; inexistente → `El tipo de prueba indicado no existe.`
- **Estado:** solo `En curso` o `Finalizada` para crear; si no → `Solo se pueden registrar marcas en competencias en estado "En curso" o "Finalizada".` La edición se permite en cualquier estado.
- **Valor:** obligatorio, numérico, `> 0`, hasta 2 decimales y `≤ 99999999.99`. Se normaliza la escala con `stripTrailingZeros()` y se compara con `BigDecimal`. Ausente → `El valor de la marca es obligatorio.`; inválido → `El valor de la marca debe ser un número mayor que 0 con hasta 2 decimales.`
- **Puesto:** obligatorio, entero entre `1` y `999`, ambos inclusive. Ausente → `El puesto es obligatorio.`; inválido → `El puesto debe ser un entero entre 1 y 999.`
- **Fecha:** opcional; si la competencia tiene fechas, debe estar entre inicio y fin previsto, ambos inclusive; si no tiene fechas, cualquier fecha. En edición, si la fecha recibida es igual a la heredada, se conserva sin revalidar el rango.
- **Duplicado:** si ya existe una marca para `(id_atleta, id_comp, id_tipo_prueba)` → `400` con `Ya existe una marca de este tipo de prueba para la inscripción indicada.` Se hace pre-chequeo y se captura `marca_pkey` como resguardo.
- **ID:** se toma el mayor sufijo entre IDs con formato exacto `^M[0-9]{3}$`, se suma 1 y se formatea `M%03d`; los IDs heredados con otro formato se ignoran. Si el siguiente supera 999 → `400` con `No se pudo generar un código disponible para la marca.`
- **Datos heredados:** valor/puesto/fecha nulos o ID distinto de `Mnnn` se muestran tal cual. Al editarlos se exigen valor y puesto; una fecha fuera de rango se conserva si no se modifica.
- **Borrado:** elimina la fila; la FK de inscripción no interviene. Marca inexistente o ID de ruta inválido → `404`.
- **Tipos de prueba:** solo lectura; no se exponen endpoints de escritura.

## 4. Decisiones justificadas y alternativas descartadas

| # | Decisión | Alternativa descartada | Justificación |
|---|---|---|---|
| D1 | `Marca` con `@Id String` y asociaciones de solo lectura a `Inscripcion` y `TipoPrueba` | Entidades independientes o clave compuesta | Refleja la PK real y la FK compuesta sin añadir columnas ni cascadas accidentales |
| D2 | Un solo `MarcaResponseDTO` para detalle y filas | DTO de listado y detalle separados | RF-13 y RF-38 usan los mismos campos; evita duplicación |
| D3 | `valorMarca` como `BigDecimal` con `precision=10, scale=2` | `Double` o `String` | Evita errores de coma flotante y replica `numeric(10,2)` |
| D4 | `idTipoPrueba` como `Integer` y entidad `TipoPrueba` de solo lectura | `enum` o catálogo embebido | El nomenclador vive en BD y puede crecer sin recompilar |
| D5 | Validación centralizada y ordenada en `ValidadorMarca`/servicio | Bean Validation sobre el DTO | Permite probar el primer error y los mensajes exactos |
| D6 | `page`/`size`/`idTipoPrueba` como `String` con parseo controlado | `int`/`Integer` con `@Min/@Max` | Distingue vacío (default) de inválido y emite el mensaje exacto |
| D7 | Obtención del máximo ID con consulta nativa y regex `^M[0-9]{3}$` | `MAX(id_marca)` o secuencia | Ignora IDs heredados con otro formato, como exige RF-22 |
| D8 | Pre-chequeo de duplicado + captura de `marca_pkey` | Confiar solo en la BD | La BD no tiene unicidad por inscripción+tipo; el mensaje debe ser legible |
| D9 | Edición conserva la fecha heredada si no cambia | Revalidar siempre el rango | Cumple RF-26 y permite corregir datos heredados |
| D10 | ID de ruta válido = no vacío y longitud 5 | Exigir `Mnnn` | Permite consultar/editar/eliminar marcas heredadas con otro ID de 5 caracteres |
| D11 | Búsqueda con `translate` sobre nombre, apellidos, nombre completo y competencia | Búsqueda en memoria | Mantiene paginación real y determinista; permite encontrar «nombre apellidos» |
| D12 | Tipos ordenados por nombre y luego por ID | Orden por ID | Presentación estable y legible |
| D13 | Modal de alta obtiene la competencia con `obtenerCompetencia` | Añadir fechas de competencia al DTO de marca | Evita ampliar el contrato de RF-13 y usa un endpoint existente |
| D14 | Acción "Añadir marca" oculta/deshabilitada en "Programada" | Rechazar solo en backend | RF-49 pide no ofrecer la acción; el backend igual valida |
| D15 | Sin vista de detalle separada; el `GET /{id}` se usa para precarga y comprobaciones | Modal de consulta adicional | RF no exige una vista de detalle y evita UI redundante |
| D16 | Mensajes de éxito: "Marca creada/actualizada/eliminada correctamente." | Mensajes genéricos | Coherencia con el resto de la aplicación |
| D17 | Reutilizar `BusquedaNormalizada`, `Paginacion` y CSS existentes | Duplicar lógica/estilos | Coherencia y menor superficie de error |
| D18 | Frontend con `AbortController`, debounce y bandera de mutación | Recargas simples sin control de respuestas obsoletas | Cumple RF-42, RF-45 y RF-46 |
| D19 | Tests de integración con BD real y rollback | Mocks o BD separada | Constitución y RF-61; no dejan cambios persistentes |
| D20 | Sin cambios en `pom.xml` ni `package.json` | Añadir librerías | El stack actual cubre los requisitos |

## 5. Estrategia de tests

**Ubicación:** backend en `src/test/java/...`; frontend con `.test.js`/`.test.jsx` junto al módulo.

### 5.1 Backend (JUnit 5)

| Test | Tipo | Cobertura | RF |
|---|---|---|---|
| `ValidadorMarcaTest` | Unitario puro | Paginación; filtro de tipo; cuerpo nulo; valor ausente/0/negativo/no numérico/más de 2 decimales/> máximo; puesto ausente/0/no entero/> 999; fecha opcional/rango; primer error | RF-02–RF-04, RF-09, RF-18–RF-20, RF-30, RF-32 |
| `MarcaServiceTest` | Unitario con repositorios mockeados | Paginación/filtros; detalle/404; alta con orden de validación; competencia "Programada"; duplicado; generación `M013`; agotamiento; edición con identidad del body ignorada y fecha heredada conservada; borrado/404; DTOs | RF-01–RF-34 |
| `MarcaControllerTest` | `@WebMvcTest` + servicio mockeado | Listado con parámetros y filtros; detalle; `POST`/`PUT`; `DELETE` 204/404; `400` por validación/body; contrato `{mensaje}` | RF-01–RF-04, RF-13–RF-32 |
| `MarcaRepositoryTest` | `@DataJpaTest` con BD real y rollback | Orden completo con nulos; búsqueda por nombre/apellidos/nombre completo/CI/competencia con acentos/`ñ`/`ü`; filtro por tipo; página fuera de rango; duplicado; máximo ID ignorando formatos heredados | RF-05–RF-11, RF-21–RF-23 |
| `MarcaServiceIntegrationTest` | `@DataJpaTest` + `@AutoConfigureTestDatabase(replace=NONE)`, transacción revertida | Alta real en competencia "En curso"/"Finalizada"; rechazo en "Programada"; duplicado real; generación `M013`; edición con fecha heredada fuera de rango sin modificar; modificación fuera de rango rechazada; borrado; datos heredados nulos/ID distinto intactos | RF-14–RF-30, RF-33, RF-34 |
| `TipoPruebaControllerTest` | `@WebMvcTest` | Listado ordenado; ausencia de endpoints de escritura | RF-35, RF-36 |
| `MarcaRequestDTOTest` / `PaginaMarcasDTOTest` / `MarcaResponseDTOTest` | Unitario de DTOs | Deserialización, campos desconocidos, estructura de página y contrato | RF-01, RF-13, RF-14, RF-32 |
| `GlobalExceptionHandlerTest` | Unitario del handler | `ValidacionMarcaException`→400; `marca_pkey`; checks de valor/puesto; FKs; JSON malformado | RF-21, RF-23, RF-31, RF-32 |

Notas:
- Los tests de integración usan PostgreSQL real con `@Transactional` y rollback; no ejecutan creación/restauración ni dejan datos persistentes.
- Se importan `MarcaService`, `ValidadorMarca` y repositorios con `@Import`, como en `InscripcionServiceIntegrationTest`.
- El alta usa una inscripción del seed sin marca para el tipo elegido; la prueba de estado usa una inscripción de `C003` ("Programada"); el duplicado usa `95051200123 + C004 + tipo 1` (`M002`).
- La prueba de ID espera `M013`; la de agotamiento mockea el máximo en 999.
- Los casos heredados se siembran con SQL nativo dentro de la transacción y se revierten al finalizar.

### 5.2 Frontend (Vitest + RTL)

| Test | Archivo | Cobertura | RF |
|---|---|---|---|
| `marcaApi.test.js` | `api/marcaApi.test.js` | Query params del listado; detalle; POST/PUT; DELETE 204/404; propagación de `{mensaje}`; red y `AbortError` | RF-01–RF-34, RF-45, RF-58 |
| `tipoPruebaApi.test.js` | `api/tipoPruebaApi.test.js` | Listado de tipos y errores de red | RF-51 |
| `validacionesMarca.test.js` | `utils/validacionesMarca.test.js` | Valor con coma/punto, 2 decimales, 0, negativo, máximo; puesto 1–999; fecha opcional/rango; normalización; fecha heredada sin cambios | RF-18–RF-20, RF-53, RF-56 |
| `ModalMarca.test.jsx` | `components/ModalMarca.test.jsx` | Modo alta/edición; datos fijos; tipos (carga/error/reintento/vacío); límites de fecha; validación inline; `400` mapeados; cancelar/éxito/error | RF-50–RF-56, RF-59 |
| `ListadoMarcas.test.jsx` | `pages/ListadoMarcas.test.jsx` | Render/tabla; rango y paginación; debounce 500 ms; filtro por tipo; respuestas obsoletas; recarga y retroceso; `content` vacío con `totalElements>0`; carga/vacío/error; confirmación de borrado; 404/red/500; enlace a inscripciones | RF-37–RF-47, RF-57–RF-59 |
| `ListadoInscripciones.test.jsx` | Existente (ampliar) | Acción "Añadir marca"; oculta/deshabilitada en "Programada"; apertura del modal con atleta y competencia fijos | RF-48–RF-50 |
| `App.test.jsx` | Existente (modificar) | Ruta `/marcas` y navegación desde el sidebar | RF-37, RF-47 |

Notas:
- `marcaApi`, `tipoPruebaApi` y `competenciaApi` se mockean en modal, página y App; `fetch` se mockea en los clientes API.
- Se reutilizan `Paginacion`, `formatFecha` y los CSS de Atletas/Inscripciones; el nuevo CSS solo añade la toolbar y la columna de valor.
- El modal usa `key` para reiniciar el estado entre alta y edición.
- Las fechas se comparan como cadenas ISO (`AAAA-MM-DD`) provistas por `input type="date"`.

### 5.3 Verificación final

- `.\mvnw.cmd test`, `npm run test:run`, `npm run lint`, `npm run build` y `.\mvnw.cmd package` en verde.
- Prueba manual: alta desde una inscripción "En curso"; intento desde "Programada" (acción no disponible); duplicado rechazado; valor con coma y 2 decimales; fecha fuera de rango rechazada; edición de una marca heredada con fecha fuera de rango sin modificarla; modificación de fecha fuera de rango rechazada; búsqueda por nombre/CI/competencia; filtro por tipo; página fuera de rango; borrado con confirmación; datos heredados nulos/ID distinto visibles tal cual.

## 6. Matriz de trazabilidad RF → módulo/test

| RF | Módulo principal | Test |
|---|---|---|
| RF-01 | `MarcaController` + `MarcaService` + `PaginaMarcasDTO` | `MarcaControllerTest`, `MarcaServiceTest`, `PaginaMarcasDTOTest` |
| RF-02 | `ValidadorMarca` + `MarcaService` | `ValidadorMarcaTest`, `MarcaServiceTest` |
| RF-03 | `ValidadorMarca` + `MarcaController` | `ValidadorMarcaTest`, `MarcaControllerTest` |
| RF-04 | `ValidadorMarca` + `GlobalExceptionHandler` | `ValidadorMarcaTest`, `GlobalExceptionHandlerTest` |
| RF-05 | `MarcaRepository` | `MarcaRepositoryTest` |
| RF-06 | `MarcaRepository` + `BusquedaNormalizada` | `MarcaRepositoryTest`, `BusquedaNormalizadaTest` |
| RF-07 | `MarcaRepository` + `MarcaService` | `MarcaRepositoryTest` |
| RF-08 | `MarcaRepository` + `MarcaService` | `MarcaRepositoryTest`, `MarcaServiceTest` |
| RF-09 | `ValidadorMarca` + `TipoPruebaRepository` | `ValidadorMarcaTest`, `MarcaServiceTest` |
| RF-10 | `MarcaRepository` + `MarcaService` | `MarcaRepositoryTest` |
| RF-11 | `MarcaService` + `MarcaController` | `MarcaServiceTest`, `MarcaControllerTest` |
| RF-12 | DTOs + `GlobalExceptionHandler` | `MarcaResponseDTOTest`, `GlobalExceptionHandlerTest` |
| RF-13 | `MarcaService` + `MarcaResponseDTO` + `MarcaController` | `MarcaServiceTest`, `MarcaControllerTest` |
| RF-14 | `MarcaService` + `MarcaController` | `MarcaServiceTest`, `MarcaControllerTest`, `MarcaServiceIntegrationTest` |
| RF-15 | `MarcaService` + `InscripcionRepository` | `MarcaServiceTest`, `MarcaServiceIntegrationTest` |
| RF-16 | `MarcaService` + `TipoPruebaRepository` | `MarcaServiceTest`, `MarcaServiceIntegrationTest` |
| RF-17 | `MarcaService` + `ValidadorMarca` | `MarcaServiceTest`, `MarcaServiceIntegrationTest` |
| RF-18 | `ValidadorMarca` | `ValidadorMarcaTest`, `MarcaServiceTest` |
| RF-19 | `ValidadorMarca` | `ValidadorMarcaTest`, `MarcaServiceTest` |
| RF-20 | `ValidadorMarca` + `MarcaService` | `ValidadorMarcaTest`, `MarcaServiceIntegrationTest` |
| RF-21 | `MarcaService` + `MarcaRepository` + `GlobalExceptionHandler` | `MarcaServiceTest`, `MarcaServiceIntegrationTest`, `GlobalExceptionHandlerTest` |
| RF-22 | `MarcaRepository` + `MarcaService` | `MarcaServiceTest`, `MarcaRepositoryTest`, `MarcaServiceIntegrationTest` |
| RF-23 | `MarcaService` | `MarcaServiceTest` |
| RF-24 | `MarcaService` + `MarcaController` | `MarcaServiceTest`, `MarcaControllerTest` |
| RF-25 | `MarcaService` + `MarcaRequestDTO` | `MarcaServiceTest`, `MarcaRequestDTOTest` |
| RF-26 | `ValidadorMarca` + `MarcaService` | `ValidadorMarcaTest`, `MarcaServiceIntegrationTest` |
| RF-27 | `MarcaService` | `MarcaServiceTest`, `MarcaServiceIntegrationTest` |
| RF-28 | `MarcaService` + `MarcaController` | `MarcaControllerTest`, `MarcaServiceIntegrationTest` |
| RF-29 | `MarcaService` + `MarcaController` | `MarcaServiceTest`, `MarcaControllerTest` |
| RF-30 | `MarcaService` + `ValidadorMarca` | `MarcaServiceTest`, `MarcaControllerTest` |
| RF-31 | `GlobalExceptionHandler` | `GlobalExceptionHandlerTest` |
| RF-32 | `MarcaRequestDTO` + `GlobalExceptionHandler` | `MarcaRequestDTOTest`, `GlobalExceptionHandlerTest` |
| RF-33 | `MarcaService` (`@Transactional`) | `MarcaServiceIntegrationTest` |
| RF-34 | `MarcaRepository` + `MarcaService` + DTOs | `MarcaServiceIntegrationTest`, `MarcaRepositoryTest` |
| RF-35 | `TipoPruebaController` + `TipoPruebaService` + `TipoPruebaRepository` | `TipoPruebaControllerTest`, `MarcaServiceTest` |
| RF-36 | `TipoPruebaController` (sin escritura) | `TipoPruebaControllerTest` |
| RF-37 | `ListadoMarcas.jsx` + `App.jsx` + `Sidebar.jsx` | `ListadoMarcas.test.jsx`, `App.test.jsx` |
| RF-38 | `ListadoMarcas.jsx` + `Paginacion.jsx` | `ListadoMarcas.test.jsx`, `Paginacion.test.jsx` |
| RF-39 | `ListadoMarcas.jsx` + formateadores | `ListadoMarcas.test.jsx` |
| RF-40 | `ListadoMarcas.jsx` | `ListadoMarcas.test.jsx` |
| RF-41 | `ListadoMarcas.jsx` + `tipoPruebaApi.js` | `ListadoMarcas.test.jsx`, `tipoPruebaApi.test.js` |
| RF-42 | `ListadoMarcas.jsx` | `ListadoMarcas.test.jsx` |
| RF-43 | `ListadoMarcas.jsx` + `Paginacion.jsx` | `ListadoMarcas.test.jsx`, `Paginacion.test.jsx` |
| RF-44 | `ListadoMarcas.jsx` | `ListadoMarcas.test.jsx` |
| RF-45 | `ListadoMarcas.jsx` | `ListadoMarcas.test.jsx` |
| RF-46 | `ListadoMarcas.jsx` | `ListadoMarcas.test.jsx` |
| RF-47 | `ListadoMarcas.jsx` + `App.jsx` | `ListadoMarcas.test.jsx`, `App.test.jsx` |
| RF-48 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-49 | `ListadoInscripciones.jsx` | `ListadoInscripciones.test.jsx` |
| RF-50 | `ModalMarca.jsx` | `ModalMarca.test.jsx`, `ListadoInscripciones.test.jsx` |
| RF-51 | `ModalMarca.jsx` + `tipoPruebaApi.js` | `ModalMarca.test.jsx`, `tipoPruebaApi.test.js` |
| RF-52 | `ModalMarca.jsx` + `competenciaApi.js` | `ModalMarca.test.jsx` |
| RF-53 | `ModalMarca.jsx` + `validacionesMarca.js` | `ModalMarca.test.jsx`, `validacionesMarca.test.js` |
| RF-54 | `ModalMarca.jsx` | `ModalMarca.test.jsx` |
| RF-55 | `ModalMarca.jsx` + `ListadoMarcas.jsx` | `ModalMarca.test.jsx`, `ListadoMarcas.test.jsx` |
| RF-56 | `ModalMarca.jsx` + `validacionesMarca.js` | `ModalMarca.test.jsx`, `validacionesMarca.test.js` |
| RF-57 | `ListadoMarcas.jsx` | `ListadoMarcas.test.jsx` |
| RF-58 | `ListadoMarcas.jsx` + `marcaApi.js` | `ListadoMarcas.test.jsx`, `marcaApi.test.js` |
| RF-59 | `ModalMarca.jsx` + `ListadoMarcas.jsx` | `ModalMarca.test.jsx`, `ListadoMarcas.test.jsx` |
| RF-60 | Backend JUnit | Suites `ValidadorMarcaTest`, `MarcaServiceTest`, `MarcaControllerTest`, `MarcaRepositoryTest` |
| RF-61 | Integración con BD real | `MarcaServiceIntegrationTest` |
| RF-62 | Frontend Vitest + RTL | Suites de `marcaApi`, `tipoPruebaApi`, `validacionesMarca`, `ModalMarca`, `ListadoMarcas`, `ListadoInscripciones`, `App` |
| RF-63 | Verificación global | Comandos de lint, test, build y package |
| RF-64 | Toda la UI y el backend | Suites JUnit, Vitest/RTL y prueba manual |

## 7. Orden de implementación

1. **Fase 0 — Contrato backend:** `Marca`, `TipoPrueba`, DTOs, `MarcaRepository`, `TipoPruebaRepository`, `ValidacionMarcaException`, `GlobalExceptionHandler`, `TipoPruebaController` (RF-01, RF-05–RF-16, RF-31–RF-36).
2. **Fase 1 — Validación:** `ValidadorMarca` con paginación, filtro, cuerpo, valor, puesto, fecha y estado; reutilización de `BusquedaNormalizada` (RF-02–RF-04, RF-09, RF-17–RF-23, RF-26, RF-30, RF-32).
3. **Fase 2 — Servicio y controlador:** listado, detalle, alta, edición, borrado, duplicado, generación de ID y DTOs (RF-01–RF-34).
4. **Fase 3 — Clientes API y reglas UI:** `marcaApi.js`, `tipoPruebaApi.js`, `validacionesMarca.js` (RF-37–RF-56).
5. **Fase 4 — UI:** `ModalMarca.jsx`, `ListadoMarcas.jsx`, `ListadoMarcas.css`, acción en `ListadoInscripciones.jsx`, ruta `/marcas` e ítem del sidebar (RF-37–RF-59).
6. **Fase 5 — Tests JUnit, integración y Vitest/RTL** (RF-60–RF-62).
7. **Fase 6 — Verificación:** tests, lint, builds y casos manuales (RF-63, RF-64).

## 8. Riesgos y supuestos

- **FK compuesta y JPA:** la asociación a `Inscripcion` usa `@JoinColumns` de solo lectura; los campos escalares siguen siendo la fuente de escritura para evitar columnas duplicadas.
- **`numeric(10,2)`:** `BigDecimal` con `precision=10, scale=2`; la validación de 2 decimales usa `stripTrailingZeros()` para aceptar `9.90` y rechazar `9.900` solo si representa más precisión real.
- **Sin unicidad en BD:** el duplicado se valida en la app; una carrera concurrente del mismo par inscripción+tipo queda fuera de alcance, como declara la spec.
- **Generación de ID:** solo se consideran IDs `M` + 3 dígitos exactos; los heredados con otro formato se ignoran. El agotamiento (`>999`) responde `400`.
- **Datos heredados:** marcas con valor/puesto/fecha nulos o ID distinto de `Mnnn` se muestran tal cual; la edición exige valor y puesto y conserva la fecha no modificada.
- **Fechas de competencia nulas:** si existieran, se acepta cualquier fecha; no se corrigen datos.
- **ID de ruta:** se valida como no vacío y longitud 5 para no bloquear marcas heredadas; cualquier otro caso responde `404`.
- **`ddl-auto=update`:** las anotaciones deben replicar nombres, longitudes, precisión y nulabilidad; `valor_marca`, `puesto` y `fecha_reg_marca` son nullables en la BD.
- **Tipos de prueba:** solo lectura; no se añaden endpoints de escritura ni se modifican datos.
- **Sin cambios** en esquema, datos, triggers, `pom.xml`, `package.json`, `/legacy` ni autenticación.
