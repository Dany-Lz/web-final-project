package com.danilocs.web_final_project.dto;

import java.util.List;

public record PodioGrupoDTO(
        Integer idTipoPrueba,
        String nombrePrueba,
        String unidadMedida,
        List<PodioMarcaDTO> marcas
) {
}
