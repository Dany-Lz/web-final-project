package com.danilocs.web_final_project.dto;

import java.util.List;

public record ProgresionDTO(
        String idAtleta,
        String nombreAtleta,
        String apellidosAtleta,
        String ciAtleta,
        Integer idTipoPrueba,
        String nombrePrueba,
        String unidadMedida,
        List<ProgresionMarcaDTO> marcas
) {
}
