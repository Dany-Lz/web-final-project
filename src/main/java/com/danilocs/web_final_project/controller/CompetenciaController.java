package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.CompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.EstadoCompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.PaginaCompetenciasDTO;
import com.danilocs.web_final_project.service.CompetenciaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/competencias")
public class CompetenciaController {

    private final CompetenciaService competenciaService;

    public CompetenciaController(CompetenciaService competenciaService) {
        this.competenciaService = competenciaService;
    }

    @GetMapping
    public PaginaCompetenciasDTO listarCompetencias(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) String estado) {
        return competenciaService.obtenerPagina(page, size, busqueda, estado);
    }

    @GetMapping("/{id}")
    public CompetenciaResponseDTO obtenerCompetencia(@PathVariable String id) {
        return competenciaService.obtener(id);
    }

    @PostMapping
    public CompetenciaResponseDTO crearCompetencia(
            @RequestBody(required = false) CompetenciaRequestDTO competencia) {
        return competenciaService.crear(competencia);
    }

    @PutMapping("/{id}")
    public CompetenciaResponseDTO actualizarCompetencia(
            @PathVariable String id,
            @RequestBody(required = false) CompetenciaRequestDTO competencia) {
        return competenciaService.actualizar(id, competencia);
    }

    @PutMapping("/{id}/estado")
    public CompetenciaResponseDTO cambiarEstadoCompetencia(
            @PathVariable String id,
            @RequestBody(required = false) EstadoCompetenciaRequestDTO estado) {
        return competenciaService.cambiarEstado(id, estado);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarCompetencia(@PathVariable String id) {
        competenciaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
