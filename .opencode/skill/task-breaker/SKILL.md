---
name: task-breaker
description: Divide un plan técnico en tareas de menos de 30 minutos, respetando el formato del task.md existente en el proyecto. Úsala cuando el usuario pida crear el task.md de una spec.
---

# Descomponedor de tareas

Convierte un plan técnico en una lista de tareas pequeñas y verificables. Cada
tarea debe poder completarse en menos de 30 minutos. No escribe código: solo el
`task.md`.

## Proceso

1. **Localiza el plan.** Pide al usuario la ruta del `plan.md` generado por
   `spec-planner` (p. ej. `specs/002-.../plan.md`). La carpeta de ese plan es la
   carpeta de destino del `task.md` (o `tasks.md`).
2. **Lee el contexto.** Lee el `plan.md` y, si existe, la `spec.md` de la misma
   carpeta para conocer los `RF` y los criterios de aceptación.
3. **Usa un task de referencia.** Busca un `task.md`/`tasks.md` de una spec
   anterior en `specs/` y analiza su formato: encabezados de fase, numeración
   (`T01`, `T02`, …), checkboxes, cómo indica los `RF` y cómo redacta
   `Hecho cuando:`.
4. **Genera el `task.md`** en la carpeta del plan, en el formato canónico de
   abajo (agrupado por fases y con el `RF` en línea separada).
5. **Pide aprobación** al terminar.

## Formato canónico

Usa el formato más reciente del proyecto: tareas agrupadas por fases y `RF` en
línea separada.

```markdown
# Tareas — <NN> <nombre de la spec>

Cada tarea indica los RF que cubre y su criterio verificable.

## Fase 0 — <nombre de la fase>

- [ ] **T01 — <título corto>**
  RF: RF-xx, RF-yy
  Hecho cuando: <criterio verificable>.

- [ ] **T02 — <título corto>**
  RF: RF-zz
  Hecho cuando: <criterio verificable>.

## Fase 1 — <nombre de la fase>
...
```

Reglas del formato:
- Cada tarea empieza con checkbox: `- [ ] **TNN — título**`.
- La línea inmediatamente siguiente es `RF: ...` (en línea separada, no en el
  título).
- Después, `Hecho cuando: ...` con un criterio verificable.
- Las tareas se **agrupan en fases** con encabezados `## Fase N — ...`
  (contrato/modelo, repositorio, servicio, validación, controlador, cliente API,
  componentes, tests, verificación), igual que los `tasks.md` del proyecto.

## Reglas de cada tarea

- **Una sola acción.** Si mezcla dos acciones, se divide en dos.
- **Título corto** y concreto.
- **Indica el `RF`** que cubre en su propia línea (todos los que apliquen).
- Incluye una línea **`Hecho cuando:`** con un criterio verificable (tests que
  pasan, compilación, respuesta HTTP concreta, etc.).
- Debe caber en **menos de 30 minutos**; si no, dividir.
- Ordena por **dependencia lógica**: modelo/entidad → repositorio → servicio →
  validación → controlador → cliente API → componentes → tests → verificación.
- Usa **checkboxes `- [ ]`** para el seguimiento.

## Reglas

- No escribas código ni modifiques el plan o la spec; solo el `task.md`.
- Toda tarea lleva al menos un `RF` y una condición `Hecho cuando:`.
- Divide cualquier tarea que supere los 30 minutos.
- Respeta la separación por fases y el formato canónico de arriba.
- Idioma del archivo: el del proyecto (español).
