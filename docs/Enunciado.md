## Proyecto: Gestión de competencias de atletismo

# En el Departamento de Deportes de una organización se desea controlar la gestión de competencias de atletismo que se llevan a cabo en distintas sedes.

# De cada atleta se conocen:
- nombre y apellidos
- número de identificación
- fecha de nacimiento
- sexo
- categoría deportiva (Principiante, Amateur, Profesional)
- número de contacto

**Un atleta puede participar en varias competencias, y una competencia puede contar con varios atletas**

# De cada competencia se conoce:
- nombre
- fecha de inicio
- fecha de fin
- sede, única dentro de una ciudad específica
- ciudad
- estado (Programada, En curso, Finalizada)

**La participación de un atleta en un período de tiempo determinado constituye una Inscripción**

# De cada inscripción se conoce:
- fecha de inicio
- fecha de fin
- resultado (Ganador, Finalista, Participante)
- número de medallas obtenidas
- entrenador asignado al atleta, o si no tiene uno

**Para saber el rendimiento del atleta, existe un registro de las marcas obtenidas y el puesto alcanzado**

# De cada entrenador se conoce:
- número de identidad (CI)
- nombre y apellidos
- dirección particular

# Otras reglas del negocio
- Se consideran competiciones incompletas aquellas donde un atleta no finaliza la competencia en el tiempo estipulado (posible reporte).
- Un entrenador no tiene atleta fijo, pero dentro de una competencia, el atleta solo puede ser acompañado por un solo entrenador.
- Cuando una competencia se programe, automáticamente su estado pasa a ser "Programada".
- No permitir inscribir a un atleta en una competencia que no esté en estado "Programada".
- Cuando se elimina un atleta del sistema se eliminen también todas sus inscripciones.
- No se debe asignar una fecha de fin a una inscripción si su competencia no está en estado "En curso" o "Finalizda" y dicha fecha no puede ser posterior a la fecha de fin de la competencia.