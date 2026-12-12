package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.MarcaResponseDTO;
import com.danilocs.web_final_project.dto.PaginaMarcasDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionMarcaException;
import com.danilocs.web_final_project.service.MarcaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MarcaController.class)
class MarcaControllerTest {

    private static final String ID_MARCA = "M002";
    private static final String ID_ATLETA = "95051200123";
    private static final String ID_COMP = "C004";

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

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MarcaService marcaService;

    private MarcaResponseDTO respuesta() {
        return new MarcaResponseDTO(
                ID_MARCA, ID_ATLETA, "Juan", "Pérez Rodríguez", ID_ATLETA,
                ID_COMP, "Juegos Nacionales", "En curso", 1, "100m planos", "segundos",
                new BigDecimal("9.92"), 1, LocalDate.of(2024, 6, 4));
    }

    private PaginaMarcasDTO pagina() {
        return new PaginaMarcasDTO(List.of(respuesta()), 0, 10, 1, 1);
    }

    @Test
    void listarResponde200ConMetadatosYFilas() throws Exception {
        when(marcaService.obtenerPagina(null, null, null, null)).thenReturn(pagina());

        mockMvc.perform(get("/api/marcas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[0].idMarca").value(ID_MARCA))
                .andExpect(jsonPath("$.content[0].idAtleta").value(ID_ATLETA))
                .andExpect(jsonPath("$.content[0].nombreAtleta").value("Juan"))
                .andExpect(jsonPath("$.content[0].nombreComp").value("Juegos Nacionales"))
                .andExpect(jsonPath("$.content[0].estadoComp").value("En curso"))
                .andExpect(jsonPath("$.content[0].nombreTipoPrueba").value("100m planos"))
                .andExpect(jsonPath("$.content[0].unidadMedida").value("segundos"))
                .andExpect(jsonPath("$.content[0].valorMarca").value(9.92))
                .andExpect(jsonPath("$.content[0].puesto").value(1))
                .andExpect(jsonPath("$.content[0].fechaRegMarca").value("2024-06-04"));
    }

    @Test
    void listarDelegaPaginaTamanoBusquedaYFiltro() throws Exception {
        when(marcaService.obtenerPagina("1", "5", "Pérez", "2"))
                .thenReturn(new PaginaMarcasDTO(List.of(), 1, 5, 0, 0));

        mockMvc.perform(get("/api/marcas")
                        .param("page", "1")
                        .param("size", "5")
                        .param("busqueda", "Pérez")
                        .param("idTipoPrueba", "2"))
                .andExpect(status().isOk());

        verify(marcaService).obtenerPagina("1", "5", "Pérez", "2");
    }

    @Test
    void listarConParametrosInvalidosResponde400ConMensaje() throws Exception {
        when(marcaService.obtenerPagina("x", "10", null, null))
                .thenThrow(new ParametrosInvalidosException(
                        "Los parámetros de paginación no son válidos."));

        mockMvc.perform(get("/api/marcas").param("page", "x").param("size", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Los parámetros de paginación no son válidos."));
    }

    @Test
    void obtenerMarcaExistenteResponde200() throws Exception {
        when(marcaService.obtener(ID_MARCA)).thenReturn(respuesta());

        mockMvc.perform(get("/api/marcas/{id}", ID_MARCA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idMarca").value(ID_MARCA))
                .andExpect(jsonPath("$.ciAtleta").value(ID_ATLETA))
                .andExpect(jsonPath("$.idComp").value(ID_COMP));
    }

    @Test
    void obtenerMarcaInexistenteResponde404ConMensaje() throws Exception {
        when(marcaService.obtener("M999"))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe una marca con el ID M999."));

        mockMvc.perform(get("/api/marcas/{id}", "M999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una marca con el ID M999."));
    }

    @Test
    void crearMarcaValidaResponde200() throws Exception {
        when(marcaService.crear(any())).thenReturn(respuesta());

        mockMvc.perform(post("/api/marcas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_MARCA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idMarca").value(ID_MARCA))
                .andExpect(jsonPath("$.valorMarca").value(9.92))
                .andExpect(jsonPath("$.puesto").value(1));
    }

    @Test
    void crearMarcaInvalidaResponde400ConMensaje() throws Exception {
        when(marcaService.crear(any()))
                .thenThrow(new ValidacionMarcaException(
                        "Solo se pueden registrar marcas en competencias en estado "
                                + "\"En curso\" o \"Finalizada\"."));

        mockMvc.perform(post("/api/marcas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_MARCA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "Solo se pueden registrar marcas en competencias en estado "
                                + "\"En curso\" o \"Finalizada\"."));
    }

    @Test
    void crearConCuerpoNuloResponde400ConMensaje() throws Exception {
        when(marcaService.crear(null))
                .thenThrow(new ValidacionMarcaException("La solicitud no es válida."));

        mockMvc.perform(post("/api/marcas").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud no es válida."));
    }

    @Test
    void crearConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/marcas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"idAtleta\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void actualizarMarcaResponde200() throws Exception {
        when(marcaService.actualizar(eq(ID_MARCA), any())).thenReturn(respuesta());

        mockMvc.perform(put("/api/marcas/{id}", ID_MARCA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_MARCA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idMarca").value(ID_MARCA));
    }

    @Test
    void actualizarMarcaInexistenteResponde404ConMensaje() throws Exception {
        when(marcaService.actualizar(eq("M999"), any()))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe una marca con el ID M999."));

        mockMvc.perform(put("/api/marcas/{id}", "M999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_MARCA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una marca con el ID M999."));
    }

    @Test
    void eliminarMarcaResponde204() throws Exception {
        mockMvc.perform(delete("/api/marcas/{id}", ID_MARCA))
                .andExpect(status().isNoContent());

        verify(marcaService).eliminar(ID_MARCA);
    }

    @Test
    void eliminarMarcaInexistenteResponde404ConMensaje() throws Exception {
        doThrow(new RecursoNoEncontradoException(
                "No existe una marca con el ID M999."))
                .when(marcaService).eliminar("M999");

        mockMvc.perform(delete("/api/marcas/{id}", "M999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una marca con el ID M999."));
    }
}
