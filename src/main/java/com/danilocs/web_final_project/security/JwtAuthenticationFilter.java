package com.danilocs.web_final_project.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String CABECERA_RENOVACION = "X-Token-Renovado";
    private static final String PREFIJO_BEARER = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   UsuarioDetailsService usuarioDetailsService) {
        this.jwtService = jwtService;
        this.usuarioDetailsService = usuarioDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera == null || !cabecera.startsWith(PREFIJO_BEARER)) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = cabecera.substring(PREFIJO_BEARER.length()).trim();
        if (token.isEmpty() || !jwtService.esValido(token)) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            String nombre = jwtService.extraerUsuario(token);
            UserDetails detalles = usuarioDetailsService.loadUserByUsername(nombre);
            if (!detalles.isEnabled()) {
                RespuestaErrorSeguridad.escribir(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "No está autenticado.");
                return;
            }
            UsernamePasswordAuthenticationToken autenticacion =
                    new UsernamePasswordAuthenticationToken(
                            detalles, null, detalles.getAuthorities());
            autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(autenticacion);
            response.setHeader(CABECERA_RENOVACION, jwtService.renovar(token));
        } catch (UsernameNotFoundException excepcion) {
            RespuestaErrorSeguridad.escribir(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "No está autenticado.");
            return;
        } catch (JwtException | IllegalArgumentException excepcion) {
            SecurityContextHolder.clearContext();
        }
        filterChain.doFilter(request, response);
    }
}
