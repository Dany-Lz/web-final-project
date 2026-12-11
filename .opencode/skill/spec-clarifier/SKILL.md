---
name: spec-clarifier
description: Revisa una especificación existente (spec.md) para detectar ambigüedades, contradicciones y casos límite no cubiertos. Úsala cuando el usuario pida clarificar o revisar una spec.
---

# Clarificador de specs

Audita antes de tocar nada. Lee una spec ya redactada, devuelve un informe de
problemas y luego hace preguntas para resolverlos. La spec no se modifica salvo
que el usuario acepte explícitamente aplicar los cambios derivados de sus
respuestas.

## Proceso

1. **Localiza la spec.** Pide al usuario la ruta de la carpeta de la spec a
   revisar. Si no la indica, lista `specs/` y usa la más reciente (mayor número
   de prefijo o fecha de modificación más alta), confirmándolo con el usuario
   antes de continuar.
2. **Lee el contexto.** Lee `spec.md` de esa carpeta y
   `docs/constitution.md`. Si existen `plan.md` y `tasks.md` (o `task.md`) en la
   misma carpeta, léelos también para entender el contexto y no señalar como
   ambigüedad algo que el plan ya resuelve.
3. **Analiza** requisito a requisito (`RF-*`) y sección a sección, buscando los
   cuatro tipos de problema descritos abajo. Cita siempre el `RF` afectado.
4. **Emite el informe** con el formato indicado, numerado y concreto.
5. **Pregunta para resolver.** Tras el informe, formula preguntas para resolver
   los hallazgos, **una en una** (espera la respuesta antes de la siguiente) y
   **máximo 7**. Prioriza en este orden:
   1. conflictos con la constitución,
   2. contradicciones entre requisitos,
   3. ambigüedades,
   4. casos límite ausentes.
   Las preguntas deben ser concretas y cerradas. Si no hay hallazgos, no
   preguntes nada.
6. **Ofrece aplicar los cambios.** Al terminar las respuestas, pregunta
   explícitamente si desea aplicar a `spec.md` los cambios derivados de ellas.
   Solo si acepta, edita las secciones afectadas; si rechaza, deja únicamente el
   informe y las respuestas. Nunca modifiques la spec sin esa aceptación.

## Formato del informe

Cuatro secciones obligatorias, cada hallazgo numerado y con el `RF` (o sección)
citado. Si una sección no tiene hallazgos, escribir "Sin hallazgos".

### (a) Ambigüedades

Frases no medibles o sujetas a interpretación: adjetivos sin umbral ("rápido",
"intuitivo", "adecuado"), "debería" sin condición, requisitos sin criterio
verificable, referencias vagas ("los datos", "según corresponda", "etc.") y
patrones EARS mal formados o mezclados.

### (b) Contradicciones entre requisitos

Requisitos incompatibles entre sí: mismo comportamiento con códigos o mensajes
distintos, orden de validación que se pisa, sección "Incluido" que choca con
"Fuera de alcance", o un `RF` que contradice una decisión previa.

### (c) Casos límite ausentes

Situaciones que la spec debería cubrir y no cubre: valores `null`/vacíos,
duplicados, concurrencia, límites de longitud/rango, fallos de red, recursos
inexistentes, parámetros fuera de rango, permisos o estados no contemplados.

### (d) Conflictos con la constitución

Puntos donde la spec contradice `docs/constitution.md` (stack, idioma, BD
intocable, validación en backend, contrato de errores, tests obligatorios,
límites, etc.).

## Reglas

- Cada hallazgo es una frase concreta y verificable; nada de "revisar la
  sección X" sin decir qué falla.
- Numera los hallazgos de forma continua y cita el `RF` afectado.
- En el informe no incluyas soluciones, redacciones alternativas ni código; las
  preguntas del paso 5 buscan las respuestas, no proponer la redacción.
- No modifiques la spec si el usuario no acepta aplicar los cambios.
- Idioma del informe y de las preguntas: el de la spec y la constitución
  (español en este proyecto).
