package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.EntrenadorRequestDTO;
import com.danilocs.web_final_project.dto.EntrenadorResponseDTO;
import com.danilocs.web_final_project.dto.PaginaEntrenadoresDTO;
import com.danilocs.web_final_project.service.EntrenadorService;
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
@RequestMapping("/api/entrenadores")
public class EntrenadorController {

    private final EntrenadorService entrenadorService;

    public EntrenadorController(EntrenadorService entrenadorService) {
        this.entrenadorService = entrenadorService;
    }

    @GetMapping
    public PaginaEntrenadoresDTO listarEntrenadores(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String busqueda) {
        return entrenadorService.obtenerPagina(page, size, busqueda);
    }

    @GetMapping("/{ci}")
    public EntrenadorResponseDTO obtenerEntrenador(@PathVariable String ci) {
        return entrenadorService.obtener(ci);
    }

    @PostMapping
    public EntrenadorResponseDTO crearEntrenador(
            @RequestBody(required = false) EntrenadorRequestDTO entrenador) {
        return entrenadorService.crear(entrenador);
    }

    @PutMapping("/{ci}")
    public EntrenadorResponseDTO actualizarEntrenador(
            @PathVariable String ci,
            @RequestBody(required = false) EntrenadorRequestDTO entrenador) {
        return entrenadorService.actualizar(ci, entrenador);
    }

    @DeleteMapping("/{ci}")
    public ResponseEntity<Void> eliminarEntrenador(@PathVariable String ci) {
        entrenadorService.eliminar(ci);
        return ResponseEntity.noContent().build();
    }
}
