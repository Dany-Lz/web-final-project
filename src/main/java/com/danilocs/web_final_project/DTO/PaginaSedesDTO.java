package com.danilocs.web_final_project.dto;

import java.util.List;

public record PaginaSedesDTO(
        List<SedeResponseDTO> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
