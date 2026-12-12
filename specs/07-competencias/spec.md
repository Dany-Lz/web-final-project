# Spec 07 — Gestión de Competencias

## Contexto y objetivo

La BD ya contiene `competencia` (ID de hasta 5 caracteres, nombre obligatorio de hasta 100, estado entre Programada/En curso/Finalizada, fechas de inicio y fin previsto, sede obligatoria existente) y los triggers impiden inscribir atletas si no está "Programada" y eliminar una competencia con inscripciones. No existe CRUD ni pantalla de competencias, así que hoy habría que tocar la BD para crearlas o corregirlas, lo que contradice la constitución. Además, la BD tiene datos heredados incoherentes: `C003` está "Programada" con fechas ya pasadas y `C004`/`C005` siguen "En curso" con fechas de 2024.

**Objetivo:** implementar el CRUD de competencias (listar paginado con búsqueda y filtro en servidor, consultar, crear, editar, avanzar estado y eliminar) en backend y frontend, con estado manual que solo avanza, edición de sede/fechas solo en "Programada", ID automático, mensajes en español y página `/competencias`.

**Decisiones acordadas:**
- El estado solo avanza: `Programada → En curso → Finalizada`; toda competencia nueva se crea "Programada"; nunca se retrocede.
- El estado no se recalcula por fechas; el valor almacenado es la única verdad.
- Fechas de inicio y fin previsto obligatorias; solo se exige fin ≥ inicio; no hay regla de "futuro".
- Sede obligatoria y existente; la ciudad se deriva de la sede.
- Edición: el nombre se edita siempre; sede y fechas solo mientras esté "Programada".
- ID automático con formato `Cnnn`, asignado por el sistema y no editable.
- Listado paginado en servidor con búsqueda por nombre, sede o ciudad y filtro por estado.
- Corregir datos heredados se hace desde el SGBD: fuera de alcance de la aplicación.
- Los datos heredados inconsistentes se muestran tal cual; no se corrigen ni se avisa automáticamente.
- Se permiten nombres de competencia repetidos: la BD no impone unicidad y no habrá pre-chequeo de duplicados.

## Usuarios / actores

Personal del Departamento de Deportes que programa y administra competencias.

## Historias de usuario

- H1: Como gestor quiero listar, buscar y filtrar competencias para encontrar una rápidamente.
- H2: Como gestor quiero crear una competencia con nombre, fechas y sede para dejarla programada.
- H3: Como gestor quiero editar una competencia para corregir datos antes de que comience.
- H4: Como gestor quiero avanzar el estado para marcar su inicio y su finalización.
- H5: Como gestor quiero eliminar una competencia sin inscripciones para depurar el catálogo.
- H6: Como gestor quiero saber cuántas inscripciones tiene antes de intentar borrarla.

## Requisitos funcionales (EARS)

### Backend — listado, paginación, búsqueda y filtro

- **RF-01 (Evento).** CUANDO se invoque `GET /api/competencias`, EL SISTEMA devolverá una página con `content`, `page`, `size`, `totalElements` y `totalPages`.
- **RF-02 (Ubicuo).** EL SISTEMA interpretará `page` como índice base 0, usará 0 si falta o llega vacío y usará `size` 10 si falta o llega vacío.
- **RF-03 (Opcional).** DONDE se envíe `size`, EL SISTEMA aceptará solo enteros entre 1 y 100; DONDE se envíe `page`, aceptará solo enteros mayores o iguales que 0.
- **RF-04 (No deseado).** SI `page` es negativo o no numérico, o `size` no es numérico o está fuera de 1–100, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-05 (Ubicuo).** EL SISTEMA ordenará por fecha de inicio descendente, luego nombre ascendente y luego ID ascendente, de forma determinista entre páginas.
- **RF-06 (Evento).** CUANDO se envíe `busqueda` con texto no vacío tras trim, EL SISTEMA filtrará por coincidencia parcial en nombre de la competencia, nombre de la sede o nombre de la ciudad, sin distinguir mayúsculas ni acentos (incluidas `ñ`→`n` y `ü`→`u`).
- **RF-07 (Ubicuo).** EL SISTEMA no filtrará por `busqueda` cuando esté vacío o contenga solo espacios.
- **RF-08 (Opcional).** DONDE se envíe `estado`, EL SISTEMA solo aceptará exactamente `Programada`, `En curso` o `Finalizada` y filtrará por ese valor.
- **RF-09 (No deseado).** SI `estado` no es uno de los tres valores permitidos, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-10 (Ubicuo).** EL SISTEMA calculará `totalElements` y `totalPages` sobre el conjunto filtrado completo, no sobre la página devuelta.
- **RF-11 (No deseado).** SI `page` es mayor o igual que `totalPages`, ENTONCES EL SISTEMA responderá `200` con `content` vacío y los metadatos reales del conjunto filtrado; sin coincidencias, ambos totales serán 0.
- **RF-12 (Ubicuo).** EL SISTEMA no expondrá estructuras internas de persistencia, stacktraces ni SQL en ninguna respuesta.

### Backend — consulta, alta, edición y transición de estado

- **RF-13 (Evento).** CUANDO se consulte `GET /api/competencias/{id}` y la competencia exista, EL SISTEMA responderá `200` con `id`, `nombre`, `estado`, `fechaInicio`, `fechaFin`, `idSede`, `nombreSede`, `idCiudad`, `nombreCiudad` e `inscripcionesAsociadas`; si no existe, responderá `404` con `{mensaje}`.
- **RF-14 (Evento).** CUANDO se envíe `POST /api/competencias` con datos válidos, EL SISTEMA creará la competencia en estado "Programada" y responderá `200` con el recurso creado.
- **RF-15 (Ubicuo).** EL SISTEMA asignará el ID con formato `Cnnn`, tomando el mayor sufijo numérico existente y sumando 1; el gestor no lo informa ni puede cambiarlo.
- **RF-16 (No deseado).** SI no existe un código disponible que respete el formato y la longitud permitida, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` y no creará la competencia.
- **RF-17 (Evento).** CUANDO se envíe `PUT /api/competencias/{id}` con datos válidos y la competencia esté "Programada", EL SISTEMA actualizará nombre, sede, fecha de inicio y fecha de fin previsto, y responderá `200` con el recurso actualizado.
- **RF-18 (No deseado).** SI la competencia no está "Programada" y la solicitud intenta cambiar la sede o alguna de las fechas respecto de los valores actuales, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` y no modificará nada.
- **RF-19 (Evento).** CUANDO se envíe `PUT /api/competencias/{id}` con datos válidos sobre una competencia que no está "Programada" y sede/fechas coinciden con las actuales, EL SISTEMA actualizará solo el nombre y responderá `200`.
- **RF-20 (Ubicuo).** EL SISTEMA ignorará cualquier `id` del cuerpo en `PUT`, incluso si es inválido, y usará el ID de la ruta.
- **RF-21 (Evento).** CUANDO se envíe `PUT /api/competencias/{id}/estado` con `Programada → En curso` o `En curso → Finalizada`, EL SISTEMA actualizará el estado y responderá `200` con el recurso actualizado.
- **RF-22 (No deseado).** SI se solicita el mismo estado, un estado inválido, un salto `Programada → Finalizada` o cualquier retroceso, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` y conservará el estado actual.
- **RF-23 (Ubicuo).** EL SISTEMA mantendrá el estado almacenado sin recalcularlo a partir de las fechas, incluso si no concuerdan con la fecha actual.

### Backend — borrado, validación y errores

- **RF-24 (Evento).** CUANDO se elimine una competencia existente sin inscripciones, EL SISTEMA la eliminará y responderá `204`.
- **RF-25 (No deseado).** SI la competencia tiene inscripciones, ENTONCES EL SISTEMA responderá `400` con el mensaje de dependencia, conservará la competencia y no eliminará sus inscripciones.
- **RF-26 (No deseado).** SI el ID de `DELETE` no existe, ENTONCES EL SISTEMA responderá `404` con `{mensaje}`.
- **RF-27 (Ubicuo).** EL SISTEMA exigirá un nombre obligatorio de 1–100 caracteres tras trim; no impondrá otras restricciones de caracteres.
- **RF-28 (Ubicuo).** EL SISTEMA exigirá fecha de inicio y fecha de fin previsto obligatorias, y aceptará cualquier par en el que la fecha de fin previsto no sea anterior a la de inicio, incluidas fechas del pasado.
- **RF-29 (Ubicuo).** EL SISTEMA exigirá una sede obligatoria y existente, y obtendrá la ciudad y el país de esa sede.
- **RF-30 (Ubicuo).** EL SISTEMA validará en orden determinista y reportará solo el primer error:
  - Alta: body → nombre → fechas → sede.
  - Edición: existencia (404) → body → nombre → sede/fechas (solo si está "Programada" o si se intentan cambiar).
  - Transición: existencia (404) → body → estado permitido → transición válida.
  - Borrado: existencia (404) → ausencia de inscripciones.
- **RF-31 (Ubicuo).** EL SISTEMA responderá errores con JSON `{mensaje}` en español: `400` para validación, body malformado, parámetros inválidos, transiciones inválidas y dependencias; `404` para competencia inexistente; `500` genérico para errores inesperados.
- **RF-32 (No deseado).** SI el body es `null`, está malformado, tiene tipos incorrectos o le faltan campos obligatorios, ENTONCES EL SISTEMA responderá `400` con `{mensaje}`; los campos desconocidos se ignorarán.
- **RF-33 (Ubicuo).** EL SISTEMA aplicará de forma atómica el alta, la edición, la transición y el borrado: o se completa todo, o no cambia nada.
- **RF-34 (Ubicuo).** EL SISTEMA mostrará las competencias heredadas tal cual, sin corregir ni recalcular estado o fechas.

#### Mensajes de error exigidos

- `El nombre de la competencia debe tener entre 1 y 100 caracteres.`
- `La fecha de inicio es obligatoria.`
- `La fecha de fin previsto es obligatoria.`
- `La fecha de fin previsto no puede ser anterior a la fecha de inicio.`
- `La sede es obligatoria.`
- `La sede indicada no existe.`
- `No existe una competencia con el ID {id}.`
- `No se pudo generar un código disponible para la competencia.`
- `Solo se pueden modificar la sede y las fechas mientras la competencia está "Programada".`
- `El estado indicado no es válido.`
- `La transición de estado solicitada no está permitida.`
- `No se puede eliminar la competencia porque tiene inscripciones registradas.`
- `Los parámetros de paginación no son válidos.`
- `La solicitud no es válida.`
- `Ocurrió un error inesperado en el servidor.`
- `No se pudo conectar con el servidor.` (fallo de red)
- `No se pudo completar la operación. Intente nuevamente.` (error genérico de mutación)

### Frontend — página, listado, filtros y acciones

- **RF-35 (Evento).** CUANDO el usuario abra `/competencias` desde el enlace "Competencias" del sidebar, EL SISTEMA solicitará la página 0 con 10 registros.
- **RF-36 (Ubicuo).** EL SISTEMA mostrará una tabla con Código, Nombre, Estado, Inicio, Fin previsto, Sede, Ciudad y Acciones, el indicador "Mostrando X–Y de Z" y paginación derivada de `totalPages`; con total 0 mostrará "Mostrando 0–0 de 0".
- **RF-37 (Ubicuo).** EL SISTEMA mostrará las fechas en formato `dd/mm/aaaa`.
- **RF-38 (Evento).** CUANDO el usuario modifique la búsqueda, tras 500 ms EL SISTEMA reiniciará a página 0 y consultará con el filtro.
- **RF-39 (Evento).** CUANDO el usuario cambie el filtro de estado, EL SISTEMA reiniciará a página 0 y consultará con el filtro; el selector ofrecerá "Todas" y los tres estados.
- **RF-40 (Evento).** CUANDO se cambie de página, EL SISTEMA conservará búsqueda y filtro e ignorará respuestas obsoletas.
- **RF-41 (Estado).** MIENTRAS esté en la primera página, EL SISTEMA deshabilitará "anterior"; en la última o sin páginas, deshabilitará "siguiente"; durante la carga deshabilitará ambos.
- **RF-42 (Estado).** MIENTRAS se ejecute una consulta, EL SISTEMA mostrará "Cargando competencias..."; sin resultados mostrará "No se encontraron competencias" con total 0; si falla mostrará un error en español distinto del vacío.
- **RF-43 (Evento).** CUANDO se cree, edite, avance el estado o elimine una competencia, EL SISTEMA recargará la página actual conservando búsqueda y filtro; si queda vacía y no es la primera, retrocederá hasta una con datos o hasta la primera.
- **RF-44 (Estado).** MIENTRAS una consulta normal reciba `content` vacío con `totalElements > 0`, EL SISTEMA solicitará la última página; tras una mutación se aplicará RF-43.
- **RF-45 (Evento).** CUANDO el usuario abra el modal de alta, EL SISTEMA mostrará Nombre, Fecha de inicio, Fecha de fin previsto y Sede, e informará que la competencia se creará como "Programada".
- **RF-46 (Ubicuo).** EL SISTEMA ofrecerá en el modal un desplegable con todas las sedes existentes, mostrando "Sede (Ciudad)", con estados de carga, error con reintento y sin sedes; en alta no preseleccionará sede y en edición preseleccionará la actual.
- **RF-47 (Evento).** CUANDO el usuario abra la edición, EL SISTEMA precargará los datos; el nombre siempre será editable; si el estado no es "Programada", sede y fechas estarán deshabilitadas e informará el motivo.
- **RF-48 (Ubicuo).** EL SISTEMA validará en cliente nombre, fechas y sede con las mismas reglas del servidor, mostrará errores inline, impedirá guardar con errores y asociará al campo los `400` del servidor cuando aplique.
- **RF-49 (Evento).** CUANDO la competencia esté "Programada", EL SISTEMA ofrecerá la acción "Iniciar" hacia "En curso"; cuando esté "En curso", ofrecerá "Finalizar" hacia "Finalizada".
- **RF-50 (Evento).** CUANDO el usuario elija una acción de estado, EL SISTEMA pedirá confirmación; si confirma llamará a la transición, mostrará éxito y recargará; si cancela no cambiará nada.
- **RF-51 (No deseado).** SI la transición falla por servidor o red, ENTONCES EL SISTEMA conservará el estado mostrado y mostrará el mensaje correspondiente.
- **RF-52 (Evento).** CUANDO el usuario abra la confirmación de borrado, EL SISTEMA mostrará código, nombre, sede, ciudad y el número de inscripciones asociadas.
- **RF-53 (No deseado).** SI la competencia tiene inscripciones, ENTONCES EL SISTEMA informará que no se puede eliminar y no enviará la solicitud de borrado.
- **RF-54 (Evento).** CUANDO el usuario confirme el borrado de una competencia sin inscripciones, EL SISTEMA llamará a `DELETE /api/competencias/{id}`; si ya no existe lo informará y recargará; ante red o `500` mostrará un mensaje genérico y conservará la fila.
- **RF-55 (Evento).** CUANDO el usuario cancele un modal, EL SISTEMA lo cerrará sin guardar; al guardar correctamente lo cerrará y recargará; ante fallo lo mantendrá abierto y mostrará el mensaje.
- **RF-56 (Ubicuo).** EL SISTEMA mostrará toda la interfaz y todos los mensajes en español.

### Calidad, pruebas y verificación

- **RF-57 (Ubicuo).** EL SISTEMA incluirá tests JUnit de paginación, orden, búsqueda, filtro por estado, consulta, alta, edición, transición de estado, borrado y validaciones.
- **RF-58 (Ubicuo).** EL SISTEMA incluirá tests de integración con BD real para la generación de ID, el bloqueo de borrado con inscripciones y la ausencia de cambios persistentes, ejecutados con rollback.
- **RF-59 (Ubicuo).** EL SISTEMA incluirá tests Vitest + RTL de página, filtros, paginación, modal, acciones de estado, confirmación de borrado y errores.
- **RF-60 (Ubicuo).** EL PROYECTO mantendrá `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` en verde, sin modificar la BD ni copiar lógica de `/legacy`.

### Frontend — integridad del ID de edición

- **RF-61 (Evento).** CUANDO el usuario guarde una edición, EL SISTEMA enviará el `PUT` con el ID de la competencia seleccionada y, si ese ID falta, rechazará el guardado sin llamar al backend.

## Requisitos no funcionales

- Toda la interfaz y los mensajes en español.
- Sin exponer stacktraces, SQL ni detalles internos.
- Paginación determinista y metadatos consistentes para cualquier tamaño o página.
- Transiciones, ediciones y borrados atómicos.
- Sin cambios de esquema, datos, triggers ni scripts de BD.
- Los tests de integración se ejecutarán en transacciones con rollback.
- Cobertura de pruebas y lint/build según la constitución.

## Casos límite

- Nombre vacío, solo con espacios o de más de 100 caracteres: `400`.
- Fecha de inicio o de fin previsto ausente: `400`.
- Fecha de fin previsto anterior a la de inicio: `400`.
- Fechas iguales: válidas.
- Fechas pasadas: válidas, tanto en alta como en edición.
- Sede ausente o inexistente: `400`.
- Competencia inexistente en consulta, edición, transición o borrado: `404`.
- Body `null`, malformado o con tipos incorrectos: `400`.
- `id` enviado en el body de `PUT`: se ignora; manda el de la ruta.
- Guardar una edición sin el ID de la competencia seleccionada: se rechaza en cliente y no se llama al backend.
- Editar sede o fechas con estado "En curso" o "Finalizada": `400`.
- Enviar en edición la misma sede y fechas actuales con estado no "Programada": se actualiza solo el nombre.
- Transición al mismo estado, retroceso o salto `Programada → Finalizada`: `400`.
- Avanzar una "Programada" con fechas pasadas: permitido.
- Finalizar una "En curso" con fechas viejas: permitido.
- Filtro de estado inválido: `400`.
- Búsqueda sin coincidencias: totales en 0.
- Página fuera de rango: `200` con `content` vacío y totales reales.
- Borrar una competencia con 1 o más inscripciones: `400`, sin borrar nada.
- Borrar una competencia sin inscripciones: `204`.
- Agotamiento de códigos `Cnnn`: `400` sin crear.
- Datos heredados con estado y fechas incoherentes: se listan y consultan tal cual.
- Altas simultáneas que generen el mismo código: fuera de alcance.

## Fuera de alcance

- Gestionar inscripciones, atletas, entrenadores, marcas, sedes, ciudades o países.
- Inscribir atletas o asignar entrenadores.
- Cambiar el estado automáticamente por fechas.
- Retroceder el estado de una competencia.
- Editar sede o fechas fuera de "Programada".
- Corregir o migrar datos heredados (se hace desde el SGBD).
- Avisar o marcar automáticamente incoherencias entre estado y fechas.
- Reasignar o borrar inscripciones en cascada.
- Exigir unicidad de nombre.
- Garantías ante altas o transiciones concurrentes.
- Autenticación, autorización o roles.
- Rediseño visual más allá del necesario para el CRUD.
- Mejoras de accesibilidad no solicitadas.
- Cambios de esquema, datos, triggers o scripts de BD.
- Copiar lógica de `/legacy`.

## Criterios de finalización

1. `GET /api/competencias` devuelve metadatos, 10 por defecto, orden fecha descendente→nombre→ID, búsqueda por nombre/sede/ciudad y filtro por estado.
2. Parámetros inválidos responden `400`; página fuera de rango responde `200` vacío con totales reales.
3. Consulta, alta, edición, transición y borrado cumplen códigos y contratos, con `404` para ID inexistente, `204` para borrado exitoso y `500` genérico sin stacktrace.
4. Toda competencia nueva se crea "Programada" con ID automático `Cnnn` y sin intervención del gestor.
5. El estado solo avanza; mismo estado, retroceso o salto responden `400` sin cambios.
6. Sede y fechas se editan solo en "Programada"; en otros estados se rechaza el intento con `400`.
7. Fechas obligatorias con fin ≥ inicio, sin regla de futuro; sede existente; nombre de 1–100 caracteres.
8. Eliminar sin inscripciones responde `204`; con inscripciones responde `400` y no borra nada.
9. `/competencias` está en el sidebar y ofrece tabla, paginación, búsqueda con debounce, filtro por estado, estados de carga/vacío/error y retroceso ante páginas vacías.
10. El modal permite alta/edición con desplegable de sedes, precarga y deshabilitación de sede/fechas cuando corresponde; el guardado de edición usa el ID de la fila seleccionada, nunca `undefined`; las acciones "Iniciar"/"Finalizar" piden confirmación.
11. El borrado muestra código, nombre, sede, ciudad e inscripciones, y bloquea la solicitud si hay inscripciones.
12. Existen y pasan los tests JUnit, de integración y Vitest/RTL descritos.
13. `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` finalizan en verde; la BD no fue modificada y no se copió lógica de `/legacy`.

## Dudas abiertas

- Ninguna pendiente: se acordó permitir nombres repetidos y no incluir pre-chequeo de duplicados.
