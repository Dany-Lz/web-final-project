package com.danilocs.web_final_project.dto;

import java.time.LocalDate;

public record CompetenciaElegibleDTO(
        String idComp,
        String nombreComp,
        String estado,
        LocalDate fechaInicio
) {
}
