---
name: spec-validator
description: Verifica que una implementación cumple todos los requisitos de una spec. Recorre RF por RF y muestra qué test lo cubre y su resultado. Úsala cuando el usuario pida validar una spec.
---

# Validador de specs

Comprueba, RF por RF, si la implementación cumple la spec. Para cada requisito
identifica el test que lo verifica, ejecuta las pruebas y emite un veredicto.
No modifica código ni tests: solo lee, ejecuta y reporta.

## Proceso

1. **Localiza la spec.** Pide al usuario la ruta de la `spec.md`
   (p. ej. `specs/002-gestion-paises/spec.md`). La carpeta contiene también el
   `plan.md` y el `task.md`/`tasks.md`, que puedes leer para mapear RF → tests.
2. **Extrae los RF.** Lee la spec y recoge todos los requisitos funcionales
   (`RF-1`, `RF-2`, …) con una descripción breve de cada uno.
3. **Mapea RF → test.** Para cada RF, busca en el código y en los tests cuál lo
   verifica. Apóyate en:
   - la columna `RF:` de las tareas y la matriz de trazabilidad del `plan.md`;
   - nombres de suites/métodos y comentarios que citen el `RF`;
   - el comportamiento efectivamente probado cuando no haya cita explícita.
   Anota el archivo y el método/caso de test que lo cubre.
4. **Ejecuta los tests.** Corre las suites correspondientes (backend y/o
   frontend) con los comandos del proyecto y captura el resultado. Si necesitas
   aislar, ejecuta por test/método concreto.
   - Backend: `.\mvnw.cmd test` (o `-Dtest=...`).
   - Frontend: `npm run test:run` (o `-- <patrón>`) según `AGENTS.md`.
5. **Genera el informe** en una tabla con estas columnas:

   | RF | Descripción breve | Test que lo cubre (archivo y método) | Resultado |
   |---|---|---|---|
   | RF-01 | … | `ClaseTest#metodo` / `archivo.test.jsx › caso` | PASS/FAIL |

   Si un RF no tiene test que lo cubra, márcalo como `FAIL` e indica
   "Sin test" en la columna del test.
6. **Emite el veredicto** al final:
   - **Spec cumplida** si todos los RF dan `PASS`.
   - **Spec no cumplida** si algún RF da `FAIL`, listando esos RF y el motivo
     (test falla o no existe).

## Reglas

- Recorre **todos** los RF de la spec; ninguno se omite.
- El resultado debe basarse en la **ejecución real** de los tests, no en
  suposiciones.
- Un RF sin test verificable cuenta como `FAIL` ("Sin test").
- No modifiques código, tests, plan ni task; esta skill solo valida y reporta.
- No inventes cobertura: si no puedes confirmar qué test cubre un RF, dilo.
- Idioma del informe: el del proyecto (español).
