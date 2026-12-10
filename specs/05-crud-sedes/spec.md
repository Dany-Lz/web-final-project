# Spec 05 — CRUD de Sedes

## Contexto y objetivo

La BD ya contiene `sede` (ID de hasta 5 caracteres, nombre obligatorio no vacío y ciudad obligatoria existente) y `competencia.id_sede` la referencia sin borrado en cascada. No existe CRUD de sedes ni pantalla de gestión, así que hoy habría que tocar la BD para crearlas o corregirlas, lo que contradice la constitución (BD intocable). Las sedes son el catálogo del que dependen las competencias.

**Objetivo:** implementar el CRUD completo de sedes (listar paginado con búsqueda en servidor, consultar, crear, editar y eliminar) en backend y frontend, con ID de 3–5 letras mayúsculas inmutable, nombre único por ciudad, ciudad obligatoria y editable, bloqueo de borrado si existen competencias, pre-chequeos inline, mensajes en español y página `/sedes`.

**Decisiones acordadas:**
- ID: 3–5 letras A-Z, trim + mayúsculas, inmutable en edición; los IDs actuales de 5 letras siguen válidos.
- Nombre: 2–100 caracteres, único **por ciudad** ignorando mayúsculas y acentos, incluida la equivalencia `ñ`→`n` y `ü`→`u`.
- Listado: paginado en servidor (base 0, 10 por defecto, máximo 100) con búsqueda en servidor.
- Ciudad: obligatoria y **editable siempre**, aunque la sede tenga competencias; sus competencias quedan implícitamente en la nueva ciudad.
- Borrado: bloqueado con mensaje específico si existen competencias; sin cascada ni reasignación.
- Pre-chequeos inline de ID y de unicidad de nombre, como en Ciudades.
- Ciudad en la UI: desplegable simple con todas las ciudades existentes, mostrando `Ciudad (País)`; sin búsqueda ni paginación propias en el selector.

## Usuarios / actores

Personal del Departamento de Deportes que mantiene el catálogo de sedes.

## Historias de usuario

- H1: Como gestor quiero listar y buscar sedes paginadas para localizar una sede rápidamente.
- H2: Como gestor quiero crear una sede con ID, nombre y ciudad para disponer de ella en competencias.
- H3: Como gestor quiero editar el nombre y la ciudad de una sede para corregir datos.
- H4: Como gestor quiero eliminar una sede sin competencias asociadas para depurar el catálogo.
- H5: Como gestor quiero ver avisos inline de ID o nombre duplicado para no enviar datos inválidos.

## Requisitos funcionales (EARS)

### Backend — listado, paginación y búsqueda

- **RF-01 (Evento).** CUANDO el cliente invoque `GET /api/sedes`, EL SISTEMA devolverá una página de sedes con `content`, `page`, `size`, `totalElements` y `totalPages`.
- **RF-02 (Ubicuo).** EL SISTEMA interpretará `page` como índice base 0, usará 0 si falta o llega vacío y usará `size` 10 si falta o llega vacío.
- **RF-03 (Opcional).** DONDE se envíe `size`, EL SISTEMA aceptará solo enteros entre 1 y 100; DONDE se envíe `page`, aceptará solo enteros mayores o iguales que 0.
- **RF-04 (No deseado).** SI `page` es negativo o no numérico, o `size` no es numérico o está fuera de 1–100, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-05 (Ubicuo).** EL SISTEMA ordenará por nombre de país, luego nombre de ciudad, luego nombre de sede y luego ID, todo ascendente y determinista entre páginas.
- **RF-06 (Evento).** CUANDO se envíe `busqueda` con texto no vacío tras trim, EL SISTEMA filtrará por coincidencia parcial en ID de sede, nombre de sede, nombre de ciudad o nombre de país, sin distinguir mayúsculas ni acentos (incluidas las equivalencias `ñ`→`n` y `ü`→`u`); un texto vacío o solo con espacios no filtrará.
- **RF-07 (Ubicuo).** EL SISTEMA calculará `totalElements` y `totalPages` sobre el conjunto filtrado completo, no sobre la página devuelta.
- **RF-08 (No deseado).** SI `page` es mayor o igual que `totalPages`, ENTONCES EL SISTEMA responderá `200` con `content` vacío y los metadatos reales del conjunto filtrado; sin coincidencias, ambos totales serán 0.
- **RF-09 (Ubicuo).** EL SISTEMA no expondrá estructuras internas de persistencia, stacktraces ni SQL en ninguna respuesta.

### Backend — CRUD, validación y pre-chequeo

- **RF-10 (Evento).** CUANDO se consulte `GET /api/sedes/{id}` y la sede exista, EL SISTEMA responderá `200` con `id`, `nombre`, `idCiudad`, `nombreCiudad` y `nombrePais`; si no existe o el ID no cumple el formato, responderá `404` con `{mensaje}`.
- **RF-11 (Evento).** CUANDO se envíe `POST /api/sedes` con datos válidos, EL SISTEMA creará la sede y responderá `200` con `{id, nombre, idCiudad, nombreCiudad, nombrePais}`; si el ID ya existe, responderá `400` con el mensaje de ID duplicado.
- **RF-12 (Evento).** CUANDO se envíe `PUT /api/sedes/{id}` con datos válidos y la sede exista, EL SISTEMA actualizará nombre y ciudad y responderá `200` con `{id, nombre, idCiudad, nombreCiudad, nombrePais}`; ignorará cualquier `id` del cuerpo, incluso si es inválido.
- **RF-13 (Evento).** CUANDO se elimine una sede existente sin competencias, EL SISTEMA responderá `204`; si no existe, responderá `404` con `{mensaje}`.
- **RF-14 (Ubicuo).** EL SISTEMA exigirá que el ID de la sede tenga entre 3 y 5 letras A-Z, lo normalizará con trim y mayúsculas en alta y en el ID de ruta, y lo tratará como inmutable en edición.
- **RF-15 (Ubicuo).** EL SISTEMA exigirá un nombre de 2–100 caracteres, normalizado con trim y colapso de espacios internos múltiples, con al menos una letra y solo letras (incluidas acentuadas, `ñ`, `ü`), espacios, guiones, apóstrofos o puntos.
- **RF-16 (Ubicuo).** EL SISTEMA exigirá una ciudad obligatoria, normalizada con trim y mayúsculas, de 3–5 letras A-Z y existente en `ciudad`, en alta y en edición, y permitirá cambiarla aunque la sede tenga competencias.
- **RF-17 (Ubicuo).** EL SISTEMA validará que el nombre sea único dentro de su ciudad ignorando mayúsculas y acentos (incluidas las equivalencias `ñ`→`n` y `ü`→`u`); al editar excluirá la propia sede y evaluará contra la ciudad de destino.
- **RF-18 (Ubicuo).** EL SISTEMA validará en orden determinista y reportará solo el primer error:
  - Alta: body → ID obligatorio/formato → ID duplicado → nombre obligatorio/longitud/caracteres/letra → ciudad obligatoria/formato/existencia → nombre duplicado en la ciudad.
  - Edición: existencia (404) → body → nombre → ciudad → nombre duplicado excluyendo la propia sede.
  - Pre-chequeo de nombre: nombre válido → ciudad válida/existente → existencia de `idExcluir` si se envía → unicidad.
- **RF-19 (Ubicuo).** EL SISTEMA responderá errores con JSON `{mensaje}` en español: `400` para validación, duplicados, ciudad ausente/inválida/inexistente, body malformado, parámetros inválidos o dependencias; `404` para sede inexistente; `500` genérico para errores inesperados.
- **RF-20 (No deseado).** SI el body es `null`, está malformado, tiene tipos incorrectos o le faltan campos obligatorios, ENTONCES EL SISTEMA responderá `400` con `{mensaje}`; los campos desconocidos se ignorarán.
- **RF-21 (No deseado).** SI la sede tiene competencias asociadas, ENTONCES EL SISTEMA responderá `400` con `No se puede eliminar la sede porque tiene competencias asociadas.`, conservará la sede y no eliminará competencias.
- **RF-22 (Evento).** CUANDO se consulte `GET /api/sedes/unicidad?nombre=...&idCiudad=...[&idExcluir=...]` con nombre y ciudad válidos, EL SISTEMA responderá `200` con `{ "existe": true|false }`, excluyendo la sede indicada si se envía.
- **RF-23 (No deseado).** SI en el pre-chequeo faltan `nombre` o `idCiudad`, son inválidos o la ciudad no existe, ENTONCES EL SISTEMA responderá `400`; si `idExcluir` se envía y no existe, responderá `404`.
- **RF-24 (Evento).** CUANDO se consulte `GET /api/sedes/{id}` para pre-chequear un ID, EL SISTEMA interpretará `200` como “existe” y `404` como “libre”, sin modificar datos.
- **RF-25 (Ubicuo).** EL SISTEMA devolverá `200` en alta y edición y usará el contrato de error único en español con los mensajes exactos de la lista siguiente.

#### Mensajes de error exigidos

- `El ID de la sede es obligatorio.`
- `El ID de la sede debe tener entre 3 y 5 letras (A-Z).`
- `Ya existe una sede con el ID {id}.`
- `El nombre de la sede es obligatorio.`
- `El nombre de la sede debe tener entre 2 y 100 caracteres.`
- `El nombre de la sede debe contener al menos una letra.`
- `El nombre de la sede solo puede contener letras, espacios, guiones, apóstrofos o puntos.`
- `La ciudad es obligatoria.`
- `La ciudad debe tener entre 3 y 5 letras (A-Z).`
- `La ciudad indicada no existe.`
- `Ya existe una sede con ese nombre en la ciudad seleccionada.`
- `No existe una sede con el ID {id}.`
- `No se puede eliminar la sede porque tiene competencias asociadas.`
- `Los parámetros de paginación no son válidos.`
- `Los parámetros de verificación no son válidos.`
- `La solicitud no es válida.`
- `Ocurrió un error inesperado en el servidor.`
- `Ya existe una sede con este ID.` (pre-chequeo inline)
- `No se pudo conectar con el servidor.` (fallo de red)
- `No se pudo completar la operación. Intente nuevamente.` (error genérico de mutación)

### Frontend — página, listado, modal y pre-chequeo

- **RF-26 (Evento).** CUANDO el usuario abra `/sedes` desde el enlace “Sedes” del sidebar, EL SISTEMA solicitará la página 0 con 10 registros.
- **RF-27 (Ubicuo).** EL SISTEMA mostrará una tabla con ID, Nombre, Ciudad, País y Acciones, el indicador “Mostrando X–Y de Z” y paginación derivada de `totalPages`; con total 0 mostrará “Mostrando 0–0 de 0”.
- **RF-28 (Estado).** MIENTRAS esté en la primera página, EL SISTEMA deshabilitará “anterior”; en la última o sin páginas, deshabilitará “siguiente”; durante la carga deshabilitará ambos.
- **RF-29 (Evento).** CUANDO el usuario modifique la búsqueda, tras 500 ms EL SISTEMA reiniciará a página 0 y consultará con el filtro; al cambiar de página conservará la búsqueda e ignorará respuestas obsoletas.
- **RF-30 (Evento).** CUANDO se cree, edite o elimine una sede, EL SISTEMA recargará la página actual conservando la búsqueda; si queda vacía y no es la primera, retrocederá hasta una con datos o hasta la primera.
- **RF-31 (Estado).** MIENTRAS se ejecute una consulta, EL SISTEMA mostrará carga; sin resultados mostrará “No se encontraron sedes” con total 0; si falla mostrará error en español distinto del vacío; si una consulta normal recibe `content` vacío con `totalElements > 0`, solicitará la última página, mientras que tras una mutación se aplicará RF-30.
- **RF-32 (Evento).** CUANDO el usuario abra el modal de alta o edición, EL SISTEMA mostrará ID, Nombre y Ciudad; en edición precargará y deshabilitará el ID; en alta no preseleccionará ciudad.
- **RF-33 (Ubicuo).** EL SISTEMA ofrecerá en el modal un desplegable simple con todas las ciudades existentes, mostrando “Ciudad (País)” para desambiguar homónimas. Cubrirá estados de carga, error con reintento y sin ciudades; en alta no preseleccionará ciudad y en edición preseleccionará la actual. El selector no incluirá búsqueda ni paginación propias.
- **RF-34 (Ubicuo).** EL SISTEMA validará en cliente ID, nombre y ciudad con las mismas reglas del servidor, mostrará errores inline, impedirá guardar con errores de formato/obligatorios y asociará al campo los `400` del servidor cuando aplique.
- **RF-35 (Evento).** CUANDO el usuario salga del ID en alta y el formato sea válido, EL SISTEMA consultará `GET /api/sedes/{id}`; si existe mostrará “Ya existe una sede con este ID.” y bloqueará guardar; si está libre limpiará el error; en edición no lo ejecutará.
- **RF-36 (Evento).** CUANDO el usuario salga del Nombre o cambie la Ciudad, si ambos son válidos, EL SISTEMA consultará la unicidad excluyendo la propia sede en edición; si existe mostrará el duplicado inline y bloqueará guardar.
- **RF-37 (Estado).** MIENTRAS un pre-chequeo esté pendiente, EL SISTEMA deshabilitará Guardar; si el pre-chequeo falla por red u otro error no bloqueará el guardado; ignorará respuestas obsoletas y mostrará inline los `400` de duplicado del servidor.
- **RF-38 (Evento).** CUANDO el usuario cancele, EL SISTEMA cerrará el modal sin guardar; al guardar correctamente lo cerrará y recargará; ante fallo del servidor o red lo mantendrá abierto y mostrará el mensaje.
- **RF-39 (Evento).** CUANDO el usuario confirme la eliminación, EL SISTEMA mostrará ID y nombre en la confirmación y llamará a `DELETE /api/sedes/{id}`; si falla por competencias mostrará el mensaje específico y conservará la fila; si ya no existe lo informará y recargará; ante red o `500` mostrará un mensaje genérico y conservará la fila.
- **RF-40 (Ubicuo).** EL SISTEMA mostrará toda la interfaz y todos los mensajes en español.

### Calidad, pruebas y verificación

- **RF-41 (Ubicuo).** EL SISTEMA incluirá tests JUnit 5 de paginación, orden, búsqueda, consulta por ID, alta/edición/borrado, validaciones de ID/nombre/ciudad, duplicados, body inválido y pre-chequeo de unicidad.
- **RF-42 (Ubicuo).** EL SISTEMA incluirá tests de integración con BD real para la unicidad de nombre por ciudad y el bloqueo de borrado por competencias, ejecutados en transacciones con rollback y sin dejar cambios persistentes.
- **RF-43 (Ubicuo).** EL SISTEMA incluirá tests Vitest + RTL de página, paginación, búsqueda, modal, pre-chequeos, mutaciones, desplegable simple de ciudades y errores.
- **RF-44 (Ubicuo).** EL PROYECTO mantendrá `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` en verde, sin modificar la BD ni copiar lógica de `/legacy`.

## Requisitos no funcionales

- Toda la interfaz y los mensajes en español.
- Sin exponer stacktraces, SQL ni detalles internos.
- Paginación determinista y metadatos consistentes para cualquier tamaño/página.
- Sin cambios de esquema, datos, triggers ni scripts de BD.
- Los tests de integración se ejecutarán en transacciones con rollback; la BD no conservará cambios.
- Cobertura de pruebas y lint/build según la constitución.

## Casos límite

- Sede con competencias: borrado rechazado con mensaje específico; la sede y las competencias permanecen.
- Cambio de ciudad con competencias existentes: permitido; las competencias quedan en la nueva ciudad.
- Cambio de ciudad que provoca nombre duplicado en la ciudad destino: `400`.
- Nombres con mayúsculas, acentos, `ñ`/`n` o `ü`/`u` distintos que colisionan en la misma ciudad: duplicado.
- Mismo nombre en ciudades distintas: permitido.
- Ciudades homónimas en países distintos: la UI muestra el país y el orden usa país para desempatar.
- Página fuera de rango: `200` con `content` vacío y totales reales.
- Búsqueda sin coincidencias: totales en 0.
- ID malformado en ruta: `404`.
- Body `null`, malformado o con tipos incorrectos: `400`.
- `id` enviado en el body de `PUT`: se ignora siempre, sea válido o no; manda el ID de la ruta.
- Página vacía con `totalElements > 0`: tras una mutación se retrocede hasta una página con datos; en una consulta normal se solicita la última página.
- Altas concurrentes que violen la unicidad: fuera de alcance.
- Duplicados preexistentes: no se migran ni corrigen.

## Fuera de alcance

- Cambios de esquema, datos, triggers, restricciones únicas o scripts de BD.
- Garantía de unicidad ante altas concurrentes.
- Migración o corrección automática de duplicados preexistentes.
- Borrado en cascada o reasignación automática de competencias.
- Edición del ID de una sede existente.
- Gestión de competencias, inscripciones, marcas, entrenadores, ciudades o países.
- Crear o editar ciudades/países desde la pantalla de sedes; solo se consume el catálogo.
- Pre-chequeos de duplicados en otras entidades.
- Paginación o búsqueda en servidor para otras entidades.
- Búsqueda o paginación dentro del desplegable de ciudades del modal de sede.
- Autenticación, autorización o roles.
- Rediseño visual más allá del necesario para el CRUD.
- Mejoras de accesibilidad (`aria-*`, navegación por teclado) no solicitadas.
- Copiar lógica de `/legacy`.

## Criterios de finalización

1. `GET /api/sedes` devuelve `content/page/size/totalElements/totalPages`, 10 por defecto, orden país→ciudad→sede→ID y búsqueda parcial por ID/nombre/ciudad/país.
2. Parámetros vacíos usan valores por defecto; inválidos responden `400`; página fuera de rango responde `200` vacío con totales reales.
3. `GET/{id}`, `POST`, `PUT/{id}` y `DELETE/{id}` cumplen códigos y contratos, con `404` para sede inexistente, `204` para borrado exitoso y `500` genérico sin stacktrace.
4. Se validan ID de 3–5 letras A-Z inmutable, nombre 2–100 con al menos una letra y caracteres permitidos, ciudad obligatoria/válida/existente/editable y nombre único por ciudad ignorando mayúsculas y acentos, incluidas las equivalencias `ñ`→`n` y `ü`→`u`.
5. Los pre-chequeos de ID y nombre funcionan con exclusión de la propia sede y validaciones en español.
6. Eliminar una sede con competencias responde `400` con el mensaje específico y conserva sede y competencias.
7. `/sedes` está enlazada en el sidebar y ofrece tabla, paginación real, búsqueda con debounce, estados de carga/vacío/error y retroceso ante páginas vacías.
8. El modal permite alta/edición con precarga, ID deshabilitado en edición, desplegable simple de ciudades con ciudad/país y estados de carga/error/reintento, y errores inline.
9. El borrado pide confirmación y maneja competencias/404/error genérico recargando sin perder la búsqueda.
10. Existen y pasan los tests JUnit, de integración y Vitest/RTL descritos.
11. `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` finalizan en verde; la BD no fue modificada y no se copió lógica de `/legacy`.

## Dudas abiertas

- [NECESITA ACLARACIÓN] ¿Qué precede cuando el segmento de ruta es `unicidad`: `GET /api/sedes/unicidad` o `GET /api/sedes/{id}`?
- [NECESITA ACLARACIÓN] ¿Qué debe ocurrir si `idExcluir` llega vacío, malformado o corresponde a una sede de otra ciudad?
- [NECESITA ACLARACIÓN] ¿Qué resultado tienen `page` o `size` con valores decimales como `1.5`?
- [NECESITA ACLARACIÓN] ¿Qué debe hacer el frontend si `PUT /api/sedes/{id}` devuelve `404` durante el guardado?
- [NECESITA ACLARACIÓN] ¿Cómo se maneja la inserción concurrente de una competencia durante el borrado de una sede?
- [NECESITA ACLARACIÓN] ¿Qué ocurre si se cancela o desmonta el modal con un pre-chequeo en vuelo?
- [NECESITA ACLARACIÓN] ¿Cómo se evita un bucle si la última página sigue vacía con `totalElements > 0`?
- [NECESITA ACLARACIÓN] ¿Un cambio de nombre solo en mayúsculas o acentos cuenta como duplicado al excluir la propia sede?
