# Spec 09 — Gestión de Marcas y Puestos

## Contexto y objetivo

La BD ya contiene `marca`, con un identificador propio, referencia obligatoria a una inscripción (atleta + competencia), referencia obligatoria a un tipo de prueba del nomenclador, valor numérico, puesto, fecha de registro y borrado en cascada cuando se elimina la inscripción. No existen triggers ni reglas adicionales en la BD, y hoy no hay CRUD ni pantalla de marcas, por lo que registrar el rendimiento de un atleta obliga a tocar la BD, lo que contradice la constitución.

**Objetivo:** implementar la gestión de marcas (listar/filtrar paginado en servidor, consultar, editar y eliminar) con una página `/marcas`, y habilitar el alta de marcas desde el listado de inscripciones, con atleta y competencia fijos, validación en servidor y cliente, mensajes en español e ID automático.

**Decisiones acordadas:**
- Alcance: listar/filtrar, consultar, editar y eliminar en `/marcas`; el alta se hace desde una acción por fila en el listado de inscripciones.
- La marca siempre pertenece a una inscripción existente; atleta y competencia quedan fijos.
- El tipo de prueba se elige de un nomenclador de solo lectura; no se crean ni editan tipos de prueba.
- Solo se permite registrar marcas cuando la competencia está "En curso" o "Finalizada"; en "Programada" la acción no se ofrece.
- Valor obligatorio, numérico, mayor que 0, con hasta 2 decimales y máximo 99999999.99.
- Puesto obligatorio, entero entre 1 y 999.
- Fecha de registro opcional; si se informa, debe estar entre el inicio y el fin previsto de la competencia, ambos inclusive.
- Si la competencia no tiene fechas, se acepta cualquier fecha de registro.
- Una sola marca por inscripción y tipo de prueba; la segunda se rechaza.
- ID automático con formato `Mnnn`; el gestor no lo informa ni puede cambiarlo.
- Para generar el próximo ID solo se consideran los IDs con formato `M` + 3 dígitos exactos; los heredados con otro formato se ignoran para el cálculo.
- En edición, inscripción y tipo de prueba quedan fijos; se editan valor, puesto y fecha.
- Si una marca heredada tiene una fecha fuera del rango actual de la competencia, se conserva si no se modifica; solo se valida una fecha nueva o modificada.
- La edición se permite en cualquier estado de la competencia para poder corregir datos heredados.
- Listado con búsqueda por nombre completo, nombre, apellidos o CI del atleta y nombre de competencia, y filtro solo por tipo de prueba.
- Un `idTipoPrueba` vacío equivale a ausente y no filtra.
- Un ID de ruta vacío, con formato inválido o con longitud distinta de 5 se trata como marca inexistente.
- El valor se muestra con coma decimal y siempre dos decimales.
- Los datos heredados incoherentes se muestran tal cual; no se corrigen automáticamente ni se avisa; la corrección manual desde la aplicación sí está permitida.
- Esta spec habilita la gestión de marcas; la exclusión de marcas declarada en la spec 08 queda superada por esta iteración.

## Usuarios / actores

Personal del Departamento de Deportes que registra y mantiene las marcas y puestos obtenidos por los atletas inscritos en competencias.

## Historias de usuario

- H1: Como gestor quiero listar, buscar y filtrar marcas para consultar el rendimiento de los atletas.
- H2: Como gestor quiero registrar una marca desde la inscripción del atleta para no equivocarme de participante.
- H3: Como gestor quiero corregir el valor, el puesto o la fecha de una marca existente.
- H4: Como gestor quiero eliminar una marca registrada por error.
- H5: Como gestor quiero ver el tipo de prueba y su unidad de medida junto al valor.
- H6: Como gestor quiero evitar registrar dos marcas del mismo tipo para una misma inscripción.

## Requisitos funcionales (EARS)

### Backend — listado, paginación, búsqueda y filtro

- **RF-01 (Evento).** CUANDO se solicite el listado de marcas, EL SISTEMA devolverá una página con `content`, `page`, `size`, `totalElements` y `totalPages`.
- **RF-02 (Ubicuo).** EL SISTEMA interpretará `page` como índice base 0, usará 0 si falta o llega vacío y usará `size` 10 si falta o llega vacío.
- **RF-03 (Opcional).** DONDE se envíe `size`, EL SISTEMA aceptará solo enteros entre 1 y 100; DONDE se envíe `page`, aceptará solo enteros mayores o iguales que 0.
- **RF-04 (No deseado).** SI `page` es negativo o no numérico, o `size` no es numérico o está fuera de 1–100, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-05 (Ubicuo).** EL SISTEMA ordenará por fecha de registro descendente con nulos al final y, ante empate, por nombre de competencia ascendente, nombre y apellidos del atleta ascendente, nombre del tipo de prueba ascendente e ID de marca ascendente, de forma determinista entre páginas.
- **RF-06 (Evento).** CUANDO se envíe `busqueda` con texto no vacío tras trim, EL SISTEMA filtrará por coincidencia parcial en el nombre completo del atleta (`nombre + apellidos` en orden natural), en su nombre, en sus apellidos, en su número de identificación o en el nombre de la competencia, sin distinguir mayúsculas ni acentos (incluidas `ñ`→`n` y `ü`→`u`).
- **RF-07 (Ubicuo).** EL SISTEMA no filtrará por `busqueda` cuando esté vacío o contenga solo espacios.
- **RF-08 (Opcional).** DONDE se envíe `idTipoPrueba` con un valor no vacío, EL SISTEMA filtrará por ese tipo de prueba exacto.
- **RF-09 (No deseado).** SI `idTipoPrueba` no está vacío y no es un entero mayor o igual que 1 o no corresponde a un tipo de prueba existente, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-10 (Ubicuo).** EL SISTEMA calculará `totalElements` y `totalPages` sobre el conjunto filtrado completo, no sobre la página devuelta.
- **RF-11 (No deseado).** SI `page` es mayor o igual que `totalPages`, ENTONCES EL SISTEMA responderá `200` con `content` vacío y los metadatos reales del conjunto filtrado; sin coincidencias, ambos totales serán 0.
- **RF-12 (Ubicuo).** EL SISTEMA no expondrá estructuras internas de persistencia, stacktraces ni SQL en ninguna respuesta.

### Backend — consulta, alta, edición y borrado

- **RF-13 (Evento).** CUANDO se consulte una marca existente por su ID, EL SISTEMA responderá `200` con `idMarca`, `idAtleta`, `nombreAtleta`, `apellidosAtleta`, `ciAtleta`, `idComp`, `nombreComp`, `estadoComp`, `idTipoPrueba`, `nombreTipoPrueba`, `unidadMedida`, `valorMarca`, `puesto` y `fechaRegMarca`; si no existe o el ID de la ruta no es válido, responderá `404` con `{mensaje}`.
- **RF-14 (Evento).** CUANDO se registre una marca con datos válidos, EL SISTEMA la creará y responderá `200` con el recurso creado.
- **RF-15 (Ubicuo).** EL SISTEMA exigirá una inscripción existente, identificada por atleta y competencia, para registrar la marca.
- **RF-16 (Ubicuo).** EL SISTEMA exigirá un tipo de prueba existente y obligatorio.
- **RF-17 (No deseado).** SI la competencia de la inscripción no está "En curso" o "Finalizada", ENTONCES EL SISTEMA responderá `400` con `{mensaje}` y no creará la marca.
- **RF-18 (Ubicuo).** EL SISTEMA exigirá un valor numérico mayor que 0, con hasta 2 decimales y máximo 99999999.99.
- **RF-19 (Ubicuo).** EL SISTEMA exigirá un puesto entero entre 1 y 999, ambos inclusive.
- **RF-20 (Ubicuo).** EL SISTEMA aceptará la fecha de registro como opcional; si se informa y la competencia tiene fechas, no podrá ser anterior al inicio ni posterior al fin previsto, ambos inclusive; si la competencia no tiene fechas, aceptará cualquier fecha.
- **RF-21 (No deseado).** SI ya existe una marca para la misma inscripción y el mismo tipo de prueba, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` y no creará un duplicado.
- **RF-22 (Ubicuo).** EL SISTEMA asignará el ID de la marca con formato `M` seguido de tres dígitos, tomando el mayor sufijo numérico entre los IDs existentes que respeten exactamente ese formato y sumando 1; ignorará para el cálculo los IDs heredados con otro formato.
- **RF-23 (No deseado).** SI no existe un código disponible que respete el formato y la longitud permitida, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` y no creará la marca.
- **RF-24 (Evento).** CUANDO se actualice una marca existente con datos válidos, EL SISTEMA actualizará valor, puesto y fecha de registro, y responderá `200` con el recurso actualizado; si el ID de la ruta no es válido o no existe, responderá `404` con `{mensaje}`.
- **RF-25 (Ubicuo).** EL SISTEMA tomará el ID de la marca de la ruta de la solicitud de edición e ignorará cualquier valor de identidad, inscripción o tipo de prueba enviado en el cuerpo.
- **RF-26 (Ubicuo).** EL SISTEMA aplicará en la edición las mismas validaciones de valor, puesto y fecha que en el alta; si la fecha heredada no se modifica, se conservará sin revalidar su rango.
- **RF-27 (Ubicuo).** EL SISTEMA permitirá editar una marca con independencia del estado de su competencia.
- **RF-28 (Evento).** CUANDO se elimine una marca existente, EL SISTEMA la eliminará y responderá `204`.
- **RF-29 (No deseado).** SI se intenta eliminar una marca inexistente o con un ID de ruta no válido, ENTONCES EL SISTEMA responderá `404` con `{mensaje}` y no modificará nada.
- **RF-30 (Ubicuo).** EL SISTEMA validará en orden determinista y reportará solo el primer error:
  - Alta: cuerpo → inscripción → tipo de prueba → estado de la competencia → valor → puesto → fecha → duplicado → generación de ID.
  - Edición: existencia o validez del ID de ruta (404) → cuerpo → valor → puesto → fecha.
  - Borrado: existencia o validez del ID de ruta (404).
- **RF-31 (Ubicuo).** EL SISTEMA responderá errores con JSON `{mensaje}` en español: `400` para validación, cuerpo malformado, parámetros inválidos, filtros inválidos y duplicados; `404` para marca inexistente; `500` genérico para errores inesperados.
- **RF-32 (No deseado).** SI el cuerpo es `null`, está malformado, tiene tipos incorrectos o le faltan campos obligatorios, ENTONCES EL SISTEMA responderá `400` con `{mensaje}`; los campos desconocidos se ignorarán.
- **RF-33 (Ubicuo).** EL SISTEMA aplicará de forma atómica el alta, la edición y el borrado: o se completa todo, o no cambia nada.
- **RF-34 (Ubicuo).** EL SISTEMA mostrará las marcas heredadas tal cual, incluidas las que tengan valor, puesto o fecha nulos o un ID distinto del formato `Mnnn`, sin corregirlas automáticamente ni recalcularlas; la corrección manual desde la aplicación sí está permitida.

### Backend — consulta de apoyo (solo lectura)

- **RF-35 (Ubicuo).** EL SISTEMA ofrecerá una consulta de solo lectura de tipos de prueba que devolverá `idTipoPrueba`, `nombre` y `unidadMedida`.
- **RF-36 (Ubicuo).** EL SISTEMA no permitirá crear, editar ni eliminar tipos de prueba desde esta funcionalidad.

#### Mensajes de error exigidos

- `Los parámetros de paginación no son válidos.`
- `El filtro de tipo de prueba no es válido.`
- `La inscripción es obligatoria.`
- `La inscripción indicada no existe.`
- `El tipo de prueba es obligatorio.`
- `El tipo de prueba indicado no existe.`
- `Solo se pueden registrar marcas en competencias en estado "En curso" o "Finalizada".`
- `El valor de la marca es obligatorio.`
- `El valor de la marca debe ser un número mayor que 0 con hasta 2 decimales.`
- `El puesto es obligatorio.`
- `El puesto debe ser un entero entre 1 y 999.`
- `La fecha de registro no puede ser anterior a la fecha de inicio de la competencia.`
- `La fecha de registro no puede ser posterior a la fecha de fin previsto de la competencia.`
- `Ya existe una marca de este tipo de prueba para la inscripción indicada.`
- `No se pudo generar un código disponible para la marca.`
- `No existe una marca con el ID {id}.`
- `La solicitud no es válida.`
- `Ocurrió un error inesperado en el servidor.`
- `No se pudo conectar con el servidor.`
- `No se pudo completar la operación. Intente nuevamente.`
- `No hay tipos de prueba disponibles.`

### Frontend — página `/marcas`, listado y filtros

- **RF-37 (Evento).** CUANDO el usuario abra `/marcas` desde el enlace "Marcas" del sidebar, EL SISTEMA solicitará la página 0 con 10 registros.
- **RF-38 (Ubicuo).** EL SISTEMA mostrará una tabla con Atleta (nombre y CI), Competencia (nombre y estado), Tipo de prueba (nombre y unidad), Valor, Puesto, Fecha de registro y Acciones, el indicador "Mostrando X–Y de Z" y paginación derivada de `totalPages`; con total 0 mostrará "Mostrando 0–0 de 0".
- **RF-39 (Ubicuo).** EL SISTEMA mostrará las fechas en formato `dd/mm/aaaa`, la fecha de registro vacía cuando no exista y el valor con coma decimal y siempre dos decimales, acompañado de su unidad de medida.
- **RF-40 (Evento).** CUANDO el usuario modifique la búsqueda, tras 500 ms EL SISTEMA reiniciará a página 0 y consultará con el filtro.
- **RF-41 (Evento).** CUANDO el usuario cambie el filtro de tipo de prueba, EL SISTEMA reiniciará a página 0 y consultará con el filtro; el selector ofrecerá "Todos" y los tipos existentes.
- **RF-42 (Evento).** CUANDO se cambie de página, EL SISTEMA conservará búsqueda y filtro e ignorará respuestas obsoletas.
- **RF-43 (Estado).** MIENTRAS esté en la primera página, EL SISTEMA deshabilitará "anterior"; en la última o sin páginas, deshabilitará "siguiente"; durante la carga deshabilitará ambos.
- **RF-44 (Estado).** MIENTRAS se ejecute una consulta, EL SISTEMA mostrará "Cargando marcas..."; sin resultados mostrará "No se encontraron marcas" con total 0; si falla mostrará un error en español distinto del vacío.
- **RF-45 (Evento).** CUANDO se edite o elimine una marca, EL SISTEMA recargará la página actual conservando búsqueda y filtro; si queda vacía y no es la primera, retrocederá hasta una con datos o hasta la primera.
- **RF-46 (Estado).** MIENTRAS una consulta normal reciba `content` vacío con `totalElements > 0`, EL SISTEMA solicitará la última página; tras una mutación se aplicará RF-45.
- **RF-47 (Ubicuo).** EL SISTEMA ofrecerá desde `/marcas` un acceso guiado hacia `/inscripciones` para registrar una marca nueva, sin formulario de alta propio.

### Frontend — alta desde el listado de inscripciones

- **RF-48 (Evento).** CUANDO el usuario abra el listado de inscripciones, EL SISTEMA ofrecerá por fila la acción "Añadir marca".
- **RF-49 (Estado).** MIENTRAS la competencia de la inscripción esté "Programada", EL SISTEMA no mostrará habilitada la acción "Añadir marca".
- **RF-50 (Evento).** CUANDO el usuario elija "Añadir marca", EL SISTEMA abrirá un modal con atleta y competencia como información de solo lectura, un desplegable de tipos de prueba, y los campos valor, puesto y fecha de registro.
- **RF-51 (Ubicuo).** EL SISTEMA ofrecerá el desplegable de tipos de prueba con estados de carga, error con reintento y sin tipos disponibles; si no hay tipos, mostrará "No hay tipos de prueba disponibles." y bloqueará el guardado.
- **RF-52 (Ubicuo).** EL SISTEMA limitará las fechas seleccionables de registro al rango de la competencia.
- **RF-53 (Ubicuo).** EL SISTEMA validará en cliente valor, puesto y fecha con las mismas reglas del servidor, mostrará errores inline, impedirá guardar con errores y asociará al campo los `400` del servidor cuando aplique.
- **RF-54 (Evento).** CUANDO el usuario cancele el modal de alta, EL SISTEMA lo cerrará sin guardar; al guardar correctamente lo cerrará e informará el éxito; ante fallo lo mantendrá abierto y mostrará el mensaje.

### Frontend — edición y borrado en `/marcas`

- **RF-55 (Evento).** CUANDO el usuario abra la edición de una marca, EL SISTEMA precargará los datos y mostrará Atleta, Competencia y Tipo de prueba como solo lectura, con Valor, Puesto y Fecha de registro editables.
- **RF-56 (Ubicuo).** EL SISTEMA validará en cliente la edición con las mismas reglas del servidor, mostrará errores inline, impedirá guardar con errores y asociará al campo los `400` del servidor cuando aplique.
- **RF-57 (Evento).** CUANDO el usuario abra la confirmación de borrado, EL SISTEMA mostrará atleta, competencia, tipo de prueba, valor y puesto.
- **RF-58 (Evento).** CUANDO el usuario confirme el borrado, EL SISTEMA enviará la solicitud; si la marca ya no existe lo informará y recargará; ante red o `500` mostrará un mensaje genérico y conservará la fila.
- **RF-59 (Evento).** CUANDO el usuario cancele un modal de edición o borrado, EL SISTEMA lo cerrará sin guardar; al guardar correctamente lo cerrará y recargará; ante fallo lo mantendrá abierto y mostrará el mensaje.

### Calidad, pruebas y verificación

- **RF-60 (Ubicuo).** EL SISTEMA incluirá tests JUnit de paginación, orden, búsqueda, filtro, consulta, alta, edición, borrado y validaciones.
- **RF-61 (Ubicuo).** EL SISTEMA incluirá tests de integración con BD real para duplicados, generación de ID, estado de la competencia, rango de fechas y datos heredados, ejecutados con rollback.
- **RF-62 (Ubicuo).** EL SISTEMA incluirá tests Vitest + RTL de página, filtros, paginación, alta desde inscripción, modales, validaciones, borrado y errores.
- **RF-63 (Ubicuo).** EL PROYECTO mantendrá `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` en verde, sin modificar la BD ni copiar lógica de `/legacy`.
- **RF-64 (Ubicuo).** EL SISTEMA mostrará toda la interfaz y todos los mensajes en español.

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

- `page` negativo o no numérico y `size` fuera de 1–100: `400`.
- Página fuera de rango: `200` con `content` vacío y totales reales.
- Búsqueda sin coincidencias: totales en 0.
- `idTipoPrueba` no numérico, menor que 1 o inexistente: `400`.
- `idTipoPrueba` vacío: se ignora y no filtra.
- Inscripción inexistente o incompleta en el alta: `400`.
- Tipo de prueba ausente o inexistente: `400`.
- Alta con competencia "Programada": `400`.
- Alta con competencia "En curso" o "Finalizada": válida.
- Valor ausente, 0, negativo, no numérico, con más de 2 decimales o mayor que 99999999.99: `400`.
- Valor con 1 o 2 decimales: válido.
- Puesto ausente, 0, negativo, no entero o mayor que 999: `400`.
- Puesto entre 1 y 999: válido.
- Fecha de registro ausente: válida.
- Fecha de registro anterior al inicio o posterior al fin previsto de la competencia: `400`.
- Fecha de registro igual al inicio o al fin previsto: válida.
- Competencia sin fechas: cualquier fecha de registro es válida.
- Duplicado de inscripción + tipo de prueba en alta: `400`.
- Agotamiento de códigos `Mnnn`: `400` sin crear.
- Marca inexistente en consulta, edición o borrado: `404`.
- ID de ruta vacío, con formato inválido o con longitud distinta de 5: `404`.
- Marca existente sin hijos: borrado `204`.
- Cuerpo `null`, malformado o con tipos incorrectos: `400`.
- Inscripción, tipo de prueba o ID enviados en el cuerpo de edición: se ignoran; mandan la ruta y los valores actuales.
- Editar una marca de competencia "Programada" o "Finalizada": permitido si valor, puesto y fecha son válidos.
- Marca heredada con valor, puesto o fecha nulos: se muestra tal cual; al editarla se exigen valor y puesto.
- Marca heredada con ID distinto de `Mnnn`: se muestra tal cual y se ignora para calcular el próximo código.
- Marca heredada con fecha fuera del rango actual de la competencia: se muestra tal cual y se conserva si no se modifica; si se modifica, se exige una fecha válida.
- Corrección manual de datos heredados desde la aplicación: permitida.
- Varias marcas heredadas para la misma inscripción y tipo de prueba: se listan tal cual; el alta sigue rechazando nuevos duplicados.
- Altas simultáneas de la misma inscripción y tipo de prueba: fuera de alcance por no existir restricción de unicidad en la BD; la validación de la aplicación rechaza el duplicado en solicitudes secuenciales.

## Fuera de alcance

- Crear, editar o eliminar tipos de prueba.
- Crear, editar o eliminar atletas.
- Crear, editar o eliminar inscripciones.
- Crear, editar o eliminar competencias, sedes, ciudades o países.
- Registrar resultados, medallas o entrenadores de la inscripción.
- Reportes, PDF, notificaciones o correo electrónico.
- Cálculo automático de puestos, rankings o ganadores.
- Permitir varias marcas por inscripción y tipo de prueba.
- Reasignar una marca a otra inscripción o cambiar su tipo de prueba.
- Alta de marcas desde `/marcas` sin partir de una inscripción.
- Corregir o migrar datos heredados automáticamente (la corrección manual desde la aplicación sí se permite; la migración se hace desde el SGBD).
- Garantías ante altas concurrentes del mismo par inscripción + tipo de prueba.
- Autenticación, autorización o roles.
- Rediseño visual más allá del necesario para el CRUD.
- Mejoras de accesibilidad no solicitadas.
- Cambios de esquema, datos, triggers o scripts de BD.
- Copiar lógica de `/legacy`.

## Criterios de finalización

1. El listado devuelve metadatos, 10 por defecto, orden determinista, búsqueda por nombre completo/nombre/apellidos/CI/competencia y filtro por tipo de prueba.
2. Parámetros y filtros inválidos responden `400`; un `idTipoPrueba` vacío se ignora; página fuera de rango responde `200` vacío con totales reales.
3. Consulta, alta, edición y borrado cumplen códigos y contratos, con `404` para marca inexistente o ID de ruta inválido, `204` para borrado exitoso y `500` genérico sin stacktrace.
4. El alta exige inscripción existente, tipo existente y competencia "En curso" o "Finalizada".
5. Valor y puesto se validan como obligatorios con sus rangos (puesto `1–999`); la fecha es opcional y se valida dentro del rango de la competencia cuando este exista.
6. El duplicado inscripción + tipo responde `400`; el ID se genera como `Mnnn` considerando solo ese formato y el agotamiento responde `400`.
7. La edición mantiene fijos inscripción y tipo de prueba y permite corregir valor, puesto y fecha en cualquier estado, conservando una fecha heredada fuera de rango si no se modifica.
8. El borrado pide confirmación y responde `204`; una marca inexistente o un ID de ruta inválido responde `404`.
9. `/marcas` está en el sidebar y ofrece tabla, paginación, búsqueda con debounce, filtro por tipo, estados de carga/vacío/error y retroceso ante páginas vacías.
10. El listado de inscripciones ofrece "Añadir marca" solo para competencias "En curso" o "Finalizada", y su modal usa atleta y competencia fijos, desplegable de tipos, validación inline y límites de fecha.
11. La interfaz muestra el valor con coma decimal y dos decimales, con su unidad.
12. Existen y pasan los tests JUnit, de integración y Vitest/RTL descritos.
13. `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` finalizan en verde; la BD no fue modificada y no se copió lógica de `/legacy`.

## Dudas abiertas

- Ninguna pendiente. Las restricciones de unicidad y de coexistencia de varias marcas heredadas se resuelven en la aplicación, manteniendo la BD como último resguardo y sin modificarla.
