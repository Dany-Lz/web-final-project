package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.TipoPruebaDTO;
import com.danilocs.web_final_project.service.TipoPruebaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TipoPruebaController.class)
class TipoPruebaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TipoPruebaService tipoPruebaService;

    @Test
    void listaLosTiposDePruebaOrdenados() throws Exception {
        when(tipoPruebaService.listar()).thenReturn(List.of(
                new TipoPruebaDTO(1, "100m planos", "segundos"),
                new TipoPruebaDTO(2, "200m planos", "segundos"),
                new TipoPruebaDTO(5, "Lanzamiento de bala", "metros")));

        mockMvc.perform(get("/api/tipos-prueba"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idTipoPrueba").value(1))
                .andExpect(jsonPath("$[0].nombre").value("100m planos"))
                .andExpect(jsonPath("$[0].unidadMedida").value("segundos"))
                .andExpect(jsonPath("$[2].idTipoPrueba").value(5))
                .andExpect(jsonPath("$[2].nombre").value("Lanzamiento de bala"))
                .andExpect(jsonPath("$[2].unidadMedida").value("metros"));
    }

    @Test
    void noExponeEndpointsDeEscritura() {
        Method[] metodos = TipoPruebaController.class.getDeclaredMethods();

        long escritura = Arrays.stream(metodos)
                .filter(metodo -> metodo.isAnnotationPresent(PostMapping.class)
                        || metodo.isAnnotationPresent(PutMapping.class)
                        || metodo.isAnnotationPresent(DeleteMapping.class)
                        || metodo.isAnnotationPresent(PatchMapping.class))
                .count();

        assertEquals(0, escritura);
        assertTrue(Arrays.stream(metodos).anyMatch(metodo -> metodo.isAnnotationPresent(GetMapping.class)));
    }
}
