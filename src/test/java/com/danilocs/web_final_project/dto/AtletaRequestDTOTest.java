package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class AtletaRequestDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    private static final String JSON_COMPLETO = """
            {
              "numId": "98010112345",
              "nombre": "Ana",
              "apellidos": "Pérez",
              "fechaNacimiento": "1998-01-01",
              "sexo": "F",
              "contacto": "555-1234",
              "categoria": "Amateur",
              "pais": { "id": "CU" }
            }
            """;

    @Test
    void deserializaElJsonDeEjemploConPaisAnidado() throws Exception {
        AtletaRequestDTO dto = objectMapper.readValue(JSON_COMPLETO, AtletaRequestDTO.class);

        assertEquals("98010112345", dto.numId());
        assertEquals("Ana", dto.nombre());
        assertEquals("Pérez", dto.apellidos());
        assertEquals(LocalDate.of(1998, 1, 1), dto.fechaNacimiento());
        assertEquals("F", dto.sexo());
        assertEquals("555-1234", dto.contacto());
        assertEquals("Amateur", dto.categoria());
        assertNotNull(dto.pais());
        assertEquals("CU", dto.pais().id());
    }

    @Test
    void numIdEsOpcionalParaPoderIgnorarloEnEdicion() throws Exception {
        String jsonSinNumId = JSON_COMPLETO.replace("\"numId\": \"98010112345\",", "");

        AtletaRequestDTO dto = objectMapper.readValue(jsonSinNumId, AtletaRequestDTO.class);

        assertNull(dto.numId());
    }

    @Test
    void toleraPropiedadesDesconocidasEnElBody() throws Exception {
        String jsonConExtra = JSON_COMPLETO.replace(
                "\"nombre\": \"Ana\",",
                "\"nombre\": \"Ana\", \"campoExtra\": 123,");

        AtletaRequestDTO dto = objectMapper.readValue(jsonConExtra, AtletaRequestDTO.class);

        assertEquals("Ana", dto.nombre());
    }
}
