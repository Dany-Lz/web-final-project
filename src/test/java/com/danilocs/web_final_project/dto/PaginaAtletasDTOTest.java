package com.danilocs.web_final_project.dto;

import com.danilocs.web_final_project.model.Atleta;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginaAtletasDTOTest {

    @Test
    void exponeLasCincoClavesDelContrato() {
        PaginaAtletasDTO dto = new PaginaAtletasDTO(List.<Atleta>of(), 2, 10, 35, 4);

        assertEquals(2, dto.page());
        assertEquals(10, dto.size());
        assertEquals(35L, dto.totalElements());
        assertEquals(4, dto.totalPages());
        assertTrue(dto.content().isEmpty());
    }

    @Test
    void declaraLosNombresDeComponenteEsperados() {
        List<String> nombres = Arrays.stream(PaginaAtletasDTO.class.getRecordComponents())
                .map(RecordComponent::getName)
                .toList();

        assertEquals(List.of("content", "page", "size", "totalElements", "totalPages"), nombres);
    }
}
