package com.danilocs.web_final_project.dto;

import com.danilocs.web_final_project.model.Atleta;

import java.util.List;

public record PaginaAtletasDTO(
        List<Atleta> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
