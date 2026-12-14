package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.EstadoRequestDTO;
import com.danilocs.web_final_project.dto.ResetClaveRequestDTO;
import com.danilocs.web_final_project.dto.RolRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.service.UsuarioService;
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

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponseDTO> listar() {
        return usuarioService.listar();
    }

    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> crear(@Valid @RequestBody UsuarioRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(dto));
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
                                              @Valid @RequestBody ResetClaveRequestDTO dto) {
        usuarioService.resetearClave(id, dto.claveNueva());
        return ResponseEntity.noContent().build();
    }
}
