# Spec 11 — Seguridad, autenticación y roles

## Contexto y objetivo

El sistema de gestión de competencias de atletismo expone hoy todos sus módulos sin autenticación ni control de acceso: cualquier persona que conozca la aplicación puede consultar y modificar atletas, competencias, inscripciones, marcas y datos de apoyo. Esto impide cumplir los requisitos de seguridad del proyecto y no distingue entre quién solo consulta información y quién administra las cuentas.

**Objetivo:** incorporar autenticación y autorización por roles para que solo las personas con una cuenta activa accedan al sistema, de modo que un consultor solo lea, un organizador gestione los datos deportivos y un administrador controle además las cuentas de usuario.

## Usuarios / actores

- **Consultor:** persona que necesita consultar la información y los reportes sin modificar datos.
- **Organizador:** persona del Departamento de Deportes que gestiona atletas, competencias, inscripciones, marcas y datos de apoyo.
- **Administrador:** persona que, además de gestionar los datos deportivos, crea y administra las cuentas de usuario y sus roles.

## Historias de usuario

- H1: Como usuario quiero iniciar sesión con mis credenciales para acceder al sistema de forma segura.
- H2: Como usuario quiero que mi sesión se cierre tras un periodo de inactividad para evitar accesos no autorizados.
- H3: Como consultor quiero consultar datos y reportes sin poder modificarlos.
- H4: Como organizador quiero crear, editar y eliminar datos deportivos para mantener la información al día.
- H5: Como administrador quiero crear cuentas y asignar roles para controlar quién puede hacer cada cosa.
- H6: Como administrador quiero desactivar cuentas y resetear contraseñas para retirar accesos sin perder el historial.
- H7: Como usuario quiero cambiar mi propia contraseña para mantener mi cuenta protegida.

## Requisitos funcionales (criterios de aceptación en EARS)

### Autenticación y sesión

- **RF-01 (Ubicuo).** EL SISTEMA exigirá una sesión autenticada para acceder a cualquier módulo distinto del inicio de sesión.
- **RF-02 (Evento).** CUANDO se envíen credenciales válidas de una cuenta activa, EL SISTEMA iniciará la sesión y aplicará el rol de esa cuenta.
- **RF-03 (No deseado).** SI las credenciales son inválidas, la cuenta no existe o la cuenta está inactiva, ENTONCES EL SISTEMA mostrará un mensaje genérico de credenciales inválidas y no iniciará sesión.
- **RF-04 (Ubicuo).** EL SISTEMA no revelará en el mensaje de error si el usuario existe o si la cuenta está inactiva.
- **RF-05 (Evento).** CUANDO el usuario cierre sesión, EL SISTEMA finalizará la sesión y mostrará el inicio de sesión.
- **RF-06 (Estado).** MIENTRAS no exista una sesión válida, EL SISTEMA redirigirá al inicio de sesión cualquier intento de acceder a un módulo protegido.
- **RF-07 (Estado).** MIENTRAS la sesión esté activa, EL SISTEMA permitirá navegar por los módulos permitidos sin volver a solicitar credenciales.
- **RF-08 (Evento).** CUANDO transcurran 30 minutos sin actividad del usuario, EL SISTEMA cerrará la sesión.
- **RF-09 (No deseado).** SI la sesión expira, ENTONCES EL SISTEMA llevará al inicio de sesión e informará que debe autenticarse de nuevo.
- **RF-10 (Ubicuo).** EL SISTEMA considerará actividad a cualquier interacción del usuario con la aplicación.
- **RF-11 (No deseado).** SI el usuario intenta una acción no permitida por su rol, ENTONCES EL SISTEMA denegará el acceso y no ejecutará la acción.

### Roles y permisos

- **RF-12 (Ubicuo).** EL SISTEMA tendrá exactamente los roles `CONSULTOR`, `ORGANIZADOR` y `ADMINISTRADOR`.
- **RF-13 (Ubicuo).** `CONSULTOR` podrá consultar datos y descargar reportes, pero no crear, editar ni eliminar.
- **RF-14 (Ubicuo).** `ORGANIZADOR` podrá consultar datos, crear, editar y eliminar datos deportivos, y descargar reportes.
- **RF-15 (Ubicuo).** `ADMINISTRADOR` podrá realizar todas las acciones de `ORGANIZADOR` y además gestionar cuentas de usuario.
- **RF-16 (No deseado).** SI `CONSULTOR` intenta crear, editar o eliminar datos, ENTONCES EL SISTEMA rechazará la acción sin modificar ningún dato.
- **RF-17 (No deseado).** SI `ORGANIZADOR` intenta acceder a la gestión de cuentas, ENTONCES EL SISTEMA rechazará la acción.
- **RF-18 (Ubicuo).** EL SISTEMA mostrará en la interfaz solo las acciones permitidas para el rol de la sesión.

### Gestión de cuentas

- **RF-19 (Ubicuo).** Solo `ADMINISTRADOR` podrá crear cuentas de usuario.
- **RF-20 (Ubicuo).** EL SISTEMA no ofrecerá registro público de cuentas.
- **RF-21 (Ubicuo).** EL SISTEMA exigirá para cada cuenta un usuario único, un correo electrónico único y una contraseña de al menos 8 caracteres.
- **RF-22 (No deseado).** SI el nombre de usuario o el correo ya existen (comparación sin distinguir mayúsculas ni espacios exteriores), ENTONCES EL SISTEMA rechazará la creación e informará del conflicto.
- **RF-23 (No deseado).** SI el correo electrónico no tiene un formato válido, ENTONCES EL SISTEMA rechazará la creación de la cuenta.
- **RF-24 (Evento).** CUANDO `ADMINISTRADOR` cree una cuenta con datos válidos, EL SISTEMA la creará activa con el rol elegido.
- **RF-25 (Evento).** CUANDO `ADMINISTRADOR` cambie el rol de una cuenta, EL SISTEMA aplicará el nuevo rol desde la siguiente acción del usuario afectado.
- **RF-26 (Evento).** CUANDO `ADMINISTRADOR` desactive una cuenta, EL SISTEMA impedirá su acceso de inmediato.
- **RF-27 (Evento).** CUANDO `ADMINISTRADOR` reactive una cuenta, EL SISTEMA permitirá su acceso.
- **RF-28 (No deseado).** SI `ADMINISTRADOR` intenta desactivar su propia cuenta, ENTONCES EL SISTEMA lo impedirá.
- **RF-29 (No deseado).** SI una acción deja el sistema sin ningún `ADMINISTRADOR` activo, ENTONCES EL SISTEMA la impedirá.
- **RF-30 (Ubicuo).** EL SISTEMA no eliminará cuentas de usuario; solo las desactivará.
- **RF-31 (Evento).** CUANDO `ADMINISTRADOR` consulte las cuentas, EL SISTEMA mostrará usuario, correo, rol y estado, sin mostrar contraseñas.
- **RF-32 (Evento).** CUANDO `ADMINISTRADOR` resetee la contraseña de una cuenta, EL SISTEMA la actualizará y no la mostrará en claro.
- **RF-33 (Evento).** CUANDO un usuario autenticado cambie su propia contraseña, EL SISTEMA exigirá la contraseña actual y que la nueva tenga al menos 8 caracteres.
- **RF-34 (No deseado).** SI la contraseña actual no coincide, ENTONCES EL SISTEMA rechazará el cambio.
- **RF-35 (No deseado).** SI la nueva contraseña tiene menos de 8 caracteres, ENTONCES EL SISTEMA rechazará el cambio.

### Administrador inicial

- **RF-36 (Evento).** CUANDO el sistema arranque, existan las credenciales externas del administrador inicial y no exista ningún administrador, EL SISTEMA creará una cuenta `ADMINISTRADOR` activa.
- **RF-37 (No deseado).** SI las credenciales externas del administrador inicial no están definidas o ya existe un administrador, ENTONCES EL SISTEMA no creará una cuenta nueva.
- **RF-38 (Ubicuo).** EL SISTEMA no incluirá en el repositorio las credenciales del administrador inicial.
- **RF-39 (No deseado).** SI no hay credenciales externas ni administrador existente, ENTONCES EL SISTEMA registrará una advertencia y no permitirá la gestión de cuentas hasta que se configure.

### Errores y mensajes

- **RF-40 (No deseado).** SI se accede a un módulo protegido sin sesión válida, ENTONCES EL SISTEMA responderá que no está autenticado y redirigirá al inicio de sesión.
- **RF-41 (No deseado).** SI el rol de la sesión no permite la acción, ENTONCES EL SISTEMA responderá que el acceso está denegado y mostrará la página de acceso denegado.
- **RF-42 (Ubicuo).** EL SISTEMA mostrará toda la interfaz y todos los mensajes en español.
- **RF-43 (Ubicuo).** EL SISTEMA no expondrá stacktraces, sentencias SQL ni detalles internos en ninguna respuesta.

### Calidad y verificación

- **RF-44 (Ubicuo).** EL SISTEMA incluirá pruebas de inicio de sesión, expiración de sesión, permisos por rol, gestión de cuentas y cambio de contraseña.
- **RF-45 (Ubicuo).** EL SISTEMA incluirá una prueba de que el administrador inicial se crea una sola vez y solo cuando corresponde.
- **RF-46 (Ubicuo).** EL PROYECTO mantendrá el lint, las pruebas y los builds de backend y frontend en verde.

## Requisitos no funcionales

- Toda la interfaz y los mensajes en español.
- Las contraseñas nunca se almacenan ni se muestran en texto plano.
- Ningún secreto (contraseña de base de datos, clave de firma, credenciales del administrador inicial) se versiona en el repositorio.
- Las operaciones de creación, cambio de rol, activación/desactivación y reseteo son atómicas: o se completan o no cambian nada.
- Ninguna respuesta expone stacktraces, SQL ni estructuras internas de persistencia.
- La expiración por inactividad es de 30 minutos y se aplica a todos los módulos.
- No se modifican las tablas existentes de la base de datos.
- Cobertura de pruebas, lint y build según la constitución.

## Casos límite

- Inicio de sesión con usuario inexistente, contraseña incorrecta o cuenta inactiva: mismo mensaje genérico, sin iniciar sesión.
- Inicio de sesión con usuario o contraseña vacíos: se rechaza con el mensaje genérico.
- Sesión inactiva exactamente 30 minutos: se considera expirada.
- Actividad antes de los 30 minutos: reinicia el contador de inactividad.
- Acción del usuario justo al expirar la sesión: se trata como sesión expirada y se redirige al inicio de sesión.
- `CONSULTOR` intentando crear, editar o eliminar: acceso denegado.
- `ORGANIZADOR` intentando entrar a la gestión de cuentas: acceso denegado.
- Creación de cuenta con usuario duplicado, incluida diferencia de mayúsculas o espacios exteriores: conflicto.
- Creación de cuenta con correo duplicado, incluida diferencia de mayúsculas o espacios exteriores: conflicto.
- Creación de cuenta con correo sin formato válido: rechazo.
- Creación de cuenta con contraseña de menos de 8 caracteres: rechazo.
- Desactivación de la propia cuenta: impedida.
- Desactivación o cambio de rol del único administrador activo: impedido.
- Reseteo de contraseña por el administrador: la nueva contraseña se usa en el siguiente inicio de sesión; la sesión activa del afectado no se cierra.
- Cambio de la propia contraseña: la sesión actual continúa activa.
- Arranque con las credenciales externas definidas y sin administrador: se crea un administrador.
- Arranque con las credenciales externas definidas y con un administrador existente: no se crea otro.
- Arranque sin credenciales externas y sin administrador: advertencia y sin gestión de cuentas disponible.
- Usuario desactivado con una sesión abierta: su siguiente acción se rechaza.
- Cambio de rol con una sesión abierta: su siguiente acción ya usa el nuevo rol.
- Cuenta inexistente al consultar, cambiar rol, cambiar estado o resetear contraseña: se informa que no existe.
- Cuerpo de solicitud nulo, malformado o con tipos incorrectos: se rechaza sin cambios.

## Fuera de alcance

- Autorregistro público de cuentas.
- Recuperación de contraseña por correo o preguntas de seguridad.
- Bloqueo de cuentas por intentos fallidos.
- Auditoría de accesos o historial de cambios de cuentas.
- Gestión de sesiones concurrentes, “recordarme” o cierre remoto de sesiones.
- Implementación de reportes y de notificaciones por correo; se tratan en specs posteriores.
- Internacionalización de la interfaz; se trata en una spec posterior.
- Cambios en las tablas, datos, triggers o scripts existentes de la base de datos.

## Criterios de finalización

1. Un usuario sin sesión no puede acceder a ningún módulo distinto del inicio de sesión.
2. Un usuario con credenciales válidas y cuenta activa inicia sesión y ve solo las acciones de su rol.
3. La sesión se cierra tras 30 minutos sin actividad y al cerrar sesión manualmente.
4. `CONSULTOR` puede consultar y descargar reportes, pero recibe acceso denegado al intentar escribir.
5. `ORGANIZADOR` puede gestionar los datos deportivos, pero recibe acceso denegado en la gestión de cuentas.
6. `ADMINISTRADOR` crea cuentas, cambia roles, activa/desactiva y resetea contraseñas; no puede desactivarse a sí mismo ni dejar el sistema sin administrador activo.
7. El administrador inicial se crea una sola vez a partir de credenciales externas y nunca se versionan en el repositorio.
8. Las contraseñas se almacenan de forma no legible y nunca se muestran en las respuestas.
9. Los errores de autenticación y autorización se informan en español, sin stacktraces ni SQL.
10. Existen y pasan las pruebas de login, sesión, roles, cuentas, contraseñas y administrador inicial.
11. Lint, pruebas y builds de backend y frontend finalizan correctamente.
12. No se modificaron las tablas existentes ni se copió lógica de `/legacy`.

## Dudas abiertas

- Ninguna. Las credenciales concretas del administrador inicial se proporcionan mediante configuración externa y no forman parte de esta spec.
