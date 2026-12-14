package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.exceptions.ConflictoUsuarioException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.service.CorreoService;
import com.danilocs.web_final_project.service.ResultadoCorreo;
import com.danilocs.web_final_project.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private CorreoService correoService;

    private Authentication autenticacion(String nombre) {
        return new UsernamePasswordAuthenticationToken(nombre, null, List.of());
    }

    private UsuarioResponseDTO respuesta(String usuario, Rol rol, boolean activo) {
        return new UsuarioResponseDTO(
                1L, usuario, usuario + "@example.com", rol, activo);
    }

    @Test
    void listarDevuelveCuentasSinClave() throws Exception {
        when(usuarioService.listar()).thenReturn(List.of(
                respuesta("ana", Rol.CONSULTOR, true),
                respuesta("bruno", Rol.ORGANIZADOR, false)));

        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usuario").value("ana"))
                .andExpect(jsonPath("$[0].rol").value("CONSULTOR"))
                .andExpect(jsonPath("$[1].activo").value(false))
                .andExpect(jsonPath("$[0].clave").doesNotExist())
                .andExpect(jsonPath("$[0].claveHash").doesNotExist());
    }

    @Test
    void crearCuentaValidaResponde201() throws Exception {
        when(usuarioService.crear(any())).thenReturn(respuesta("ana", Rol.ORGANIZADOR, true));
        when(correoService.avisarAlta(any())).thenReturn(ResultadoCorreo.ENVIADO);

        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuario":"ana",
                                  "correo":"ana@example.com",
                                  "clave":"clave1234",
                                  "rol":"ORGANIZADOR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario").value("ana"))
                .andExpect(jsonPath("$.rol").value("ORGANIZADOR"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.claveHash").doesNotExist());

        verify(correoService).avisarAlta(any());
    }

    @Test
    void crearCuentaMarcaAvisoNoConfirmadoSiElCorreoFalla() throws Exception {
        when(usuarioService.crear(any())).thenReturn(respuesta("ana", Rol.ORGANIZADOR, true));
        when(correoService.avisarAlta(any())).thenReturn(ResultadoCorreo.NO_CONFIRMADO);

        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuario":"ana",
                                  "correo":"ana@example.com",
                                  "clave":"clave1234",
                                  "rol":"ORGANIZADOR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        CorreoAvisoHttp.HEADER, CorreoAvisoHttp.NO_CONFIRMADO));
    }

    @Test
    void crearCuentaDuplicadaResponde409ConMensaje() throws Exception {
        when(usuarioService.crear(any()))
                .thenThrow(new ConflictoUsuarioException(
                        "Ya existe una cuenta con ese nombre de usuario."));

        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuario":"ana",
                                  "correo":"ana@example.com",
                                  "clave":"clave1234",
                                  "rol":"CONSULTOR"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("Ya existe una cuenta con ese nombre de usuario."));
    }

    @Test
    void crearCuentaConCorreoInvalidoResponde400() throws Exception {
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuario":"ana",
                                  "correo":"correo-invalido",
                                  "clave":"clave1234"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje")
                        .value("El correo no tiene un formato válido."));

        verify(usuarioService, never()).crear(any());
    }

    @Test
    void crearCuentaConClaveCortaResponde400() throws Exception {
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuario":"ana",
                                  "correo":"ana@example.com",
                                  "clave":"corta"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje")
                        .value("La contraseña debe tener entre 8 y 72 caracteres."));

        verify(usuarioService, never()).crear(any());
    }

    @Test
    void cambiarRolResponde200() throws Exception {
        when(usuarioService.cambiarRol(1L, Rol.ADMINISTRADOR))
                .thenReturn(respuesta("ana", Rol.ADMINISTRADOR, true));

        mockMvc.perform(put("/api/usuarios/1/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"ADMINISTRADOR"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"));

        verify(usuarioService).cambiarRol(1L, Rol.ADMINISTRADOR);
    }

    @Test
    void cambiarEstadoUsaLaCuentaAutenticada() throws Exception {
        when(usuarioService.cambiarEstado(2L, false, "admin"))
                .thenReturn(respuesta("bruno", Rol.CONSULTOR, false));

        mockMvc.perform(put("/api/usuarios/2/estado")
                        .principal(autenticacion("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"activo":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        verify(usuarioService).cambiarEstado(2L, false, "admin");
    }

    @Test
    void cambiarEstadoSinValorResponde400() throws Exception {
        mockMvc.perform(put("/api/usuarios/2/estado")
                        .principal(autenticacion("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El estado es obligatorio."));

        verify(usuarioService, never()).cambiarEstado(anyLong(), anyBoolean(), anyString());
    }

    @Test
    void resetearClaveResponde204() throws Exception {
        UsuarioResponseDTO cuenta = respuesta("ana", Rol.CONSULTOR, true);
        when(usuarioService.resetearClave(3L, "nuevaClave1")).thenReturn(cuenta);
        when(correoService.avisarReseteo(cuenta)).thenReturn(ResultadoCorreo.ENVIADO);

        mockMvc.perform(post("/api/usuarios/3/reset-clave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claveNueva":"nuevaClave1"}
                                """))
                .andExpect(status().isNoContent());

        verify(usuarioService).resetearClave(3L, "nuevaClave1");
        verify(correoService).avisarReseteo(cuenta);
    }

    @Test
    void resetearClaveDeCuentaInactivaTambienNotifica() throws Exception {
        UsuarioResponseDTO inactiva = respuesta("inactivo", Rol.CONSULTOR, false);
        when(usuarioService.resetearClave(6L, "nuevaClave1")).thenReturn(inactiva);
        when(correoService.avisarReseteo(inactiva)).thenReturn(ResultadoCorreo.ENVIADO);

        mockMvc.perform(post("/api/usuarios/6/reset-clave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claveNueva":"nuevaClave1"}
                                """))
                .andExpect(status().isNoContent());

        verify(correoService).avisarReseteo(inactiva);
    }

    @Test
    void resetearClaveMarcaAvisoNoConfirmadoSiElCorreoFalla() throws Exception {
        UsuarioResponseDTO cuenta = respuesta("ana", Rol.CONSULTOR, true);
        when(usuarioService.resetearClave(3L, "nuevaClave1")).thenReturn(cuenta);
        when(correoService.avisarReseteo(cuenta)).thenReturn(ResultadoCorreo.NO_CONFIRMADO);

        mockMvc.perform(post("/api/usuarios/3/reset-clave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claveNueva":"nuevaClave1"}
                                """))
                .andExpect(status().isNoContent())
                .andExpect(header().string(
                        CorreoAvisoHttp.HEADER, CorreoAvisoHttp.NO_CONFIRMADO));
    }

    @Test
    void resetearClaveCortaResponde400() throws Exception {
        mockMvc.perform(post("/api/usuarios/3/reset-clave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claveNueva":"corta"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje")
                        .value("La nueva contraseña debe tener entre 8 y 72 caracteres."));

        verify(usuarioService, never()).resetearClave(any(), any());
    }

    @Test
    void cuentaInexistenteResponde404ConMensaje() throws Exception {
        when(usuarioService.cambiarRol(eq(9L), any()))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe una cuenta con ese identificador."));

        mockMvc.perform(put("/api/usuarios/9/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"CONSULTOR"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje")
                        .value("No existe una cuenta con ese identificador."));
    }

    @Test
    void cambiarRolSinValorResponde400() throws Exception {
        mockMvc.perform(put("/api/usuarios/1/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El rol es obligatorio."));
    }

    @Test
    void idNoNumericoResponde400() throws Exception {
        mockMvc.perform(put("/api/usuarios/abc/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"CONSULTOR"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje")
                        .value("El parámetro 'id' debe ser un número entero válido."));
    }
}
