package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CiudadRequestDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    private static final String JSON_COMPLETO = """
            {
              "id": "BOG",
              "nombre": "Bogotá",
              "idPais": "COL"
            }
            """;

    @Test
    void deserializaElJsonDeEjemplo() throws Exception {
        CiudadRequestDTO dto = objectMapper.readValue(JSON_COMPLETO, CiudadRequestDTO.class);

        assertEquals("BOG", dto.id());
        assertEquals("Bogotá", dto.nombre());
        assertEquals("COL", dto.idPais());
    }

    @Test
    void toleraPropiedadesDesconocidasEnElBody() throws Exception {
        String jsonConExtra = JSON_COMPLETO.replace(
                "\"nombre\": \"Bogotá\",",
                "\"nombre\": \"Bogotá\", \"campoExtra\": 123,");

        CiudadRequestDTO dto = objectMapper.readValue(jsonConExtra, CiudadRequestDTO.class);

        assertEquals("Bogotá", dto.nombre());
    }

    @Test
    void idEsOpcionalParaPoderIgnorarloEnEdicion() throws Exception {
        String jsonSinId = JSON_COMPLETO.replace("\"id\": \"BOG\",", "");

        CiudadRequestDTO dto = objectMapper.readValue(jsonSinId, CiudadRequestDTO.class);

        assertNull(dto.id());
    }
}
