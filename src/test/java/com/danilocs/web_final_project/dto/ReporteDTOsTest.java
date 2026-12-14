package com.danilocs.web_final_project.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReporteDTOsTest {

    @Test
    void medalleroExponePaisYTotalDeMedallas() {
        MedalleroDTO dto = new MedalleroDTO("CUB", "Cuba", 4L);

        assertEquals("CUB", dto.idPais());
        assertEquals("Cuba", dto.nombrePais());
        assertEquals(4L, dto.totalMedallas());
    }

    @Test
    void podioExponeGrupoConUnidadYMarcas() {
        PodioMarcaDTO marca = new PodioMarcaDTO("M002", 1, "95051200123", "Juan",
                "Pérez Rodríguez", "CUB", "Cuba", new BigDecimal("9.92"), "segundos");
        PodioGrupoDTO grupo = new PodioGrupoDTO(1, "100m planos", "segundos", List.of(marca));

        assertEquals(1, grupo.idTipoPrueba());
        assertEquals("100m planos", grupo.nombrePrueba());
        assertEquals("segundos", grupo.unidadMedida());
        assertEquals(1, grupo.marcas().size());
        assertEquals("M002", marca.idMarca());
        assertEquals(1, marca.puesto());
        assertEquals("Juan", marca.nombreAtleta());
        assertEquals("Pérez Rodríguez", marca.apellidosAtleta());
        assertEquals("CUB", marca.idPais());
        assertEquals("Cuba", marca.nombrePais());
        assertEquals(new BigDecimal("9.92"), marca.valorMarca());
    }

    @Test
    void podioConservaElValorNuloDeLaMarcaHeredada() {
        PodioMarcaDTO marca = new PodioMarcaDTO("M007", 3, "98071500890", "Sofía",
                "Ramírez Morales", "MEX", "México", null, "metros");

        assertNull(marca.valorMarca());
        assertEquals(3, marca.puesto());
    }

    @Test
    void progresionExponeCabeceraYMarcasConVariacion() {
        ProgresionMarcaDTO marca = new ProgresionMarcaDTO("M010", "C006",
                "Campeonato Mundial", LocalDate.of(2024, 1, 15),
                LocalDate.of(2024, 1, 16), new BigDecimal("9.80"), 2,
                new BigDecimal("-0.10"), "Mejora");
        ProgresionDTO dto = new ProgresionDTO("97010100456", "Ana",
                "Martínez Sánchez", "97010100456", 1, "100m planos", "segundos",
                List.of(marca));

        assertEquals("97010100456", dto.idAtleta());
        assertEquals("Ana", dto.nombreAtleta());
        assertEquals("Martínez Sánchez", dto.apellidosAtleta());
        assertEquals("97010100456", dto.ciAtleta());
        assertEquals(1, dto.idTipoPrueba());
        assertEquals("100m planos", dto.nombrePrueba());
        assertEquals("segundos", dto.unidadMedida());
        assertEquals(1, dto.marcas().size());
        assertEquals("C006", marca.idComp());
        assertEquals("Campeonato Mundial", marca.nombreComp());
        assertEquals(LocalDate.of(2024, 1, 15), marca.fechaInicioComp());
        assertEquals(LocalDate.of(2024, 1, 16), marca.fechaRegMarca());
        assertEquals(new BigDecimal("9.80"), marca.valorMarca());
        assertEquals(2, marca.puesto());
        assertEquals(new BigDecimal("-0.10"), marca.variacion());
        assertEquals("Mejora", marca.tendencia());
    }

    @Test
    void progresionConservaVariacionNulaYPrimeraMarca() {
        ProgresionMarcaDTO marca = new ProgresionMarcaDTO("M008", "C005",
                "Copa de Campeones", LocalDate.of(2024, 6, 5),
                LocalDate.of(2024, 6, 8), new BigDecimal("12.25"), null,
                null, "Primera marca");

        assertNull(marca.variacion());
        assertNull(marca.puesto());
        assertEquals("Primera marca", marca.tendencia());
    }

    @Test
    void competenciaElegibleExponeEstadoYFecha() {
        CompetenciaElegibleDTO dto = new CompetenciaElegibleDTO("C004",
                "Juegos Nacionales", "En curso", LocalDate.of(2024, 6, 1));

        assertEquals("C004", dto.idComp());
        assertEquals("Juegos Nacionales", dto.nombreComp());
        assertEquals("En curso", dto.estado());
        assertEquals(LocalDate.of(2024, 6, 1), dto.fechaInicio());
        assertTrue(List.of("En curso", "Finalizada").contains(dto.estado()));
    }
}
