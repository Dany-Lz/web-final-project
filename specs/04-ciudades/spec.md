# Especificación 04 — CRUD de Ciudades

## 1. Contexto y problema (POR QUÉ)

- La base de datos ya contiene la tabla `ciudad` con `id_ciudad` como clave primaria (`varchar(5)`), `nombre_ciudad` obligatorio (`varchar(100)`) con restricción de no vacío y `id_pais` obligatorio con clave foránea a `pais`.
- No existe CRUD de ciudades en el backend ni una pantalla de gestión en el frontend. Hoy, agregar o corregir una ciudad exigiría tocar la base de datos manualmente, lo que contradice la constitución del proyecto (BD intocable).
- Las ciudades son un catálogo necesario para futuras entidades: `sede.id_ciudad` referencia a `ciudad` y `competencia.id_sede` referencia a `sede`. Una ciudad no puede eliminarse si tiene sedes asociadas.
- La tabla no impone unicidad de nombre; esa regla debe aplicarse en la aplicación para evitar duplicados dentro de un mismo país. La FK de `sede` es la única restricción de borrado existente; no hay trigger específico para ciudades.
- El CRUD de atletas y países ya estableció un patrón: validación autoritativa en servidor, contrato de error `{mensaje}` en español, tests y estados de UI. Ciudades debe reutilizar ese patrón.
- El listado de ciudades puede crecer y debe ser navegable; se adopta el patrón de paginación y búsqueda en servidor de Atletas.
- Los datos existentes incluyen IDs de 3–4 letras (HAB, SCU, CDMX, MAD, BCN, GDL) y no requieren migración.

## 2. Objetivo (QUÉ)

Implementar el CRUD completo de ciudades (listar paginado, consultar, crear, editar y eliminar) en backend y frontend, con ID de 3–5 letras mayúsculas inmutable en edición, nombre único por país con pre-chequeo inline, país obligatorio y editable, bloqueo de borrado cuando existan sedes asociadas, mensajes en español y página `/ciudades` con tabla paginada, búsqueda en servidor, modal de alta/edición y confirmación de borrado, junto con tests JUnit, tests de integración y Vitest/RTL.

## 3. Decisiones y supuestos

### 3.1 Identidad, nombre y país

- `id_ciudad` es un código de **3 a 5 letras A-Z**, obligatorio en alta, normalizado con trim y mayúsculas, e **inmutable en edición**. Los datos existentes de 3–4 letras son válidos.
- El ID de ruta de `GET`, `PUT` y `DELETE` se normaliza con trim y mayúsculas. Si no corresponde a una ciudad existente, o si no cumple el formato, se responde `404`.
- `nombre_ciudad` es obligatorio, se normaliza con trim, colapsa espacios internos múltiples a uno solo, mide **2–100 caracteres**, debe contener al menos una letra y admite letras (incluidas acentuadas, `ñ`, `ü`), espacios, guiones, apóstrofos y puntos.
- El nombre es **único por país**, comparando sin distinguir mayúsculas ni acentos (incluyendo `ñ`→`n` y `ü`→`u`) tras la normalización. Al editar se excluye la propia ciudad y, si cambia el país, la unicidad se evalúa contra el país de destino.
- El país es obligatorio, se normaliza con trim y mayúsculas, debe tener exactamente 3 letras A-Z y existir en `pais`. **Puede cambiarse en edición aunque la ciudad tenga sedes**; las sedes y competencias quedan implícitamente en el nuevo país.
- No se modifica el esquema, los datos, los triggers ni los scripts de la BD. La unicidad se valida en la aplicación; no se agrega una restricción única en la BD.
- Las altas concurrentes que puedan violar la unicidad quedan fuera de alcance. Tampoco se migran ni corrigen duplicados preexistentes.
- El borrado se ciñe a la FK `sede_id_ciudad_fkey`: no hay cascada ni reasignación. La aplicación traduce la violación de la FK al mensaje específico de sedes.

### 3.2 Contrato de API

- `GET /api/ciudades?page={page}&size={size}&busqueda={texto}` devuelve un objeto con `content`, `page`, `size`, `totalElements` y `totalPages`.
- Cada ciudad del `content` incluye `id`, `nombre`, `idPais` y `nombrePais`.
- `page` es base 0 y `size` por defecto es 10. Si `page` o `size` llegan vacíos, se usan los valores por defecto; si son no numéricos, negativos o fuera de rango, se responde `400`.
- `size` admite valores enteros entre 1 y 100. `page` admite enteros mayores o iguales que 0.
- El orden es ascendente por nombre de país, luego nombre de ciudad y luego ID, de forma determinista entre páginas. La comparación de nombres usa la collation de la base de datos y el ID garantiza el desempate.
- `busqueda` aplica coincidencia parcial sobre ID de ciudad, nombre de ciudad y nombre de país, sin distinguir mayúsculas ni acentos. Un texto vacío o solo con espacios equivale a “sin filtro”. No se busca por ID de país.
- `GET /api/ciudades/{id}` responde `200` con la ciudad o `404` con `{mensaje}`.
- `POST /api/ciudades` recibe un body plano `{id, nombre, idPais}`, crea la ciudad y responde `200` con `{id, nombre, idPais, nombrePais}`.
- `PUT /api/ciudades/{id}` recibe `{nombre, idPais}`, actualiza nombre y país y responde `200` con `{id, nombre, idPais, nombrePais}`. Cualquier `id` del body se ignora, incluso si es inválido; manda el ID de la ruta.
- `DELETE /api/ciudades/{id}` responde `204` si la ciudad existe y no tiene sedes; `404` si no existe; `400` con el mensaje específico si tiene sedes.
- Los campos desconocidos del body se ignoran. Un body `null`, malformado, con tipos incorrectos o sin campos obligatorios responde `400` con `{mensaje}`.
- Pre-chequeo de ID: se reutiliza `GET /api/ciudades/{id}`; `200` significa que existe y `404` que está libre.
- Pre-chequeo de nombre: `GET /api/ciudades/unicidad?nombre={nombre}&idPais={idPais}&idExcluir={id}` responde `200` con `{ "existe": true|false }`. `nombre` e `idPais` son obligatorios; `idExcluir` es opcional y, si se envía, debe corresponder a una ciudad existente (`404` si no). Se validan y normalizan nombre y país; un nombre o país inválido responde `400` con el mensaje correspondiente.
- Contrato de error único: objeto JSON con el campo `mensaje` en español. Códigos: `400` para validación, duplicados, país ausente/inválido/inexistente, body malformado, parámetros inválidos y dependencias; `404` para ciudad inexistente; `204` para borrado exitoso; `500` para errores inesperados con mensaje genérico.
- El orden de validación es determinista y reporta solo el primer error:
  - Alta: body presente → ID obligatorio/formato → ID duplicado → nombre obligatorio/longitud/caracteres/letra → país obligatorio/formato/existencia → nombre duplicado en el país.
  - Edición: existencia de la ciudad (404) → body presente → nombre obligatorio/longitud/caracteres/letra → país obligatorio/formato/existencia → nombre duplicado en el país excluyendo la propia ciudad.
  - Pre-chequeo de nombre: nombre válido → país válido/existente → existencia de `idExcluir` si se envía → unicidad.
- Mensajes mínimos exigidos:
  - `El ID de la ciudad es obligatorio.`
  - `El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).`
  - `Ya existe una ciudad con el ID {id}.`
  - `El nombre de la ciudad es obligatorio.`
  - `El nombre de la ciudad debe tener entre 2 y 100 caracteres.`
  - `El nombre de la ciudad debe contener al menos una letra.`
  - `El nombre de la ciudad solo puede contener letras, espacios, guiones, apóstrofos o puntos.`
  - `El país es obligatorio.`
  - `El país debe tener exactamente 3 letras (A-Z).`
  - `El país indicado no existe.`
  - `Ya existe una ciudad con ese nombre en el país seleccionado.`
  - `No existe una ciudad con el ID {id}.`
  - `No se puede eliminar la ciudad porque tiene sedes asociadas.`
  - `Los parámetros de paginación no son válidos.`
  - `Los parámetros de verificación no son válidos.`
  - `La solicitud no es válida.`
  - `Ocurrió un error inesperado en el servidor.`
  - `Ya existe una ciudad con este ID.` (pre-chequeo inline)
  - `No se pudo conectar con el servidor.` (fallo de red)
  - `No se pudo completar la operación. Intente nuevamente.` (error genérico de mutación)

### 3.3 Comportamiento del frontend

- La página `/ciudades` se enlaza desde el sidebar y reutiliza el patrón visual de Atletas y Países.
- La tabla muestra ID, Nombre, País y Acciones, con el indicador “Mostrando X–Y de Z” y controles de paginación derivados de `totalPages`.
- La búsqueda usa debounce de 500 ms, reinicia a la página 0 y se conserva al cambiar de página. Se ignoran respuestas obsoletas de búsquedas anteriores.
- Si una respuesta trae `content` vacío pero `totalElements > 0`, la UI solicita la última página. El estado “No se encontraron ciudades” solo aplica cuando `totalElements` es 0.
- Tras crear, editar o eliminar se recarga la página actual conservando la búsqueda. Si la página queda vacía y no es la primera, se retrocede hasta encontrar una página con datos o llegar a la primera.
- El modal de alta/edición muestra ID, Nombre y País. En edición precarga los valores y deshabilita el ID. En alta no hay país preseleccionado.
- El selector de país se carga desde `GET /api/paises`; muestra estado de carga, error con reintento y, si no hay países, impide guardar.
- Guardar se deshabilita con errores de validación, duplicados conocidos o pre-chequeo pendiente. Cancelar cierra sin guardar. Éxito cierra el modal y recarga; un error mantiene el modal abierto y muestra el mensaje.
- Pre-chequeo de ID: al salir del campo en alta se consulta `GET /api/ciudades/{id}`. `200` muestra “Ya existe una ciudad con este ID.” y bloquea el guardado; `404` limpia el error. En edición no se ejecuta.
- Pre-chequeo de nombre: al salir del campo o cambiar el país, si nombre y país son válidos, se consulta el endpoint de unicidad excluyendo la propia ciudad en edición. Si existe, muestra el mensaje de duplicado inline y bloquea el guardado.
- Si un pre-chequeo falla por red u otro error, no se bloquea el guardado; el servidor sigue siendo autoritativo. Los mensajes `400` de duplicado del servidor también se muestran inline.
- El borrado pide confirmación mostrando ID y nombre. Si falla por sedes, muestra el mensaje específico y conserva la fila; si la ciudad ya no existe, lo informa y recarga; ante error de red o `500`, muestra un mensaje genérico y conserva la fila.
- Toda la interfaz y todos los mensajes están en español.

### 3.4 Calidad

- Tests JUnit 5 de validadores, servicios, controladores y repositorio.
- Tests de integración con BD real para unicidad por país y bloqueo de borrado por FK.
- Tests Vitest + RTL de página, paginación, búsqueda, modal, pre-chequeos, mutaciones y errores.
- Verificación con `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y builds de backend/frontend.

## 4. Alcance

### 4.1 Incluido

- Listado paginado de ciudades con búsqueda en servidor.
- Consulta de una ciudad por ID.
- Alta de ciudad con validación de ID, nombre y país, y rechazo de duplicados.
- Edición de nombre y país con ID inmutable.
- Eliminación con validación de existencia y de sedes asociadas.
- Pre-chequeo de ID y de unicidad de nombre por país, con feedback inline.
- Mensajes de error en español y contrato uniforme `{mensaje}`.
- Página `/ciudades` con enlace en el sidebar, tabla, paginación real, búsqueda con debounce, estados de carga/vacío/error, modal de alta/edición y confirmación de borrado.
- Tests JUnit, tests de integración y Vitest + RTL.
- Verificación de lint, tests y builds.
- Actualización de la Constitución #7 para permitir `404` y `204`.

### 4.2 Fuera de alcance

- Cambios de esquema, datos, triggers, restricciones únicas o scripts de base de datos.
- Garantía de unicidad ante altas concurrentes.
- Migración o corrección automática de duplicados preexistentes.
- Borrado en cascada o reasignación automática de sedes o competencias.
- Edición del ID de una ciudad existente.
- Gestión de sedes, competencias u otras entidades.
- Creación o edición de países desde la pantalla de ciudades; solo se consume el catálogo existente.
- Pre-chequeo de duplicados en otras entidades.
- Paginación o búsqueda en servidor para otras entidades.
- Autenticación, autorización o roles.
- Rediseño visual más allá del necesario para el CRUD.
- Mejoras de accesibilidad (`aria-*`, navegación por teclado) no solicitadas.
- Copiar lógica de `/legacy`.

## 5. Requisitos funcionales (EARS)

### 5.1 Backend — listado, paginación y búsqueda

- **RF-01 (Evento).** Cuando el cliente invoque `GET /api/ciudades`, el sistema deberá devolver una única página de ciudades junto con los metadatos `content`, `page`, `size`, `totalElements` y `totalPages`.
- **RF-02 (Ubicuo).** El sistema deberá interpretar `page` como índice base 0, usar 0 cuando no se envíe o llegue vacío, y usar `size` 10 cuando no se envíe o llegue vacío.
- **RF-03 (Opción).** Donde se envíe `size`, el sistema deberá aceptar únicamente enteros entre 1 y 100; donde se envíe `page`, deberá aceptar únicamente enteros mayores o iguales que 0.
- **RF-04 (No deseado).** Si `page` es negativo o no numérico, o si `size` no es numérico o está fuera del rango 1–100, entonces el sistema deberá responder `400` con `{mensaje}` en español.
- **RF-05 (Ubicuo).** El sistema deberá ordenar las ciudades por nombre de país, luego por nombre de ciudad y luego por ID, todos en orden ascendente y de forma determinista entre páginas.
- **RF-06 (Evento).** Cuando se envíe `busqueda` con texto no vacío después de trim, el sistema deberá filtrar por coincidencia parcial en ID de ciudad, nombre de ciudad o nombre de país, sin distinguir mayúsculas/minúsculas ni acentos; un texto vacío o solo con espacios no deberá filtrar.
- **RF-07 (Ubicuo).** El sistema deberá calcular `totalElements` y `totalPages` sobre el conjunto filtrado completo, no sobre la página devuelta.
- **RF-08 (No deseado).** Si `page` es mayor o igual que `totalPages`, entonces el sistema deberá responder `200` con `content` vacío y los metadatos reales del conjunto filtrado; si no hay coincidencias, `totalElements` y `totalPages` deberán ser 0.
- **RF-09 (Ubicuo).** El sistema no deberá exponer estructuras internas de persistencia, stacktraces ni sentencias SQL en ninguna respuesta.

### 5.2 Backend — CRUD, validación y pre-chequeo

- **RF-10 (Evento).** Cuando el cliente consulte `GET /api/ciudades/{id}` y la ciudad exista, el sistema deberá responder `200` con `id`, `nombre`, `idPais` y `nombrePais`; si no existe o el ID no cumple el formato, deberá responder `404` con `{mensaje}` en español.
- **RF-11 (Evento).** Cuando el cliente envíe `POST /api/ciudades` con datos válidos, el sistema deberá crear la ciudad y responder `200` con `{id, nombre, idPais, nombrePais}`; si el ID ya existe, deberá responder `400` con el mensaje de ID duplicado.
- **RF-12 (Evento).** Cuando el cliente envíe `PUT /api/ciudades/{id}` con datos válidos y la ciudad exista, el sistema deberá actualizar nombre y país y responder `200` con `{id, nombre, idPais, nombrePais}`; deberá ignorar cualquier `id` del cuerpo, incluso si es inválido.
- **RF-13 (Evento).** Cuando el cliente elimine una ciudad existente sin sedes asociadas, el sistema deberá responder `204`; si la ciudad no existe, deberá responder `404` con `{mensaje}`.
- **RF-14 (Ubicuo).** El sistema deberá exigir que el ID de la ciudad tenga entre 3 y 5 letras A-Z, normalizarlo con trim y mayúsculas en el alta y en el ID de ruta, y tratarlo como inmutable en la edición.
- **RF-15 (Ubicuo).** El sistema deberá exigir un nombre de 2–100 caracteres, normalizado con trim y colapso de espacios internos múltiples a uno, que contenga al menos una letra y use únicamente letras, espacios, guiones, apóstrofos o puntos.
- **RF-16 (Ubicuo).** El sistema deberá exigir un país obligatorio, normalizado con trim y mayúsculas, de exactamente 3 letras A-Z y existente en `pais`, tanto en alta como en edición, y deberá permitir cambiarlo aunque la ciudad tenga sedes.
- **RF-17 (Ubicuo).** El sistema deberá validar que el nombre de la ciudad sea único dentro de su país, ignorando mayúsculas y acentos; al editar deberá excluir la propia ciudad y evaluar la unicidad contra el país de destino.
- **RF-18 (Ubicuo).** El sistema deberá validar en el orden determinista definido en las decisiones y reportar únicamente el primer error encontrado.
- **RF-19 (Ubicuo).** El sistema deberá responder los errores con un objeto JSON que contenga el campo `mensaje` en español, usando `400` para validación, duplicados, país ausente/inválido/inexistente, body malformado, parámetros inválidos o dependencias; `404` para ciudad inexistente; y `500` para errores inesperados con mensaje genérico.
- **RF-20 (No deseado).** Si el cuerpo de la solicitud es `null`, está malformado, tiene tipos incorrectos o le faltan datos obligatorios, entonces el sistema deberá responder `400` con `{mensaje}` en español; los campos desconocidos deberán ignorarse.
- **RF-21 (No deseado).** Si la ciudad tiene sedes asociadas, entonces el sistema deberá responder `400` con `No se puede eliminar la ciudad porque tiene sedes asociadas.`, deberá conservar la ciudad y no deberá eliminar sedes ni competencias.
- **RF-22 (Evento).** Cuando el cliente consulte `GET /api/ciudades/unicidad?nombre=...&idPais=...[&idExcluir=...]` con nombre y país válidos, el sistema deberá responder `200` con `{ "existe": true|false }` según la unicidad del nombre en ese país, excluyendo la ciudad indicada en `idExcluir` si se envía.
- **RF-23 (No deseado).** Si en el pre-chequeo de nombre faltan `nombre` o `idPais`, o son inválidos, o el país no existe, entonces el sistema deberá responder `400` con el mensaje correspondiente; si `idExcluir` se envía y no existe, deberá responder `404`.
- **RF-24 (Evento).** Cuando el cliente consulte `GET /api/ciudades/{id}` para pre-chequear un ID, el sistema deberá interpretar `200` como “existe” y `404` como “libre”, sin modificar datos.

### 5.3 Frontend — página, listado, modal y pre-chequeo

- **RF-25 (Evento).** Cuando el usuario abra la ruta `/ciudades` desde el enlace “Ciudades” del sidebar, el sistema deberá solicitar la primera página (índice 0) con 10 registros.
- **RF-26 (Ubicuo).** El sistema deberá mostrar una tabla con las columnas ID, Nombre, País y Acciones, un indicador de rango visible con el formato “Mostrando X–Y de Z” y controles de paginación derivados de `totalPages`; cuando el total sea 0, el indicador deberá mostrar “Mostrando 0–0 de 0”.
- **RF-27 (Estado).** Mientras esté en la primera página, el sistema deberá deshabilitar “anterior”; mientras esté en la última página o no haya páginas, deberá deshabilitar “siguiente”; durante la carga deberá deshabilitar los controles de paginación.
- **RF-28 (Evento).** Cuando el usuario modifique el texto de búsqueda, tras un debounce de 500 ms, el sistema deberá reiniciar a la página 0 y consultar al servidor con el filtro aplicado; al cambiar de página deberá conservar la búsqueda y deberá ignorar respuestas obsoletas de búsquedas anteriores.
- **RF-29 (Evento).** Cuando se cree, edite o elimine una ciudad, el sistema deberá recargar la página actual conservando la búsqueda; si la página queda vacía y no es la primera, deberá retroceder hasta encontrar una página con datos o llegar a la primera.
- **RF-30 (Estado).** Mientras se ejecuta una consulta, el sistema deberá mostrar un estado de carga; si no hay resultados deberá mostrar “No se encontraron ciudades” con total 0 y sin controles habilitados; si la consulta falla deberá mostrar un mensaje de error en español distinto del estado vacío; si recibe `content` vacío con `totalElements > 0`, deberá solicitar la última página.
- **RF-31 (Evento).** Cuando el usuario abra el modal de alta o edición, el sistema deberá mostrar los campos ID, Nombre y País; en edición deberá precargar los valores y deshabilitar el ID; en alta no deberá preseleccionar país; el selector deberá poblarse con `GET /api/paises`.
- **RF-32 (Evento).** Cuando el usuario cancele, el sistema deberá cerrar el modal sin guardar; cuando guarde correctamente, deberá cerrarlo y recargar el listado; cuando el servidor o la red fallen, deberá mantenerlo abierto y mostrar el mensaje en español.
- **RF-33 (Ubicuo).** El sistema deberá validar en el cliente ID, nombre y país con las mismas reglas del servidor, mostrar los errores inline en rojo, impedir el envío cuando haya errores de formato o campos obligatorios y mostrar los errores `400` del servidor asociados al campo correspondiente cuando aplique.
- **RF-34 (Evento).** Cuando el usuario salga del campo ID en alta y el ID cumpla el formato, el sistema deberá consultar `GET /api/ciudades/{id}`; si existe, deberá mostrar “Ya existe una ciudad con este ID.” y bloquear el guardado; si está libre, deberá limpiar el error; en edición no deberá ejecutar este pre-chequeo.
- **RF-35 (Evento).** Cuando el usuario salga del campo Nombre o cambie el País, si ambos son válidos, el sistema deberá consultar el endpoint de unicidad excluyendo la propia ciudad en edición; si el nombre existe en ese país, deberá mostrar el mensaje de duplicado inline y bloquear el guardado.
- **RF-36 (Estado).** Mientras un pre-chequeo esté pendiente, el sistema deberá deshabilitar Guardar; si el pre-chequeo falla por red u otro error, no deberá bloquear el guardado; deberá ignorar respuestas obsoletas y mostrar también inline los mensajes `400` de duplicado del servidor.
- **RF-37 (Evento).** Cuando el usuario confirme la eliminación de una ciudad, el sistema deberá mostrar ID y nombre en la confirmación y llamar a `DELETE /api/ciudades/{id}`; si falla por sedes deberá mostrar el mensaje específico y conservar la fila; si la ciudad ya no existe deberá informarlo y recargar; ante error de red o `500` deberá mostrar un mensaje genérico y conservar la fila.
- **RF-38 (Estado).** Mientras el catálogo de países esté cargando, el sistema deberá mostrar un estado de carga; si falla, deberá mostrar un error con opción de reintento; si no hay países, deberá mostrar un mensaje y no deberá permitir guardar.
- **RF-39 (Ubicuo).** El sistema deberá mostrar toda la interfaz y todos los mensajes en español.

### 5.4 Calidad, pruebas y verificación

- **RF-40 (Ubicuo).** El sistema deberá incluir tests JUnit 5 que cubran: contrato y valores por defecto de paginación, parámetros vacíos/inválidos, orden, búsqueda por ID/nombre/país con acentos y texto vacío, página fuera de rango, consulta por ID existente/inexistente/malformado, alta válida, formato y duplicado de ID, formato/longitud/letra de nombre, país ausente/inválido/inexistente, nombre duplicado en el país, nombre permitido en otro país, edición con cambio de país, exclusión de la propia ciudad, body nulo/malformado/tipos incorrectos/campos desconocidos, borrado exitoso/inexistente/bloqueado por sedes y pre-chequeo de unicidad válido/duplicado/excluido/parámetros inválidos.
- **RF-41 (Ubicuo).** El sistema deberá incluir tests de integración con BD real para la unicidad de nombre por país y el bloqueo de borrado por la FK de `sede`, sin mocks que oculten el camino real.
- **RF-42 (Ubicuo).** El sistema deberá incluir tests Vitest + RTL que cubran: render de página y tabla, indicador de rango, navegación y límites, búsqueda con debounce/reinicio/preservación/respuestas obsoletas, recarga y retroceso tras mutaciones, página vacía con totales > 0, estados de carga/vacío/error, modal de alta/edición con precarga y ID deshabilitado, cancelar/éxito/error, validaciones inline, pre-chequeo de ID y nombre, fallo de red en pre-chequeo, pre-chequeo pendiente, duplicados devueltos por el servidor, catálogo de países con carga/error/reintento/sin países, borrado con confirmación/bloqueo/404/error genérico y textos en español.
- **RF-43 (Ubicuo).** El proyecto deberá mantener `npm run lint`, `npm run test:run`, `npm run build` y `.\mvnw.cmd test` en verde, sin modificar la base de datos ni copiar lógica de `/legacy`.

## 6. Criterios de finalización

1. `GET /api/ciudades` devuelve `content/page/size/totalElements/totalPages`, con 10 registros por defecto, orden país→ciudad→ID y búsqueda parcial por ID, nombre y país.
2. `page`/`size` vacíos usan valores por defecto; inválidos responden 400 en español; página fuera de rango responde 200 con `content` vacío y totales reales; sin coincidencias devuelve totales en 0.
3. `GET/{id}`, `POST`, `PUT/{id}` y `DELETE/{id}` cumplen los códigos y contratos definidos, incluyendo 404 para ciudad inexistente, 204 para borrado exitoso y 500 genérico sin stacktrace.
4. Se validan ID de 3–5 letras A-Z inmutable, nombre de 2–100 con al menos una letra y caracteres permitidos, país obligatorio/válido/existente/editable y nombre único por país ignorando mayúsculas y acentos.
5. El pre-chequeo de ID (`GET/{id}`) y el de nombre (`GET /api/ciudades/unicidad`) funcionan con exclusión de la propia ciudad y validaciones en español.
6. Eliminar una ciudad con sedes responde 400 con el mensaje específico, conserva la ciudad y no elimina sedes ni competencias.
7. La página `/ciudades` está enlazada en el sidebar y ofrece tabla, paginación real, búsqueda con debounce, estados de carga/vacío/error y retroceso ante páginas vacías.
8. El modal permite alta/edición con precarga, ID deshabilitado en edición, selector de países con carga/error/reintento, cancelar, cierre tras éxito y errores inline.
9. Los pre-chequeos de ID y nombre bloquean duplicados conocidos, no bloquean ante fallo de red y muestran también los duplicados devueltos por el servidor.
10. El borrado pide confirmación, maneja sedes/404/error genérico y recarga el listado sin perder la búsqueda.
11. Existen y pasan los tests JUnit, de integración y Vitest/RTL descritos en RF-40, RF-41 y RF-42.
12. `npm run lint`, `npm run test:run`, `npm run build` y `.\mvnw.cmd test` finalizan correctamente; la BD no fue modificada, no se copió lógica de `/legacy` y la Constitución #7 permite `404`/`204`.
