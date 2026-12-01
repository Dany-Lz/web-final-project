package com.danilocs.web_final_project.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExcepcionesDominioTest {

    @Test
    void validacionConservaElMensajeEnEspanol() {
        ValidacionAtletaException excepcion = new ValidacionAtletaException("El nombre es obligatorio.");

        assertEquals("El nombre es obligatorio.", excepcion.getMessage());
    }

    @Test
    void recursoNoEncontradoConservaElMensajeEnEspanol() {
        RecursoNoEncontradoException excepcion = new RecursoNoEncontradoException("No existe un atleta con ese ID.");

        assertEquals("No existe un atleta con ese ID.", excepcion.getMessage());
    }
}
