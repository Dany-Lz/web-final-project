package com.danilocs.web_final_project.exceptions;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void validacionCiudadResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionCiudad(
                new ValidacionCiudadException("El nombre de la ciudad es obligatorio."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El nombre de la ciudad es obligatorio.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void duplicadoDeCiudadResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("duplicate key value violates unique constraint \"ciudad_pkey\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("Ya existe una ciudad con este ID.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void borradoBloqueadoPorSedesResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo borrar",
                new RuntimeException(
                        "update or delete on table \"ciudad\" violates foreign key constraint "
                                + "\"sede_id_ciudad_fkey\" on table \"sede\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("No se puede eliminar la ciudad porque tiene sedes asociadas.",
                respuesta.getBody().get("mensaje"));
    }
}
