# AGENTS.md

**Dominio:** Gestión de Competencias de **Atletismo**.
**Stack:** Spring Boot (Java 23) + React 19 (Vite) + PostgreSQL.
**Idioma:** Todo el código, UI y mensajes de error en **español**.

## Estructura de Carpetas
- `/src`: Backend (Spring Boot).
- `/frontend`: Frontend (React/Vite).
- `/database`: Script de la base de datos.
- `/specs`: Especificaciones SDD. **Fuente de la verdad. Lee la spec antes de programar.**
- `/legacy`: Código viejo (NetBeans). Solo referencia, **NO copiar lógica** (el modelo cambió).
- `/docs`: Enunciado y requisitos del proyecto.

## Comandos Esenciales
**Backend (raíz):**
- Ejecutar: `.\mvnw.cmd spring-boot:run` (Puerto 8080)
- Tests: `.\mvnw.cmd test`

**Frontend (carpeta `frontend/`):**
- Ejecutar: `npm run dev` (Puerto 5173)
- Tests: `npm run test`

## Base de Datos y Reglas de Negocio
- **BD ya existe y está en uso.** NO ejecutes scripts de creación/restauración.
- `database/ScriptDB.sql` es texto plano (Plain SQL). **Úsalo solo como referencia** para leer tablas y triggers.
- **Reglas clave:** Edad calculada desde `fecha_nacimiento` (no existe columna `edad`). Inscripciones solo si la competencia está "Programada". Marcas dependen de un nomenclador `tipo_prueba`. Para mas información consultar el enunciado `/docs/Enunciado.md`

## Notas de Arquitectura
- **Backend:** Entidades mapeadas con `@Table`/`@Column` (snake_case). `GlobalExceptionHandler` convierte errores de BD en JSON 400.
- **Frontend:** Rutas relativas `/api/...` (Vite hace proxy al 8080). 
- **Testing:** JUnit 5 en Backend (en `src/test/...`). Vitest + RTL en Frontend (archivos `.test.jsx` junto al componente).