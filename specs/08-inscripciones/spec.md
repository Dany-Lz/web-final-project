# Spec 08 — Gestión de Inscripciones

## Contexto y objetivo

La BD ya contiene `inscripcion` con clave compuesta `(id_atleta, id_comp)` y triggers que imponen reglas: solo se inscribe en competencias "Programada"; la fecha de inicio de la inscripción debe estar entre el inicio y el fin previsto de la competencia; la fecha de fin real solo se registra con competencia "En curso" o "Finalizada" y no puede superar el fin previsto; "Ganador" y "Finalista" exigen fecha de fin real; `esta_completa` se deriva de que exista fecha de fin real; las marcas se eliminan en cascada con la inscripción. Hoy no existe CRUD ni pantalla de inscripciones, por lo que solo se puede operar tocando la BD, lo que contradice la constitución.

**Objetivo:** implementar el CRUD completo de inscripciones (listar/filtrar paginado en servidor, consultar, crear, editar y eliminar), con validación en servidor y en cliente, mensajes en español y una página `/inscripciones`, incluyendo una consulta de solo lectura de atletas para poder seleccionarlos.

**Decisiones acordadas:**
- Alcance CRUD completo: listar/filtrar, consultar, crear, editar y eliminar.
- El atleta se selecciona mediante autocompletado asíncrono de atletas existentes (solo lectura; no se crean atletas aquí).
- Al crear, solo se ofrecen competencias en estado "Programada", también mediante autocompletado asíncrono.
- Tras crear, atleta y competencia quedan fijos; no se reasignan.
- Se editan fecha de inicio, fecha de fin real, resultado, medallas y entrenador.
- Se permite editar incluso si la competencia está "Finalizada", respetando las reglas de la BD.
- La fecha de inicio se precarga con la fecha de inicio de la competencia y es editable dentro del rango permitido.
- Resultado por defecto "Participante"; medallas por defecto 0; fecha de fin real opcional.
- En el alta, Resultado y Medallas se muestran como información de solo lectura.
- En edición con competencia "Programada", Resultado y Medallas se muestran como información de solo lectura.
- Mientras la competencia está "Programada" no se admite fecha de fin real ni resultado "Ganador"/"Finalista".
- "Ganador"/"Finalista" exigen fecha de fin real; medallas deben ser entero ≥ 0.
- `estaCompleta` es un indicador de solo lectura derivado de la existencia de fecha de fin real.
- Entrenador opcional, elegido de los entrenadores existentes, con opción "Sin entrenador".
- Búsqueda por nombre/apellidos/CI de atleta y filtros por competencia, estado de competencia y finalización de la inscripción.
- Borrado siempre con confirmación; si hay marcas asociadas se advierte y se eliminan en cascada.
- Mismo atleta en la misma competencia: rechazo (clave compuesta).
- Los datos heredados incoherentes se muestran tal cual; no se corrigen ni se avisa automáticamente.

## Usuarios / actores

Personal del Departamento de Deportes que inscribe atletas en competencias y registra sus resultados.

## Historias de usuario

- H1: Como gestor quiero listar, buscar y filtrar inscripciones para encontrar rápidamente una.
- H2: Como gestor quiero inscribir un atleta en una competencia programada eligiéndolo de los existentes.
- H3: Como gestor quiero editar los datos de participación para corregir fechas, resultado, medallas o entrenador.
- H4: Como gestor quiero ver si una inscripción está completa para saber si terminó.
- H5: Como gestor quiero eliminar una inscripción para depurar datos, sabiendo qué marcas se eliminarán.
- H6: Como gestor quiero asignar o quitar un entrenador a la inscripción.

## Requisitos funcionales (EARS)

### Backend — listado, paginación, búsqueda y filtros

- **RF-01 (Evento).** CUANDO se solicite el listado de inscripciones, EL SISTEMA devolverá una página con `content`, `page`, `size`, `totalElements` y `totalPages`.
- **RF-02 (Ubicuo).** EL SISTEMA interpretará `page` como índice base 0, usará 0 si falta o llega vacío y usará `size` 10 si falta o llega vacío.
- **RF-03 (Opcional).** DONDE se envíe `size`, EL SISTEMA aceptará solo enteros entre 1 y 100; DONDE se envíe `page`, aceptará solo enteros mayores o iguales que 0.
- **RF-04 (No deseado).** SI `page` es negativo o no numérico, o `size` no es numérico o está fuera de 1–100, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-05 (Ubicuo).** EL SISTEMA ordenará por fecha de inicio de inscripción descendente con nulos al final y, ante empate, por nombre de atleta ascendente, nombre de competencia ascendente, ID de atleta ascendente e ID de competencia ascendente, de forma determinista entre páginas.
- **RF-06 (Evento).** CUANDO se envíe `busqueda` con texto no vacío tras trim, EL SISTEMA filtrará por coincidencia parcial en nombre o apellidos del atleta, o en su número de identificación, sin distinguir mayúsculas ni acentos (incluidas `ñ`→`n` y `ü`→`u`).
- **RF-07 (Ubicuo).** EL SISTEMA no filtrará por `busqueda` cuando esté vacío o contenga solo espacios.
- **RF-08 (Opcional).** DONDE se envíe `idComp`, EL SISTEMA filtrará por esa competencia exacta.
- **RF-09 (Opcional).** DONDE se envíe `estadoComp`, EL SISTEMA solo aceptará exactamente `Programada`, `En curso` o `Finalizada` y filtrará por ese valor.
- **RF-10 (Opcional).** DONDE se envíe `resultado`, EL SISTEMA solo aceptará exactamente `Participante`, `Finalista` o `Ganador` y filtrará por ese valor.
- **RF-11 (Opcional).** DONDE se envíe `completada`, EL SISTEMA aceptará solo `true` o `false` y filtrará por la existencia o ausencia de fecha de fin real.
- **RF-12 (No deseado).** SI algún filtro tiene un valor no permitido, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-13 (Ubicuo).** EL SISTEMA calculará `totalElements` y `totalPages` sobre el conjunto filtrado completo, no sobre la página devuelta.
- **RF-14 (No deseado).** SI `page` es mayor o igual que `totalPages`, ENTONCES EL SISTEMA responderá `200` con `content` vacío y los metadatos reales del conjunto filtrado; sin coincidencias, ambos totales serán 0.
- **RF-15 (Ubicuo).** EL SISTEMA no expondrá estructuras internas de persistencia, stacktraces ni SQL en ninguna respuesta.

### Backend — consulta, alta, edición y borrado

- **RF-16 (Evento).** CUANDO se consulte una inscripción existente por atleta y competencia, EL SISTEMA responderá `200` con `idAtleta`, `nombreAtleta`, `idComp`, `nombreComp`, `estadoComp`, `fechaInicioInsc`, `fechaFinReal`, `resultado`, `estaCompleta`, `cantMedallas`, `ciEntrenador`, `nombreEntrenador` y `marcasAsociadas`; si no existe, responderá `404` con `{mensaje}`.
- **RF-17 (Evento).** CUANDO se cree una inscripción con datos válidos, EL SISTEMA la registrará y responderá `200` con el recurso creado.
- **RF-18 (Ubicuo).** EL SISTEMA exigirá un atleta existente y una competencia existente en estado "Programada" para crear la inscripción.
- **RF-19 (Ubicuo).** EL SISTEMA exigirá una fecha de inicio de inscripción obligatoria, comprendida entre la fecha de inicio y la fecha de fin previsto de la competencia, ambas inclusive.
- **RF-20 (Ubicuo).** EL SISTEMA aceptará la fecha de fin real como opcional; si se informa, la competencia deberá estar "En curso" o "Finalizada", la fecha no podrá ser anterior a la fecha de inicio de la inscripción ni posterior a la fecha de fin previsto de la competencia.
- **RF-21 (Ubicuo).** EL SISTEMA usará "Participante" como resultado por defecto cuando no se informe y solo aceptará `Participante`, `Finalista` o `Ganador`.
- **RF-22 (No deseado).** SI se informa resultado `Ganador` o `Finalista` sin fecha de fin real, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` y no creará la inscripción.
- **RF-23 (Ubicuo).** EL SISTEMA usará 0 como cantidad de medallas por defecto cuando no se informe y solo aceptará enteros mayores o iguales que 0.
- **RF-24 (Ubicuo).** EL SISTEMA aceptará un entrenador opcional y, si se informa, deberá existir.
- **RF-25 (No deseado).** SI ya existe una inscripción para el mismo atleta y competencia, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` y no creará un duplicado.
- **RF-26 (Evento).** CUANDO se actualice una inscripción existente con datos válidos, EL SISTEMA actualizará fecha de inicio, fecha de fin real, resultado, medallas y entrenador, y responderá `200` con el recurso actualizado.
- **RF-27 (Ubicuo).** EL SISTEMA tomará el atleta y la competencia de la ruta de la solicitud de edición e ignorará cualquier valor de identidad enviado en el cuerpo.
- **RF-28 (Ubicuo).** EL SISTEMA aplicará en la edición las mismas validaciones de fechas, resultado, medallas y entrenador que en el alta, evaluadas contra el estado y las fechas actuales de la competencia.
- **RF-29 (Ubicuo).** EL SISTEMA calculará `estaCompleta` como verdadero si y solo si existe fecha de fin real, sin aceptar el valor enviado por el cliente.
- **RF-30 (Evento).** CUANDO se elimine una inscripción existente, EL SISTEMA la eliminará y responderá `204`, eliminando en cascada sus marcas asociadas.
- **RF-31 (No deseado).** SI se intenta eliminar una inscripción inexistente, ENTONCES EL SISTEMA responderá `404` con `{mensaje}` y no modificará nada.
- **RF-32 (Ubicuo).** EL SISTEMA validará en orden determinista y reportará solo el primer error:
  - Alta: cuerpo → atleta → competencia (existencia y estado) → fecha de inicio → combinación fecha de fin/estado → resultado → medallas → entrenador → duplicado.
  - Edición: existencia (404) → cuerpo → fecha de inicio → combinación fecha de fin/estado → resultado → medallas → entrenador.
  - Borrado: existencia (404).
- **RF-33 (Ubicuo).** EL SISTEMA responderá errores con JSON `{mensaje}` en español: `400` para validación, cuerpo malformado, parámetros inválidos, filtros inválidos y duplicados; `404` para inscripción inexistente; `500` genérico para errores inesperados.
- **RF-34 (No deseado).** SI el cuerpo es `null`, está malformado, tiene tipos incorrectos o le faltan campos obligatorios, ENTONCES EL SISTEMA responderá `400` con `{mensaje}`; los campos desconocidos se ignorarán.
- **RF-35 (Ubicuo).** EL SISTEMA aplicará de forma atómica el alta, la edición y el borrado: o se completa todo, o no cambia nada.
- **RF-36 (Ubicuo).** EL SISTEMA mostrará las inscripciones heredadas tal cual, incluidas las que tengan fecha de inicio nula o datos incoherentes, sin corregirlas ni recalcularlas.

### Backend — consultas de apoyo (solo lectura)

- **RF-37 (Ubicuo).** EL SISTEMA ofrecerá una consulta de solo lectura de atletas que permitirá buscar por nombre, apellidos o número de identificación y paginar resultados, sin crear, editar ni eliminar atletas.
- **RF-38 (Ubicuo).** EL SISTEMA ofrecerá una consulta de solo lectura de competencias en estado "Programada" para el alta de inscripciones.
- **RF-39 (Ubicuo).** EL SISTEMA ofrecerá una consulta de solo lectura de entrenadores existentes para asignarlos opcionalmente.
- **RF-40 (Ubicuo).** EL SISTEMA no permitirá modificar atletas, competencias ni entrenadores desde esta funcionalidad.

#### Mensajes de error exigidos

- `Los parámetros de paginación no son válidos.`
- `Los filtros indicados no son válidos.`
- `El atleta es obligatorio.`
- `El atleta indicado no existe.`
- `La competencia es obligatoria.`
- `La competencia indicada no existe.`
- `Solo se pueden inscribir atletas en competencias en estado "Programada".`
- `La fecha de inicio de la inscripción es obligatoria.`
- `La fecha de inicio de la inscripción no puede ser anterior a la fecha de inicio de la competencia.`
- `La fecha de inicio de la inscripción no puede ser posterior a la fecha de fin previsto de la competencia.`
- `La fecha de fin real no puede ser anterior a la fecha de inicio de la inscripción.`
- `La fecha de fin real no puede ser posterior a la fecha de fin previsto de la competencia.`
- `No se puede registrar fecha de fin real mientras la competencia está "Programada".`
- `El resultado debe ser "Participante", "Finalista" o "Ganador".`
- `Para asignar resultado "Ganador" o "Finalista" debe registrar la fecha de fin real.`
- `La cantidad de medallas debe ser un entero mayor o igual que 0.`
- `El entrenador indicado no existe.`
- `Ya existe una inscripción para este atleta en esta competencia.`
- `No existe una inscripción para el atleta indicado en la competencia indicada.`
- `La solicitud no es válida.`
- `Ocurrió un error inesperado en el servidor.`
- `No se pudo conectar con el servidor.`
- `No se pudo completar la operación. Intente nuevamente.`
- `No hay atletas disponibles.`
- `No hay competencias programadas.`
- `No hay entrenadores disponibles.`

### Frontend — página, listado, filtros y acciones

- **RF-41 (Evento).** CUANDO el usuario abra `/inscripciones` desde el enlace "Inscripciones" del sidebar, EL SISTEMA solicitará la página 0 con 10 registros.
- **RF-42 (Ubicuo).** EL SISTEMA mostrará una tabla con Atleta (nombre y CI), Competencia (nombre y estado), Fecha de inicio, Fecha de fin real, Resultado, Medallas, Completada, Entrenador y Acciones, el indicador "Mostrando X–Y de Z" y paginación derivada de `totalPages`; con total 0 mostrará "Mostrando 0–0 de 0".
- **RF-43 (Ubicuo).** EL SISTEMA mostrará las fechas en formato `dd/mm/aaaa` y la columna Completada como "Sí"/"No".
- **RF-44 (Evento).** CUANDO el usuario modifique la búsqueda, tras 500 ms EL SISTEMA reiniciará a página 0 y consultará con el filtro.
- **RF-45 (Evento).** CUANDO el usuario cambie un filtro de competencia, estado de competencia o finalización de la inscripción, EL SISTEMA reiniciará a página 0 y consultará con los filtros vigentes. El listado no ofrecerá filtro por resultado.
- **RF-46 (Evento).** CUANDO se cambie de página, EL SISTEMA conservará búsqueda y filtros e ignorará respuestas obsoletas.
- **RF-47 (Estado).** MIENTRAS esté en la primera página, EL SISTEMA deshabilitará "anterior"; en la última o sin páginas, deshabilitará "siguiente"; durante la carga deshabilitará ambos.
- **RF-48 (Estado).** MIENTRAS se ejecute una consulta, EL SISTEMA mostrará "Cargando inscripciones..."; sin resultados mostrará "No se encontraron inscripciones" con total 0; si falla mostrará un error en español distinto del vacío.
- **RF-49 (Evento).** CUANDO se cree, edite o elimine una inscripción, EL SISTEMA recargará la página actual conservando búsqueda y filtros; si queda vacía y no es la primera, retrocederá hasta una con datos o hasta la primera.
- **RF-50 (Estado).** MIENTRAS una consulta normal reciba `content` vacío con `totalElements > 0`, EL SISTEMA solicitará la última página; tras una mutación se aplicará RF-49.

### Frontend — alta y edición

- **RF-51 (Evento).** CUANDO el usuario abra el modal de alta, EL SISTEMA mostrará Atleta, Competencia, Fecha de inicio, Fecha de fin real, Resultado y Medallas como información de solo lectura, y Entrenador.
- **RF-52 (Ubicuo).** EL SISTEMA ofrecerá un autocompletado asíncrono de atletas existentes que muestre nombre, apellidos y CI, con estados de carga, error con reintento y sin atletas.
- **RF-53 (Ubicuo).** EL SISTEMA ofrecerá en el alta un autocompletado asíncrono con solo las competencias en estado "Programada", mostrando nombre y fechas; si no hay ninguna, informará "No hay competencias programadas." y bloqueará el guardado.
- **RF-54 (Ubicuo).** EL SISTEMA ofrecerá un desplegable de entrenadores existentes con la opción "Sin entrenador" preseleccionada, con estados de carga, error con reintento y sin entrenadores.
- **RF-55 (Evento).** CUANDO el usuario seleccione una competencia en el alta, EL SISTEMA precargará la fecha de inicio con la fecha de inicio de esa competencia y limitará las fechas seleccionables al rango de la competencia.
- **RF-56 (Ubicuo).** EL SISTEMA inicializará el resultado en "Participante" y las medallas en 0; en el alta ambos serán de solo lectura, y usará "Participante" como único resultado permitido mientras la competencia esté "Programada".
- **RF-57 (Estado).** MIENTRAS la competencia seleccionada esté "Programada", EL SISTEMA deshabilitará la fecha de fin real, mostrará Resultado y Medallas como solo lectura e impedirá seleccionar "Ganador" o "Finalista".
- **RF-58 (Evento).** CUANDO el usuario abra la edición, EL SISTEMA precargará los datos y mostrará Atleta y Competencia como solo lectura, con los demás campos editables; si la competencia está "Programada", Resultado y Medallas serán de solo lectura.
- **RF-59 (Ubicuo).** EL SISTEMA validará en cliente fechas, resultado, medallas y entrenador con las mismas reglas del servidor, mostrará errores inline, impedirá guardar con errores y asociará al campo los `400` del servidor cuando aplique.
- **RF-60 (Evento).** CUANDO el usuario cancele un modal, EL SISTEMA lo cerrará sin guardar; al guardar correctamente lo cerrará y recargará; ante fallo lo mantendrá abierto y mostrará el mensaje.

### Frontend — borrado

- **RF-61 (Evento).** CUANDO el usuario abra la confirmación de borrado, EL SISTEMA mostrará atleta, CI, competencia y número de marcas asociadas.
- **RF-62 (No deseado).** SI la inscripción tiene marcas asociadas, ENTONCES EL SISTEMA advertirá que se eliminarán en cascada y pedirá confirmación explícita antes de enviar la solicitud.
- **RF-63 (Evento).** CUANDO el usuario confirme el borrado, EL SISTEMA enviará la solicitud; si la inscripción ya no existe lo informará y recargará; ante red o `500` mostrará un mensaje genérico y conservará la fila.

### Calidad, pruebas y verificación

- **RF-64 (Ubicuo).** EL SISTEMA incluirá tests JUnit de paginación, orden, búsqueda, filtros, consulta, alta, edición, borrado y validaciones.
- **RF-65 (Ubicuo).** EL SISTEMA incluirá tests de integración con BD real para duplicados, reglas de fechas y estado, derivación de `estaCompleta` y cascada de marcas, ejecutados con rollback.
- **RF-66 (Ubicuo).** EL SISTEMA incluirá tests Vitest + RTL de página, filtros, paginación, modales, validaciones, borrado y errores.
- **RF-67 (Ubicuo).** EL PROYECTO mantendrá `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` en verde, sin modificar la BD ni copiar lógica de `/legacy`.
- **RF-68 (Ubicuo).** EL SISTEMA mostrará toda la interfaz y todos los mensajes en español.

## Requisitos no funcionales

- Toda la interfaz y los mensajes en español.
- Sin exponer stacktraces, SQL ni detalles internos.
- Paginación determinista y metadatos consistentes para cualquier tamaño o página.
- Altas, ediciones y borrados atómicos.
- Sin cambios de esquema, datos, triggers ni scripts de BD.
- Los tests de integración se ejecutarán en transacciones con rollback.
- Cobertura de pruebas, lint y build según la constitución.
- Respuestas del listado y del detalle sin estructuras internas de persistencia.

## Casos límite

- Atleta ausente o inexistente: `400`.
- Competencia ausente o inexistente: `400`.
- Crear con competencia "En curso" o "Finalizada": `400`.
- Fecha de inicio ausente: `400`.
- Fecha de inicio anterior al inicio de la competencia o posterior al fin previsto: `400`.
- Fecha de inicio exactamente igual al inicio o al fin previsto de la competencia: válida.
- Fecha de fin real con competencia "Programada": `400`.
- Fecha de fin real anterior a la fecha de inicio de la inscripción: `400`.
- Fecha de fin real posterior al fin previsto de la competencia: `400`.
- Fecha de fin real igual a la fecha de inicio de la inscripción o al fin previsto: válida.
- Resultado "Ganador"/"Finalista" sin fecha de fin real: `400`.
- Resultado fuera del conjunto permitido: `400`.
- Medallas negativas o no enteras: `400`.
- Entrenador inexistente: `400`.
- Entrenador omitido: válido ("Sin entrenador").
- Duplicado atleta + competencia en alta: `400`.
- Inscripción inexistente en consulta, edición o borrado: `404`.
- Cuerpo `null`, malformado o con tipos incorrectos: `400`.
- `idAtleta`/`idComp` enviados en el cuerpo de edición: se ignoran; mandan los de la ruta.
- Editar una inscripción de competencia "Finalizada": permitido si las reglas de la BD se cumplen.
- Editar una inscripción heredada con fecha de inicio nula: exige informar una fecha de inicio válida.
- Borrar una inscripción con marcas: se advierte y se eliminan en cascada.
- Borrar una inscripción sin marcas: `204` con confirmación.
- Página fuera de rango: `200` con `content` vacío y totales reales.
- Filtros inválidos: `400`.
- Búsqueda sin coincidencias: totales en 0.
- Inscripciones heredadas con `estaCompleta` incoherente respecto de la fecha de fin: se muestran tal cual.
- Altas simultáneas del mismo atleta y competencia: la BD rechaza el duplicado; la segunda solicitud responde `400`.

## Fuera de alcance

- Crear, editar o eliminar atletas.
- Crear, editar o eliminar competencias.
- Crear, editar o eliminar entrenadores.
- Gestionar marcas o tipos de prueba.
- Reportes, PDF, notificaciones o correo electrónico.
- Reasignar una inscripción a otro atleta u otra competencia.
- Inscribir atletas en competencias que no estén "Programada".
- Corregir o migrar datos heredados (se hace desde el SGBD).
- Recalcular automáticamente el estado de la competencia.
- Autenticación, autorización o roles.
- Rediseño visual más allá del necesario para el CRUD.
- Mejoras de accesibilidad no solicitadas.
- Cambios de esquema, datos, triggers o scripts de BD.
- Copiar lógica de `/legacy`.

## Criterios de finalización

1. El listado devuelve metadatos, 10 por defecto, orden determinista, búsqueda por nombre/apellidos/CI y filtros por competencia, estado y finalización de la inscripción.
2. Parámetros y filtros inválidos responden `400`; página fuera de rango responde `200` vacío con totales reales.
3. Consulta, alta, edición y borrado cumplen códigos y contratos, con `404` para inscripción inexistente, `204` para borrado exitoso y `500` genérico sin stacktrace.
4. El alta exige atleta existente y competencia "Programada", con fecha de inicio dentro del rango y reglas de fecha de fin, resultado y medallas.
5. "Ganador"/"Finalista" sin fecha de fin real responden `400`; `estaCompleta` se deriva de la fecha de fin real y no se acepta del cliente.
6. El duplicado atleta + competencia responde `400` sin crear nada.
7. La edición mantiene fijos atleta y competencia y permite editar el resto incluso con competencia "Finalizada".
8. El borrado pide confirmación, advierte y elimina en cascada las marcas asociadas.
9. `/inscripciones` está en el sidebar y ofrece tabla, paginación, búsqueda con debounce, filtros, estados de carga/vacío/error y retroceso ante páginas vacías sin resultados.
10. Los modales de alta y edición usan autocompletado asíncrono de atletas y competencias, solo competencias "Programada" en alta, Resultado y Medallas de solo lectura en alta y con competencia "Programada", precarga de fecha de inicio, entrenador opcional y validación inline.
11. Existen y pasan los tests JUnit, de integración y Vitest/RTL descritos.
12. `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` finalizan en verde; la BD no fue modificada y no se copió lógica de `/legacy`.

## Dudas abiertas

- Ninguna pendiente. Cualquier discrepancia entre la validación de la aplicación y la BD se resuelve mostrando un `400` en español y manteniendo la restricción de la BD como último resguardo.
