package com.danilocs.web_final_project.dto;

import com.danilocs.web_final_project.model.Rol;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RolRequestDTO(
        @NotNull(message = "El rol es obligatorio.")
        Rol rol
) {
}
