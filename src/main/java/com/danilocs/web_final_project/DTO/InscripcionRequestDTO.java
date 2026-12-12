package com.danilocs.web_final_project.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InscripcionRequestDTO(
        String idAtleta,
        String idComp,
        LocalDate fechaInicioInsc,
        LocalDate fechaFinReal,
        String resultado,
        Integer cantMedallas,
        String ciEntrenador
) {
}
