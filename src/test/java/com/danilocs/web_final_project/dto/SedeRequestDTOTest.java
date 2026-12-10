package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SedeRequestDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    private static final String JSON_COMPLETO = """
            {
              "id": "ESTX",
              "nombre": "Estadio de Prueba",
              "idCiudad": "HAB"
            }
            """;

    @Test
    void deserializaElJsonDeEjemplo() throws Exception {
        SedeRequestDTO dto = objectMapper.readValue(JSON_COMPLETO, SedeRequestDTO.class);

        assertEquals("ESTX", dto.id());
        assertEquals("Estadio de Prueba", dto.nombre());
        assertEquals("HAB", dto.idCiudad());
    }

    @Test
    void toleraPropiedadesDesconocidasEnElBody() throws Exception {
        String jsonConExtra = JSON_COMPLETO.replace(
                "\"nombre\": \"Estadio de Prueba\",",
                "\"nombre\": \"Estadio de Prueba\", \"campoExtra\": 123,");

        SedeRequestDTO dto = objectMapper.readValue(jsonConExtra, SedeRequestDTO.class);

        assertEquals("Estadio de Prueba", dto.nombre());
    }

    @Test
    void idEsOpcionalParaPoderIgnorarloEnEdicion() throws Exception {
        String jsonSinId = JSON_COMPLETO.replace("\"id\": \"ESTX\",", "");

        SedeRequestDTO dto = objectMapper.readValue(jsonSinId, SedeRequestDTO.class);

        assertNull(dto.id());
    }
}
