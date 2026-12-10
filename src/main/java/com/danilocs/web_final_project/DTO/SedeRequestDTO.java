package com.danilocs.web_final_project.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SedeRequestDTO(
        String id,
        String nombre,
        String idCiudad
) {
}
