package com.danilocs.web_final_project.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AtletaRequestDTO(
        String numId,
        String nombre,
        String apellidos,
        LocalDate fechaNacimiento,
        String sexo,
        String contacto,
        String categoria,
        PaisRef pais
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaisRef(String id) {
    }
}
