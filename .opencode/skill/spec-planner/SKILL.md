---
name: spec-planner
description: Genera un plan técnico (plan.md) a partir de una spec aprobada, respetando la estructura de los planes existentes en el proyecto. Úsala cuando el usuario pida planificar la implementación de una spec.
---

# Planificador de specs

Convierte una spec aprobada en un plan técnico ejecutable. El plan describe
CÓMO se implementa; la spec sigue siendo la fuente del QUÉ. Nunca escribe
código ni modifica la spec.

## Proceso

1. **Localiza la spec.** Pide al usuario el número o la ruta de la spec
   (p. ej. `specs/002-gestion-paises/spec.md`). Si solo da el número, resuélvela
   dentro de `specs/`; si hay ambigüedad, pregunta.
2. **Lee el contexto.** Lee la `spec.md` y `AGENTS.md` (stack, comandos,
   estructura y reglas). Lee también `docs/constitution.md` si existe, porque el
   plan debe respetarla explícitamente.
3. **Usa un plan de referencia.** Busca un `plan.md` de una spec anterior en
   `specs/` y analiza su estructura: secciones, nivel de detalle, formato de
   tablas, uso de `RF` y estilo. Confírmalo con el usuario si hay varios
   candidatos. Ese plan es la plantilla a replicar.
4. **Genera el `plan.md`** en la carpeta de la spec actual (misma estructura
   que la referencia, adaptada a los requisitos de la spec nueva).
5. **Incluye siempre una matriz de trazabilidad** que mapee cada `RF`
   (`RF-1`, `RF-2`, …) a la parte del plan que lo cubre (módulo, archivo o
   test).
6. **Pide aprobación** al terminar. No pases a implementar sin ella.

## Estructura de referencia

Si el plan de referencia no existe o no define secciones, usa esta estructura,
que refleja los planes del proyecto:

1. Resumen y principios (incluye el cumplimiento de la constitución).
2. Módulos afectados y responsabilidades (backend y frontend, en tablas con
   columna `RF`).
3. Modelo de datos y contratos (esquema sin cambios, DTOs, API, orden de
   validación).
4. Decisiones justificadas y alternativas descartadas (tabla `#`/Decisión/
   Alternativa/Justificación).
5. Estrategia de tests (backend JUnit, frontend Vitest + RTL, verificación).
6. Matriz de trazabilidad `RF` → módulo/test (obligatoria).
7. Orden de implementación por fases.
8. Riesgos y supuestos.

Adapta las secciones al plan de referencia real si difiere.

## Reglas

- No escribas código, solo el plan técnico: módulos, archivos, contratos,
  decisiones, tests y orden de trabajo.
- Todo `RF` de la spec debe aparecer en la matriz de trazabilidad; ninguno
  puede quedar sin cobertura.
- Respeta la constitución y `AGENTS.md`: stack, rutas `/api/...`, validación en
  servidor, contrato de errores, BD intocable, tests y comandos de verificación.
- No propongas cambios de esquema ni de datos de la BD.
- Idioma del plan: el del proyecto y la spec (español).
