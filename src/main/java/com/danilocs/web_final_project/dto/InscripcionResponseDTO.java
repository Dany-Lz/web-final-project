package com.danilocs.web_final_project.dto;

import java.time.LocalDate;

public record InscripcionResponseDTO(
        String idAtleta,
        String nombreAtleta,
        String idComp,
        String nombreComp,
        String estadoComp,
        LocalDate fechaInicioInsc,
        LocalDate fechaFinReal,
        String resultado,
        Boolean estaCompleta,
        Integer cantMedallas,
        String ciEntrenador,
        String nombreEntrenador,
        long marcasAsociadas
) {
}
