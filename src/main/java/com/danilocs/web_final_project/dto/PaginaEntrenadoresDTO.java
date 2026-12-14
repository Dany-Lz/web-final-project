package com.danilocs.web_final_project.dto;

import java.util.List;

public record PaginaEntrenadoresDTO(
        List<EntrenadorResponseDTO> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
