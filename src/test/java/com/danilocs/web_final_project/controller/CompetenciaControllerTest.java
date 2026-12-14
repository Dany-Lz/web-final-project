package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.CompetenciaListadoDTO;
import com.danilocs.web_final_project.dto.CompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.EstadoCompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.PaginaCompetenciasDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionCompetenciaException;
import com.danilocs.web_final_project.service.CompetenciaService;
import com.danilocs.web_final_project.service.CorreoService;
import com.danilocs.web_final_project.service.ResultadoCorreo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CompetenciaController.class)
class CompetenciaControllerTest {

    private static final String JSON_COMPETENCIA = """
            { "nombre": "Copa", "fechaInicio": "2030-05-01", "fechaFin": "2030-05-02", "idSede": "ESTSC" }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CompetenciaService competenciaService;

    @MockitoBean
    private CorreoService correoService;

    private CompetenciaResponseDTO copa() {
        return new CompetenciaResponseDTO(
                "C001", "Copa", "Programada",
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba", 2L);
    }

    private CompetenciaListadoDTO copaListado() {
        return new CompetenciaListadoDTO(
                "C001", "Copa", "Programada",
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba");
    }

    @Test
    void listarResponde200ConMetadatos() throws Exception {
        PaginaCompetenciasDTO pagina = new PaginaCompetenciasDTO(
                List.of(copaListado()), 0, 10, 1, 1);
        when(competenciaService.obtenerPagina(isNull(), isNull(), isNull(), isNull()))
                .thenReturn(pagina);

        mockMvc.perform(get("/api/competencias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("C001"))
                .andExpect(jsonPath("$.content[0].nombre").value("Copa"))
                .andExpect(jsonPath("$.content[0].estado").value("Programada"))
                .andExpect(jsonPath("$.content[0].fechaInicio").value("2030-05-01"))
                .andExpect(jsonPath("$.content[0].fechaFin").value("2030-05-02"))
                .andExpect(jsonPath("$.content[0].idSede").value("ESTSC"))
                .andExpect(jsonPath("$.content[0].nombreSede").value("Estadio Guillermón Moncada"))
                .andExpect(jsonPath("$.content[0].idCiudad").value("SCU"))
                .andExpect(jsonPath("$.content[0].nombreCiudad").value("Santiago de Cuba"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listarSinParametrosUsaLosDefaults() throws Exception {
        when(competenciaService.obtenerPagina(isNull(), isNull(), isNull(), isNull()))
                .thenReturn(new PaginaCompetenciasDTO(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/competencias"))
                .andExpect(status().isOk());

        verify(competenciaService).obtenerPagina(null, null, null, null);
    }

    @Test
    void listarDelegaPaginaTamanoBusquedaYEstado() throws Exception {
        when(competenciaService.obtenerPagina("2", "5", "Pérez", "En curso"))
                .thenReturn(new PaginaCompetenciasDTO(List.of(), 2, 5, 0, 0));

        mockMvc.perform(get("/api/competencias")
                        .param("page", "2")
                        .param("size", "5")
                        .param("busqueda", "Pérez")
                        .param("estado", "En curso"))
                .andExpect(status().isOk());

        verify(competenciaService).obtenerPagina("2", "5", "Pérez", "En curso");
    }

    @Test
    void paginacionInvalidaResponde400ConMensaje() throws Exception {
        when(competenciaService.obtenerPagina("x", "10", null, null))
                .thenThrow(new ParametrosInvalidosException(
                        "Los parámetros de paginación no son válidos."));

        mockMvc.perform(get("/api/competencias").param("page", "x").param("size", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "Los parámetros de paginación no son válidos."));
    }

    @Test
    void estadoDeFiltroInvalidoResponde400ConMensaje() throws Exception {
        when(competenciaService.obtenerPagina(null, null, null, "Pendiente"))
                .thenThrow(new ValidacionCompetenciaException(
                        "El estado indicado no es válido."));

        mockMvc.perform(get("/api/competencias").param("estado", "Pendiente"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El estado indicado no es válido."));
    }

    @Test
    void obtenerCompetenciaExistenteResponde200() throws Exception {
        when(competenciaService.obtener("C001")).thenReturn(copa());

        mockMvc.perform(get("/api/competencias/C001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("C001"))
                .andExpect(jsonPath("$.nombre").value("Copa"))
                .andExpect(jsonPath("$.estado").value("Programada"))
                .andExpect(jsonPath("$.nombreSede").value("Estadio Guillermón Moncada"))
                .andExpect(jsonPath("$.nombreCiudad").value("Santiago de Cuba"))
                .andExpect(jsonPath("$.inscripcionesAsociadas").value(2));
    }

    @Test
    void obtenerCompetenciaInexistenteResponde404ConMensaje() throws Exception {
        when(competenciaService.obtener("C999"))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe una competencia con el ID C999."));

        mockMvc.perform(get("/api/competencias/C999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe una competencia con el ID C999."));
    }

    @Test
    void crearCompetenciaValidaResponde200ConEstadoProgramada() throws Exception {
        when(competenciaService.crear(any())).thenReturn(copa());
        when(correoService.avisarCompetencia(copa())).thenReturn(ResultadoCorreo.ENVIADO);

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_COMPETENCIA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("C001"))
                .andExpect(jsonPath("$.estado").value("Programada"));

        verify(correoService).avisarCompetencia(copa());
    }

    @Test
    void crearCompetenciaMarcaAvisoNoConfirmadoSiElCorreoFalla() throws Exception {
        when(competenciaService.crear(any())).thenReturn(copa());
        when(correoService.avisarCompetencia(copa()))
                .thenReturn(ResultadoCorreo.NO_CONFIRMADO);

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_COMPETENCIA))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CorreoAvisoHttp.HEADER, CorreoAvisoHttp.NO_CONFIRMADO));
    }

    @Test
    void crearCompetenciaInvalidaResponde400ConMensaje() throws Exception {
        when(competenciaService.crear(any()))
                .thenThrow(new ValidacionCompetenciaException(
                        "El nombre de la competencia debe tener entre 1 y 100 caracteres."));

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_COMPETENCIA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "El nombre de la competencia debe tener entre 1 y 100 caracteres."));
    }

    @Test
    void crearConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"nombre\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void crearConTipoIncorrectoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"fechaInicio\": { \"x\": 1 } }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void crearConCuerpoNuloResponde400ConMensaje() throws Exception {
        when(competenciaService.crear(null))
                .thenThrow(new ValidacionCompetenciaException("La solicitud no es válida."));

        mockMvc.perform(post("/api/competencias").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud no es válida."));
    }

    @Test
    void crearIgnoraIdEstadoYCamposDesconocidosDelBody() throws Exception {
        when(competenciaService.crear(any())).thenReturn(copa());
        String jsonConExtra = JSON_COMPETENCIA.replace(
                "\"nombre\": \"Copa\",",
                "\"id\": \"ZZZ\", \"estado\": \"Finalizada\", \"campoExtra\": 1, \"nombre\": \"Copa\",");

        mockMvc.perform(post("/api/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConExtra))
                .andExpect(status().isOk());

        ArgumentCaptor<CompetenciaRequestDTO> captor =
                ArgumentCaptor.forClass(CompetenciaRequestDTO.class);
        verify(competenciaService).crear(captor.capture());
        assertEquals("Copa", captor.getValue().nombre());
        assertEquals(LocalDate.of(2030, 5, 1), captor.getValue().fechaInicio());
        assertEquals("ESTSC", captor.getValue().idSede());
    }

    @Test
    void actualizarCompetenciaUsaElIdDeLaRutaYDelegaElBody() throws Exception {
        when(competenciaService.actualizar(eq("C001"), any())).thenReturn(copa());
        String jsonConOtroId = JSON_COMPETENCIA.replace(
                "\"nombre\": \"Copa\",", "\"id\": \"ZZZ\", \"nombre\": \"Copa\",");

        mockMvc.perform(put("/api/competencias/C001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConOtroId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("C001"));

        ArgumentCaptor<CompetenciaRequestDTO> captor =
                ArgumentCaptor.forClass(CompetenciaRequestDTO.class);
        verify(competenciaService).actualizar(eq("C001"), captor.capture());
        assertEquals("Copa", captor.getValue().nombre());
    }

    @Test
    void actualizarCompetenciaInexistenteResponde404ConMensaje() throws Exception {
        when(competenciaService.actualizar(eq("C999"), any()))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe una competencia con el ID C999."));

        mockMvc.perform(put("/api/competencias/C999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_COMPETENCIA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe una competencia con el ID C999."));
    }

    @Test
    void actualizarConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(put("/api/competencias/C001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"nombre\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void cambiarEstadoValidoResponde200() throws Exception {
        CompetenciaResponseDTO enCurso = new CompetenciaResponseDTO(
                "C001", "Copa", "En curso",
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba", 2L);
        when(competenciaService.cambiarEstado(eq("C001"), any())).thenReturn(enCurso);

        mockMvc.perform(put("/api/competencias/C001/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"estado\": \"En curso\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("En curso"));

        ArgumentCaptor<EstadoCompetenciaRequestDTO> captor =
                ArgumentCaptor.forClass(EstadoCompetenciaRequestDTO.class);
        verify(competenciaService).cambiarEstado(eq("C001"), captor.capture());
        assertEquals("En curso", captor.getValue().estado());
        verify(correoService, never()).avisarCompetencia(any());
    }

    @Test
    void cambiarEstadoAFinalizadaNotificaLaCompetencia() throws Exception {
        CompetenciaResponseDTO finalizada = new CompetenciaResponseDTO(
                "C001", "Copa", "Finalizada",
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba", 2L);
        when(competenciaService.cambiarEstado(eq("C001"), any())).thenReturn(finalizada);
        when(correoService.avisarCompetencia(finalizada))
                .thenReturn(ResultadoCorreo.ENVIADO);

        mockMvc.perform(put("/api/competencias/C001/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"estado\": \"Finalizada\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Finalizada"));

        verify(correoService).avisarCompetencia(finalizada);
    }

    @Test
    void cambiarEstadoAFinalizadaMarcaAvisoNoConfirmadoSiElCorreoFalla() throws Exception {
        CompetenciaResponseDTO finalizada = new CompetenciaResponseDTO(
                "C001", "Copa", "Finalizada",
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba", 2L);
        when(competenciaService.cambiarEstado(eq("C001"), any())).thenReturn(finalizada);
        when(correoService.avisarCompetencia(finalizada))
                .thenReturn(ResultadoCorreo.NO_CONFIRMADO);

        mockMvc.perform(put("/api/competencias/C001/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"estado\": \"Finalizada\" }"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        CorreoAvisoHttp.HEADER, CorreoAvisoHttp.NO_CONFIRMADO));
    }

    @Test
    void cambiarEstadoConCuerpoNuloResponde400ConMensaje() throws Exception {
        when(competenciaService.cambiarEstado(eq("C001"), isNull()))
                .thenThrow(new ValidacionCompetenciaException("La solicitud no es válida."));

        mockMvc.perform(put("/api/competencias/C001/estado")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud no es válida."));
    }

    @Test
    void cambiarEstadoInvalidoResponde400ConMensaje() throws Exception {
        when(competenciaService.cambiarEstado(eq("C001"), any()))
                .thenThrow(new ValidacionCompetenciaException(
                        "El estado indicado no es válido."));

        mockMvc.perform(put("/api/competencias/C001/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"estado\": \"Pendiente\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El estado indicado no es válido."));
    }

    @Test
    void transicionNoPermitidaResponde400ConMensaje() throws Exception {
        when(competenciaService.cambiarEstado(eq("C001"), any()))
                .thenThrow(new ValidacionCompetenciaException(
                        "La transición de estado solicitada no está permitida."));

        mockMvc.perform(put("/api/competencias/C001/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"estado\": \"Finalizada\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "La transición de estado solicitada no está permitida."));
    }

    @Test
    void eliminarCompetenciaExistenteResponde204() throws Exception {
        mockMvc.perform(delete("/api/competencias/C007"))
                .andExpect(status().isNoContent());

        verify(competenciaService).eliminar("C007");
    }

    @Test
    void eliminarCompetenciaConInscripcionesResponde400ConMensaje() throws Exception {
        doThrow(new ValidacionCompetenciaException(
                "No se puede eliminar la competencia porque tiene inscripciones registradas."))
                .when(competenciaService).eliminar("C001");

        mockMvc.perform(delete("/api/competencias/C001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "No se puede eliminar la competencia porque tiene inscripciones registradas."));
    }

    @Test
    void eliminarCompetenciaInexistenteResponde404ConMensaje() throws Exception {
        doThrow(new RecursoNoEncontradoException(
                "No existe una competencia con el ID C999."))
                .when(competenciaService).eliminar("C999");

        mockMvc.perform(delete("/api/competencias/C999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe una competencia con el ID C999."));
    }
}
