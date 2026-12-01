# Especificación 02 — Mejora de validación del CRUD de atletas

## 1. Contexto y problema (POR QUÉ)

- El alta de atletas no valida la **categoría**: el formulario la muestra como opcional y el motor de validaciones no la contempla. Al guardar con categoría como cadena vacía, la BD lanza `check_atleta_categoria` y el backend devuelve un error genérico ("dato incorrecto para la Base de Datos").
- El ID de 11 dígitos solo se valida como "11 caracteres numéricos". **La BD tampoco valida la semántica de fecha**: su única restricción es `check_id_atleta_numeros` (`^[0-9]{11}$`) y no existe trigger sobre `atleta`. Por eso IDs como `99999976554` (cuyos 6 primeros dígitos no son una fecha) se aceptan.
- El alta **no rechaza IDs duplicados**: cuando se repite el ID, el atleta existente se sobrescribe en lugar de rechazarse la operación.
- El backend **no valida ningún campo** en crear/editar: toda la validación vive en el frontend, lo que contradice la constitución (validar en servidor, no solo en la UI).
- La BD rechaza el **contacto como cadena vacía** (su restricción exige 5–20 caracteres), aunque la UI lo trata como opcional; con `NULL` la restricción no falla.
- Faltan topes de longitud coherentes con la BD para nombre/apellidos, no se normalizan espacios y no se valida la existencia del país ni el sexo.
- La BD permite `categ_deport`, `contacto` y `sexo` en `NULL`; los atletas heredados con esos valores quedan fuera de las nuevas reglas al editarse.

## 2. Objetivo (QUÉ)

Homogeneizar y endurecer la validación del alta y la edición de atletas, aplicando las mismas reglas en frontend y backend, con mensajes en español y sin sobrescribir registros existentes. La validación del servidor es la autoridad final; el frontend ofrece retroalimentación inmediata. Se debe impedir el alta con categoría vacía, con ID de fecha inválida o futura, o con ID duplicado, y garantizar que los datos cumplan las restricciones de la BD antes de persistir.

## 3. Decisiones y supuestos

- La BD **solo** valida el ID como 11 dígitos numéricos; la regla de fecha YYMMDD se implementa en la aplicación (backend + frontend) porque la BD es intocable.
- El ID tiene formato **11 dígitos = YYMMDD + 5 dígitos**. Se exige que los 6 primeros formen una fecha de calendario válida y no futura, **sin** exigir que coincida con `fecha_nacimiento`.
- **Convención de siglo:** `YY` se interpreta como `20YY` si `20YY` no supera el año actual; en caso contrario, como `19YY`. Bajo esta convención la fecha del ID nunca resulta futura; la regla de "no futura" se mantiene como salvaguarda.
- La unicidad del ID se comprueba en **frontend (pre-chequeo) y backend (autoritativo)**; el backend rechaza el duplicado con `400` y nunca sobrescribe.
- Contrato de error: un único campo `mensaje` en español. `400` para validación y body malformado; `404` para edición de un ID inexistente; nunca se exponen SQL ni stacktraces.
- **Contacto obligatorio**: no nulo ni vacío; tras trim, 5–20 caracteres, solo dígitos, guiones, paréntesis, espacios o `+`, y **al menos un dígito**.
- **Categoría obligatoria**, no nula ni vacía, restringida a `Principiante`, `Amateur`, `Profesional` (tras trim).
- **Sexo obligatorio**, no nulo ni vacío, restringido a `M`/`F` (tras trim y mayúscula).
- **Nombre y apellidos**: no nulos ni vacíos; tras trim, 2–50 caracteres, solo letras (incluidas acentuadas, `ñ` y `ü`) y espacios; sin guiones ni apóstrofos.
- **Fecha de nacimiento**: no nula, no futura y edad entera entre **15 y 100 años inclusive**, calculada en años cumplidos desde `fecha_nacimiento` con la fecha del servidor.
- Se aplica **trim** a nombre, apellidos, contacto, categoría y sexo antes de validar y persistir.
- El **país es obligatorio y debe existir**; se informa con mensaje claro en lugar del error genérico de clave foránea.
- Los campos obligatorios rechazan `null`, cadena vacía y cadena compuesta solo por espacios (tras trim).
- **Orden de validación determinista:** ID, nombre, apellidos, fecha de nacimiento, sexo, contacto, categoría, país. Se reporta el primer campo inválido.
- En **edición el ID es inmutable**: no se valida su formato ni unicidad; el resto de reglas sí aplican. El `numId` del body se ignora y se usa el de la ruta.
- Al editar atletas heredados con categoría, contacto o sexo en `NULL`, se exige completarlos antes de guardar; no se corrigen automáticamente.
- **DELETE queda fuera de alcance.**

## 4. Alcance

### 4.1 Incluido

- Validación de categoría obligatoria en frontend (inline, con asterisco) y backend.
- Validación del ID: 11 dígitos sin espacios, fecha YYMMDD válida y no futura, y detección de duplicados.
- Rechazo de duplicados sin sobrescritura en el alta.
- Validación de nombre/apellidos (longitud, formato y trim), sexo, contacto obligatorio, fecha/edad y existencia de país.
- Normalización con trim de nombre, apellidos, contacto, categoría y sexo.
- Validación equivalente en backend para crear y editar (salvo formato/unicidad de ID en edición).
- Respuesta `400` en español para body malformado o tipos inválidos.
- Pre-chequeo de existencia de ID en el frontend mediante `GET /api/atletas/{id}`.
- Mensajes de error en español, sin exponer SQL ni stacktraces.
- Tests JUnit (backend) y Vitest + RTL (frontend) de las reglas anteriores.

### 4.2 Fuera de alcance

- Cambios de esquema, datos, triggers o scripts de base de datos (la BD es intocable), incluida la incorporación de la regla de fecha del ID como constraint.
- Limpiar o corregir registros inválidos ya existentes (p. ej. el atleta con ID `99999976554`); la corrección de campos heredados es manual al editar.
- Exigir coherencia entre los 6 primeros dígitos del ID y `fecha_nacimiento`.
- Generación automática o sugerencia del ID.
- Detección de duplicados por nombre/apellidos (solo por ID).
- Operaciones de eliminación de atletas (DELETE).
- Validación de otras entidades (competencias, inscripciones, marcas, entrenadores, países).
- Autenticación, autorización o roles.
- Cambios en el contrato de paginación/búsqueda.
- Rediseño visual más allá de los mensajes/asteriscos necesarios.
- Copiar lógica de `/legacy`.

## 5. Requisitos funcionales (EARS)

### 5.1 Backend — validación autoritativa

- **RF-01 (Evento).** Cuando se reciba una solicitud de alta (`POST /api/atletas`), el sistema deberá validar todos los campos antes de persistir.
- **RF-02 (Evento).** En el alta, el sistema deberá exigir que el ID no sea nulo, tenga exactamente 11 dígitos ASCII y no contenga espacios ni caracteres no numéricos.
- **RF-03 (Evento).** En el alta, el sistema deberá exigir que los 6 primeros dígitos del ID formen una fecha de calendario válida en formato YYMMDD según la convención de siglo definida.
- **RF-04 (No deseado).** Si la fecha codificada en el ID resulta posterior a la fecha actual según la convención de siglo, entonces el sistema deberá responder `400` con un `mensaje` en español.
- **RF-05 (Evento).** Cuando se intente crear un atleta con un ID ya existente, el sistema deberá responder `400` con un `mensaje` en español y no modificar el registro existente.
- **RF-06 (Ubicuo).** El sistema deberá exigir que la categoría no sea nula ni vacía y que, tras trim, sea `Principiante`, `Amateur` o `Profesional`.
- **RF-07 (Ubicuo).** El sistema deberá exigir que el sexo no sea nulo ni vacío y que, tras trim y mayúscula, sea `M` o `F`.
- **RF-08 (Ubicuo).** El sistema deberá exigir que el contacto no sea nulo ni vacío y que, tras trim, tenga 5–20 caracteres, solo dígitos, guiones, paréntesis, espacios o `+`, y al menos un dígito.
- **RF-09 (Ubicuo).** El sistema deberá exigir que el nombre no sea nulo ni vacío y que, tras trim, tenga 2–50 caracteres, solo letras (incluidas acentuadas, `ñ` y `ü`) y espacios.
- **RF-10 (Ubicuo).** El sistema deberá exigir que los apellidos no sean nulos ni vacíos y que, tras trim, cumplan las mismas reglas de longitud y formato que el nombre.
- **RF-11 (Ubicuo).** El sistema deberá exigir que la fecha de nacimiento no sea nula, no sea futura y que la edad entera resultante esté entre 15 y 100 años inclusive.
- **RF-12 (Ubicuo).** El sistema deberá exigir que el país no sea nulo y que exista en la base de datos.
- **RF-13 (Ubicuo).** El sistema deberá aplicar trim a nombre, apellidos, contacto, categoría y sexo antes de validar y persistir.
- **RF-14 (No deseado).** Si cualquier validación de campos falla, entonces el sistema deberá responder `400` con un JSON `{ "mensaje": ... }` en español, sin exponer SQL ni stacktraces.
- **RF-15 (No deseado).** Si el cuerpo de la solicitud es JSON malformado o contiene tipos inválidos, entonces el sistema deberá responder `400` con un JSON `{ "mensaje": ... }` en español.
- **RF-16 (Ubicuo).** El sistema deberá reportar un único mensaje, respetando el orden determinista ID, nombre, apellidos, fecha, sexo, contacto, categoría, país.
- **RF-17 (Evento).** Cuando se reciba una edición (`PUT /api/atletas/{id}`), el sistema deberá aplicar RF-06 a RF-16, excepto RF-02 a RF-05.
- **RF-18 (No deseado).** Si en una edición el ID de la ruta no existe, entonces el sistema deberá responder `404` sin crear un registro nuevo.
- **RF-19 (Ubicuo).** En la edición, el sistema deberá ignorar cualquier `numId` enviado en el cuerpo y usar el ID de la ruta.
- **RF-20 (Ubicuo).** El sistema no deberá sobrescribir ni fusionar registros existentes como efecto de un alta.

### 5.2 Frontend — validación y retroalimentación

- **RF-21 (Ubicuo).** El sistema deberá tratar la categoría como campo obligatorio, marcarla con asterisco y validarla inline.
- **RF-22 (Estado).** Mientras no se haya seleccionado una categoría, el sistema deberá mostrar el error inline correspondiente y mantener deshabilitado el botón "Guardar".
- **RF-23 (Ubicuo).** El sistema deberá validar el ID con 11 dígitos sin espacios, fecha YYMMDD válida y no futura, mostrando un mensaje específico según el caso.
- **RF-24 (Evento).** Cuando el usuario salga del campo ID en modo alta y el formato sea válido, el sistema deberá consultar `GET /api/atletas/{id}`; una respuesta `200` deberá mostrar el error inline de ID existente y una `404` no deberá mostrar error.
- **RF-25 (No deseado).** Si la consulta de existencia falla por error de red, entonces el sistema no deberá bloquear el guardado por ese motivo; la decisión final la tomará el backend al guardar.
- **RF-26 (Ubicuo).** El sistema deberá validar nombre y apellidos con longitud 2–50, solo letras (incluidas acentuadas, `ñ` y `ü`) y espacios, aplicando trim.
- **RF-27 (Ubicuo).** El sistema deberá exigir sexo (`M`/`F`), contacto con al menos un dígito y 5–20 caracteres tras trim, y fecha de nacimiento no futura con edad entre 15 y 100 años inclusive.
- **RF-28 (Ubicuo).** El sistema deberá aplicar trim a nombre, apellidos, contacto, categoría y sexo antes de construir el payload.
- **RF-29 (Estado).** Mientras el formulario tenga errores de validación, el sistema deberá mantener deshabilitado el botón "Guardar".
- **RF-30 (No deseado).** Si el backend rechaza la operación, entonces el sistema deberá mostrar el `mensaje` del servidor (o un mensaje genérico en español si no viene), mantener el modal abierto y no mostrar el mensaje de éxito.
- **RF-31 (Ubicuo).** En edición, el sistema deberá mantener el ID en solo lectura y no ejecutar sobre él la validación de formato ni de duplicados; el resto de reglas sí aplican.
- **RF-32 (Ubicuo).** Al editar un atleta con categoría, contacto o sexo en `NULL`, el sistema deberá exigir completar esos campos antes de permitir guardar.

### 5.3 Calidad y verificación

- **RF-33 (Ubicuo).** El sistema deberá incluir tests JUnit 5 que cubran todas las reglas del backend, incluyendo fronteras (nombre 1/2/50/51; contacto 4/5/20/21; ID 10/11/12; edad 14/15/100/101; mes 00/13; día 00/32; 29 de febrero), body malformado, duplicado sin sobrescritura y edición.
- **RF-34 (Ubicuo).** El sistema deberá incluir tests Vitest + RTL que cubran todas las reglas del frontend, el pre-chequeo (200/404/error de red), la visualización del error del servidor, el botón deshabilitado y la edición.
- **RF-35 (Ubicuo).** El sistema deberá pasar `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y los builds de backend y frontend.

## 6. Hallazgos que originan los requisitos (POR QUÉ)

- **La BD no valida la fecha del ID**: la única restricción es `check_id_atleta_numeros` (`^[0-9]{11}$`) y no hay trigger sobre `atleta`; por eso `99999976554` se acepta. La regla debe implementarse en la aplicación (RF-03, RF-04, RF-23).
- **La BD permite `categ_deport` NULL** (una restricción `= ANY(...)` no falla con NULL); con cadena vacía sí falla. El error genérico del ejemplo corresponde a la categoría vacía (RF-06, RF-21, RF-22).
- **El alta no rechaza duplicados**: un ID repetido actualiza el registro existente en lugar de fallar por clave primaria (RF-05, RF-20).
- **El formulario no incluye `categoria` en su motor de validaciones**, por eso se considera válido con categoría vacía (RF-21, RF-22).
- **La validación del ID se limita a longitud y dígitos**, sin interpretar la fecha YYMMDD (RF-02, RF-03, RF-23).
- **La UI marca contacto como opcional pero la BD lo rechaza como cadena vacía** (RF-08, RF-27).
- **No existen validaciones de servidor** en crear/editar (RF-01, RF-14, RF-15, RF-17).
- **No existe `check_atleta_edad`** en la BD pese a que el handler de errores la menciona; la regla de edad 15–100 debe validarse en la aplicación (RF-11).
- **La BD permite `contacto` y `sexo` NULL**, por lo que los atletas heredados pueden no cumplir las nuevas reglas (RF-32).

## 7. Criterios de finalización

1. No se puede guardar un atleta sin categoría: el formulario lo impide y el backend también lo rechaza con mensaje en español.
2. Un ID con 11 dígitos no numéricos, con espacios, con fecha inválida o con fecha futura según la convención es rechazado en frontend y backend.
3. Crear con un ID existente responde `400`, no sobrescribe al atleta y muestra un error claro en español.
4. Contacto vacío o sin ningún dígito se rechaza; contacto válido se guarda correctamente.
5. Nombre/apellidos fuera de 2–50 o con caracteres no permitidos, sexo inválido, edad fuera de 15–100 inclusive y país inexistente son rechazados con mensajes en español.
6. Los espacios al inicio/fin de nombre, apellidos, contacto, categoría y sexo se eliminan antes de guardar.
7. Un body malformado o con tipos inválidos responde `400` en español.
8. El pre-chequeo de ID usa `GET /api/atletas/{id}` (200/404) y no bloquea el guardado ante un error de red.
9. En edición el ID permanece inmutable, se ignora el `numId` del body y se exige completar categoría/contacto/sexo heredados en `NULL`.
10. DELETE queda fuera de alcance; no se modificó la base de datos ni se corrigieron datos existentes de forma automática.
11. Existen y pasan los tests JUnit y Vitest/RTL descritos; `.\mvnw.cmd test`, `npm run test:run`, `npm run lint` y los builds finalizan en verde. Toda la UI y los mensajes están en español.

## 8. Riesgos y notas

- **Convención de siglo y "futuro":** con `YY` → `20YY` si no supera el año actual, y `19YY` en caso contrario, la fecha del ID nunca resulta futura; RF-04 queda como salvaguarda. Consecuencia: `YY` 27–99 se interpretan como 1927–1999 y un ID como `300101` se acepta como 1930, no como 2030.
- **Condición de carrera** en duplicados: el pre-chequeo del frontend es orientativo; la garantía real es el rechazo del backend.
- **Fallo de red en el pre-chequeo:** no bloquea el guardado; el backend sigue siendo la autoridad.
- **Datos heredados:** registros existentes con categoría/contacto/sexo NULL no se corrigen automáticamente; al editarlos se exige completarlos.
- **Zona horaria y reloj:** la validación de "fecha no futura" y el cálculo de edad dependen de la fecha del servidor; un desfase cliente/servidor puede mostrar diferencias.
- **Regresión de tests:** los tests existentes que asumen el alta sin validación o el comportamiento de sobrescritura deben actualizarse para reflejar las nuevas reglas.
- **Trim:** puede alterar los valores mostrados respecto a lo que el usuario escribió, pero garantiza coherencia con la BD.
- **Divergencia app/BD en nombres:** la aplicación puede ser más estricta que la restricción de la BD (p. ej. guiones y apóstrofos); se acepta como política de validación.
