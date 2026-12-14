package com.danilocs.web_final_project.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MarcaResponseDTO(
        String idMarca,
        String idAtleta,
        String nombreAtleta,
        String apellidosAtleta,
        String ciAtleta,
        String idComp,
        String nombreComp,
        String estadoComp,
        Integer idTipoPrueba,
        String nombreTipoPrueba,
        String unidadMedida,
        BigDecimal valorMarca,
        Integer puesto,
        LocalDate fechaRegMarca
) {
}
