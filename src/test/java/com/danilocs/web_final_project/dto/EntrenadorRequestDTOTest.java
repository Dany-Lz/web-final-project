package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EntrenadorRequestDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    private static final String JSON_COMPLETO = """
            {
              "ci": "75031000001",
              "nombre": "Roberto",
              "apellidos": "García Martínez",
              "direccion": "Calle 1 No. 123, La Habana"
            }
            """;

    @Test
    void deserializaElJsonDeEjemplo() throws Exception {
        EntrenadorRequestDTO dto = objectMapper.readValue(JSON_COMPLETO, EntrenadorRequestDTO.class);

        assertEquals("75031000001", dto.ci());
        assertEquals("Roberto", dto.nombre());
        assertEquals("García Martínez", dto.apellidos());
        assertEquals("Calle 1 No. 123, La Habana", dto.direccion());
    }

    @Test
    void toleraPropiedadesDesconocidasEnElBody() throws Exception {
        String jsonConExtra = JSON_COMPLETO.replace(
                "\"nombre\": \"Roberto\",",
                "\"nombre\": \"Roberto\", \"campoExtra\": 123,");

        EntrenadorRequestDTO dto = objectMapper.readValue(jsonConExtra, EntrenadorRequestDTO.class);

        assertEquals("Roberto", dto.nombre());
    }

    @Test
    void ciEsOpcionalParaPoderIgnorarloEnEdicion() throws Exception {
        String jsonSinCi = JSON_COMPLETO.replace("\"ci\": \"75031000001\",", "");

        EntrenadorRequestDTO dto = objectMapper.readValue(jsonSinCi, EntrenadorRequestDTO.class);

        assertNull(dto.ci());
    }

    @Test
    void direccionEsOpcional() throws Exception {
        String jsonSinDireccion = JSON_COMPLETO.replace(
                "\"direccion\": \"Calle 1 No. 123, La Habana\"", "\"direccion\": null");

        EntrenadorRequestDTO dto = objectMapper.readValue(jsonSinDireccion, EntrenadorRequestDTO.class);

        assertNull(dto.direccion());
    }
}
