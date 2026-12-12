package com.danilocs.web_final_project.dto;

import java.time.LocalDate;

public record CompetenciaResponseDTO(
        String id,
        String nombre,
        String estado,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        String idSede,
        String nombreSede,
        String idCiudad,
        String nombreCiudad,
        long inscripcionesAsociadas
) {
}
