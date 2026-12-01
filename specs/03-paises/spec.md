# Especificación 03 — CRUD de Países

## 1. Contexto y problema (POR QUÉ)

- El backend solo expone `GET /api/paises`; no existe alta, edición ni borrado de países.
- No existe una pantalla de gestión: los países solo se consumen como catálogo en el modal de atletas.
- No hay validación de servidor para el ID ni el nombre, ni mensajes específicos para duplicados o dependencias.
- La BD define `id_pais` como clave primaria, `nombre_pais` obligatorio con restricción de no vacío y un trigger que impide eliminar un país con atletas o ciudades asociadas. La aplicación debe reflejar esas reglas con mensajes en español.
- Hoy, agregar o corregir un país exigiría tocar la base de datos manualmente, lo que contradice la constitución (BD intocable).
- El CRUD de atletas ya estableció un patrón de validación en servidor, errores `{mensaje}`, tests y estados de UI; Países debe reutilizar ese patrón.

## 2. Objetivo (QUÉ)

Implementar el CRUD completo de países (listar, consultar, crear, editar y eliminar) en backend y frontend, con validaciones equivalentes en servidor y UI, ID de 3 letras mayúsculas inmutable, nombre único de 2–100 caracteres, mensajes en español y manejo específico de dependencias al borrar. Incluir la página `/paises` con búsqueda local, modal de alta/edición, confirmación de borrado y enlace en el menú, junto con tests JUnit y Vitest/RTL.

## 3. Decisiones y supuestos

- `id_pais` es un código de **exactamente 3 letras A-Z**, obligatorio en alta, normalizado con trim y mayúsculas, e **inmutable en edición**.
- `nombre_pais` es obligatorio, se normaliza con trim, mide **2–100 caracteres** y admite letras (incluidas acentuadas, `ñ`, `ü`), espacios, guiones, apóstrofos y puntos.
- El nombre es **único ignorando mayúsculas y acentos**; al editar, la comprobación excluye al propio país.
- `GET /api/paises` devuelve un **array completo ordenado por nombre ascendente**, para no romper el select del modal de atletas. No se pagina ni se busca en servidor: el catálogo es pequeño y la búsqueda se hace en el cliente.
- Contrato de error único `{ "mensaje": "..." }` en español; `400` para validación, duplicados, body malformado y dependencias; `404` para consulta, edición o borrado de un ID inexistente; `204` para borrado exitoso.
- Crear y editar responden `200` con el país resultante, siguiendo el patrón de atletas.
- En edición se ignora cualquier `id` del cuerpo y manda el ID de la ruta.
- El orden de validación es determinista: **ID (solo alta), nombre**. Se reporta el primer campo inválido.
- **El borrado se ciñe estrictamente a las reglas de la BD:** no hace cascada ni reasigna dependencias. Si el país tiene atletas, se responde con el mensaje de atletas; si tiene ciudades, con el de ciudades; si tiene ambas, prevalece el de atletas (orden del trigger). En esos casos el registro nunca se elimina.
- La UI muestra el mensaje específico devuelto por el servidor e indica que la dependencia impide el borrado.
- La búsqueda local de la página es insensible a mayúsculas y acentos, sobre ID y nombre.
- No se modifica el esquema, los datos, los triggers ni los scripts de la BD.
- Se reutiliza el patrón visual de atletas (tabla, modal, confirmación y estados), sin rediseño.

## 4. Alcance

### 4.1 Incluido

- Listado completo de países ordenado por nombre.
- Consulta de un país por ID.
- Alta de país con validación de ID y nombre, y rechazo de duplicados.
- Edición del nombre con ID inmutable.
- Eliminación con validación de existencia y de dependencias, respetando los mensajes del trigger de la BD.
- Mensajes de error en español y contrato uniforme `{mensaje}`.
- Página `/paises` con enlace en el sidebar, tabla, búsqueda local, estados de carga/vacío/error, modal de alta/edición y confirmación de borrado.
- Tests JUnit del backend y Vitest + RTL del frontend.
- Verificación de lint, tests y builds.

### 4.2 Fuera de alcance

- Paginación o búsqueda en servidor para países.
- Cambios de esquema, datos, triggers o scripts de base de datos.
- Edición del ID de un país existente.
- Borrado en cascada o reasignación automática de atletas/ciudades.
- Gestión de ciudades u otras entidades.
- Corrección automática de datos existentes.
- Autenticación, autorización o roles.
- Rediseño visual más allá del necesario para el CRUD.
- Copiar lógica de `/legacy`.

## 5. Requisitos funcionales (EARS)

### 5.1 Backend — CRUD y validación autoritativa

- **RF-01 (Evento).** Cuando el cliente invoque `GET /api/paises`, el sistema deberá devolver todos los países como un array con `id` y `nombre`, ordenados por nombre ascendente.
- **RF-02 (Evento).** Cuando el cliente invoque `GET /api/paises/{id}`, el sistema deberá devolver `200` con el país si existe.
- **RF-03 (No deseado).** Si se consulta `GET /api/paises/{id}` con un ID inexistente, entonces el sistema deberá responder `404` con un `mensaje` en español.
- **RF-04 (Evento).** Cuando se reciba `POST /api/paises`, el sistema deberá validar los datos y persistir el país, devolviendo `200` con el país creado.
- **RF-05 (Ubicuo).** En el alta, el sistema deberá exigir que el ID no sea nulo ni vacío y que, tras trim y mayúsculas, sea exactamente 3 letras A-Z.
- **RF-06 (No deseado).** Si se intenta crear un país con un ID ya existente, entonces el sistema deberá responder `400` con un mensaje en español y no modificar el registro existente.
- **RF-07 (Ubicuo).** El sistema deberá exigir que el nombre no sea nulo ni vacío y que, tras trim, tenga entre 2 y 100 caracteres y solo letras (incluidas acentuadas, `ñ`, `ü`), espacios, guiones, apóstrofos o puntos.
- **RF-08 (No deseado).** Si se intenta crear o editar con un nombre ya existente (ignorando mayúsculas y acentos), entonces el sistema deberá responder `400` con un mensaje en español; en edición se excluye al propio país.
- **RF-09 (Evento).** Cuando se reciba `PUT /api/paises/{id}`, el sistema deberá validar el nombre y actualizar el país usando el ID de la ruta, devolviendo `200` con el país actualizado.
- **RF-10 (No deseado).** Si en una edición el ID de la ruta no existe, entonces el sistema deberá responder `404` sin crear un registro nuevo.
- **RF-11 (Ubicuo).** En la edición, el sistema deberá ignorar cualquier `id` enviado en el cuerpo, no validar el formato ni la unicidad del ID, y mantener el ID de la ruta como inmutable.
- **RF-12 (Evento).** Cuando se reciba `DELETE /api/paises/{id}` y el país exista sin atletas ni ciudades asociadas, el sistema deberá eliminarlo y responder `204`.
- **RF-13 (No deseado).** Si se intenta eliminar un país inexistente, entonces el sistema deberá responder `404` con un `mensaje` en español.
- **RF-14 (No deseado).** Si se intenta eliminar un país con atletas asociados, entonces el sistema deberá responder `400` con el mensaje `"No se puede eliminar el país porque tiene atletas asociados."` y no eliminar el registro.
- **RF-15 (No deseado).** Si se intenta eliminar un país con ciudades asociadas, entonces el sistema deberá responder `400` con el mensaje `"No se puede eliminar el país porque tiene ciudades asociadas."` y no eliminar el registro.
- **RF-16 (No deseado).** Si cualquier validación de campos falla, entonces el sistema deberá responder `400` con un JSON `{ "mensaje": ... }` en español, sin exponer SQL ni stacktraces.
- **RF-17 (No deseado).** Si el cuerpo de la solicitud es JSON malformado o contiene tipos inválidos, entonces el sistema deberá responder `400` con un JSON `{ "mensaje": ... }` en español.
- **RF-18 (Ubicuo).** El sistema deberá reportar un único mensaje, respetando el orden determinista ID (solo alta) y nombre.
- **RF-19 (Ubicuo).** El sistema deberá aplicar trim a nombre e ID antes de validar y persistir, y mayúsculas al ID.
- **RF-20 (Ubicuo).** El sistema no deberá exponer estructuras internas de persistencia, SQL ni stacktraces en ninguna respuesta.

### 5.2 Frontend — página, formulario y retroalimentación

- **RF-21 (Evento).** Cuando el usuario seleccione "Países" en el menú, el sistema deberá mostrar la página `/paises`.
- **RF-22 (Evento).** Cuando se abra la página, el sistema deberá cargar todos los países y mostrar una tabla con ID, nombre y acciones de editar/eliminar.
- **RF-23 (Estado).** Mientras se cargan los países, el sistema deberá mostrar un estado de carga.
- **RF-24 (No deseado).** Si la carga falla, entonces el sistema deberá mostrar un mensaje de error en español distinto del estado vacío.
- **RF-25 (Estado).** Mientras no existan países, el sistema deberá mostrar un estado vacío en español.
- **RF-26 (Evento).** Cuando el usuario escriba en el buscador, el sistema deberá filtrar localmente por ID o nombre, sin distinguir mayúsculas ni acentos.
- **RF-27 (Evento).** Cuando el usuario pulse "Nuevo País", el sistema deberá abrir un modal de alta.
- **RF-28 (Ubicuo).** En el alta, el sistema deberá validar el ID (3 letras) y el nombre (2–100 y caracteres permitidos), aplicar trim y mayúsculas al ID, mostrar errores inline y mantener deshabilitado "Guardar" mientras haya errores.
- **RF-29 (Evento).** Cuando el usuario pulse "Editar", el sistema deberá abrir el modal con los datos del país y el ID en solo lectura.
- **RF-30 (Ubicuo).** En edición, el sistema deberá validar únicamente el nombre y no ejecutar sobre el ID la validación de formato ni de duplicados.
- **RF-31 (No deseado).** Si el backend rechaza el alta o la edición, entonces el sistema deberá mostrar el `mensaje` del servidor, mantener el modal abierto y no mostrar el mensaje de éxito.
- **RF-32 (Evento).** Cuando el usuario solicite eliminar un país, el sistema deberá pedir confirmación y, si se confirma, ejecutar el borrado y recargar el listado.
- **RF-33 (No deseado).** Si el borrado es rechazado por dependencias (atletas o ciudades) o porque el país ya no existe, entonces el sistema deberá mostrar el `mensaje` específico del servidor en español.
- **RF-34 (Ubicuo).** El sistema deberá presentar toda la UI y los mensajes en español.

### 5.3 Calidad y verificación

- **RF-35 (Ubicuo).** El sistema deberá incluir tests JUnit 5 que cubran: listado ordenado, consulta existente/inexistente, alta válida, ID inválido, ID duplicado sin sobrescritura, nombre inválido, nombre duplicado, trim/mayúsculas, edición válida, edición inexistente, ID inmutable e ignorado del body, borrado exitoso, borrado con atletas, borrado con ciudades, borrado inexistente y body malformado.
- **RF-36 (Ubicuo).** El sistema deberá incluir tests Vitest + RTL que cubran: enlace y página, carga de la tabla, búsqueda local, estados de carga/vacío/error, validación inline del modal, botón deshabilitado, trim, ID de solo lectura en edición, error del servidor y confirmación/errores de borrado.
- **RF-37 (Ubicuo).** El sistema deberá pasar `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y los builds de backend y frontend.

## 6. Criterios de finalización

1. `GET /api/paises` devuelve un array ordenado por nombre y el modal de atletas sigue funcionando sin cambios en su contrato.
2. Crear un país válido lo persiste con ID normalizado a mayúsculas y nombre con trim; un ID o nombre duplicado responde `400` sin sobrescribir.
3. Editar actualiza el nombre usando el ID de la ruta, ignora el ID del body y responde `404` si el país no existe.
4. Eliminar un país sin dependencias responde `204`; con atletas responde `400` con el mensaje de atletas; con ciudades responde `400` con el mensaje de ciudades; con ambas prevalece el de atletas; un ID inexistente responde `404`. En todos los rechazos el registro permanece.
5. ID inválido, nombre inválido, body malformado o tipos inválidos responden `400` con `{mensaje}` en español, reportando el primer campo inválido.
6. La página `/paises` está disponible desde el menú y muestra tabla, búsqueda local y estados de carga, vacío y error diferenciados.
7. El modal permite alta y edición con validación inline, ID inmutable en edición, trim, botón "Guardar" deshabilitado con errores y visualización del error del servidor sin cerrar el modal.
8. El borrado pide confirmación y muestra el mensaje específico del servidor ante dependencias (atletas/ciudades) o país inexistente.
9. Existen y pasan los tests JUnit y Vitest/RTL descritos en RF-35 y RF-36; `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y los builds finalizan en verde.
10. No se modificó la base de datos ni se copió lógica de `/legacy`; toda la UI y los mensajes están en español.

## 7. Riesgos y notas

- **Unicidad del nombre:** la BD no la impone; se valida en la aplicación. Dos altas simultáneas con el mismo nombre podrían colisionar, pero el ID sigue siendo la garantía de unicidad fuerte.
- **Dependencias de borrado:** el rechazo depende del trigger de la BD, que comprueba primero atletas y luego ciudades; la aplicación debe traducir cada caso a su mensaje específico en español.
- **Ciudades sin CRUD:** un país con ciudades asociadas no podrá borrarse y el usuario no podrá resolver esa dependencia desde la aplicación; la UI debe explicarlo claramente.
- **Datos existentes:** los países actuales (`CUB`, `MEX`, `ESP`) ya cumplen las reglas; no se corrigen ni renombran automáticamente.
- **Búsqueda local:** debe reutilizar la normalización de acentos existente para mantener coherencia con el resto de la UI.
- **Contrato del select de atletas:** cualquier cambio en `GET /api/paises` debe conservar el array completo para no romper el modal de atletas.

## 8. Detalles adicionales (v1.1)

- **RF-38 (No deseado).** Si en el alta el usuario introduce un ID con formato válido que ya existe, al salir del campo el sistema deberá consultar `GET /api/paises/{id}` y mostrar inline `"Ya existe un país con este ID."`, deshabilitar "Guardar" y no enviar el formulario. Si el ID no existe o la consulta falla, no deberá bloquear el guardado: el backend sigue siendo la autoridad. En edición no se ejecuta esta comprobación.
- **RF-39 (Ubicuo).** La búsqueda local de la página `/paises` deberá aplicar un debounce de 500 ms, con el mismo patrón de atletas: el texto del input se actualiza al instante y el filtrado se aplica 500 ms después de la última pulsación, cancelando el temporizador al cambiar o desmontar el componente.
- **Criterios adicionales:** RF-38 se cubre con `paisApi.test.js` y `ModalPais.test.jsx`; RF-39 con `ListadoPaises.test.jsx`. No implican cambios de backend ni de base de datos.
