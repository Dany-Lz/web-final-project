package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.PaginaAtletasDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionAtletaException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.service.AtletaService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AtletaController.class)
class AtletaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AtletaService atletaService;

    @MockitoBean
    private AtletaRepository atletaRepository;

    private static final String JSON_ATLETA = """
            {
              "numId": "90010112345",
              "nombre": "Ana",
              "apellidos": "Pérez",
              "fechaNacimiento": "1990-01-01",
              "sexo": "M",
              "contacto": "5551234567",
              "categoria": "Amateur",
              "pais": { "id": "CU" }
            }
            """;

    private Atleta atleta() {
        return new Atleta("90010112345", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", "5551234567", "Amateur", new Pais("CU", "Cuba"));
    }

    @Test
    void sinParametrosUsaPaginaCeroYDiez() throws Exception {
        when(atletaService.obtenerPagina(0, 10, null))
                .thenReturn(new PaginaAtletasDTO(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/atletas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));

        verify(atletaService).obtenerPagina(0, 10, null);
    }

    @Test
    void paginaNegativaResponde400() throws Exception {
        mockMvc.perform(get("/api/atletas").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El número de página no puede ser negativo."));
    }

    @Test
    void paginaNoNumericaResponde400() throws Exception {
        mockMvc.perform(get("/api/atletas").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El parámetro 'page' debe ser un número entero válido."));
    }

    @Test
    void tamanoCeroResponde400() throws Exception {
        mockMvc.perform(get("/api/atletas").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El tamaño de página debe ser al menos 1."));
    }

    @Test
    void tamanoMayorACienResponde400() throws Exception {
        mockMvc.perform(get("/api/atletas").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El tamaño de página no puede superar 100."));
    }

    @Test
    void crearAtletaValidoResponde200() throws Exception {
        when(atletaService.crear(any())).thenReturn(atleta());

        mockMvc.perform(post("/api/atletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_ATLETA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numId").value("90010112345"))
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.apellidos").value("Pérez"));
    }

    @Test
    void crearAtletaInvalidoResponde400ConMensaje() throws Exception {
        when(atletaService.crear(any()))
                .thenThrow(new ValidacionAtletaException("La categoría es obligatoria."));

        mockMvc.perform(post("/api/atletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_ATLETA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La categoría es obligatoria."));
    }

    @Test
    void crearAtletaDuplicadoResponde400ConMensaje() throws Exception {
        when(atletaService.crear(any()))
                .thenThrow(new ValidacionAtletaException("Ya existe un atleta con ese ID."));

        mockMvc.perform(post("/api/atletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_ATLETA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un atleta con ese ID."));
    }

    @Test
    void crearAtletaConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/atletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"nombre\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void actualizarAtletaValidoResponde200YUsaIdDeRuta() throws Exception {
        when(atletaService.actualizar(eq("90010112345"), any())).thenReturn(atleta());
        String jsonConOtroId = JSON_ATLETA.replace("90010112345", "11111111111");

        mockMvc.perform(put("/api/atletas/90010112345")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConOtroId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numId").value("90010112345"));

        verify(atletaService).actualizar(eq("90010112345"), any());
    }

    @Test
    void actualizarAtletaInexistenteResponde404ConMensaje() throws Exception {
        when(atletaService.actualizar(eq("90010112345"), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un atleta con ese ID."));

        mockMvc.perform(put("/api/atletas/90010112345")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_ATLETA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un atleta con ese ID."));
    }
}
