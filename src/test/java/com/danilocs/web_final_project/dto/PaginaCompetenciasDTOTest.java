package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginaCompetenciasDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @Test
    void exponeYSerializaLosMetadatosDePaginaYSusFilas() {
        PaginaCompetenciasDTO dto = new PaginaCompetenciasDTO(
                List.of(new CompetenciaListadoDTO(
                        "C001", "Copa de la Amistad", "Finalizada",
                        LocalDate.of(2026, 8, 15), LocalDate.of(2026, 8, 20),
                        "ESTHB", "Estadio Panamericano", "HAB", "La Habana")),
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
        assertTrue(json.contains("\"id\":\"C001\""));
        assertTrue(json.contains("\"fechaInicio\":\"2026-08-15\""));
        assertTrue(json.contains("\"nombreCiudad\":\"La Habana\""));
        assertFalse(json.contains("inscripcionesAsociadas"));
    }

    @Test
    void elDetalleIncluyeElConteoDeInscripciones() {
        CompetenciaResponseDTO detalle = new CompetenciaResponseDTO(
                "C001", "Copa de la Amistad", "Finalizada",
                LocalDate.of(2026, 8, 15), LocalDate.of(2026, 8, 20),
                "ESTHB", "Estadio Panamericano", "HAB", "La Habana", 3L);

        String json = objectMapper.writeValueAsString(detalle);

        assertTrue(json.contains("\"inscripcionesAsociadas\":3"));
        assertTrue(json.contains("\"idSede\":\"ESTHB\""));
    }
}
