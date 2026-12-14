package com.danilocs.web_final_project.dto;

public record EntrenadorResponseDTO(
        String ci,
        String nombre,
        String apellidos,
        String direccion,
        long inscripcionesAsociadas
) {
}
