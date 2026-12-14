# Constitución del Proyecto

1. **Stack backend:** Spring Boot 4.1.2 + Java 23 (el `pom.xml` fija 21 por compatibilidad de Spring Boot) + Maven Wrapper; JPA sobre PostgreSQL existente.
2. **Stack frontend:** React 19 + Vite; toda llamada al backend por rutas relativas `/api/...` (proxy a 8080).
3. **Idioma:** código, commits, mensajes del backend y PDF en español; la UI del frontend se ofrece en español (por defecto) e inglés (i18n solo frontend).
4. **Specs primero:** `/specs` es la fuente de verdad; no se programa funcionalidad sin spec aprobada.
5. **BD intocable:** `database/ScriptDB.sql` solo referencia de lectura; prohibido ejecutar creación/restauración/alteración.
6. **Reglas de negocio en backend:** validar en servidor (edad desde `fecha_nacimiento`, inscripción solo si competencia "Programada", etc.), no solo en la UI.
7. **Errores:** `GlobalExceptionHandler` responde JSON en español con el código HTTP adecuado: `400` para validación/conflictos, `404` para recursos inexistentes y `204` para borrados exitosos; nunca exponer stacktraces ni SQL.
8. **Tests obligatorios:** JUnit 5 en backend y Vitest + RTL en frontend; cada regla de negocio nueva lleva su test.
9. **Verificación:** `.\mvnw.cmd test` y `npm run test:run` en verde antes de integrar.
10. **Calidad:** `npm run lint` sin errores y build de backend/frontend correcto antes de dar por terminada una tarea.
11. **Límites:** no copiar lógica de `/legacy`, no commitear secretos y no hacer commits sin pedido explícito.
