package com.danilocs.web_final_project.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EntrenadorRequestDTO(
        String ci,
        String nombre,
        String apellidos,
        String direccion
) {
}
