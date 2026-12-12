package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.InscripcionListadoDTO;
import com.danilocs.web_final_project.dto.InscripcionResponseDTO;
import com.danilocs.web_final_project.dto.PaginaInscripcionesDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionInscripcionException;
import com.danilocs.web_final_project.service.InscripcionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InscripcionController.class)
class InscripcionControllerTest {

    private static final String ID_ATLETA = "95051200123";
    private static final String ID_COMP = "C003";

    private static final String JSON_INSCRIPCION = """
            { "idAtleta": "95051200123", "idComp": "C003", "fechaInicioInsc": "2026-10-05" }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InscripcionService inscripcionService;

    private InscripcionListadoDTO listado() {
        return new InscripcionListadoDTO(
                ID_ATLETA, "Juan Pérez Rodríguez", ID_COMP, "Copa de la Amistad", "En curso",
                LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 8), "Ganador", true, 2,
                "75031000001", "Pedro Entrenador");
    }

    private InscripcionResponseDTO respuesta() {
        return new InscripcionResponseDTO(
                ID_ATLETA, "Juan Pérez Rodríguez", ID_COMP, "Copa de la Amistad", "Programada",
                LocalDate.of(2026, 10, 5), null, "Participante", false, 0,
                null, null, 0L);
    }

    @Test
    void listarSinParametrosDelegaLosValoresNulos() throws Exception {
        when(inscripcionService.obtenerPagina(
                isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(new PaginaInscripcionesDTO(List.of(listado()), 0, 10, 1, 1));

        mockMvc.perform(get("/api/inscripciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].idAtleta").value(ID_ATLETA))
                .andExpect(jsonPath("$.content[0].nombreAtleta").value("Juan Pérez Rodríguez"))
                .andExpect(jsonPath("$.content[0].idComp").value(ID_COMP))
                .andExpect(jsonPath("$.content[0].estadoComp").value("En curso"))
                .andExpect(jsonPath("$.content[0].estaCompleta").value(true))
                .andExpect(jsonPath("$.content[0].nombreEntrenador").value("Pedro Entrenador"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        verify(inscripcionService).obtenerPagina(
                null, null, null, null, null, null, null);
    }

    @Test
    void listarDelegaPaginaTamanoBusquedaYFiltros() throws Exception {
        when(inscripcionService.obtenerPagina(
                "1", "5", "Pérez", "C003", "Finalizada", "Ganador", "true"))
                .thenReturn(new PaginaInscripcionesDTO(List.of(), 1, 5, 0, 0));

        mockMvc.perform(get("/api/inscripciones")
                        .param("page", "1")
                        .param("size", "5")
                        .param("busqueda", "Pérez")
                        .param("idComp", "C003")
                        .param("estadoComp", "Finalizada")
                        .param("resultado", "Ganador")
                        .param("completada", "true"))
                .andExpect(status().isOk());

        verify(inscripcionService).obtenerPagina(
                "1", "5", "Pérez", "C003", "Finalizada", "Ganador", "true");
    }

    @Test
    void listarConParametrosInvalidosResponde400ConMensaje() throws Exception {
        when(inscripcionService.obtenerPagina(
                "x", "10", null, null, null, null, null))
                .thenThrow(new ValidacionInscripcionException(
                        "Los filtros indicados no son válidos."));

        mockMvc.perform(get("/api/inscripciones").param("page", "x").param("size", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Los filtros indicados no son válidos."));
    }

    @Test
    void obtenerInscripcionExistenteResponde200() throws Exception {
        when(inscripcionService.obtener(ID_ATLETA, ID_COMP)).thenReturn(respuesta());

        mockMvc.perform(get("/api/inscripciones/{idAtleta}/{idComp}", ID_ATLETA, ID_COMP))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAtleta").value(ID_ATLETA))
                .andExpect(jsonPath("$.idComp").value(ID_COMP))
                .andExpect(jsonPath("$.estadoComp").value("Programada"))
                .andExpect(jsonPath("$.resultado").value("Participante"))
                .andExpect(jsonPath("$.estaCompleta").value(false))
                .andExpect(jsonPath("$.marcasAsociadas").value(0));
    }

    @Test
    void obtenerInscripcionInexistenteResponde404ConMensaje() throws Exception {
        when(inscripcionService.obtener(ID_ATLETA, ID_COMP))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe una inscripción para el atleta indicado en la competencia indicada."));

        mockMvc.perform(get("/api/inscripciones/{idAtleta}/{idComp}", ID_ATLETA, ID_COMP))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe una inscripción para el atleta indicado en la competencia indicada."));
    }

    @Test
    void crearInscripcionValidaResponde200() throws Exception {
        when(inscripcionService.crear(any())).thenReturn(respuesta());

        mockMvc.perform(post("/api/inscripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_INSCRIPCION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAtleta").value(ID_ATLETA))
                .andExpect(jsonPath("$.resultado").value("Participante"))
                .andExpect(jsonPath("$.estaCompleta").value(false));
    }

    @Test
    void crearInscripcionInvalidaResponde400ConMensaje() throws Exception {
        when(inscripcionService.crear(any()))
                .thenThrow(new ValidacionInscripcionException(
                        "Solo se pueden inscribir atletas en competencias en estado \"Programada\"."));

        mockMvc.perform(post("/api/inscripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_INSCRIPCION))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "Solo se pueden inscribir atletas en competencias en estado \"Programada\"."));
    }

    @Test
    void crearConCuerpoNuloResponde400ConMensaje() throws Exception {
        when(inscripcionService.crear(null))
                .thenThrow(new ValidacionInscripcionException("La solicitud no es válida."));

        mockMvc.perform(post("/api/inscripciones").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud no es válida."));
    }

    @Test
    void crearConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/inscripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"idAtleta\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void actualizarInscripcionResponde200() throws Exception {
        when(inscripcionService.actualizar(eq(ID_ATLETA), eq(ID_COMP), any()))
                .thenReturn(respuesta());

        mockMvc.perform(put("/api/inscripciones/{idAtleta}/{idComp}", ID_ATLETA, ID_COMP)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_INSCRIPCION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAtleta").value(ID_ATLETA))
                .andExpect(jsonPath("$.idComp").value(ID_COMP));
    }

    @Test
    void actualizarInscripcionInexistenteResponde404ConMensaje() throws Exception {
        when(inscripcionService.actualizar(eq(ID_ATLETA), eq(ID_COMP), any()))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe una inscripción para el atleta indicado en la competencia indicada."));

        mockMvc.perform(put("/api/inscripciones/{idAtleta}/{idComp}", ID_ATLETA, ID_COMP)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_INSCRIPCION))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe una inscripción para el atleta indicado en la competencia indicada."));
    }

    @Test
    void eliminarInscripcionResponde204() throws Exception {
        mockMvc.perform(delete("/api/inscripciones/{idAtleta}/{idComp}", ID_ATLETA, ID_COMP))
                .andExpect(status().isNoContent());

        verify(inscripcionService).eliminar(ID_ATLETA, ID_COMP);
    }

    @Test
    void eliminarInscripcionInexistenteResponde404ConMensaje() throws Exception {
        doThrow(new RecursoNoEncontradoException(
                "No existe una inscripción para el atleta indicado en la competencia indicada."))
                .when(inscripcionService).eliminar(ID_ATLETA, ID_COMP);

        mockMvc.perform(delete("/api/inscripciones/{idAtleta}/{idComp}", ID_ATLETA, ID_COMP))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe una inscripción para el atleta indicado en la competencia indicada."));
    }
}
