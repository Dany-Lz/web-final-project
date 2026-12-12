package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InscripcionRequestDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    private static final String JSON_COMPLETO = """
            {
              "idAtleta": "95051200123",
              "idComp": "C003",
              "fechaInicioInsc": "2026-10-05",
              "fechaFinReal": null,
              "resultado": "Participante",
              "cantMedallas": 0,
              "ciEntrenador": "75031000001"
            }
            """;

    @Test
    void deserializaElJsonDeEjemploConFechasIso() throws Exception {
        InscripcionRequestDTO dto = objectMapper.readValue(JSON_COMPLETO, InscripcionRequestDTO.class);

        assertEquals("95051200123", dto.idAtleta());
        assertEquals("C003", dto.idComp());
        assertEquals(LocalDate.of(2026, 10, 5), dto.fechaInicioInsc());
        assertNull(dto.fechaFinReal());
        assertEquals("Participante", dto.resultado());
        assertEquals(0, dto.cantMedallas());
        assertEquals("75031000001", dto.ciEntrenador());
    }

    @Test
    void toleraPropiedadesDesconocidasIncluidaEstaCompleta() throws Exception {
        String jsonConExtra = JSON_COMPLETO.replace(
                "\"idAtleta\": \"95051200123\",",
                "\"estaCompleta\": true, \"campoExtra\": 123, \"idAtleta\": \"95051200123\",");

        InscripcionRequestDTO dto = objectMapper.readValue(jsonConExtra, InscripcionRequestDTO.class);

        assertEquals("95051200123", dto.idAtleta());
        assertEquals("C003", dto.idComp());
    }

    @Test
    void losCamposOpcionalesPuedenLlegarAusentesParaUsarLosValoresPorDefecto() throws Exception {
        InscripcionRequestDTO dto = objectMapper.readValue("{}", InscripcionRequestDTO.class);

        assertNull(dto.idAtleta());
        assertNull(dto.idComp());
        assertNull(dto.fechaInicioInsc());
        assertNull(dto.fechaFinReal());
        assertNull(dto.resultado());
        assertNull(dto.cantMedallas());
        assertNull(dto.ciEntrenador());
    }
}
