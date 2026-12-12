---
name: task-implementer
description: Implementa una o más tareas de un task.md (o una fase completa), siguiendo la spec y el plan, con tests primero. Úsala cuando el usuario pida implementar tareas o una fase específica.
---

# Implementador de tareas

Implementa una o más tareas de un `task.md` —o una fase completa—, guiándose por
su spec y su plan, con tests primero cuando el proyecto use TDD. Al terminar la
selección solicitada, se detiene.

## Proceso

1. **Identifica la selección.** Pide al usuario la ruta del `task.md` e indica
   qué implementar. Puede pedir:
   - **Una tarea:** p. ej. `T3`.
   - **Varias tareas:** p. ej. `T3, T5` o `T3-T5` (rango).
   - **Una fase completa:** p. ej. `Fase 2` (todas sus tareas en orden).
   Resuelve la selección a la lista concreta de tareas del archivo, respetando su
   orden de aparición. Confirma la lista si hay ambigüedad.
2. **Lee el contexto.** Lee la `spec.md`, el `plan.md` y el `task.md` de la misma
   carpeta. Revisa también `AGENTS.md` y `docs/constitution.md` para respetar
   stack, comandos, idioma y reglas.
3. **Procesa cada tarea en orden.** Para cada una de la selección:
   1. Localiza su línea `RF:` y su criterio `Hecho cuando:`.
   2. **Verifica si aplica TDD.** Si el proyecto usa tests primero (lo indiquen
      `AGENTS.md`, la constitución o la propia tarea), escribe **antes** el test
      que comprueba el criterio. Si no aplica, indica por qué y continúa.
   3. **Ejecuta los tests** y muestra el resultado (el test nuevo debe fallar si
      es TDD).
   4. **Implementa** el código mínimo necesario para cumplir el criterio y pasar
      el test, sin tocar nada fuera del alcance de la tarea.
   5. **Vuelve a ejecutar los tests** y muestra el resultado final. Si fallan, no
      marques la tarea como completada y detente.
   6. **Marca la tarea** en el `task.md` cambiando `- [ ]` por `- [x]`.
4. **Detente siempre** al terminar la selección solicitada. No implementes
   tareas fuera de lo pedido (ni la siguiente, ni el resto de la fase si solo se
   pidieron tareas sueltas). Al finalizar, pregunta explícitamente si desea
   continuar:
   - si se pidió una **fase**, ofrece la **siguiente fase**;
   - si se pidieron **tareas**, ofrece la **siguiente tarea** (o el resto del
     rango/fase);
   - si no quedan tareas pendientes, informa que se completó el `task.md`/fase.
   No continúes hasta recibir una respuesta afirmativa explícita, aunque queden
   tareas obvias.

## Reglas

- Implementa exactamente lo solicitado: una tarea, varias o una fase. Nada de
  adelantar tareas no incluidas en la selección.
- Detente siempre al terminar la selección y pregunta si continuar con la
  siguiente tarea, tareas o fase; no encadenes trabajo sin confirmación.
- Respeta el orden de dependencia del `task.md`; si una tarea depende de otra no
  solicitada, avísalo antes de continuar.
- Tests primero si el proyecto es TDD; el test debe reflejar el criterio de la
  tarea, no inventar requisitos.
- No modifiques el esquema ni los datos de la BD (constitución art. 5).
- Código, UI y mensajes en español; errores con el contrato `{mensaje}`
  (constitución arts. 3 y 7).
- Usa los comandos de test del proyecto (`.\mvnw.cmd test` en backend;
  `npm run test:run`/`npm run test` en frontend, según `AGENTS.md`).
- Cambia solo los checkboxes de las tareas implementadas; no reescribas el
  `task.md` ni marques tareas que no se completaron.
- No marques `- [x]` si los tests no están en verde.
- No hagas commits salvo pedido explícito.
