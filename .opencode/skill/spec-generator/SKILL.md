---
name: spec-generator
description: Usa esta skill cuando el usuario pida crear, redactar o revisar una especificación (spec) de una funcionalidad. Guía una entrevista de requisitos y produce un spec.md siguiendo la plantilla del equipo.
---

# Generador de specs

Convierte una idea vaga en una especificación acordada. La spec es el
contrato: si algo no está aquí, no se implementa.

## Entrevista de requisitos (fase principal)

La entrevista es la fase de mayor impacto en la calidad de la spec. Su objetivo
es reducir la incertidumbre sobre el QUÉ y el POR QUÉ, no completar un
cuestionario.

- **Una en una.** Haz una sola pregunta por llamada a `question` y espera la
  respuesta antes de continuar.
- **Usa la herramienta `question`.** Formula cada pregunta con `question`,
  enviando un único elemento en `questions`. Ofrece **2–4 opciones concretas**
  con etiqueta y descripción; no agregues "Otro", porque la herramienta ya
  permite una respuesta personalizada. Si la pregunta es abierta, propone
  opciones tentativas y deja que el usuario escriba la suya.
- **Hasta 10 preguntas.** Ese es el techo, no una cuota: si la incertidumbre
  relevante ya está resuelta, termina antes.
- **Prioriza** las preguntas cuya respuesta cambie lo que hay que construir:
  alcance, actores, flujo principal, estados, errores, casos límite y qué
  queda fuera. Descarta las que tengan una respuesta obvia por defecto.
- **Repregunta** si la respuesta es ambigua o incompleta; no asumas.
- **Cierra con un resumen** de lo acordado y pide confirmación antes de
  redactar la spec.
- **No propongas soluciones técnicas.** Si el usuario pregunta "¿cómo lo
  harías?", redirige al QUÉ.

## Proceso

1. **Lee el contexto.** `docs/constitution.md` si existe, y las specs previas
   de `specs/` para respetar convenciones y no contradecir lo ya acordado.
2. **Entrevista al usuario.** Usa la herramienta `question` para cada
   pregunta; no la escribas solo como texto. Sigue la sección "Entrevista de
   requisitos".
3. **Confirma el resumen.** Antes de escribir, presenta lo que entendiste y
   espera la confirmación del usuario.
4. **Elige el número.** Mira `specs/` y usa el siguiente libre con **dos
   dígitos**: `specs/NN-<nombre-en-kebab-case>/spec.md` (p. ej.
   `06-entrenadores`).
5. **Redacta** usando `spec-template.md` de esta skill, sin saltarte
   secciones. Criterios de aceptación **siempre en notación EARS**, numerados
   como RF-1, RF-2, … Cada requisito debe ser verificable: si no se te ocurre
   cómo comprobarlo, está mal escrito.
6. **Marca lo que no sepas** como `[NECESITA ACLARACIÓN: pregunta concreta]`.
   Nunca rellenes un hueco inventando: un hueco visible es información,
   una suposición silenciosa es deuda.
7. **Pide aprobación explícita** al terminar. No pases al plan ni escribas
   código hasta tenerla.

## Reglas

- La spec describe **QUÉ** y **POR QUÉ**. Prohibido incluir stack, arquitectura,
  nombres de archivos, esquemas de datos, algoritmos o firmas de funciones:
  eso va en el plan.
- Incluye **siempre** la sección "Fuera de alcance". Es la que evita que la
  funcionalidad crezca sola.
- Un requisito, una frase. Si necesitas un "y" para unir dos comportamientos,
  son dos requisitos.
- Sin adjetivos no medibles: "rápido", "intuitivo", "robusto" no son
  requisitos. Escribe el umbral o no lo escribas.
- Idioma: el de la constitución del proyecto. Si no la hay, el del usuario.

## Notación EARS

Cinco patrones. Elige el que corresponda, no mezcles:

| Patrón | Forma | Cuándo |
|---|---|---|
| Ubicuo | EL SISTEMA \<hará\> | siempre cierto |
| Dirigido por evento | CUANDO \<disparador\>, EL SISTEMA \<hará\> | responde a algo |
| Estado | MIENTRAS \<estado\>, EL SISTEMA \<hará\> | durante una condición |
| Opcional | DONDE \<característica\>, EL SISTEMA \<hará\> | solo si está presente |
| No deseado | SI \<condición\>, ENTONCES EL SISTEMA \<hará\> | errores y casos límite |

Ejemplo bien escrito:

> RF-4: SI el nombre ya existe (comparación ignorando mayúsculas y espacios
> exteriores), ENTONCES EL SISTEMA no creará un duplicado e informará del
> conflicto (salida 1).

Mal escrito, para contrastar:

> ~~RF-4: El sistema debe manejar bien los duplicados y ser rápido.~~
> Sin patrón EARS, sin criterio verificable, dos ideas en una frase y un
> adjetivo no medible.

## Al revisar una spec existente

Si el usuario pide revisar en vez de crear, no reescribas: **detecta y lista**,
numerado, en cuatro bloques — (1) ambigüedades, (2) contradicciones entre
requisitos, (3) casos límite no cubiertos, (4) conflictos con la constitución.
No propongas soluciones hasta que te lo pidan.
