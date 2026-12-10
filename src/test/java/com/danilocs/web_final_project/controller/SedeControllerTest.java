package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.PaginaSedesDTO;
import com.danilocs.web_final_project.dto.SedeRequestDTO;
import com.danilocs.web_final_project.dto.SedeResponseDTO;
import com.danilocs.web_final_project.dto.UnicidadSedeDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionSedeException;
import com.danilocs.web_final_project.service.SedeService;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SedeController.class)
class SedeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SedeService sedeService;

    private static final String JSON_SEDE = """
            { "id": "EST", "nombre": "Estadio", "idCiudad": "BOG" }
            """;

    private SedeResponseDTO estadio() {
        return new SedeResponseDTO("EST", "Estadio", "BOG", "Bogotá", "Colombia");
    }

    @Test
    void listarSedesResponde200ConMetadatos() throws Exception {
        PaginaSedesDTO pagina = new PaginaSedesDTO(List.of(estadio()), 0, 10, 1, 1);
        when(sedeService.obtenerPagina(isNull(), isNull(), isNull())).thenReturn(pagina);

        mockMvc.perform(get("/api/sedes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("EST"))
                .andExpect(jsonPath("$.content[0].nombre").value("Estadio"))
                .andExpect(jsonPath("$.content[0].idCiudad").value("BOG"))
                .andExpect(jsonPath("$.content[0].nombreCiudad").value("Bogotá"))
                .andExpect(jsonPath("$.content[0].nombrePais").value("Colombia"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listarDelegaPaginaTamanoYBusqueda() throws Exception {
        when(sedeService.obtenerPagina("2", "5", "Bogotá"))
                .thenReturn(new PaginaSedesDTO(List.of(), 2, 5, 0, 0));

        mockMvc.perform(get("/api/sedes")
                        .param("page", "2")
                        .param("size", "5")
                        .param("busqueda", "Bogotá"))
                .andExpect(status().isOk());

        verify(sedeService).obtenerPagina("2", "5", "Bogotá");
    }

    @Test
    void paginacionInvalidaResponde400ConMensaje() throws Exception {
        when(sedeService.obtenerPagina("x", "10", null))
                .thenThrow(new ParametrosInvalidosException(
                        "Los parámetros de paginación no son válidos."));

        mockMvc.perform(get("/api/sedes").param("page", "x").param("size", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "Los parámetros de paginación no son válidos."));
    }

    @Test
    void obtenerSedeExistenteResponde200() throws Exception {
        when(sedeService.obtener("EST")).thenReturn(estadio());

        mockMvc.perform(get("/api/sedes/EST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("EST"))
                .andExpect(jsonPath("$.nombreCiudad").value("Bogotá"));
    }

    @Test
    void obtenerSedeInexistenteResponde404ConMensaje() throws Exception {
        when(sedeService.obtener("ZZZ"))
                .thenThrow(new RecursoNoEncontradoException("No existe una sede con el ID ZZZ."));

        mockMvc.perform(get("/api/sedes/ZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una sede con el ID ZZZ."));
    }

    @Test
    void delegaElIdDeRutaAlServicioParaSuNormalizacion() throws Exception {
        when(sedeService.obtener("bog")).thenReturn(estadio());

        mockMvc.perform(get("/api/sedes/bog"))
                .andExpect(status().isOk());

        verify(sedeService).obtener("bog");
    }

    @Test
    void crearSedeValidaResponde200() throws Exception {
        when(sedeService.crear(any())).thenReturn(estadio());

        mockMvc.perform(post("/api/sedes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_SEDE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("EST"))
                .andExpect(jsonPath("$.nombrePais").value("Colombia"));
    }

    @Test
    void crearSedeInvalidaResponde400ConMensaje() throws Exception {
        when(sedeService.crear(any()))
                .thenThrow(new ValidacionSedeException("El ID de la sede es obligatorio."));

        mockMvc.perform(post("/api/sedes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_SEDE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El ID de la sede es obligatorio."));
    }

    @Test
    void crearConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/sedes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"id\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void crearConTipoIncorrectoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/sedes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"id\": { \"x\": 1 }, \"nombre\": \"Estadio\", \"idCiudad\": \"BOG\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void crearConCuerpoNuloResponde400ConMensaje() throws Exception {
        when(sedeService.crear(null))
                .thenThrow(new ValidacionSedeException("La solicitud no es válida."));

        mockMvc.perform(post("/api/sedes").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud no es válida."));
    }

    @Test
    void crearIgnoraCamposDesconocidosDelBody() throws Exception {
        when(sedeService.crear(any())).thenReturn(estadio());
        String jsonConExtra = JSON_SEDE.replace(
                "\"nombre\": \"Estadio\",",
                "\"nombre\": \"Estadio\", \"campoExtra\": 123,");

        mockMvc.perform(post("/api/sedes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConExtra))
                .andExpect(status().isOk());

        ArgumentCaptor<SedeRequestDTO> captor = ArgumentCaptor.forClass(SedeRequestDTO.class);
        verify(sedeService).crear(captor.capture());
        assertEquals("Estadio", captor.getValue().nombre());
    }

    @Test
    void actualizarSedeValidaUsaElIdDeRutaEIgnoraElIdDelCuerpo() throws Exception {
        when(sedeService.actualizar(eq("EST"), any())).thenReturn(estadio());
        String jsonConOtroId = JSON_SEDE.replace("\"id\": \"EST\"", "\"id\": \"X\"");

        mockMvc.perform(put("/api/sedes/EST")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConOtroId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("EST"));

        ArgumentCaptor<SedeRequestDTO> captor = ArgumentCaptor.forClass(SedeRequestDTO.class);
        verify(sedeService).actualizar(eq("EST"), captor.capture());
        assertEquals("X", captor.getValue().id());
    }

    @Test
    void actualizarSedeInexistenteResponde404ConMensaje() throws Exception {
        when(sedeService.actualizar(eq("ZZZ"), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe una sede con el ID ZZZ."));

        mockMvc.perform(put("/api/sedes/ZZZ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_SEDE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una sede con el ID ZZZ."));
    }

    @Test
    void eliminarSedeExistenteResponde204() throws Exception {
        mockMvc.perform(delete("/api/sedes/EST"))
                .andExpect(status().isNoContent());

        verify(sedeService).eliminar("EST");
    }

    @Test
    void eliminarSedeInexistenteResponde404ConMensaje() throws Exception {
        doThrow(new RecursoNoEncontradoException("No existe una sede con el ID ZZZ."))
                .when(sedeService).eliminar("ZZZ");

        mockMvc.perform(delete("/api/sedes/ZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una sede con el ID ZZZ."));
    }

    @Test
    void eliminarSedeConCompetenciasResponde400ConMensaje() throws Exception {
        doThrow(new ValidacionSedeException(SedeService.MENSAJE_DEPENDENCIA_COMPETENCIAS))
                .when(sedeService).eliminar("EST");

        mockMvc.perform(delete("/api/sedes/EST"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(SedeService.MENSAJE_DEPENDENCIA_COMPETENCIAS));
    }

    @Test
    void verificarUnicidadResponde200ConElBooleano() throws Exception {
        when(sedeService.verificarUnicidad("Estadio", "BOG", null))
                .thenReturn(new UnicidadSedeDTO(true));

        mockMvc.perform(get("/api/sedes/unicidad")
                        .param("nombre", "Estadio")
                        .param("idCiudad", "BOG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.existe").value(true));
    }

    @Test
    void verificarUnicidadDelegaElIdExcluir() throws Exception {
        when(sedeService.verificarUnicidad("Estadio", "BOG", "EST"))
                .thenReturn(new UnicidadSedeDTO(false));

        mockMvc.perform(get("/api/sedes/unicidad")
                        .param("nombre", "Estadio")
                        .param("idCiudad", "BOG")
                        .param("idExcluir", "EST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.existe").value(false));

        verify(sedeService).verificarUnicidad("Estadio", "BOG", "EST");
    }

    @Test
    void verificarUnicidadConIdExcluirInexistenteResponde404() throws Exception {
        when(sedeService.verificarUnicidad("Estadio", "BOG", "ZZZ"))
                .thenThrow(new RecursoNoEncontradoException("No existe una sede con el ID ZZZ."));

        mockMvc.perform(get("/api/sedes/unicidad")
                        .param("nombre", "Estadio")
                        .param("idCiudad", "BOG")
                        .param("idExcluir", "ZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una sede con el ID ZZZ."));
    }

    @Test
    void verificarUnicidadConParametrosInvalidosResponde400() throws Exception {
        when(sedeService.verificarUnicidad("", "BOG", null))
                .thenThrow(new ValidacionSedeException("El nombre de la sede es obligatorio."));

        mockMvc.perform(get("/api/sedes/unicidad")
                        .param("nombre", "")
                        .param("idCiudad", "BOG"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El nombre de la sede es obligatorio."));
    }

    @Test
    void laRutaUnicidadTienePrecedenciaSobreElId() throws Exception {
        when(sedeService.verificarUnicidad("Estadio", "BOG", null))
                .thenReturn(new UnicidadSedeDTO(false));

        mockMvc.perform(get("/api/sedes/unicidad")
                        .param("nombre", "Estadio")
                        .param("idCiudad", "BOG"))
                .andExpect(status().isOk());

        verify(sedeService).verificarUnicidad("Estadio", "BOG", null);
        verify(sedeService, never()).obtener(any());
    }
}
