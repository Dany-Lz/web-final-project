package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.EstadoRequestDTO;
import com.danilocs.web_final_project.dto.ResetClaveRequestDTO;
import com.danilocs.web_final_project.dto.RolRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.service.CorreoService;
import com.danilocs.web_final_project.service.UsuarioService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final CorreoService correoService;

    public UsuarioController(UsuarioService usuarioService, CorreoService correoService) {
        this.usuarioService = usuarioService;
        this.correoService = correoService;
    }

    @GetMapping
    public List<UsuarioResponseDTO> listar() {
        return usuarioService.listar();
    }

    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> crear(@Valid @RequestBody UsuarioRequestDTO dto,
                                                    HttpServletResponse response) {
        UsuarioResponseDTO cuenta = usuarioService.crear(dto);
        CorreoAvisoHttp.aplicar(response, correoService.avisarAlta(cuenta));
        return ResponseEntity.status(HttpStatus.CREATED).body(cuenta);
    }

    @PutMapping("/{id}/rol")
    public UsuarioResponseDTO cambiarRol(@PathVariable Long id,
                                         @Valid @RequestBody RolRequestDTO dto) {
        return usuarioService.cambiarRol(id, dto.rol());
    }

    @PutMapping("/{id}/estado")
    public UsuarioResponseDTO cambiarEstado(@PathVariable Long id,
                                            @Valid @RequestBody EstadoRequestDTO dto,
                                            Authentication autenticacion) {
        String usuario = autenticacion == null ? "" : autenticacion.getName();
        return usuarioService.cambiarEstado(id, dto.activo(), usuario);
    }

    @PostMapping("/{id}/reset-clave")
    public ResponseEntity<Void> resetearClave(@PathVariable Long id,
                                              @Valid @RequestBody ResetClaveRequestDTO dto,
                                              HttpServletResponse response) {
        UsuarioResponseDTO cuenta = usuarioService.resetearClave(id, dto.claveNueva());
        CorreoAvisoHttp.aplicar(response, correoService.avisarReseteo(cuenta));
        return ResponseEntity.noContent().build();
    }
}
