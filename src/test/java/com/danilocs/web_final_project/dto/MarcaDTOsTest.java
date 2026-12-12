package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarcaDTOsTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    private static final String JSON_MARCA = """
            {
              "idAtleta": "95051200123",
              "idComp": "C004",
              "idTipoPrueba": 1,
              "valorMarca": 9.92,
              "puesto": 1,
              "fechaRegMarca": "2024-06-04"
            }
            """;

    @Test
    void marcaRequestDeserializaElContratoYIgnoraCamposDesconocidos() throws Exception {
        String json = JSON_MARCA.replace(
                "\"idAtleta\": \"95051200123\",",
                "\"idMarca\": \"M002\", \"campoExtra\": true, \"idAtleta\": \"95051200123\",");

        MarcaRequestDTO dto = objectMapper.readValue(json, MarcaRequestDTO.class);

        assertEquals("95051200123", dto.idAtleta());
        assertEquals("C004", dto.idComp());
        assertEquals(1, dto.idTipoPrueba());
        assertEquals(new BigDecimal("9.92"), dto.valorMarca());
        assertEquals(1, dto.puesto());
        assertEquals(LocalDate.of(2024, 6, 4), dto.fechaRegMarca());
    }

    @Test
    void marcaRequestAdmiteCamposOpcionalesAusentes() throws Exception {
        MarcaRequestDTO dto = objectMapper.readValue("{}", MarcaRequestDTO.class);

        assertNull(dto.idAtleta());
        assertNull(dto.idComp());
        assertNull(dto.idTipoPrueba());
        assertNull(dto.valorMarca());
        assertNull(dto.puesto());
        assertNull(dto.fechaRegMarca());
    }

    @Test
    void marcaResponseExponeElContratoCompletoDeDetalle() {
        MarcaResponseDTO dto = new MarcaResponseDTO(
                "M002", "95051200123", "Juan", "Pérez", "95051200123",
                "C004", "Copa", "En curso", 1, "100m planos", "segundos",
                new BigDecimal("9.92"), 1, LocalDate.of(2024, 6, 4));

        assertEquals("M002", dto.idMarca());
        assertEquals("95051200123", dto.idAtleta());
        assertEquals("Juan", dto.nombreAtleta());
        assertEquals("Pérez", dto.apellidosAtleta());
        assertEquals("95051200123", dto.ciAtleta());
        assertEquals("C004", dto.idComp());
        assertEquals("Copa", dto.nombreComp());
        assertEquals("En curso", dto.estadoComp());
        assertEquals(1, dto.idTipoPrueba());
        assertEquals("100m planos", dto.nombreTipoPrueba());
        assertEquals("segundos", dto.unidadMedida());
        assertEquals(new BigDecimal("9.92"), dto.valorMarca());
        assertEquals(1, dto.puesto());
        assertEquals(LocalDate.of(2024, 6, 4), dto.fechaRegMarca());

        String json = objectMapper.writeValueAsString(dto);
        assertTrue(json.contains("\"nombreTipoPrueba\":\"100m planos\""));
        assertTrue(json.contains("\"unidadMedida\":\"segundos\""));
        assertTrue(json.contains("\"fechaRegMarca\":\"2024-06-04\""));
    }

    @Test
    void paginaMarcasExponeContentYMetadatos() {
        MarcaResponseDTO fila = new MarcaResponseDTO(
                "M002", "95051200123", "Juan", "Pérez", "95051200123",
                "C004", "Copa", "En curso", 1, "100m planos", "segundos",
                new BigDecimal("9.92"), 1, LocalDate.of(2024, 6, 4));
        PaginaMarcasDTO dto = new PaginaMarcasDTO(List.of(fila), 0, 10, 1L, 1);

        assertEquals(1, dto.content().size());
        assertEquals(0, dto.page());
        assertEquals(10, dto.size());
        assertEquals(1L, dto.totalElements());
        assertEquals(1, dto.totalPages());

        String json = objectMapper.writeValueAsString(dto);
        assertTrue(json.contains("\"content\":["));
        assertTrue(json.contains("\"totalElements\":1"));
    }

    @Test
    void tipoPruebaExponeSusTresCampos() {
        TipoPruebaDTO dto = new TipoPruebaDTO(1, "100m planos", "segundos");

        assertEquals(1, dto.idTipoPrueba());
        assertEquals("100m planos", dto.nombre());
        assertEquals("segundos", dto.unidadMedida());
    }
}
