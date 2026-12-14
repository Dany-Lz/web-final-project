package com.danilocs.web_final_project.dto;

import com.danilocs.web_final_project.model.Rol;

public record LoginResponseDTO(
        String token,
        String usuario,
        String correo,
        Rol rol
) {
}
