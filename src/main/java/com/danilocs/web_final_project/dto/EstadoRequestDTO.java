package com.danilocs.web_final_project.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EstadoRequestDTO(
        @NotNull(message = "El estado es obligatorio.")
        Boolean activo
) {
}
