package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CiudadResponseDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @Test
    void serializaElContratoPlanoEsperado() {
        String json = objectMapper.writeValueAsString(
                new CiudadResponseDTO("BOG", "Bogotá", "COL", "Colombia"));

        assertTrue(json.contains("\"id\":\"BOG\""));
        assertTrue(json.contains("\"nombre\":\"Bogotá\""));
        assertTrue(json.contains("\"idPais\":\"COL\""));
        assertTrue(json.contains("\"nombrePais\":\"Colombia\""));
    }

    @Test
    void exponeLosValoresDelRecord() {
        CiudadResponseDTO dto = new CiudadResponseDTO("BOG", "Bogotá", "COL", "Colombia");

        assertEquals("BOG", dto.id());
        assertEquals("Bogotá", dto.nombre());
        assertEquals("COL", dto.idPais());
        assertEquals("Colombia", dto.nombrePais());
    }
}
