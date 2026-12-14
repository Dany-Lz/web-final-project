package com.danilocs.web_final_project.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UsuarioDetailsService usuarioDetailsService;

    @InjectMocks
    private JwtAuthenticationFilter filtro;

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest peticionConToken(String token) {
        MockHttpServletRequest peticion = new MockHttpServletRequest();
        peticion.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        return peticion;
    }

    private UserDetails detalles(String usuario, boolean habilitado) {
        return User.withUsername(usuario)
                .password("hash")
                .roles("CONSULTOR")
                .disabled(!habilitado)
                .build();
    }

    @Test
    void autenticaConTokenValidoYDevuelveTokenRenovado() throws Exception {
        when(jwtService.esValido("token")).thenReturn(true);
        when(jwtService.extraerUsuario("token")).thenReturn("ana");
        when(usuarioDetailsService.loadUserByUsername("ana"))
                .thenReturn(detalles("ana", true));
        when(jwtService.renovar("token")).thenReturn("token-renovado");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        MockFilterChain cadena = new MockFilterChain();

        filtro.doFilter(peticionConToken("token"), respuesta, cadena);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("ana", SecurityContextHolder.getContext().getAuthentication().getName());
        assertEquals("token-renovado", respuesta.getHeader("X-Token-Renovado"));
        assertNotNull(cadena.getRequest());
    }

    @Test
    void rechazaCuentaInactiva() throws Exception {
        when(jwtService.esValido("token")).thenReturn(true);
        when(jwtService.extraerUsuario("token")).thenReturn("inactiva");
        when(usuarioDetailsService.loadUserByUsername("inactiva"))
                .thenReturn(detalles("inactiva", false));
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        MockFilterChain cadena = new MockFilterChain();

        filtro.doFilter(peticionConToken("token"), respuesta, cadena);

        assertEquals(401, respuesta.getStatus());
        assertTrue(respuesta.getContentAsString().contains("No está autenticado."));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNull(cadena.getRequest());
    }

    @Test
    void rechazaTokenConCuentaInexistente() throws Exception {
        when(jwtService.esValido("token")).thenReturn(true);
        when(jwtService.extraerUsuario("token")).thenReturn("fantasma");
        when(usuarioDetailsService.loadUserByUsername("fantasma"))
                .thenThrow(new UsernameNotFoundException("Credenciales inválidas."));
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        MockFilterChain cadena = new MockFilterChain();

        filtro.doFilter(peticionConToken("token"), respuesta, cadena);

        assertEquals(401, respuesta.getStatus());
        assertNull(cadena.getRequest());
    }

    @Test
    void sinCabeceraDejaContinuarSinAutenticar() throws Exception {
        MockFilterChain cadena = new MockFilterChain();

        filtro.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), cadena);

        assertNotNull(cadena.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void tokenInvalidoDejaContinuarSinAutenticar() throws Exception {
        when(jwtService.esValido("malo")).thenReturn(false);
        MockFilterChain cadena = new MockFilterChain();

        filtro.doFilter(peticionConToken("malo"), new MockHttpServletResponse(), cadena);

        assertNotNull(cadena.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
