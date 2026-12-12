package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CompetenciaRequestDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    private static final String JSON_COMPLETO = """
            {
              "nombre": "Copa de la Amistad",
              "fechaInicio": "2026-08-15",
              "fechaFin": "2026-08-20",
              "idSede": "ESTHB"
            }
            """;

    @Test
    void deserializaElJsonDeEjemploConFechasIso() throws Exception {
        CompetenciaRequestDTO dto = objectMapper.readValue(JSON_COMPLETO, CompetenciaRequestDTO.class);

        assertEquals("Copa de la Amistad", dto.nombre());
        assertEquals(LocalDate.of(2026, 8, 15), dto.fechaInicio());
        assertEquals(LocalDate.of(2026, 8, 20), dto.fechaFin());
        assertEquals("ESTHB", dto.idSede());
    }

    @Test
    void toleraPropiedadesDesconocidasIncluidoElId() throws Exception {
        String jsonConExtra = JSON_COMPLETO.replace(
                "\"nombre\": \"Copa de la Amistad\",",
                "\"id\": \"C999\", \"estado\": \"Finalizada\", \"campoExtra\": 123, "
                        + "\"nombre\": \"Copa de la Amistad\",");

        CompetenciaRequestDTO dto = objectMapper.readValue(jsonConExtra, CompetenciaRequestDTO.class);

        assertEquals("Copa de la Amistad", dto.nombre());
        assertEquals("ESTHB", dto.idSede());
    }

    @Test
    void losCamposObligatoriosPuedenLlegarAusentesParaValidarlosEnServidor() throws Exception {
        CompetenciaRequestDTO dto = objectMapper.readValue("{}", CompetenciaRequestDTO.class);

        assertNull(dto.nombre());
        assertNull(dto.fechaInicio());
        assertNull(dto.fechaFin());
        assertNull(dto.idSede());
    }
}
