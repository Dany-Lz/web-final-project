package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.EntrenadorRequestDTO;
import com.danilocs.web_final_project.dto.EntrenadorResponseDTO;
import com.danilocs.web_final_project.dto.PaginaEntrenadoresDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionEntrenadorException;
import com.danilocs.web_final_project.service.EntrenadorService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

@WebMvcTest(EntrenadorController.class)
class EntrenadorControllerTest {

    private static final String JSON_ENTRENADOR = """
            { "ci": "75031000001", "nombre": "Ana", "apellidos": "Pérez", "direccion": "Calle 1" }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EntrenadorService entrenadorService;

    private EntrenadorResponseDTO ana() {
        return new EntrenadorResponseDTO("75031000001", "Ana", "Pérez", "Calle 1", 2);
    }

    @Test
    void listarResponde200ConMetadatos() throws Exception {
        PaginaEntrenadoresDTO pagina = new PaginaEntrenadoresDTO(List.of(ana()), 0, 10, 1, 1);
        when(entrenadorService.obtenerPagina(isNull(), isNull(), isNull())).thenReturn(pagina);

        mockMvc.perform(get("/api/entrenadores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ci").value("75031000001"))
                .andExpect(jsonPath("$.content[0].nombre").value("Ana"))
                .andExpect(jsonPath("$.content[0].apellidos").value("Pérez"))
                .andExpect(jsonPath("$.content[0].direccion").value("Calle 1"))
                .andExpect(jsonPath("$.content[0].inscripcionesAsociadas").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listarSinParametrosUsaLosDefaults() throws Exception {
        when(entrenadorService.obtenerPagina(isNull(), isNull(), isNull()))
                .thenReturn(new PaginaEntrenadoresDTO(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/entrenadores"))
                .andExpect(status().isOk());

        verify(entrenadorService).obtenerPagina(null, null, null);
    }

    @Test
    void listarDelegaPaginaTamanoYBusqueda() throws Exception {
        when(entrenadorService.obtenerPagina("2", "5", "Pérez"))
                .thenReturn(new PaginaEntrenadoresDTO(List.of(), 2, 5, 0, 0));

        mockMvc.perform(get("/api/entrenadores")
                        .param("page", "2")
                        .param("size", "5")
                        .param("busqueda", "Pérez"))
                .andExpect(status().isOk());

        verify(entrenadorService).obtenerPagina("2", "5", "Pérez");
    }

    @Test
    void paginacionInvalidaResponde400ConMensaje() throws Exception {
        when(entrenadorService.obtenerPagina("x", "10", null))
                .thenThrow(new ParametrosInvalidosException(
                        "Los parámetros de paginación no son válidos."));

        mockMvc.perform(get("/api/entrenadores").param("page", "x").param("size", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "Los parámetros de paginación no son válidos."));
    }

    @Test
    void obtenerEntrenadorExistenteResponde200() throws Exception {
        when(entrenadorService.obtener("75031000001")).thenReturn(ana());

        mockMvc.perform(get("/api/entrenadores/75031000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ci").value("75031000001"))
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.inscripcionesAsociadas").value(2));
    }

    @Test
    void obtenerEntrenadorInexistenteResponde404ConMensaje() throws Exception {
        when(entrenadorService.obtener("123"))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe un entrenador con el CI 123."));

        mockMvc.perform(get("/api/entrenadores/123"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe un entrenador con el CI 123."));
    }

    @Test
    void delegaElCiDeRutaAlServicioParaSuNormalizacion() throws Exception {
        when(entrenadorService.obtener("75031000001")).thenReturn(ana());

        mockMvc.perform(get("/api/entrenadores/75031000001"))
                .andExpect(status().isOk());

        verify(entrenadorService).obtener("75031000001");
    }

    @Test
    void crearEntrenadorValidoResponde200() throws Exception {
        when(entrenadorService.crear(any())).thenReturn(ana());

        mockMvc.perform(post("/api/entrenadores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_ENTRENADOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ci").value("75031000001"))
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.inscripcionesAsociadas").value(2));
    }

    @Test
    void crearEntrenadorInvalidoResponde400ConMensaje() throws Exception {
        when(entrenadorService.crear(any()))
                .thenThrow(new ValidacionEntrenadorException(
                        "El nombre del entrenador es obligatorio."));

        mockMvc.perform(post("/api/entrenadores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_ENTRENADOR))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "El nombre del entrenador es obligatorio."));
    }

    @Test
    void crearEntrenadorConCiDuplicadoResponde400ConMensaje() throws Exception {
        when(entrenadorService.crear(any()))
                .thenThrow(new ValidacionEntrenadorException(
                        "Ya existe un entrenador con el CI 75031000001."));

        mockMvc.perform(post("/api/entrenadores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_ENTRENADOR))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "Ya existe un entrenador con el CI 75031000001."));
    }

    @Test
    void crearConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/entrenadores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"ci\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void crearConTipoIncorrectoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/entrenadores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"ci\": { \"x\": 1 }, \"nombre\": \"Ana\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void crearConCuerpoNuloResponde400ConMensaje() throws Exception {
        when(entrenadorService.crear(null))
                .thenThrow(new ValidacionEntrenadorException("La solicitud no es válida."));

        mockMvc.perform(post("/api/entrenadores").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud no es válida."));
    }

    @Test
    void crearIgnoraCamposDesconocidosDelBody() throws Exception {
        when(entrenadorService.crear(any())).thenReturn(ana());
        String jsonConExtra = JSON_ENTRENADOR.replace(
                "\"nombre\": \"Ana\",",
                "\"nombre\": \"Ana\", \"campoExtra\": 123,");

        mockMvc.perform(post("/api/entrenadores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConExtra))
                .andExpect(status().isOk());

        ArgumentCaptor<EntrenadorRequestDTO> captor =
                ArgumentCaptor.forClass(EntrenadorRequestDTO.class);
        verify(entrenadorService).crear(captor.capture());
        assertEquals("Ana", captor.getValue().nombre());
    }

    @Test
    void actualizarEntrenadorValidoUsaElCiDeRutaYDelegaElBody() throws Exception {
        when(entrenadorService.actualizar(eq("75031000001"), any())).thenReturn(ana());
        String jsonConOtroCi = JSON_ENTRENADOR.replace(
                "\"ci\": \"75031000001\"", "\"ci\": \"123\"");

        mockMvc.perform(put("/api/entrenadores/75031000001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConOtroCi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ci").value("75031000001"));

        ArgumentCaptor<EntrenadorRequestDTO> captor =
                ArgumentCaptor.forClass(EntrenadorRequestDTO.class);
        verify(entrenadorService).actualizar(eq("75031000001"), captor.capture());
        assertEquals("123", captor.getValue().ci());
    }

    @Test
    void actualizarEntrenadorInexistenteResponde404ConMensaje() throws Exception {
        when(entrenadorService.actualizar(eq("75031000001"), any()))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe un entrenador con el CI 75031000001."));

        mockMvc.perform(put("/api/entrenadores/75031000001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_ENTRENADOR))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe un entrenador con el CI 75031000001."));
    }

    @Test
    void actualizarConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(put("/api/entrenadores/75031000001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"nombre\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void eliminarEntrenadorExistenteResponde204() throws Exception {
        mockMvc.perform(delete("/api/entrenadores/75031000001"))
                .andExpect(status().isNoContent());

        verify(entrenadorService).eliminar("75031000001");
    }

    @Test
    void eliminarEntrenadorInexistenteResponde404ConMensaje() throws Exception {
        doThrow(new RecursoNoEncontradoException(
                "No existe un entrenador con el CI 123."))
                .when(entrenadorService).eliminar("123");

        mockMvc.perform(delete("/api/entrenadores/123"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value(
                        "No existe un entrenador con el CI 123."));
    }
}
