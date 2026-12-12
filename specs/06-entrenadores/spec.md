# Spec 06 — Gestión de Entrenadores

## Contexto y objetivo

La BD ya contiene la tabla `entrenador` (CI de 11 dígitos como clave primaria, nombre y apellidos obligatorios de 2–50 letras y espacios, dirección opcional de hasta 200 caracteres) y la tabla `inscripcion` la referencia con `ci_entren`. No existe CRUD ni pantalla de gestión de entrenadores, así que hoy habría que tocar la BD para crearlos, corregirlos o darlos de baja, lo que contradice la constitución (BD intocable). Los entrenadores son el catálogo que se asigna a las inscripciones para registrar quién acompaña a cada atleta en una competencia.

**Objetivo:** implementar el CRUD completo de entrenadores (listar paginado con búsqueda en servidor, consultar, crear, editar y eliminar) en backend y frontend, con CI de 11 dígitos con fecha no futura e inmutable en edición, nombre y apellidos normalizados, dirección opcional, pre-chequeo inline de CI duplicado, desasignación de inscripciones al eliminar, mensajes en español y página `/entrenadores`.

**Decisiones acordadas:**
- Listado paginado en servidor (base 0, 10 por defecto, máximo 100) con búsqueda por CI, nombre y apellidos.
- CI: 11 dígitos, los 6 primeros forman una fecha de calendario válida y no futura, inmutable en edición.
- Nombre y apellidos: 2–50 letras (incluidas acentuadas, `ñ`, `ü`) y espacios; sin guiones ni apóstrofos.
- Dirección: opcional; si queda vacía tras trim se guarda como ausente.
- Eliminar un entrenador desasigna (deja sin entrenador) todas sus inscripciones y luego lo elimina, informando cuántas se ven afectadas.
- La asignación de entrenadores a inscripciones concretas queda fuera de esta spec; aquí solo se gestiona el catálogo.
- Pre-chequeo inline de CI duplicado, como en Atletas, Ciudades y Sedes.

## Usuarios / actores

Personal del Departamento de Deportes que mantiene el catálogo de entrenadores.

## Historias de usuario

- H1: Como gestor quiero listar y buscar entrenadores paginados para localizar uno rápidamente.
- H2: Como gestor quiero crear un entrenador con CI, nombre, apellidos y dirección opcional para disponer de él al inscribir atletas.
- H3: Como gestor quiero editar el nombre, los apellidos y la dirección de un entrenador para corregir datos.
- H4: Como gestor quiero eliminar un entrenador y saber cuántas inscripciones quedarán sin entrenador.
- H5: Como gestor quiero ver un aviso inline cuando el CI ya existe para no enviar datos inválidos.

## Requisitos funcionales (criterios de aceptación en EARS)

### Backend — listado, paginación y búsqueda

- **RF-01 (Evento).** CUANDO el cliente invoque `GET /api/entrenadores`, EL SISTEMA devolverá una página con `content`, `page`, `size`, `totalElements` y `totalPages`.
- **RF-02 (Ubicuo).** EL SISTEMA interpretará `page` como índice base 0, usará 0 si falta o llega vacío y usará `size` 10 si falta o llega vacío.
- **RF-03 (Opcional).** DONDE se envíe `size`, EL SISTEMA aceptará solo enteros entre 1 y 100; DONDE se envíe `page`, aceptará solo enteros mayores o iguales que 0.
- **RF-04 (No deseado).** SI `page` es negativo o no numérico, o `size` no es numérico o está fuera de 1–100, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-05 (Ubicuo).** EL SISTEMA ordenará por apellidos, luego nombre y luego CI, todo ascendente y determinista entre páginas.
- **RF-06 (Evento).** CUANDO se envíe `busqueda` con texto no vacío tras trim, EL SISTEMA filtrará por coincidencia parcial en CI, nombre o apellidos, sin distinguir mayúsculas ni acentos (incluidas las equivalencias `ñ`→`n` y `ü`→`u`).
- **RF-07 (Ubicuo).** EL SISTEMA no filtrará cuando `busqueda` esté vacío o contenga solo espacios.
- **RF-08 (Ubicuo).** EL SISTEMA calculará `totalElements` y `totalPages` sobre el conjunto filtrado completo, no sobre la página devuelta.
- **RF-09 (No deseado).** SI `page` es mayor o igual que `totalPages`, ENTONCES EL SISTEMA responderá `200` con `content` vacío y los metadatos reales del conjunto filtrado; sin coincidencias, ambos totales serán 0.
- **RF-10 (Ubicuo).** EL SISTEMA no expondrá estructuras internas de persistencia, stacktraces ni SQL en ninguna respuesta.

### Backend — CRUD, validación y pre-chequeo

- **RF-11 (Evento).** CUANDO se consulte `GET /api/entrenadores/{ci}` y el entrenador exista, EL SISTEMA responderá `200` con `ci`, `nombre`, `apellidos`, `direccion` e `inscripcionesAsociadas`; si no existe o el CI no cumple el formato, responderá `404` con `{mensaje}`.
- **RF-12 (Evento).** CUANDO se envíe `POST /api/entrenadores` con datos válidos, EL SISTEMA creará el entrenador y responderá `200` con `{ci, nombre, apellidos, direccion, inscripcionesAsociadas}`.
- **RF-13 (No deseado).** SI se intenta crear un entrenador con un CI ya existente, ENTONCES EL SISTEMA responderá `400` con el mensaje de CI duplicado sin crear ni sobrescribir.
- **RF-14 (Evento).** CUANDO se envíe `PUT /api/entrenadores/{ci}` con datos válidos y el entrenador exista, EL SISTEMA actualizará nombre, apellidos y dirección y responderá `200` con `{ci, nombre, apellidos, direccion, inscripcionesAsociadas}`.
- **RF-15 (Ubicuo).** EL SISTEMA ignorará cualquier `ci` del cuerpo en `PUT`, incluso si es inválido, y usará el CI de la ruta.
- **RF-16 (Evento).** CUANDO se elimine un entrenador existente, EL SISTEMA dejará sin entrenador todas sus inscripciones, lo eliminará y responderá `204`.
- **RF-17 (No deseado).** SI el CI de `DELETE` no existe o no cumple el formato, ENTONCES EL SISTEMA responderá `404` con `{mensaje}`.
- **RF-18 (No deseado).** SI el borrado no puede completarse, ENTONCES EL SISTEMA conservará el entrenador y las asignaciones de sus inscripciones.
- **RF-19 (Ubicuo).** EL SISTEMA exigirá un CI de exactamente 11 dígitos, normalizado con trim, cuyos 6 primeros dígitos formen una fecha de calendario válida y no futura.
- **RF-20 (Ubicuo).** EL SISTEMA tratará el CI como inmutable en edición y solo lo validará en alta y en el CI de ruta.
- **RF-21 (Ubicuo).** EL SISTEMA exigirá un nombre de 2–50 caracteres, normalizado con trim y colapso de espacios internos múltiples, con solo letras (incluidas acentuadas, `ñ`, `ü`) y espacios.
- **RF-22 (Ubicuo).** EL SISTEMA exigirá unos apellidos de 2–50 caracteres, normalizados con trim y colapso de espacios internos múltiples, con solo letras (incluidas acentuadas, `ñ`, `ü`) y espacios.
- **RF-23 (Ubicuo).** EL SISTEMA aceptará una dirección opcional de hasta 200 caracteres normalizada con trim, y la guardará como ausente si queda vacía.
- **RF-24 (Ubicuo).** EL SISTEMA validará en orden determinista y reportará solo el primer error:
  - Alta: body → CI obligatorio/formato/fecha → CI duplicado → nombre → apellidos → dirección.
  - Edición: existencia (404) → body → nombre → apellidos → dirección.
- **RF-25 (Ubicuo).** EL SISTEMA responderá errores con JSON `{mensaje}` en español: `400` para validación, duplicados, body malformado o parámetros inválidos; `404` para entrenador inexistente; `500` genérico para errores inesperados.
- **RF-26 (No deseado).** SI el body es `null`, está malformado, tiene tipos incorrectos o le faltan campos obligatorios, ENTONCES EL SISTEMA responderá `400` con `{mensaje}`; los campos desconocidos se ignorarán.
- **RF-27 (Evento).** CUANDO se consulte `GET /api/entrenadores/{ci}` para pre-chequear un CI, EL SISTEMA interpretará `200` como “existe” y `404` como “libre”, sin modificar datos.

#### Mensajes de error exigidos

- `El CI del entrenador es obligatorio.`
- `El CI del entrenador debe tener 11 dígitos.`
- `El CI del entrenador no contiene una fecha válida.`
- `El CI del entrenador no puede corresponder a una fecha futura.`
- `Ya existe un entrenador con el CI {ci}.`
- `El nombre del entrenador es obligatorio.`
- `El nombre del entrenador debe tener entre 2 y 50 caracteres.`
- `El nombre del entrenador solo puede contener letras y espacios.`
- `Los apellidos del entrenador son obligatorios.`
- `Los apellidos del entrenador deben tener entre 2 y 50 caracteres.`
- `Los apellidos del entrenador solo pueden contener letras y espacios.`
- `La dirección no puede superar los 200 caracteres.`
- `No existe un entrenador con el CI {ci}.`
- `Los parámetros de paginación no son válidos.`
- `La solicitud no es válida.`
- `Ocurrió un error inesperado en el servidor.`
- `Ya existe un entrenador con este CI.` (pre-chequeo inline)
- `No se pudo conectar con el servidor.` (fallo de red)
- `No se pudo completar la operación. Intente nuevamente.` (error genérico de mutación)

### Frontend — página, listado, modal y pre-chequeo

- **RF-28 (Evento).** CUANDO el usuario abra `/entrenadores` desde el enlace “Entrenadores” del sidebar, EL SISTEMA solicitará la página 0 con 10 registros.
- **RF-29 (Ubicuo).** EL SISTEMA mostrará una tabla con CI, Nombre, Apellidos, Dirección y Acciones, el indicador “Mostrando X–Y de Z” y paginación derivada de `totalPages`; con total 0 mostrará “Mostrando 0–0 de 0”.
- **RF-30 (Estado).** MIENTRAS esté en la primera página, EL SISTEMA deshabilitará “anterior”; en la última o sin páginas, deshabilitará “siguiente”; durante la carga deshabilitará ambos.
- **RF-31 (Evento).** CUANDO el usuario modifique la búsqueda, tras 500 ms EL SISTEMA reiniciará a página 0 y consultará con el filtro; al cambiar de página conservará la búsqueda e ignorará respuestas obsoletas.
- **RF-32 (Evento).** CUANDO se cree, edite o elimine un entrenador, EL SISTEMA recargará la página actual conservando la búsqueda; si queda vacía y no es la primera, retrocederá hasta una con datos o hasta la primera.
- **RF-33 (Estado).** MIENTRAS se ejecute una consulta, EL SISTEMA mostrará carga; sin resultados mostrará “No se encontraron entrenadores” con total 0; si falla mostrará un error en español distinto del vacío; si una consulta normal recibe `content` vacío con `totalElements > 0`, solicitará la última página, mientras que tras una mutación se aplicará RF-32.
- **RF-34 (Evento).** CUANDO el usuario abra el modal de alta o edición, EL SISTEMA mostrará CI, Nombre, Apellidos y Dirección; en edición precargará los datos y deshabilitará el CI.
- **RF-35 (Ubicuo).** EL SISTEMA validará en cliente CI, nombre, apellidos y dirección con las mismas reglas del servidor, mostrará errores inline, impedirá guardar con errores de formato u obligatorios y asociará al campo los `400` del servidor cuando aplique.
- **RF-36 (Evento).** CUANDO el usuario salga del CI en alta y el formato sea válido, EL SISTEMA consultará `GET /api/entrenadores/{ci}`; si existe mostrará “Ya existe un entrenador con este CI.” y bloqueará guardar; si está libre limpiará el error; en edición no lo ejecutará.
- **RF-37 (Estado).** MIENTRAS un pre-chequeo de CI esté pendiente, EL SISTEMA deshabilitará Guardar; si el pre-chequeo falla por red u otro error no bloqueará el guardado; ignorará respuestas obsoletas y mostrará inline los `400` de duplicado del servidor.
- **RF-38 (Evento).** CUANDO el usuario cancele, EL SISTEMA cerrará el modal sin guardar; al guardar correctamente lo cerrará y recargará; ante fallo del servidor o red lo mantendrá abierto y mostrará el mensaje.
- **RF-39 (Evento).** CUANDO el usuario abra la confirmación de borrado, EL SISTEMA mostrará CI, nombre, apellidos y el número de inscripciones que quedarán sin entrenador.
- **RF-40 (Evento).** CUANDO el usuario confirme el borrado, EL SISTEMA llamará a `DELETE /api/entrenadores/{ci}`; si ya no existe lo informará y recargará; ante red o `500` mostrará un mensaje genérico y conservará la fila.
- **RF-41 (Ubicuo).** EL SISTEMA mostrará toda la interfaz y todos los mensajes en español.

### Calidad, pruebas y verificación

- **RF-42 (Ubicuo).** EL SISTEMA incluirá tests JUnit de paginación, orden, búsqueda, consulta por CI, alta, edición, borrado, validaciones de CI/nombre/apellidos/dirección, duplicados, body inválido y pre-chequeo.
- **RF-43 (Ubicuo).** EL SISTEMA incluirá tests de integración con BD real para la desasignación de inscripciones al eliminar un entrenador, ejecutados en transacciones con rollback y sin dejar cambios persistentes.
- **RF-44 (Ubicuo).** EL SISTEMA incluirá tests Vitest + RTL de página, paginación, búsqueda, modal, pre-chequeo, mutaciones y errores.
- **RF-45 (Ubicuo).** EL PROYECTO mantendrá `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` en verde, sin modificar la BD ni copiar lógica de `/legacy`.

## Requisitos no funcionales

- Toda la interfaz y los mensajes en español.
- Sin exponer stacktraces, SQL ni detalles internos.
- Paginación determinista y metadatos consistentes para cualquier tamaño o página.
- El borrado es atómico: o se desasignan las inscripciones y se elimina el entrenador, o no cambia nada.
- Sin cambios de esquema, datos, triggers ni scripts de BD.
- Los tests de integración se ejecutarán en transacciones con rollback; la BD no conservará cambios.
- Cobertura de pruebas y lint/build según la constitución.

## Casos límite

- CI con menos o más de 11 dígitos o con caracteres no numéricos: `400`.
- CI de 11 dígitos cuya parte de fecha no es una fecha de calendario válida: `400`.
- CI cuya fecha es futura: `400`.
- CI duplicado en alta: `400` sin sobrescribir.
- Mismo nombre y apellidos en entrenadores distintos: permitido, porque solo el CI es único.
- `ci` enviado en el body de `PUT`: se ignora siempre; manda el CI de la ruta.
- Dirección vacía o solo con espacios: se guarda como ausente.
- Dirección de más de 200 caracteres: `400`.
- Página fuera de rango: `200` con `content` vacío y totales reales.
- Búsqueda sin coincidencias: totales en 0.
- CI malformado en ruta: `404`.
- Body `null`, malformado o con tipos incorrectos: `400`.
- Eliminar un entrenador sin inscripciones: se elimina y la confirmación muestra 0 afectadas.
- Eliminar un entrenador con inscripciones: todas quedan sin entrenador, se elimina y responde `204`.
- Página vacía con `totalElements > 0`: tras una mutación se retrocede hasta una página con datos; en una consulta normal se solicita la última página.
- Nombres con acentos, `ñ` o `ü`: válidos; con guiones o apóstrofos: `400`.
- Entrenadores existentes con dirección ausente: válidos y editables.
- Inserción concurrente de una inscripción durante el borrado: fuera de alcance.

## Fuera de alcance

- Asignar, cambiar o quitar el entrenador de una inscripción concreta (solo se desasigna como efecto del borrado).
- Gestión de inscripciones, atletas, competencias, marcas, sedes, ciudades o países.
- Cambios de esquema, datos, triggers, restricciones o scripts de BD.
- Garantía ante altas o borrados concurrentes.
- Unicidad de nombre o apellidos de entrenadores.
- Migración o corrección automática de datos existentes.
- Autenticación, autorización o roles.
- Rediseño visual más allá del necesario para el CRUD.
- Mejoras de accesibilidad (`aria-*`, navegación por teclado) no solicitadas.
- Copiar lógica de `/legacy`.

## Criterios de finalización

1. `GET /api/entrenadores` devuelve `content/page/size/totalElements/totalPages`, 10 por defecto, orden apellidos→nombre→CI y búsqueda parcial por CI/nombre/apellidos.
2. Parámetros vacíos usan valores por defecto; inválidos responden `400`; página fuera de rango responde `200` vacío con totales reales.
3. `GET/{ci}`, `POST`, `PUT/{ci}` y `DELETE/{ci}` cumplen códigos y contratos, con `404` para CI inexistente o inválido, `204` para borrado exitoso y `500` genérico sin stacktrace.
4. Se valida CI de 11 dígitos con fecha válida y no futura, nombre y apellidos de 2–50 letras y espacios, y dirección opcional de hasta 200 caracteres.
5. El pre-chequeo de CI informa inline el duplicado y bloquea el guardado; en edición el CI es inmutable.
6. Eliminar un entrenador deja sin entrenador todas sus inscripciones y responde `204`; la confirmación muestra cuántas se ven afectadas; el borrado es atómico.
7. `/entrenadores` está enlazada en el sidebar y ofrece tabla, paginación real, búsqueda con debounce, estados de carga/vacío/error y retroceso ante páginas vacías.
8. El modal permite alta/edición con precarga, CI deshabilitado en edición y errores inline.
9. El borrado pide confirmación con CI, nombre, apellidos y número de inscripciones afectadas, y recarga sin perder la búsqueda.
10. Existen y pasan los tests JUnit, de integración y Vitest/RTL descritos.
11. `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` finalizan en verde; la BD no fue modificada y no se copió lógica de `/legacy`.

## Dudas abiertas

- [NECESITA ACLARACIÓN: ¿Cómo se interpreta el año `YY` de los 6 primeros dígitos del CI: como `20YY` siempre, o como `19YY` cuando `20YY` sería futuro, igual que el ID de atleta?]
- [NECESITA ACLARACIÓN: ¿La búsqueda del listado debe incluir también la dirección además de CI, nombre y apellidos?]
- [NECESITA ACLARACIÓN: ¿Existe alguna edad mínima o máxima exigible al entrenador, o solo se valida que la fecha del CI no sea futura?]
- [NECESITA ACLARACIÓN: ¿Qué debe ocurrir si un entrenador supera el máximo de 200 caracteres de dirección ya almacenado por datos heredados y se edita sin tocar la dirección: se exige corregirla o se permite guardar?]
