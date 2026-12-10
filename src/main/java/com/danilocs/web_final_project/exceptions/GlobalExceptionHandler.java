package com.danilocs.web_final_project.exceptions;

import jakarta.validation.ConstraintViolationException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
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
            } else if (dbMessage.contains("sede_id_ciudad_fkey")) {
                mensajeLimpio = "No se puede eliminar la ciudad porque tiene sedes asociadas.";
            } else if (dbMessage.contains("competencia_id_sede_fkey")) {
                mensajeLimpio = "No se puede eliminar la sede porque tiene competencias asociadas.";
            } else if (dbMessage.contains("violates check constraint")) {
                if (dbMessage.contains("check_atleta_contacto")) {
                    mensajeLimpio = "El campo de contacto solo debe contener números, guiones, paréntesis o espacios, y tener entre 5 y 20 caracteres.";
                } else if (dbMessage.contains("check_atleta_edad")) {
                    mensajeLimpio = "La edad debe estar entre 0 y 120 años.";
                } else if (dbMessage.contains("check_id_atleta_numeros")) {
                    mensajeLimpio = "El ID del atleta debe contener exactamente 11 dígitos numéricos.";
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
}
