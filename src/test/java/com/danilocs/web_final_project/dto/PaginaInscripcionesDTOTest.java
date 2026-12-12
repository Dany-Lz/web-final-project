package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginaInscripcionesDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @Test
    void exponeYSerializaLosMetadatosDePaginaYSusFilas() {
        PaginaInscripcionesDTO dto = new PaginaInscripcionesDTO(
                List.of(new InscripcionListadoDTO(
                        "95051200123", "Juan Pérez Rodríguez", "C003", "Copa de la Amistad",
                        "Programada", LocalDate.of(2026, 10, 5), null, "Participante",
                        false, 0, "75031000001", "Pedro Entrenador")),
                0, 10, 1, 1);

        assertEquals(0, dto.page());
        assertEquals(10, dto.size());
        assertEquals(1, dto.totalElements());
        assertEquals(1, dto.totalPages());
        assertEquals(1, dto.content().size());

        String json = objectMapper.writeValueAsString(dto);
        assertTrue(json.contains("\"page\":0"));
        assertTrue(json.contains("\"size\":10"));
        assertTrue(json.contains("\"totalElements\":1"));
        assertTrue(json.contains("\"totalPages\":1"));
        assertTrue(json.contains("\"idAtleta\":\"95051200123\""));
        assertTrue(json.contains("\"estadoComp\":\"Programada\""));
        assertTrue(json.contains("\"fechaInicioInsc\":\"2026-10-05\""));
        assertFalse(json.contains("marcasAsociadas"));
    }

    @Test
    void elDetalleIncluyeElConteoDeMarcas() {
        InscripcionResponseDTO detalle = new InscripcionResponseDTO(
                "95051200123", "Juan Pérez Rodríguez", "C001", "Copa de la Amistad",
                "Finalizada", LocalDate.of(2025, 8, 15), null, "Participante",
                false, 0, "75031000001", "Pedro Entrenador", 2L);

        String json = objectMapper.writeValueAsString(detalle);

        assertTrue(json.contains("\"marcasAsociadas\":2"));
        assertTrue(json.contains("\"nombreComp\":\"Copa de la Amistad\""));
        assertTrue(json.contains("\"estaCompleta\":false"));
    }
}
