package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.CiudadRequestDTO;
import com.danilocs.web_final_project.dto.CiudadResponseDTO;
import com.danilocs.web_final_project.dto.PaginaCiudadesDTO;
import com.danilocs.web_final_project.dto.UnicidadCiudadDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionCiudadException;
import com.danilocs.web_final_project.service.CiudadService;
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

@WebMvcTest(CiudadController.class)
class CiudadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CiudadService ciudadService;

    private static final String JSON_CIUDAD = """
            { "id": "BOG", "nombre": "Bogotá", "idPais": "COL" }
            """;

    private CiudadResponseDTO bogota() {
        return new CiudadResponseDTO("BOG", "Bogotá", "COL", "Colombia");
    }

    @Test
    void listarCiudadesResponde200ConMetadatos() throws Exception {
        PaginaCiudadesDTO pagina = new PaginaCiudadesDTO(List.of(bogota()), 0, 10, 1, 1);
        when(ciudadService.obtenerPagina(isNull(), isNull(), isNull())).thenReturn(pagina);

        mockMvc.perform(get("/api/ciudades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("BOG"))
                .andExpect(jsonPath("$.content[0].nombre").value("Bogotá"))
                .andExpect(jsonPath("$.content[0].idPais").value("COL"))
                .andExpect(jsonPath("$.content[0].nombrePais").value("Colombia"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listarDelegaPaginaTamanoYBusqueda() throws Exception {
        when(ciudadService.obtenerPagina("2", "5", "Bogotá"))
                .thenReturn(new PaginaCiudadesDTO(List.of(), 2, 5, 0, 0));

        mockMvc.perform(get("/api/ciudades")
                        .param("page", "2")
                        .param("size", "5")
                        .param("busqueda", "Bogotá"))
                .andExpect(status().isOk());

        verify(ciudadService).obtenerPagina("2", "5", "Bogotá");
    }

    @Test
    void paginacionInvalidaResponde400ConMensaje() throws Exception {
        when(ciudadService.obtenerPagina("x", "10", null))
                .thenThrow(new ParametrosInvalidosException(
                        "Los parámetros de paginación no son válidos."));

        mockMvc.perform(get("/api/ciudades").param("page", "x").param("size", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(
                        "Los parámetros de paginación no son válidos."));
    }

    @Test
    void obtenerCiudadExistenteResponde200() throws Exception {
        when(ciudadService.obtener("BOG")).thenReturn(bogota());

        mockMvc.perform(get("/api/ciudades/BOG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("BOG"))
                .andExpect(jsonPath("$.idPais").value("COL"));
    }

    @Test
    void obtenerCiudadInexistenteResponde404ConMensaje() throws Exception {
        when(ciudadService.obtener("ZZZ"))
                .thenThrow(new RecursoNoEncontradoException("No existe una ciudad con el ID ZZZ."));

        mockMvc.perform(get("/api/ciudades/ZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una ciudad con el ID ZZZ."));
    }

    @Test
    void crearCiudadValidaResponde200() throws Exception {
        when(ciudadService.crear(any())).thenReturn(bogota());

        mockMvc.perform(post("/api/ciudades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_CIUDAD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("BOG"))
                .andExpect(jsonPath("$.nombrePais").value("Colombia"));
    }

    @Test
    void crearCiudadInvalidaResponde400ConMensaje() throws Exception {
        when(ciudadService.crear(any()))
                .thenThrow(new ValidacionCiudadException("El ID de la ciudad es obligatorio."));

        mockMvc.perform(post("/api/ciudades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_CIUDAD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El ID de la ciudad es obligatorio."));
    }

    @Test
    void crearConJsonMalformadoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/ciudades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"id\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void crearConTipoIncorrectoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/api/ciudades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"id\": { \"x\": 1 }, \"nombre\": \"Bogotá\", \"idPais\": \"COL\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void crearConCuerpoNuloResponde400ConMensaje() throws Exception {
        when(ciudadService.crear(null))
                .thenThrow(new ValidacionCiudadException("La solicitud no es válida."));

        mockMvc.perform(post("/api/ciudades").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La solicitud no es válida."));
    }

    @Test
    void crearIgnoraCamposDesconocidosDelBody() throws Exception {
        when(ciudadService.crear(any())).thenReturn(bogota());
        String jsonConExtra = JSON_CIUDAD.replace(
                "\"nombre\": \"Bogotá\",",
                "\"nombre\": \"Bogotá\", \"campoExtra\": 123,");

        mockMvc.perform(post("/api/ciudades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConExtra))
                .andExpect(status().isOk());

        ArgumentCaptor<CiudadRequestDTO> captor = ArgumentCaptor.forClass(CiudadRequestDTO.class);
        verify(ciudadService).crear(captor.capture());
        assertEquals("Bogotá", captor.getValue().nombre());
    }

    @Test
    void actualizarCiudadValidaUsaElIdDeRuta() throws Exception {
        when(ciudadService.actualizar(eq("BOG"), any())).thenReturn(bogota());
        String jsonConOtroId = JSON_CIUDAD.replace("BOG", "XXX");

        mockMvc.perform(put("/api/ciudades/BOG")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonConOtroId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("BOG"));

        verify(ciudadService).actualizar(eq("BOG"), any());
    }

    @Test
    void actualizarCiudadInexistenteResponde404ConMensaje() throws Exception {
        when(ciudadService.actualizar(eq("ZZZ"), any()))
                .thenThrow(new RecursoNoEncontradoException("No existe una ciudad con el ID ZZZ."));

        mockMvc.perform(put("/api/ciudades/ZZZ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_CIUDAD))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una ciudad con el ID ZZZ."));
    }

    @Test
    void eliminarCiudadExistenteResponde204() throws Exception {
        mockMvc.perform(delete("/api/ciudades/BOG"))
                .andExpect(status().isNoContent());

        verify(ciudadService).eliminar("BOG");
    }

    @Test
    void eliminarCiudadInexistenteResponde404ConMensaje() throws Exception {
        doThrow(new RecursoNoEncontradoException("No existe una ciudad con el ID ZZZ."))
                .when(ciudadService).eliminar("ZZZ");

        mockMvc.perform(delete("/api/ciudades/ZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una ciudad con el ID ZZZ."));
    }

    @Test
    void eliminarCiudadConSedesResponde400ConMensaje() throws Exception {
        doThrow(new ValidacionCiudadException(CiudadService.MENSAJE_DEPENDENCIA_SEDES))
                .when(ciudadService).eliminar("HAB");

        mockMvc.perform(delete("/api/ciudades/HAB"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(CiudadService.MENSAJE_DEPENDENCIA_SEDES));
    }

    @Test
    void verificarUnicidadResponde200ConElBooleano() throws Exception {
        when(ciudadService.verificarUnicidad("Bogotá", "COL", null))
                .thenReturn(new UnicidadCiudadDTO(true));

        mockMvc.perform(get("/api/ciudades/unicidad")
                        .param("nombre", "Bogotá")
                        .param("idPais", "COL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.existe").value(true));
    }

    @Test
    void verificarUnicidadDelegaElIdExcluir() throws Exception {
        when(ciudadService.verificarUnicidad("Bogotá", "COL", "BOG"))
                .thenReturn(new UnicidadCiudadDTO(false));

        mockMvc.perform(get("/api/ciudades/unicidad")
                        .param("nombre", "Bogotá")
                        .param("idPais", "COL")
                        .param("idExcluir", "BOG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.existe").value(false));

        verify(ciudadService).verificarUnicidad("Bogotá", "COL", "BOG");
    }

    @Test
    void verificarUnicidadConIdExcluirInexistenteResponde404() throws Exception {
        when(ciudadService.verificarUnicidad("Bogotá", "COL", "ZZZ"))
                .thenThrow(new RecursoNoEncontradoException("No existe una ciudad con el ID ZZZ."));

        mockMvc.perform(get("/api/ciudades/unicidad")
                        .param("nombre", "Bogotá")
                        .param("idPais", "COL")
                        .param("idExcluir", "ZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe una ciudad con el ID ZZZ."));
    }

    @Test
    void verificarUnicidadConParametrosInvalidosResponde400() throws Exception {
        when(ciudadService.verificarUnicidad("", "COL", null))
                .thenThrow(new ValidacionCiudadException("El nombre de la ciudad es obligatorio."));

        mockMvc.perform(get("/api/ciudades/unicidad")
                        .param("nombre", "")
                        .param("idPais", "COL"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El nombre de la ciudad es obligatorio."));
    }
}
