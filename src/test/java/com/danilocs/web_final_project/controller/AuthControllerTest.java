package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.CambioClaveRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import com.danilocs.web_final_project.security.JwtService;
import com.danilocs.web_final_project.service.CorreoService;
import com.danilocs.web_final_project.service.ResultadoCorreo;
import com.danilocs.web_final_project.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private CorreoService correoService;

    private Authentication autenticacion(String nombre) {
        UserDetails detalles = User.withUsername(nombre)
                .password("hash")
                .roles("CONSULTOR")
                .build();
        return new UsernamePasswordAuthenticationToken(detalles, null, detalles.getAuthorities());
    }

    private Usuario cuenta() {
        Usuario cuenta = new Usuario("ana", "ana@example.com", "hash", Rol.CONSULTOR);
        cuenta.setId(7L);
        return cuenta;
    }

    @Test
    void loginCorrectoDevuelveTokenYCuentaSinClave() throws Exception {
        when(authenticationManager.authenticate(any())).thenReturn(autenticacion("ana"));
        when(usuarioRepository.findByUsuarioIgnoreCase("ana")).thenReturn(Optional.of(cuenta()));
        when(jwtService.generarToken("ana", Rol.CONSULTOR)).thenReturn("token-123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"  ana  ","clave":"clave1234"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-123"))
                .andExpect(jsonPath("$.usuario").value("ana"))
                .andExpect(jsonPath("$.correo").value("ana@example.com"))
                .andExpect(jsonPath("$.rol").value("CONSULTOR"))
                .andExpect(jsonPath("$.clave").doesNotExist())
                .andExpect(jsonPath("$.claveHash").doesNotExist());
    }

    @Test
    void credencialesInvalidasResponden401ConMensajeGenerico() throws Exception {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("no importa"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"ana","clave":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas."));
    }

    @Test
    void cuentaInactivaResponde401ConElMismoMensaje() throws Exception {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new DisabledException("cuenta inactiva"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"ana","clave":"clave1234"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas."));
    }

    @Test
    void credencialesVaciasResponden401ConMensajeGenerico() throws Exception {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("vacías"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"","clave":""}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas."));
    }

    @Test
    void logoutResponde204() throws Exception {
        mockMvc.perform(post("/api/auth/logout")
                        .principal(autenticacion("ana")))
                .andExpect(status().isNoContent());
    }

    @Test
    void cambiarClavePropiaResponde204YUsaLaCuentaAutenticada() throws Exception {
        UsuarioResponseDTO respuesta = new UsuarioResponseDTO(
                7L, "ana", "ana@example.com", Rol.CONSULTOR, true);
        when(usuarioService.cambiarClavePropia(eq("ana"), any(CambioClaveRequestDTO.class)))
                .thenReturn(respuesta);
        when(correoService.avisarCambioClave(respuesta)).thenReturn(ResultadoCorreo.ENVIADO);

        mockMvc.perform(post("/api/auth/cambiar-clave")
                        .principal(autenticacion("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claveActual":"clave1234","claveNueva":"nuevaClave1"}
                                """))
                .andExpect(status().isNoContent());

        verify(usuarioService).cambiarClavePropia(eq("ana"), any(CambioClaveRequestDTO.class));
        verify(correoService).avisarCambioClave(respuesta);
    }

    @Test
    void cambiarClaveMarcaAvisoNoConfirmadoSiElCorreoFalla() throws Exception {
        UsuarioResponseDTO respuesta = new UsuarioResponseDTO(
                7L, "ana", "ana@example.com", Rol.CONSULTOR, true);
        when(usuarioService.cambiarClavePropia(eq("ana"), any(CambioClaveRequestDTO.class)))
                .thenReturn(respuesta);
        when(correoService.avisarCambioClave(respuesta))
                .thenReturn(ResultadoCorreo.NO_CONFIRMADO);

        mockMvc.perform(post("/api/auth/cambiar-clave")
                        .principal(autenticacion("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claveActual":"clave1234","claveNueva":"nuevaClave1"}
                                """))
                .andExpect(status().isNoContent())
                .andExpect(header().string(
                        CorreoAvisoHttp.HEADER, CorreoAvisoHttp.NO_CONFIRMADO));
    }

    @Test
    void cambiarClaveConNuevaCortaResponde400YNoLlamaAlServicio() throws Exception {
        mockMvc.perform(post("/api/auth/cambiar-clave")
                        .principal(autenticacion("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claveActual":"clave1234","claveNueva":"corta"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje")
                        .value("La nueva contraseña debe tener entre 8 y 72 caracteres."));

        verify(usuarioService, never()).cambiarClavePropia(any(), any());
    }

    @Test
    void cambiarClaveSinActualResponde400() throws Exception {
        mockMvc.perform(post("/api/auth/cambiar-clave")
                        .principal(autenticacion("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claveNueva":"nuevaClave1"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La contraseña actual es obligatoria."));

        verify(usuarioService, never()).cambiarClavePropia(any(), any());
    }

    @Test
    void cambiarClaveConJsonMalformadoResponde400() throws Exception {
        mockMvc.perform(post("/api/auth/cambiar-clave")
                        .principal(autenticacion("ana"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"claveActual\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void loginSinCuerpoResponde400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es un JSON válido."));
    }

    @Test
    void principalDeLoginSeNormalizaAntesDeAutenticar() throws Exception {
        when(authenticationManager.authenticate(any())).thenReturn(autenticacion("ana"));
        when(usuarioRepository.findByUsuarioIgnoreCase("ana")).thenReturn(Optional.of(cuenta()));
        when(jwtService.generarToken("ana", Rol.CONSULTOR)).thenReturn("token-123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":" ana ","clave":"clave1234"}
                                """))
                .andExpect(status().isOk());

        verify(authenticationManager).authenticate(
                org.mockito.ArgumentMatchers.argThat(a ->
                        "ana".equals(a.getPrincipal()) && "clave1234".equals(a.getCredentials())));
    }

    @Test
    void rolDelUsuarioSeReflejaEnLaRespuesta() throws Exception {
        Usuario organizador = new Usuario(
                "org", "org@example.com", "hash", Rol.ORGANIZADOR);
        when(authenticationManager.authenticate(any())).thenReturn(autenticacion("org"));
        when(usuarioRepository.findByUsuarioIgnoreCase("org")).thenReturn(Optional.of(organizador));
        when(jwtService.generarToken("org", Rol.ORGANIZADOR)).thenReturn("token-org");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"org","clave":"clave1234"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ORGANIZADOR"));
    }
}
