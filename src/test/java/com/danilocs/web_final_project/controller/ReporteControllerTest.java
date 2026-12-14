package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.CompetenciaElegibleDTO;
import com.danilocs.web_final_project.dto.MedalleroDTO;
import com.danilocs.web_final_project.dto.PodioGrupoDTO;
import com.danilocs.web_final_project.dto.PodioMarcaDTO;
import com.danilocs.web_final_project.dto.ProgresionDTO;
import com.danilocs.web_final_project.dto.ProgresionMarcaDTO;
import com.danilocs.web_final_project.exceptions.ValidacionReporteException;
import com.danilocs.web_final_project.service.ReporteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReporteController.class)
class ReporteControllerTest {

    private static final String ID_COMP = "C004";
    private static final String ID_ATLETA = "95051200123";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReporteService reporteService;

    @Test
    void medalleroResponde200ConLaListaCompleta() throws Exception {
        when(reporteService.obtenerMedallero(null)).thenReturn(List.of(
                new MedalleroDTO("CUB", "Cuba", 4L),
                new MedalleroDTO("MEX", "México", 0L)));

        mockMvc.perform(get("/api/reportes/medallero"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idPais").value("CUB"))
                .andExpect(jsonPath("$[0].nombrePais").value("Cuba"))
                .andExpect(jsonPath("$[0].totalMedallas").value(4))
                .andExpect(jsonPath("$[1].idPais").value("MEX"))
                .andExpect(jsonPath("$[1].totalMedallas").value(0));
    }

    @Test
    void medalleroDelegaElFiltroDeCompetencia() throws Exception {
        when(reporteService.obtenerMedallero(ID_COMP))
                .thenReturn(List.of(new MedalleroDTO("CUB", "Cuba", 4L)));

        mockMvc.perform(get("/api/reportes/medallero").param("idComp", ID_COMP))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].totalMedallas").value(4));

        verify(reporteService).obtenerMedallero(ID_COMP);
    }

    @Test
    void medalleroInvalidoResponde400ConMensaje() throws Exception {
        when(reporteService.obtenerMedallero("C003"))
                .thenThrow(new ValidacionReporteException(
                        "Solo se pueden generar reportes de competencias en estado \"En curso\" o \"Finalizada\"."));

        mockMvc.perform(get("/api/reportes/medallero").param("idComp", "C003"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "Solo se pueden generar reportes de competencias en estado \"En curso\" o \"Finalizada\"."));
    }

    @Test
    void podioResponde200AgrupadoPorPrueba() throws Exception {
        when(reporteService.obtenerPodio(ID_COMP)).thenReturn(List.of(
                new PodioGrupoDTO(1, "100m planos", "segundos", List.of(
                        new PodioMarcaDTO("M002", 1, ID_ATLETA, "Juan", "Pérez Rodríguez",
                                "CUB", "Cuba", new BigDecimal("9.92"), "segundos")))));

        mockMvc.perform(get("/api/reportes/podio").param("idComp", ID_COMP))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idTipoPrueba").value(1))
                .andExpect(jsonPath("$[0].nombrePrueba").value("100m planos"))
                .andExpect(jsonPath("$[0].unidadMedida").value("segundos"))
                .andExpect(jsonPath("$[0].marcas[0].idMarca").value("M002"))
                .andExpect(jsonPath("$[0].marcas[0].puesto").value(1))
                .andExpect(jsonPath("$[0].marcas[0].nombreAtleta").value("Juan"))
                .andExpect(jsonPath("$[0].marcas[0].idPais").value("CUB"))
                .andExpect(jsonPath("$[0].marcas[0].valorMarca").value(9.92));
    }

    @Test
    void podioSinCompetenciaResponde400ConMensaje() throws Exception {
        when(reporteService.obtenerPodio(null))
                .thenThrow(new ValidacionReporteException("La competencia es obligatoria."));

        mockMvc.perform(get("/api/reportes/podio"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La competencia es obligatoria."));
    }

    @Test
    void progresionResponde200ConCabeceraYFilas() throws Exception {
        ProgresionMarcaDTO fila = new ProgresionMarcaDTO(
                "M002", ID_COMP, "Juegos Nacionales", LocalDate.of(2024, 6, 1),
                LocalDate.of(2024, 6, 4), new BigDecimal("9.92"), 1, null, "Primera marca");
        when(reporteService.obtenerProgresion(ID_ATLETA, "1")).thenReturn(
                new ProgresionDTO(ID_ATLETA, "Juan", "Pérez Rodríguez", ID_ATLETA,
                        1, "100m planos", "segundos", List.of(fila)));

        mockMvc.perform(get("/api/reportes/progresion")
                        .param("idAtleta", ID_ATLETA)
                        .param("idTipoPrueba", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAtleta").value(ID_ATLETA))
                .andExpect(jsonPath("$.nombreAtleta").value("Juan"))
                .andExpect(jsonPath("$.apellidosAtleta").value("Pérez Rodríguez"))
                .andExpect(jsonPath("$.ciAtleta").value(ID_ATLETA))
                .andExpect(jsonPath("$.idTipoPrueba").value(1))
                .andExpect(jsonPath("$.nombrePrueba").value("100m planos"))
                .andExpect(jsonPath("$.unidadMedida").value("segundos"))
                .andExpect(jsonPath("$.marcas[0].idMarca").value("M002"))
                .andExpect(jsonPath("$.marcas[0].valorMarca").value(9.92))
                .andExpect(jsonPath("$.marcas[0].variacion").value(nullValue()))
                .andExpect(jsonPath("$.marcas[0].tendencia").value("Primera marca"));
    }

    @Test
    void progresionSinParametrosResponde400ConMensaje() throws Exception {
        when(reporteService.obtenerProgresion(null, null))
                .thenThrow(new ValidacionReporteException("El atleta es obligatorio."));

        mockMvc.perform(get("/api/reportes/progresion"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El atleta es obligatorio."));
    }

    @Test
    void progresionConTipoInvalidoResponde400ConMensaje() throws Exception {
        when(reporteService.obtenerProgresion(ID_ATLETA, "abc"))
                .thenThrow(new ValidacionReporteException(
                        "Los parámetros del reporte no son válidos."));

        mockMvc.perform(get("/api/reportes/progresion")
                        .param("idAtleta", ID_ATLETA)
                        .param("idTipoPrueba", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Los parámetros del reporte no son válidos."));
    }

    @Test
    void competenciasElegiblesResponde200() throws Exception {
        when(reporteService.obtenerCompetenciasElegibles()).thenReturn(List.of(
                new CompetenciaElegibleDTO("C007", "Copa Panamericana", "En curso",
                        LocalDate.of(2026, 12, 12)),
                new CompetenciaElegibleDTO("C002", "Campeonato Nacional", "Finalizada",
                        LocalDate.of(2026, 9, 10))));

        mockMvc.perform(get("/api/reportes/competencias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idComp").value("C007"))
                .andExpect(jsonPath("$[0].nombreComp").value("Copa Panamericana"))
                .andExpect(jsonPath("$[0].estado").value("En curso"))
                .andExpect(jsonPath("$[0].fechaInicio").value("2026-12-12"))
                .andExpect(jsonPath("$[1].idComp").value("C002"));
    }

    @Test
    void errorInesperadoResponde500SinDetallesInternos() throws Exception {
        when(reporteService.obtenerCompetenciasElegibles())
                .thenThrow(new IllegalStateException("detalle interno"));

        mockMvc.perform(get("/api/reportes/competencias"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Ocurrió un error inesperado en el servidor."));
    }
}
