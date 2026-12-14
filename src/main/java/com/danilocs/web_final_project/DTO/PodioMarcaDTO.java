package com.danilocs.web_final_project.dto;

import java.math.BigDecimal;

public record PodioMarcaDTO(
        String idMarca,
        Integer puesto,
        String idAtleta,
        String nombreAtleta,
        String apellidosAtleta,
        String idPais,
        String nombrePais,
        BigDecimal valorMarca,
        String unidadMedida
) {
}
