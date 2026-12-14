package com.danilocs.web_final_project.exceptions;

import jakarta.validation.ConstraintViolationException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDatabaseErrors(DataIntegrityViolationException ex) {
        Map<String, String> response = new HashMap<>();
        String mensajeLimpio = "Los datos ingresados no cumplen con el formato válido. Revise el campo.";

        // Extraemos la causa más específica (PostgreSQL)
        Throwable cause = ex.getMostSpecificCause();
        if (cause != null && cause.getMessage() != null) {
            String dbMessage = cause.getMessage();

            // Limpiamos el mensaje de PostgreSQL
            if (dbMessage.contains("duplicate key") && dbMessage.contains("atleta_pkey")) {
                mensajeLimpio = "Ya existe un atleta con ese ID.";
            } else if (dbMessage.contains("duplicate key") && dbMessage.contains("pais_pkey")) {
                mensajeLimpio = "Ya existe un país con ese ID.";
            } else if (dbMessage.contains("duplicate key") && dbMessage.contains("ciudad_pkey")) {
                mensajeLimpio = "Ya existe una ciudad con este ID.";
            } else if (dbMessage.contains("duplicate key") && dbMessage.contains("sede_pkey")) {
                mensajeLimpio = mensajeIdDuplicadoSede(dbMessage);
            } else if (dbMessage.contains("duplicate key") && dbMessage.contains("entrenador_pkey")) {
                mensajeLimpio = mensajeCiDuplicadoEntrenador(dbMessage);
            } else if (dbMessage.contains("duplicate key") && dbMessage.contains("competencia_pkey")) {
                mensajeLimpio = "No se pudo generar un código disponible para la competencia.";
            } else if (dbMessage.contains("duplicate key") && dbMessage.contains("inscripcion_pkey")) {
                mensajeLimpio = "Ya existe una inscripción para este atleta en esta competencia.";
            } else if (dbMessage.contains("duplicate key") && dbMessage.contains("marca_pkey")) {
                mensajeLimpio = "No se pudo generar un código disponible para la marca.";
            } else if (dbMessage.contains("marca_tipo_prueba_fkey")) {
                mensajeLimpio = "El tipo de prueba indicado no existe.";
            } else if (dbMessage.contains("marca_id_atleta_id_comp_fkey")) {
                mensajeLimpio = "La inscripción indicada no existe.";
            } else if (dbMessage.contains("inscripcion_ci_entren_fkey")) {
                mensajeLimpio = "El entrenador indicado no existe.";
            } else if (dbMessage.contains("inscripcion_id_atleta_fkey")) {
                mensajeLimpio = "El atleta indicado no existe.";
            } else if (dbMessage.contains("inscripcion_id_comp_fkey")) {
                mensajeLimpio = "La competencia indicada no existe.";
            } else if (dbMessage.contains("tiene inscripciones registradas")) {
                mensajeLimpio = "No se puede eliminar la competencia porque tiene inscripciones registradas.";
            } else if (dbMessage.contains("sede_id_ciudad_fkey")) {
                mensajeLimpio = "No se puede eliminar la ciudad porque tiene sedes asociadas.";
            } else if (dbMessage.contains("competencia_id_sede_fkey")) {
                mensajeLimpio = "No se puede eliminar la sede porque tiene competencias asociadas.";
            } else if (dbMessage.contains("No se puede registrar fecha de fin")) {
                mensajeLimpio = "No se puede registrar fecha de fin real mientras la competencia está \"Programada\".";
            } else if (dbMessage.contains("no puede ser posterior a la fecha de fin prevista de la competencia")) {
                mensajeLimpio = "La fecha de fin real no puede ser posterior a la fecha de fin previsto de la competencia.";
            } else if (dbMessage.contains("no puede ser anterior a la fecha de inicio de la inscripción")) {
                mensajeLimpio = "La fecha de fin real no puede ser anterior a la fecha de inicio de la inscripción.";
            } else if (dbMessage.contains("es anterior al inicio de la competencia")) {
                mensajeLimpio = "La fecha de inicio de la inscripción no puede ser anterior a la fecha de inicio de la competencia.";
            } else if (dbMessage.contains("es posterior a la fecha de fin de la competencia")) {
                mensajeLimpio = "La fecha de inicio de la inscripción no puede ser posterior a la fecha de fin previsto de la competencia.";
            } else if (dbMessage.contains("Para asignar resultado")) {
                mensajeLimpio = "Para asignar resultado \"Ganador\" o \"Finalista\" debe registrar la fecha de fin real.";
            } else if (dbMessage.contains("Solo se permiten inscripciones para competencias PROGRAMADAS")
                    || dbMessage.contains("No se puede inscribir un atleta a una competencia en estado")
                    || dbMessage.contains("No se puede inscribir: la competencia no está en estado Programada.")) {
                mensajeLimpio = "Solo se pueden inscribir atletas en competencias en estado \"Programada\".";
            } else if (dbMessage.contains("violates check constraint")) {
                if (dbMessage.contains("check_competencia_nombre")) {
                    mensajeLimpio = "El nombre de la competencia debe tener entre 1 y 100 caracteres.";
                } else if (dbMessage.contains("check_competencia_fechas")) {
                    mensajeLimpio = "La fecha de fin previsto no puede ser anterior a la fecha de inicio.";
                } else if (dbMessage.contains("check_competencia_estado")) {
                    mensajeLimpio = "El estado indicado no es válido.";
                } else if (dbMessage.contains("check_atleta_contacto")) {
                    mensajeLimpio = "El campo de contacto solo debe contener números, guiones, paréntesis o espacios, y tener entre 5 y 20 caracteres.";
                } else if (dbMessage.contains("check_atleta_edad")) {
                    mensajeLimpio = "La edad debe estar entre 0 y 120 años.";
                } else if (dbMessage.contains("check_id_atleta_numeros")) {
                    mensajeLimpio = "El ID del atleta debe contener exactamente 11 dígitos numéricos.";
                } else if (dbMessage.contains("check_resultado_valido")
                        || dbMessage.contains("check_inscripcion_resultado")) {
                    mensajeLimpio = "El resultado debe ser \"Participante\", \"Finalista\" o \"Ganador\".";
                } else if (dbMessage.contains("check_inscripcion_medallas")) {
                    mensajeLimpio = "La cantidad de medallas debe ser un entero mayor o igual que 0.";
                } else if (dbMessage.contains("check_inscripcion_fechas")) {
                    mensajeLimpio = "La fecha de fin real no puede ser anterior a la fecha de inicio de la inscripción.";
                } else if (dbMessage.contains("check_marca_valor_not_empty")) {
                    mensajeLimpio = "El valor de la marca debe ser un número mayor que 0 con hasta 2 decimales.";
                } else if (dbMessage.contains("check_marca_puesto")) {
                    mensajeLimpio = "El puesto debe ser un entero entre 1 y 999.";
                } else {
                    mensajeLimpio = "Uno de los datos ingresados no es válido según las reglas de la base de datos.";
                }
            }
        }

        response.put("mensaje", mensajeLimpio);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ParametrosInvalidosException.class)
    public ResponseEntity<Map<String, String>> handleParametrosInvalidos(ParametrosInvalidosException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTipoInvalido(MethodArgumentTypeMismatchException ex) {
        return badRequest("El parámetro '" + ex.getName() + "' debe ser un número entero válido.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> handleFaltaParametro(MissingServletRequestParameterException ex) {
        return badRequest("Falta el parámetro obligatorio '" + ex.getParameterName() + "'.");
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, String>> handleValidacionMetodo(HandlerMethodValidationException ex) {
        String mensaje = ex.getParameterValidationResults().stream()
                .flatMap(resultado -> resultado.getResolvableErrors().stream())
                .map(MessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("Los parámetros de la solicitud no son válidos.");
        return badRequest(mensaje);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, String>> handleViolacionRestriccion(ConstraintViolationException ex) {
        String mensaje = ex.getConstraintViolations().stream()
                .map(violacion -> violacion.getMessage())
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("Los parámetros de la solicitud no son válidos.");
        return badRequest(mensaje);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleCuerpoInvalido(MethodArgumentNotValidException ex) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("Los datos de la solicitud no son válidos.");
        return badRequest(mensaje);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, String>> handleAutenticacion(AuthenticationException ex) {
        Map<String, String> response = new HashMap<>();
        response.put("mensaje", "Credenciales inválidas.");
        return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccesoDenegado(AccessDeniedException ex) {
        Map<String, String> response = new HashMap<>();
        response.put("mensaje", "El acceso está denegado.");
        return new ResponseEntity<>(response, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(ValidacionUsuarioException.class)
    public ResponseEntity<Map<String, String>> handleValidacionUsuario(ValidacionUsuarioException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ConflictoUsuarioException.class)
    public ResponseEntity<Map<String, String>> handleConflictoUsuario(ConflictoUsuarioException ex) {
        return conflict(ex.getMessage());
    }

    @ExceptionHandler(ValidacionAtletaException.class)
    public ResponseEntity<Map<String, String>> handleValidacionAtleta(ValidacionAtletaException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ValidacionPaisException.class)
    public ResponseEntity<Map<String, String>> handleValidacionPais(ValidacionPaisException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ValidacionCiudadException.class)
    public ResponseEntity<Map<String, String>> handleValidacionCiudad(ValidacionCiudadException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ValidacionSedeException.class)
    public ResponseEntity<Map<String, String>> handleValidacionSede(ValidacionSedeException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ValidacionEntrenadorException.class)
    public ResponseEntity<Map<String, String>> handleValidacionEntrenador(ValidacionEntrenadorException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ValidacionCompetenciaException.class)
    public ResponseEntity<Map<String, String>> handleValidacionCompetencia(ValidacionCompetenciaException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ValidacionInscripcionException.class)
    public ResponseEntity<Map<String, String>> handleValidacionInscripcion(ValidacionInscripcionException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ValidacionMarcaException.class)
    public ResponseEntity<Map<String, String>> handleValidacionMarca(ValidacionMarcaException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(ValidacionReporteException.class)
    public ResponseEntity<Map<String, String>> handleValidacionReporte(ValidacionReporteException ex) {
        return badRequest(ex.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> handleRecursoNoEncontrado(RecursoNoEncontradoException ex) {
        return notFound(ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleJsonInvalido(HttpMessageNotReadableException ex) {
        return badRequest("El cuerpo de la solicitud no es un JSON válido.");
    }

    // Manejador para cualquier otra excepción (para que nunca se rompa el JSON)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneralErrors(Exception ex) {
        Map<String, String> response = new HashMap<>();
        response.put("mensaje", "Ocurrió un error inesperado en el servidor.");
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private String mensajeIdDuplicadoSede(String dbMessage) {
        Matcher matcher = Pattern.compile("Key \\(id_sede\\)=\\(([^)]+)\\)").matcher(dbMessage);
        if (matcher.find()) {
            return "Ya existe una sede con el ID " + matcher.group(1) + ".";
        }
        return "Ya existe una sede con este ID.";
    }

    private String mensajeCiDuplicadoEntrenador(String dbMessage) {
        Matcher matcher = Pattern.compile("Key \\(ci_entren\\)=\\(([^)]+)\\)").matcher(dbMessage);
        if (matcher.find()) {
            return "Ya existe un entrenador con el CI " + matcher.group(1) + ".";
        }
        return "Ya existe un entrenador con este CI.";
    }

    private ResponseEntity<Map<String, String>> badRequest(String mensaje) {
        Map<String, String> response = new HashMap<>();
        response.put("mensaje", mensaje);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<Map<String, String>> notFound(String mensaje) {
        Map<String, String> response = new HashMap<>();
        response.put("mensaje", mensaje);
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    private ResponseEntity<Map<String, String>> conflict(String mensaje) {
        Map<String, String> response = new HashMap<>();
        response.put("mensaje", mensaje);
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

}
