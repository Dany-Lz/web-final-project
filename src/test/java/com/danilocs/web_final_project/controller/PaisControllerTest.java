package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionPaisException;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.service.PaisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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

@WebMvcTest(PaisController.class)
class PaisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaisService paisService;

    private static final String JSON_PAIS = """
            { "id": "CUB", "nombre": "Cuba" }
            """;

    private Pais cuba() {
        return new Pais("CUB", "Cuba");
    }

    @Test
    void listarPaisesResponde200ConElArray() throws Exception {
        when(paisService.listar()).thenReturn(List.of(cuba(), new Pais("ESP", "España")));

        mockMvc.perform(get("/api/paises"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("CUB"))
                .andExpect(jsonPath("$[0].nombre").value("Cuba"))
                .andExpect(jsonPath("$[1].id").value("ESP"));
    }

    @Test
    void obtenerPaisExistenteResponde200() throws Exception {
        when(paisService.obtener("CUB")).thenReturn(cuba());

        mockMvc.perform(get("/api/paises/CUB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("CUB"))
                .andExpect(jsonPath("$.nombre").value("Cuba"));
    }

    @Test
    void obtenerPaisInexistenteResponde404ConMensaje() throws Exception {
        when(paisService.obtener("ZZZ"))
                .thenThrow(new RecursoNoEncontradoException("No existe un país con el ID ZZZ."));

        mockMvc.perform(get("/api/paises/ZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un país con el ID ZZZ."));
    }

    @Test
    void crearPaisValidoResponde200() throws Exception {
        when(paisService.crear(any())).thenReturn(cuba());

        mockMvc.perform(post("/api/paises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_PAIS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("CUB"))
                .andExpect(jsonPath("$.nombre").value("Cuba"));
    }

    @Test
    void crearPaisInvalidoResponde400ConMensaje() throws Exception {
        when(paisService.crear(any()))
                .thenThrow(new ValidacionPaisException("El ID del país es obligatorio."));

        mockMvc.perform(post("/api/paises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_PAIS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El ID del país es obligatorio."));
    }

    @Test
    void crearPaisDuplicadoResponde400ConMensaje() throws Exception {
        when(paisService.crear(any()))
                .thenThrow(new ValidacionPaisException("Ya existe un país con el ID CUB."));

        mockMvc.perform(post("/api/paises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_PAIS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un país con el ID CUB."));
    }

    @Test
    void crearPaisConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/paises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"id\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void actualizarPaisValidoUsaElIdDeRuta() throws Exception {
        when(paisService.actualizar(eq("CUB"), any())).thenReturn(cuba());
        String jsonConOtroId = JSON_PAIS.replace("CUB", "XXX");

        mockMvc.perform(put("/api/paises/CUB")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConOtroId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("CUB"));

        verify(paisService).actualizar(eq("CUB"), any());
    }

    @Test
    void actualizarPaisInexistenteResponde404ConMensaje() throws Exception {
        when(paisService.actualizar(eq("CUB"), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe un país con el ID CUB."));

        mockMvc.perform(put("/api/paises/CUB")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_PAIS))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un país con el ID CUB."));
    }

    @Test
    void eliminarPaisExistenteResponde204() throws Exception {
        mockMvc.perform(delete("/api/paises/CUB"))
                .andExpect(status().isNoContent());

        verify(paisService).eliminar("CUB");
    }

    @Test
    void eliminarPaisInexistenteResponde404ConMensaje() throws Exception {
        doThrow(new RecursoNoEncontradoException("No existe un país con el ID ZZZ."))
                .when(paisService).eliminar("ZZZ");

        mockMvc.perform(delete("/api/paises/ZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un país con el ID ZZZ."));
    }

    @Test
    void eliminarPaisConDependenciasResponde400ConMensajeDelTrigger() throws Exception {
        doThrow(new ValidacionPaisException(PaisService.MENSAJE_DEPENDENCIA_ATLETAS))
                .when(paisService).eliminar("CUB");

        mockMvc.perform(delete("/api/paises/CUB"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(PaisService.MENSAJE_DEPENDENCIA_ATLETAS));
    }
}
