# Spec 10 — Reportes de Competencias

## Contexto y objetivo

La BD ya contiene los datos necesarios para explotar la información deportiva: `atleta.id_pais` y `inscripcion.cant_medallas` permiten construir un medallero por país; `marca` se relaciona con `tipo_prueba`, `competencia` e inscripción, lo que permite obtener el podio por prueba y la evolución de un atleta. Hoy esa información solo puede consultarse manipulando la BD, lo que contradice la constitución, y no existe ningún reporte ni salida en PDF.

**Objetivo:** ofrecer una página `/reportes` de solo lectura con tres reportes —medallero por país, podio por prueba y competencia, y progresión de marcas de un atleta— con filtros en servidor, estados de carga/vacío/error en español y descarga en PDF de todos los resultados filtrados.

**Decisiones acordadas:**
- Una única página `/reportes` con tres pestañas: Medallero, Podio y Progresión.
- Los tres reportes consideran solo competencias en estado "En curso" o "Finalizada".
- Medallero: filtro opcional por competencia ("Todas" por defecto); aparecen todos los países del catálogo, incluidos los de 0 medallas.
- Medallero: se suman las medallas de `cant_medallas` solo de inscripciones cuya competencia esté "En curso" o "Finalizada"; un valor nulo se trata como 0.
- Medallero: orden por medallas descendente y, ante empate, por nombre de país ascendente.
- Podio: competencia obligatoria, elegida entre las "En curso" o "Finalizada".
- Podio: se muestran todas las marcas con puesto entre 1 y 3, sin recortar empates; se agrupan por tipo de prueba.
- Podio: las marcas sin puesto o con puesto fuera de 1–3 quedan excluidas.
- Podio: desempate final por `idMarca` ascendente para garantizar un orden determinista.
- Progresión: atleta y tipo de prueba obligatorios.
- Progresión: orden por fecha de inicio de la competencia ascendente y, ante empate, por fecha de registro ascendente.
- Progresión: menor es mejor en pruebas cuya unidad sea "segundos" o "minutos"; mayor es mejor en "metros" o "puntos".
- Progresión: la variación es la diferencia actual − anterior, con signo y dos decimales.
- Progresión: las marcas heredadas con valor nulo se excluyen porque no permiten calcular variación.
- Cada pestaña ofrece un botón para descargar en PDF el reporte completo filtrado.
- Los filtros y resultados de cada pestaña se conservan al cambiar entre pestañas durante la misma visita.
- Si un selector no tiene opciones, se muestra un mensaje específico y se deshabilita el PDF.
- Los filtros de reporte que referencian una competencia, atleta o tipo de prueba inexistente se tratan como parámetros inválidos (`400`), como excepción documentada al `404` de recursos inexistentes de la constitución y de forma coherente con la spec 09.
- Todo es de solo lectura: no se crean, editan ni eliminan datos.

## Usuarios / actores

Personal del Departamento de Deportes que consulta y difunde resultados deportivos agregados.

## Historias de usuario

- H1: Como gestor quiero ver el medallero por país para conocer qué países obtienen más medallas.
- H2: Como gestor quiero acotar el medallero a una competencia para analizar solo ese evento.
- H3: Como gestor quiero ver el podio de cada prueba de una competencia para consultar los tres primeros puestos.
- H4: Como gestor quiero ver la evolución de las marcas de un atleta en una prueba para saber si mejora.
- H5: Como gestor quiero descargar cada reporte en PDF para compartirlo o archivarlo.
- H6: Como gestor quiero mensajes claros cuando no hay datos o falla la consulta.

## Requisitos funcionales (EARS)

### Backend — Medallero por país

- **RF-01 (Evento).** CUANDO se solicite el medallero sin competencia, EL SISTEMA calculará el reporte sobre todas las competencias en estado "En curso" o "Finalizada".
- **RF-02 (Opcional).** DONDE se envíe `idComp` con un valor no vacío, EL SISTEMA acotará el medallero a esa competencia.
- **RF-03 (Ubicuo).** EL SISTEMA no aplicará filtro de competencia cuando `idComp` falte, esté vacío o contenga solo espacios tras trim.
- **RF-04 (No deseado).** SI `idComp` no está vacío tras trim y no corresponde a una competencia existente, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-05 (No deseado).** SI la competencia indicada no está "En curso" o "Finalizada", ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-06 (Ubicuo).** EL SISTEMA sumará `cant_medallas` de las inscripciones de los atletas de cada país cuya competencia esté "En curso" o "Finalizada", tratando un valor nulo como 0.
- **RF-07 (Ubicuo).** EL SISTEMA incluirá todos los países del catálogo, aunque no tengan medallas, con total 0.
- **RF-08 (Evento).** CUANDO se consulte el medallero, EL SISTEMA devolverá una lista sin paginación con `idPais`, `nombrePais` y `totalMedallas` por país.
- **RF-09 (Ubicuo).** EL SISTEMA ordenará el medallero por `totalMedallas` descendente, luego por `nombrePais` ascendente y luego por `idPais` ascendente, de forma determinista.

### Backend — Podio por prueba y competencia

- **RF-10 (Ubicuo).** EL SISTEMA exigirá `idComp` para generar el podio.
- **RF-11 (No deseado).** SI `idComp` falta, está vacío, no es válido o no corresponde a una competencia existente, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-12 (No deseado).** SI la competencia indicada no está "En curso" o "Finalizada", ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-13 (Ubicuo).** EL SISTEMA incluirá únicamente las marcas de la competencia indicada cuyo puesto esté entre 1 y 3, ambos inclusive.
- **RF-14 (Ubicuo).** EL SISTEMA excluirá las marcas sin puesto o con puesto fuera del rango 1–3.
- **RF-15 (Evento).** CUANDO se consulte el podio, EL SISTEMA devolverá una lista de grupos, uno por tipo de prueba con al menos una marca en podio, con `idTipoPrueba`, `nombrePrueba`, `unidadMedida` y `marcas`.
- **RF-16 (Ubicuo).** EL SISTEMA incluirá por marca `idMarca`, `puesto`, `idAtleta`, `nombreAtleta`, `apellidosAtleta`, `idPais`, `nombrePais`, `valorMarca` y `unidadMedida`.
- **RF-17 (Ubicuo).** EL SISTEMA ordenará los grupos por `nombrePrueba` ascendente y luego por `idTipoPrueba` ascendente.
- **RF-18 (Ubicuo).** EL SISTEMA ordenará las marcas de cada grupo por `puesto` ascendente, luego por `apellidosAtleta` ascendente, luego por `nombreAtleta` ascendente, luego por `idAtleta` ascendente y finalmente por `idMarca` ascendente.
- **RF-19 (Ubicuo).** EL SISTEMA mostrará todas las marcas que compartan un mismo puesto, aunque un grupo supere las tres filas.
- **RF-20 (Ubicuo).** EL SISTEMA devolverá `valorMarca` nulo cuando la marca heredada no tenga valor, sin excluirla del podio.
- **RF-21 (No deseado).** SI la competencia no tiene marcas con puesto 1–3, ENTONCES EL SISTEMA responderá `200` con una lista vacía.

### Backend — Progresión de marcas de un atleta

- **RF-22 (Ubicuo).** EL SISTEMA exigirá `idAtleta` e `idTipoPrueba` para generar la progresión.
- **RF-23 (No deseado).** SI `idAtleta` falta, está vacío o no corresponde a un atleta existente, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-24 (No deseado).** SI `idTipoPrueba` falta, está vacío, no es un entero mayor o igual que 1 o no corresponde a un tipo de prueba existente, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-25 (Ubicuo).** EL SISTEMA incluirá solo las marcas del atleta y tipo de prueba indicados que pertenezcan a competencias "En curso" o "Finalizada" y que tengan `valorMarca` no nulo.
- **RF-26 (Evento).** CUANDO se consulte la progresión, EL SISTEMA devolverá `idAtleta`, `nombreAtleta`, `apellidosAtleta`, `ciAtleta`, `idTipoPrueba`, `nombrePrueba`, `unidadMedida` y una lista de `marcas`.
- **RF-27 (Ubicuo).** EL SISTEMA incluirá por marca `idMarca`, `idComp`, `nombreComp`, `fechaInicioComp`, `fechaRegMarca`, `valorMarca`, `puesto`, `variacion` y `tendencia`.
- **RF-28 (Ubicuo).** EL SISTEMA ordenará las marcas por `fechaInicioComp` ascendente con nulos al final, luego por `fechaRegMarca` ascendente con nulos al final, luego por `idComp` ascendente y luego por `idMarca` ascendente.
- **RF-29 (Ubicuo).** EL SISTEMA mostrará la primera marca con `variacion` nula y `tendencia` "Primera marca".
- **RF-30 (Ubicuo).** EL SISTEMA calculará la variación de cada marca posterior como la diferencia actual − anterior (valor de la marca menos valor de la marca inmediatamente anterior), con signo y dos decimales.
- **RF-31 (Ubicuo).** EL SISTEMA clasificará la tendencia respecto a la marca anterior como "Mejora", "Empeora" o "Igual" según la unidad de medida: menor es mejor para "segundos" y "minutos"; mayor es mejor para "metros" y "puntos"; valores iguales son "Igual".
- **RF-32 (No deseado).** SI el atleta no tiene marcas válidas para la prueba indicada, ENTONCES EL SISTEMA responderá `200` con la lista de marcas vacía.
- **RF-33 (Ubicuo).** EL SISTEMA conservará en la respuesta el puesto nulo de una marca heredada, sin excluirla ni corregirlo.

### Backend — comportamiento común

- **RF-34 (Ubicuo).** EL SISTEMA ofrecerá los reportes como consultas de solo lectura y no permitirá crear, editar ni eliminar datos desde ellos.
- **RF-35 (Ubicuo).** EL SISTEMA ofrecerá consultas de solo lectura para los selectores de competencias elegibles, atletas y tipos de prueba.
- **RF-36 (Ubicuo).** EL SISTEMA responderá errores con JSON `{mensaje}` en español: `400` para parámetros inválidos o inexistentes y `500` genérico para errores inesperados.
- **RF-37 (No deseado).** SI un parámetro de consulta está malformado o tiene un tipo incorrecto, ENTONCES EL SISTEMA responderá `400` con `{mensaje}` en español.
- **RF-38 (Ubicuo).** EL SISTEMA no expondrá stacktraces, SQL ni estructuras internas de persistencia en ninguna respuesta.
- **RF-39 (Ubicuo).** EL SISTEMA devolverá resultados deterministas: dos consultas iguales sobre los mismos datos producirán el mismo orden.
- **RF-40 (Ubicuo).** EL SISTEMA mostrará los datos heredados incoherentes tal cual, sin corregirlos ni recalcularlos automáticamente.

#### Mensajes de error exigidos

- `La competencia es obligatoria.`
- `La competencia indicada no existe.`
- `Solo se pueden generar reportes de competencias en estado "En curso" o "Finalizada".`
- `El atleta es obligatorio.`
- `El atleta indicado no existe.`
- `El tipo de prueba es obligatorio.`
- `El tipo de prueba indicado no existe.`
- `Los parámetros del reporte no son válidos.`
- `No se pudo generar el PDF. Intente nuevamente.`
- `No se pudo conectar con el servidor.`
- `No se pudo completar la consulta. Intente nuevamente.`
- `Ocurrió un error inesperado en el servidor.`

### Frontend — página, pestañas y filtros

- **RF-41 (Evento).** CUANDO el usuario abra `/reportes` desde el enlace "Reportes" del sidebar, EL SISTEMA mostrará las pestañas Medallero, Podio y Progresión, con Medallero activa por defecto.
- **RF-42 (Evento).** CUANDO el usuario abra la pestaña Medallero, EL SISTEMA consultará el reporte sin filtro de competencia (equivalente a "Todas") y mostrará País y Medallas.
- **RF-43 (Evento).** CUANDO el usuario cambie el filtro de competencia del medallero, EL SISTEMA consultará de nuevo; el selector ofrecerá "Todas" y las competencias "En curso" o "Finalizada"; si no hay competencias elegibles, ofrecerá solo "Todas".
- **RF-44 (Estado).** MIENTRAS no se haya elegido una competencia en la pestaña Podio, EL SISTEMA mostrará "Seleccione una competencia para ver el podio." y no consultará el reporte.
- **RF-45 (Evento).** CUANDO el usuario elija una competencia de las ofrecidas en la pestaña Podio (solo "En curso" o "Finalizada"), EL SISTEMA consultará y mostrará una tabla agrupada por prueba con Puesto, Atleta, País, Marca y Unidad.
- **RF-46 (Estado).** MIENTRAS no se hayan elegido atleta y tipo de prueba en la pestaña Progresión, EL SISTEMA mostrará "Seleccione un atleta y una prueba para ver la progresión." y no consultará el reporte.
- **RF-47 (Evento).** CUANDO el usuario elija atleta y tipo de prueba en la pestaña Progresión, EL SISTEMA consultará y mostrará una tabla con Fecha de competencia, Competencia, Valor, Unidad, Puesto, Variación y Tendencia.
- **RF-48 (Ubicuo).** EL SISTEMA ofrecerá el atleta mediante autocompletado por nombre, apellidos o CI y el tipo de prueba mediante un selector de los tipos existentes.
- **RF-49 (Evento).** CUANDO el usuario cambie de pestaña o de filtro antes de que finalice una consulta, EL SISTEMA ignorará las respuestas obsoletas.
- **RF-50 (Evento).** CUANDO el usuario cambie de pestaña y vuelva a una pestaña ya consultada durante la misma visita, EL SISTEMA conservará sus filtros y resultados sin repetir la consulta.
- **RF-51 (No deseado).** SI el selector de Podio no tiene competencias elegibles, o el de Progresión no tiene atletas o tipos de prueba, ENTONCES EL SISTEMA mostrará "No hay competencias disponibles para el podio.", "No hay atletas disponibles." o "No hay tipos de prueba disponibles." según corresponda, no consultará el reporte y deshabilitará el PDF.
- **RF-52 (Estado).** MIENTRAS se ejecute una consulta, EL SISTEMA mostrará "Cargando reporte..."; sin resultados mostrará "No hay países registrados para mostrar en el medallero.", "No hay marcas en el podio para esta competencia." o "No hay marcas registradas para este atleta y prueba." según la pestaña; si falla mostrará un error en español con opción de reintentar.
- **RF-53 (Ubicuo).** EL SISTEMA mostrará las tablas completas sin paginación, con desplazamiento vertical cuando haga falta.
- **RF-54 (Ubicuo).** EL SISTEMA mostrará las fechas en formato `dd/mm/aaaa`, incluidas las fechas ausentes como "—"; los valores numéricos con coma decimal y dos decimales; las medallas como entero; y los valores ausentes como "—".
- **RF-55 (Ubicuo).** EL SISTEMA mostrará toda la interfaz y todos los mensajes en español.

### Frontend — descarga en PDF

- **RF-56 (Evento).** CUANDO el usuario pulse "Descargar PDF" en cualquiera de las tres pestañas, EL SISTEMA generará y descargará un archivo PDF con el reporte completo filtrado.
- **RF-57 (Estado).** MIENTRAS no haya datos, la consulta esté cargando, haya un error o un selector no tenga opciones, EL SISTEMA deshabilitará el botón "Descargar PDF".
- **RF-58 (Ubicuo).** EL SISTEMA incluirá en cada PDF el título del reporte, los filtros aplicados en texto legible, la fecha y hora de generación en formato `dd/mm/aaaa hh:mm` en hora local del usuario, los encabezados de columna y todas las filas filtradas. Los filtros se representarán como "Todas las competencias" o el nombre de la competencia, "Atleta: Nombre Apellidos (CI)" y "Prueba: nombre (unidad)" según la pestaña.
- **RF-59 (Ubicuo).** EL SISTEMA repetirá los encabezados en cada página del PDF y no truncará filas: si no caben, continuará en páginas adicionales.
- **RF-60 (Ubicuo).** EL SISTEMA aplicará en el PDF el mismo formato de fechas, valores, unidades y valores ausentes que en pantalla, incluidas las fechas nulas como "—", y admitirá caracteres acentuados y `ñ`.
- **RF-61 (No deseado).** SI la generación del PDF falla, ENTONCES EL SISTEMA mostrará "No se pudo generar el PDF. Intente nuevamente." y conservará el reporte en pantalla.
- **RF-62 (Ubicuo).** EL SISTEMA no modificará ningún dato al generar o descargar un PDF.

### Calidad, pruebas y verificación

- **RF-63 (Ubicuo).** EL SISTEMA incluirá tests JUnit de cálculo del medallero, agrupación y orden del podio, orden y tendencia de la progresión, validaciones de parámetros y respuestas vacías.
- **RF-64 (Ubicuo).** EL SISTEMA incluirá tests de integración con BD real para suma de medallas por país con países en 0, podio con empates, duplicados y valores nulos, y progresión con fechas nulas o repetidas, ejecutados con rollback.
- **RF-65 (Ubicuo).** EL SISTEMA incluirá tests Vitest + RTL de pestañas, filtros, autocompletado, estados de carga/vacío/error, persistencia entre pestañas, respuestas obsoletas y comportamiento del botón de PDF.
- **RF-66 (Ubicuo).** EL PROYECTO mantendrá `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` en verde, sin modificar la BD ni copiar lógica de `/legacy`.

## Requisitos no funcionales

- Toda la interfaz y los mensajes en español.
- Sin exponer stacktraces, SQL ni detalles internos.
- Resultados deterministas para cualquier filtro.
- Reportes de solo lectura y sin efectos sobre los datos.
- Sin cambios de esquema, datos, triggers ni scripts de BD.
- Los tests de integración se ejecutarán en transacciones con rollback.
- Cobertura de pruebas, lint y build según la constitución.
- El PDF no truncará filas y mantendrá los encabezados en cada página.
- El PDF admitirá caracteres acentuados y `ñ`, y mostrará la fecha de generación en hora local del usuario.
- Los filtros que referencian entidades inexistentes se consideran parámetros inválidos (`400`), no recursos inexistentes.

## Casos límite

- Medallero sin competencias elegibles: todos los países aparecen con 0 medallas.
- Medallero sin países en el catálogo: tabla vacía con "No hay países registrados para mostrar en el medallero."
- Medallero con competencia elegible sin inscripciones: todos los países aparecen con 0.
- `cant_medallas` nulo: suma 0.
- País sin atletas o sin inscripciones: aparece con 0.
- `idComp` vacío o con solo espacios en medallero: no filtra.
- `idComp` inexistente o de competencia "Programada": `400`.
- Podio sin competencias elegibles: selector con "No hay competencias disponibles para el podio.", sin consulta y PDF deshabilitado.
- Podio sin marcas con puesto 1–3: lista vacía en `200` y "No hay marcas en el podio para esta competencia."
- Podio con menos de tres atletas: muestra los existentes.
- Podio con empate en un puesto: muestra todas las marcas empatadas.
- Podio con dos marcas heredadas del mismo atleta y tipo en la misma competencia: se listan ambas y se ordenan por `idMarca`.
- Podio con marca sin puesto: excluida.
- Podio con marca sin valor: incluida, con valor ausente.
- Progresión sin atletas o sin tipos de prueba: mensaje específico, sin consulta y PDF deshabilitado.
- Progresión sin marcas válidas: lista vacía en `200` y "No hay marcas registradas para este atleta y prueba."
- Progresión con una sola marca: "Primera marca" sin variación.
- Progresión con dos valores iguales: variación 0 y tendencia "Igual".
- Prueba en segundos o minutos: bajar el valor es "Mejora".
- Prueba en metros o puntos: subir el valor es "Mejora".
- Marca heredada con valor nulo: excluida de la progresión.
- Competencia sin fecha de inicio o marca sin fecha de registro: se ordenan al final y se muestran como "—".
- Varias marcas del mismo atleta y prueba en la misma competencia por datos heredados: se listan todas y la comparación se hace entre marcas consecutivas.
- Atleta inexistente o `idAtleta` malformado: `400`.
- Tipo de prueba inexistente o no numérico: `400`.
- Parámetro de consulta con tipo incorrecto: `400`.
- Cambio de pestaña o de filtro con consulta pendiente: la respuesta anterior no sobrescribe la pestaña activa.
- Filtros y resultados se conservan al volver a una pestaña durante la misma visita.
- PDF con nombres acentuados o `ñ`: se muestran correctamente.
- PDF con muchas filas: continúa en varias páginas sin truncar.
- PDF sin datos, con consulta en curso, con error o sin opciones en un selector: botón deshabilitado.
- Datos heredados incoherentes: se muestran tal cual, sin corrección automática.

## Fuera de alcance

- Reporte de competencias incompletas (atleta que no finaliza en el tiempo estipulado).
- Otros reportes distintos de medallero, podio y progresión.
- Desglose de medallas por oro, plata y bronce.
- País histórico del atleta en el momento de la competencia: se usa el país actual del atleta.
- Gráficos, rankings generales o comparaciones entre atletas.
- Exportación a CSV, Excel u otros formatos distintos de PDF.
- Envío de reportes por correo electrónico o programación de envíos.
- Edición de datos desde los reportes.
- Paginación en pantalla de los reportes.
- Autenticación, autorización o roles.
- Rediseño visual más allá del necesario para las pestañas y tablas.
- Mejoras de accesibilidad no solicitadas.
- Cambios de esquema, datos, triggers o scripts de BD.
- Copiar lógica de `/legacy`.

## Criterios de finalización

1. `/reportes` está enlazada en el sidebar y ofrece las pestañas Medallero, Podio y Progresión.
2. El medallero suma `cant_medallas` solo de competencias "En curso" o "Finalizada", incluye todos los países del catálogo y ordena por medallas descendente y país ascendente.
3. El filtro de competencia del medallero ofrece "Todas" y las competencias elegibles; un `idComp` inválido o no elegible responde `400`.
4. El podio exige competencia elegible, agrupa por prueba y muestra todas las marcas con puesto 1–3, incluidos empates, con orden determinista que incluye `idMarca`.
5. La progresión exige atleta y tipo de prueba, excluye valores nulos, ordena por fecha de competencia y calcula la variación actual − anterior con signo y la tendencia según la unidad.
6. Los tres reportes devuelven listas completas, sin paginación, con orden determinista y estados vacíos en `200`.
7. Los parámetros ausentes, malformados o inexistentes responden `400` con mensajes en español; los filtros inexistentes se tratan como parámetros inválidos, no como recursos inexistentes.
8. Las tres pestañas muestran estados de carga, vacío y error, ignoran respuestas obsoletas ante cambios de filtro o pestaña, conservan filtros y resultados durante la misma visita y muestran mensajes específicos cuando un selector no tiene opciones.
9. Cada pestaña descarga un PDF con título, filtros en texto legible, fecha y hora local de generación y todas las filas, sin truncar, repitiendo encabezados y con soporte para acentos y `ñ`.
10. El botón de PDF se deshabilita sin datos, durante la carga, ante error o cuando un selector no tiene opciones.
11. Existen y pasan los tests JUnit, de integración y Vitest/RTL descritos, incluidos los de persistencia, respuestas obsoletas y PDF.
12. `npm run lint`, `npm run test:run`, `npm run build`, `.\mvnw.cmd test` y `.\mvnw.cmd package` finalizan en verde; la BD no fue modificada y no se copió lógica de `/legacy`.

## Dudas abiertas

- [NECESITA ACLARACIÓN: ¿el PDF debe incluir un logotipo o encabezado institucional además del título, los filtros y la fecha de generación? Se asume que no hasta confirmación.]
