package com.danilocs.web_final_project.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProgresionMarcaDTO(
        String idMarca,
        String idComp,
        String nombreComp,
        LocalDate fechaInicioComp,
        LocalDate fechaRegMarca,
        BigDecimal valorMarca,
        Integer puesto,
        BigDecimal variacion,
        String tendencia
) {
}
