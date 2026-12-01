# Sistema de Gestión de Competencias de Atletismo

Aplicación web full-stack diseñada para la administración de competencias de atletismo, atletas, marcas, inscripciones y entrenadores.

## Tecnologías Utilizadas

*   **Backend:** Java 23, Spring Boot, Spring Data JPA, PostgreSQL.
*   **Frontend:** React 19, Vite, React Router 7, CSS Puro.
*   **Metodología:** Spec-Driven Development (SDD).
*   **Testing:** JUnit 5 (Backend), Vitest + React Testing Library (Frontend).
*   **Control de versiones:** Git y GitHub.

## Requisitos Previos

*   Java JDK 23
*   PostgreSQL (con la base de datos `GestionCompetencia` creada y ejecutándose)
*   Node.js y npm
*   Maven (o usar el wrapper `mvnw` incluido en el proyecto)

## Guía de Instalación y Ejecución desde Cero

### Paso 1: Configurar la Base de Datos
1. Cree una base de datos llamada `GestionCompetencia` en PostgreSQL.
2. **Nota sobre el script:** El archivo `database/ScriptDB.sql` es un volcado en **texto plano (Plain SQL)**.
3. Para restaurarlo, abra la **Query Tool** de pgAdmin sobre la base de datos vacía, copie todo el contenido del archivo `.sql` y ejecútelo. (Alternativamente, use `psql -U postgres -d GestionCompetencia -f database/ScriptDB.sql`).
4. Verifique en pgAdmin que las tablas, triggers y datos se hayan creado correctamente.

### Paso 2: Ejecutar el Backend (Spring Boot)
1. Abra la carpeta raíz del proyecto en su IDE (NetBeans, IntelliJ, etc.).
2. Edite `src/main/resources/application.properties` con sus credenciales locales de PostgreSQL.
3. Ejecute la aplicación:
   ```bash
   ./mvnw spring-boot:run

La API estará disponible en http://localhost:8080.

### Paso 3: Ejecutar el Frontend (React)
1. Abra una terminal y navegue a la carpeta frontend/.
2. Instale las dependencias:
    ```bash
    npm install
3. Inicie el servidor de desarrollo:

    ```bash
    npm run dev

La interfaz estará disponible en http://localhost:5173.

## Ejecución de Tests
El proyecto cuenta con pruebas automatizadas tanto en el backend como en el frontend:

- Backend (JUnit 5):

    ```bash
    ./mvnw test

- Frontend (Vitest):

    ```bash
    cd frontend
    npm run test       # Modo watch (desarrollo)
    npm run test:run   # Ejecución única (útil para verificar antes de un commit)


## Estructura del Proyecto (SDD)
El proyecto sigue una arquitectura guiada por especificaciones (Spec-Driven Development).

- specs/: Especificaciones en Markdown. Es la fuente de la verdad para el desarrollo.
- legacy/: Código del proyecto anterior (NetBeans). Solo referencia histórica, no se compila.
- src/: Código Backend (Spring Boot).
- frontend/: Código Frontend (React).
- docs/: Documentación, enunciados y scripts de BD.
- database/: Script de creación de la BD (texto plano).

## Documentación de la API (Endpoints Principales)
La API REST devuelve JSON. El frontend consume rutas relativas (/api/...) a través del proxy de Vite.

### Atletas (/api/atletas)
| Método |	Ruta |	Descripción | Body (JSON) |
| :--- | :--- | :--- | :--- |
GET	| /api/atletas |	Lista todos los atletas |	- |
GET |	/api/atletas/{id} |	Obtiene un atleta por ID |	- |
POST |	/api/atletas |	Crea un nuevo atleta |	{ "numId": "12345678901", "nombre": "Juan", "apellidos": "Perez", "fechaNacimiento": "2000-01-01", "sexo": "M", "categoria": "Amateur", "pais": { "id": "CUB" } } |
PUT |	/api/atletas/{id} |	Modifica un atleta |	Mismo JSON que en POST |
DELETE |	/api/atletas/{id} |	Elimina un atleta |	- |

## Países (/api/paises)
Método |	Ruta |	Descripción |
:--- | :--- | :--- |
GET |	/api/paises |	Lista todos los países |
POST |	/api/paises |	Crea un país |
PUT |	/api/paises/{id} |	Modifica un país |
DELETE |	/api/paises/{id} |	Elimina un país |

(Nota: Las entidades Competencia, Marca, Sede y Entrenador siguen el mismo patrón REST, pero están en desarrollo actualmente).

## Arquitectura y Buenas Prácticas
- Backend:
    - Entidades JPA con mapeo explícito (@Table, @Column).
    - Manejo global de errores con @ControllerAdvice (GlobalExceptionHandler), que transforma las violaciones de restricciones de la BD en respuestas JSON 400 Bad Request.
    - Lógica de negocio centralizada en la capa de Servicios.

- Frontend:
    - Rutas relativas para evitar problemas de CORS.
    - Validación de formularios en tiempo real (UX) y validación de integridad en el Backend.
    - Uso de Hooks personalizados (ej. useDebounce para búsquedas).