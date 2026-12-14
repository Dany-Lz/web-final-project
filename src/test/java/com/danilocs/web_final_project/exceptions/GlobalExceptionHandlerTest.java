package com.danilocs.web_final_project.exceptions;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ControladorPrueba())
                .setControllerAdvice(handler)
                .build();
    }

    @RestController
    public static class ControladorPrueba {

        @GetMapping("/prueba/autenticacion")
        public void autenticacion() {
            throw new BadCredentialsException("detalle interno");
        }

        @GetMapping("/prueba/acceso")
        public void acceso() {
            throw new AccessDeniedException("detalle interno");
        }

        @GetMapping("/prueba/validacion")
        public void validacion() {
            throw new ValidacionUsuarioException("El usuario es obligatorio.");
        }

        @GetMapping("/prueba/conflicto")
        public void conflicto() {
            throw new ConflictoUsuarioException("Ya existe una cuenta con ese correo electrónico.");
        }

        @GetMapping("/prueba/inexistente")
        public void inexistente() {
            throw new RecursoNoEncontradoException("No existe una cuenta con ese identificador.");
        }

        @GetMapping("/prueba/inesperado")
        public void inesperado() {
            throw new IllegalStateException("detalle interno que no debe mostrarse");
        }

        @PostMapping("/prueba/cuerpo")
        public void cuerpo(@Valid @RequestBody CuerpoDTO dto) {
        }
    }

    record CuerpoDTO(
            @NotBlank(message = "El campo es obligatorio.")
            String campo) {
    }

    @Test
    void autenticacionResponde401ConMensajeSinDetalles() throws Exception {
        mockMvc.perform(get("/prueba/autenticacion"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas."));
    }

    @Test
    void accesoDenegadoResponde403ConMensaje() throws Exception {
        mockMvc.perform(get("/prueba/acceso"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("El acceso está denegado."));
    }

    @Test
    void validacionUsuarioResponde400ConMensaje() throws Exception {
        mockMvc.perform(get("/prueba/validacion"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El usuario es obligatorio."));
    }

    @Test
    void conflictoUsuarioResponde409ConMensaje() throws Exception {
        mockMvc.perform(get("/prueba/conflicto"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("Ya existe una cuenta con ese correo electrónico."));
    }

    @Test
    void recursoNoEncontradoResponde404ConMensaje() throws Exception {
        mockMvc.perform(get("/prueba/inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje")
                        .value("No existe una cuenta con ese identificador."));
    }

    @Test
    void cuerpoInvalidoResponde400ConMensaje() throws Exception {
        mockMvc.perform(post("/prueba/cuerpo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"campo":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El campo es obligatorio."));
    }

    @Test
    void errorInesperadoResponde500SinDetallesInternos() throws Exception {
        mockMvc.perform(get("/prueba/inesperado"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje")
                        .value("Ocurrió un error inesperado en el servidor."));
    }

    @Test
    void validacionReporteResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionReporte(
                new ValidacionReporteException("La competencia es obligatoria."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("La competencia es obligatoria.", respuesta.getBody().get("mensaje"));
    }

    @Test
    void errorInesperadoDeReporteResponde500SinDetallesInternos() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleGeneralErrors(
                new RuntimeException("SQL interno no debe exponerse"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, respuesta.getStatusCode());
        assertEquals("Ocurrió un error inesperado en el servidor.",
                respuesta.getBody().get("mensaje"));
    }
}
