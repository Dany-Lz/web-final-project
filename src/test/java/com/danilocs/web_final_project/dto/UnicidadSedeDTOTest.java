package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnicidadSedeDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @Test
    void exponeYSerializaElResultadoDeUnicidad() {
        UnicidadSedeDTO existe = new UnicidadSedeDTO(true);
        UnicidadSedeDTO libre = new UnicidadSedeDTO(false);

        assertTrue(existe.existe());
        assertFalse(libre.existe());
        assertTrue(objectMapper.writeValueAsString(existe).contains("\"existe\":true"));
        assertTrue(objectMapper.writeValueAsString(libre).contains("\"existe\":false"));
    }
}
