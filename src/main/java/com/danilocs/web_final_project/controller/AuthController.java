package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.CambioClaveRequestDTO;
import com.danilocs.web_final_project.dto.LoginRequestDTO;
import com.danilocs.web_final_project.dto.LoginResponseDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import com.danilocs.web_final_project.security.JwtService;
import com.danilocs.web_final_project.service.CorreoService;
import com.danilocs.web_final_project.service.UsuarioService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final CorreoService correoService;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtService jwtService,
                          UsuarioRepository usuarioRepository,
                          UsuarioService usuarioService,
                          CorreoService correoService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.correoService = correoService;
    }

    @PostMapping("/login")
    public LoginResponseDTO login(@RequestBody LoginRequestDTO dto) {
        String usuario = dto == null ? "" : normalizar(dto.usuario());
        String clave = dto == null || dto.clave() == null ? "" : dto.clave();
        Authentication autenticacion = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(usuario, clave));
        Usuario cuenta = usuarioRepository.findByUsuarioIgnoreCase(autenticacion.getName())
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas."));
        String token = jwtService.generarToken(cuenta.getUsuario(), cuenta.getRol());
        return new LoginResponseDTO(
                token, cuenta.getUsuario(), cuenta.getCorreo(), cuenta.getRol());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/cambiar-clave")
    public ResponseEntity<Void> cambiarClave(Authentication autenticacion,
                                             @Valid @RequestBody CambioClaveRequestDTO dto,
                                             HttpServletResponse response) {
        String usuario = autenticacion == null ? "" : autenticacion.getName();
        UsuarioResponseDTO cuenta = usuarioService.cambiarClavePropia(usuario, dto);
        CorreoAvisoHttp.aplicar(response, correoService.avisarCambioClave(cuenta));
        return ResponseEntity.noContent().build();
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
