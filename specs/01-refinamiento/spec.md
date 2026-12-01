# Especificación de Refinamiento 01 — Paginación del listado de atletas

## 1. Contexto y problema (POR QUÉ)

- El listado de atletas (`frontend/src/pages/ListadoAtletas.jsx`) descarga **todos** los atletas y los pagina solo de forma visual: los botones 1/2/3 no tienen efecto real.
- El backend (`GET /api/atletas`) no ofrece paginación ni búsqueda; devuelve la lista completa, lo que no escala con el volumen de datos.
- La búsqueda actual filtra solo en el cliente sobre el conjunto completo; con paginación real en servidor quedaría limitada a la página visible.
- No existe un contrato de paginación estable, ni manejo explícito de parámetros inválidos (hoy un tipo inválido caería en un 500 genérico).
- La UI no distingue "sin resultados" de "error" y los controles no reflejan el estado real.

## 2. Objetivo (QUÉ)

Implementar paginación real en el backend (10 registros por página, orden estable por apellidos/nombre, búsqueda en servidor) y adaptar el frontend para consumir los metadatos de paginación, sincronizar la página con la búsqueda y las mutaciones, y mejorar estados de carga/error. Se exige contrato de API estable, respuestas 400 en español y pruebas automatizadas.

## 3. Decisiones y supuestos

- `page` en la API es **base 0** (convención de paginación) y la UI muestra el número de página al usuario como `page + 1`.
- Tamaño de página fijo en la UI: **10**. El backend admite `size` opcional con rango 1–100 y valor por defecto 10, pero la UI no ofrece selector.
- Parámetros del endpoint: `page` (entero ≥ 0, por defecto 0), `size` (entero 1–100, por defecto 10), `busqueda` (texto opcional).
- El contrato de respuesta es un DTO con: `content`, `page`, `size`, `totalElements`, `totalPages`.
- La búsqueda en servidor es insensible a mayúsculas/minúsculas y acentos, y aplica sobre nombre, apellidos y nombre del país.
- Se conserva el debounce de búsqueda actual (500 ms).
- El orden es determinista para que la paginación sea consistente entre páginas.

## 4. Alcance

### 4.1 Incluido

- Paginación y búsqueda en servidor en el endpoint de atletas.
- Contrato de respuesta estable y validación de parámetros con 400 en español.
- Paginación funcional en el frontend (números, anterior/siguiente, indicador de registros).
- Sincronización de la página con la búsqueda y con crear/editar/eliminar.
- Estados de carga y error diferenciados del estado vacío.
- Eliminación de la paginación visual falsa.
- Tests JUnit (backend) y Vitest + RTL (frontend) de lo anterior.
- Reparación de `frontend/package.json` para habilitar dev/build/lint/test.

### 4.2 Fuera de alcance

- Cambios de esquema, datos, triggers o scripts de base de datos (la BD es intocable).
- Selector configurable de tamaño de página (queda fijo en 10).
- Mejoras de accesibilidad (`aria-*`, navegación por teclado) — explícitamente no incluidas.
- Paginación o búsqueda en otras entidades (competencias, inscripciones, entrenadores, marcas).
- Autenticación, autorización o roles.
- Rediseño visual o cambios de estilos más allá de los controles de paginación necesarios.
- Reglas de negocio de inscripción, competencias o marcas.
- Copiar lógica de `/legacy`.
- Refactors generales no relacionados con el listado de atletas.

## 5. Requisitos funcionales (EARS)

### 5.1 Backend — paginación, filtrado y contrato

- **RF-01 (Evento).** Cuando el cliente invoque `GET /api/atletas`, el sistema deberá devolver una única página de atletas junto con los metadatos `content`, `page`, `size`, `totalElements` y `totalPages`.
- **RF-02 (Ubicuo).** El sistema deberá usar un tamaño de página por defecto de 10 cuando no se envíe `size`.
- **RF-03 (Opción).** Donde se envíe `size`, el sistema deberá aceptar únicamente valores enteros entre 1 y 100; valores fuera de ese rango serán inválidos.
- **RF-04 (Ubicuo).** El sistema deberá ordenar los atletas por apellidos y luego por nombre, ambos en orden ascendente, de forma determinista entre páginas.
- **RF-05 (Evento).** Cuando se envíe `busqueda` con texto no vacío, el sistema deberá filtrar los atletas cuyo nombre, apellidos o nombre del país coincidan, sin distinguir mayúsculas/minúsculas ni acentos.
- **RF-06 (Ubicuo).** El sistema deberá calcular `totalElements` y `totalPages` sobre el conjunto filtrado completo, no sobre la página devuelta.
- **RF-07 (Ubicuo).** El sistema deberá interpretar `page` como índice base 0 y usar 0 cuando no se envíe.
- **RF-08 (No deseado).** Si `page` es negativo o no numérico, o si `size` no es numérico o está fuera de 1–100, entonces el sistema deberá responder `400` con un JSON que contenga el campo `mensaje` en español.
- **RF-09 (No deseado).** Si `page` es mayor o igual que `totalPages`, entonces el sistema deberá responder `200` con `content` vacío y los metadatos `totalElements`/`totalPages` reales del conjunto filtrado.
- **RF-10 (Estado).** Mientras no existan atletas que cumplan el filtro, el sistema deberá devolver `content` vacío, `totalElements` igual a 0 y `totalPages` igual a 0.
- **RF-11 (Ubicuo).** El sistema no deberá exponer estructuras internas de persistencia, stacktraces ni sentencias SQL en ninguna respuesta.
- **RF-12 (Evento).** Cuando ocurra un error de validación de parámetros, el `GlobalExceptionHandler` deberá producir el JSON de error en español con el campo `mensaje`.

### 5.2 Frontend — paginación funcional y sincronización

- **RF-13 (Evento).** Cuando el usuario abra el listado de atletas, el sistema deberá solicitar la primera página (índice 0) con 10 registros.
- **RF-14 (Ubicuo).** El sistema deberá mostrar un indicador con el rango visible y el total, con el formato "Mostrando X–Y de Z".
- **RF-15 (Ubicuo).** El sistema deberá mostrar controles de "anterior", "siguiente" y números de página derivados de `totalPages`.
- **RF-16 (Estado).** Mientras esté en la primera página, el sistema deberá deshabilitar "anterior"; mientras esté en la última página, deberá deshabilitar "siguiente".
- **RF-17 (Evento).** Cuando el usuario cambie de página, el sistema deberá solicitar esa página conservando la búsqueda activa.
- **RF-18 (Evento).** Cuando el usuario modifique el texto de búsqueda (tras el debounce), el sistema deberá reiniciar a la página 0 y consultar al servidor con el filtro aplicado.
- **RF-19 (Evento).** Cuando se cree, edite o elimine un atleta, el sistema deberá recargar la página actual conservando la búsqueda activa.
- **RF-20 (No deseado).** Si tras una eliminación la página actual queda vacía y no es la primera, entonces el sistema deberá navegar a la página anterior y recargarla.
- **RF-21 (Estado).** Mientras se ejecuta una consulta, el sistema deberá mostrar un estado de carga y deshabilitar los controles de paginación.
- **RF-22 (No deseado).** Si la consulta al servidor falla, entonces el sistema deberá mostrar un mensaje de error en español, distinto del estado "sin resultados".
- **RF-23 (Estado).** Mientras no haya resultados para la búsqueda, el sistema deberá mostrar "No se encontraron atletas", un total de 0 y no habilitar controles de página.
- **RF-24 (Ubicuo).** El sistema deberá eliminar los botones de paginación estáticos y reflejar únicamente datos reales del servidor.

### 5.3 Calidad y verificación

- **RF-25 (Ubicuo).** El sistema deberá incluir tests JUnit 5 del endpoint que cubran: página por defecto, validación de `size`, filtrado por búsqueda, página fuera de rango, `page` inválido, orden por apellidos/nombre y serie de metadatos.
- **RF-26 (Ubicuo).** El sistema deberá incluir tests Vitest + RTL que cubran: indicador de rango, navegación entre páginas, deshabilitado de anterior/siguiente en límites, reinicio de página al buscar, recarga tras mutación, retroceso al eliminar el último elemento y diferenciación entre error y vacío.
- **RF-27 (Ubicuo).** El proyecto frontend deberá tener un `package.json` válido, con un único bloque `scripts` que incluya `dev`, `build`, `lint`, `test`, `test:run` y `test:coverage`, de modo que las herramientas de la constitución puedan ejecutarse.

## 6. Detalles técnicos detectados (obligatorios)

- **`frontend/package.json` inválido:** existe un segundo bloque `scripts` pegado tras `devDependencies` sin coma, lo que invalida el JSON y rompe `npm run *`. Debe corregirse (RF-27) antes de poder cumplir los criterios de tests/lint.
- **Manejo de errores:** el handler genérico actual devuelve 500; deben agregarse manejadores para parámetros inválidos que respondan 400 con `mensaje` en español (RF-08, RF-12).
- **Cobertura actual:** no hay tests de frontend y el backend solo tiene `contextLoads`; las pruebas exigidas deben crearse (RF-25, RF-26).
- **Sin N+1:** la consulta paginada con filtro por país debe resolverse en una sola consulta efectiva (consideración de rendimiento, sin cambiar el contrato).

## 7. Criterios de finalización

1. `GET /api/atletas` devuelve el DTO `content/page/size/totalElements/totalPages`, con 10 por defecto y orden apellidos+nombres ascendente.
2. La búsqueda por nombre/apellidos/país se resuelve en servidor, insensible a mayúsculas y acentos, y los totales reflejan el conjunto filtrado.
3. `page`/`size` inválidos responden 400 en español; página fuera de rango responde 200 con `content` vacío y totales reales; sin coincidencias devuelve totales en 0.
4. El listado muestra paginación real (números, anterior/siguiente, "Mostrando X–Y de Z"), con botones deshabilitados en los límites y sin botones estáticos.
5. Cambiar la búsqueda reinicia a la página 1; crear/editar/eliminar recarga la página actual; borrar el último elemento de la última página navega a la anterior.
6. Durante la carga se muestra estado y se deshabilitan controles; un error se muestra en español y se distingue de "No se encontraron atletas".
7. Existen y pasan los tests JUnit y Vitest/RTL descritos en RF-25 y RF-26.
8. `frontend/package.json` es JSON válido y `npm run lint`, `npm run test:run` y los builds de backend/frontend finalizan correctamente; `.\mvnw.cmd test` en verde.
9. No se modificó la base de datos ni se copió lógica de `/legacy`; toda la UI y los mensajes están en español.

## 8. Riesgos y notas

- El orden por apellidos/nombre debe definir el tratamiento de valores nulos (se propone tratarlos como cadena vacía para un orden estable).
- La normalización de acentos en servidor debe replicar el comportamiento de `frontend/src/utils/textUtils.js` para no alterar resultados esperados.
- Los datos de prueba deben permitir verificar más de una página (más de 10 atletas) sin alterar la BD.
