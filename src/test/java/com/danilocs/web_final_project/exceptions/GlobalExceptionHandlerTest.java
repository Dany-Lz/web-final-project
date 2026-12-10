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
    void validacionSedeResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionSede(
                new ValidacionSedeException("El nombre de la sede es obligatorio."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El nombre de la sede es obligatorio.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void duplicadoDeSedeResponde400ConElIdEnElMensaje() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("duplicate key value violates unique constraint \"sede_pkey\"\n"
                        + "  Detail: Key (id_sede)=(ESTX) already exists."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("Ya existe una sede con el ID ESTX.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void borradoDeSedeBloqueadoPorCompetenciasResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo borrar",
                new RuntimeException(
                        "update or delete on table \"sede\" violates foreign key constraint "
                                + "\"competencia_id_sede_fkey\" on table \"competencia\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("No se puede eliminar la sede porque tiene competencias asociadas.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void sedeInexistenteResponde404ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleRecursoNoEncontrado(
                new RecursoNoEncontradoException("No existe una sede con el ID ESTX."));

        assertEquals(HttpStatus.NOT_FOUND, respuesta.getStatusCode());
        assertEquals("No existe una sede con el ID ESTX.",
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
