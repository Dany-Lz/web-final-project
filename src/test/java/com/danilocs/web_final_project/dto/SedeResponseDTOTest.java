package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SedeResponseDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @Test
    void serializaElContratoPlanoEsperado() {
        String json = objectMapper.writeValueAsString(
                new SedeResponseDTO("ESTX", "Estadio de Prueba", "HAB", "La Habana", "Cuba"));

        assertTrue(json.contains("\"id\":\"ESTX\""));
        assertTrue(json.contains("\"nombre\":\"Estadio de Prueba\""));
        assertTrue(json.contains("\"idCiudad\":\"HAB\""));
        assertTrue(json.contains("\"nombreCiudad\":\"La Habana\""));
        assertTrue(json.contains("\"nombrePais\":\"Cuba\""));
    }

    @Test
    void exponeLosValoresDelRecord() {
        SedeResponseDTO dto = new SedeResponseDTO("ESTX", "Estadio de Prueba", "HAB", "La Habana", "Cuba");

        assertEquals("ESTX", dto.id());
        assertEquals("Estadio de Prueba", dto.nombre());
        assertEquals("HAB", dto.idCiudad());
        assertEquals("La Habana", dto.nombreCiudad());
        assertEquals("Cuba", dto.nombrePais());
    }
}
