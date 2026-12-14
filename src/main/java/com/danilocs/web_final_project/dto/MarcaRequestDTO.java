package com.danilocs.web_final_project.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MarcaRequestDTO(
        String idAtleta,
        String idComp,
        Integer idTipoPrueba,
        BigDecimal valorMarca,
        Integer puesto,
        LocalDate fechaRegMarca
) {
}
