package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginaSedesDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @Test
    void exponeYSerializaLosMetadatosDePagina() {
        PaginaSedesDTO dto = new PaginaSedesDTO(
                List.of(new SedeResponseDTO("ESTX", "Estadio de Prueba", "HAB", "La Habana", "Cuba")),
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
        assertTrue(json.contains("\"id\":\"ESTX\""));
    }
}
