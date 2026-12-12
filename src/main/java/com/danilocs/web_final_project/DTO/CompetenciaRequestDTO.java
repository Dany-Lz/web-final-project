package com.danilocs.web_final_project.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CompetenciaRequestDTO(
        String nombre,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        String idSede
) {
}
