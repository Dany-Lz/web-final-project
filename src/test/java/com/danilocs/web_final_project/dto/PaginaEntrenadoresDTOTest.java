package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginaEntrenadoresDTOTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @Test
    void exponeYSerializaLosMetadatosDePagina() {
        PaginaEntrenadoresDTO dto = new PaginaEntrenadoresDTO(
                List.of(new EntrenadorResponseDTO(
                        "75031000001", "Roberto", "García Martínez",
                        "Calle 1 No. 123, La Habana", 2L)),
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
        assertTrue(json.contains("\"ci\":\"75031000001\""));
        assertTrue(json.contains("\"inscripcionesAsociadas\":2"));
    }
}
