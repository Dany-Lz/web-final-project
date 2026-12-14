package com.danilocs.web_final_project.dto;

import com.danilocs.web_final_project.model.Rol;

public record UsuarioResponseDTO(
        Long id,
        String usuario,
        String correo,
        Rol rol,
        boolean activo
) {
}
