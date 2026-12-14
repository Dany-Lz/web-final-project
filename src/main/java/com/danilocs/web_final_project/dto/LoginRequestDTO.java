package com.danilocs.web_final_project.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LoginRequestDTO(
        @NotBlank(message = "El usuario es obligatorio.")
        String usuario,
        @NotBlank(message = "La contraseña es obligatoria.")
        String clave
) {
}
