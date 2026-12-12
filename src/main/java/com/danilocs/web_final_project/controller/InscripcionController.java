package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.InscripcionRequestDTO;
import com.danilocs.web_final_project.dto.InscripcionResponseDTO;
import com.danilocs.web_final_project.dto.PaginaInscripcionesDTO;
import com.danilocs.web_final_project.service.InscripcionService;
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
@RequestMapping("/api/inscripciones")
public class InscripcionController {

    private final InscripcionService inscripcionService;

    public InscripcionController(InscripcionService inscripcionService) {
        this.inscripcionService = inscripcionService;
    }

    @GetMapping
    public PaginaInscripcionesDTO listarInscripciones(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) String idComp,
            @RequestParam(required = false) String estadoComp,
            @RequestParam(required = false) String resultado,
            @RequestParam(required = false) String completada) {
        return inscripcionService.obtenerPagina(
                page, size, busqueda, idComp, estadoComp, resultado, completada);
    }

    @GetMapping("/{idAtleta}/{idComp}")
    public InscripcionResponseDTO obtenerInscripcion(
            @PathVariable String idAtleta,
            @PathVariable String idComp) {
        return inscripcionService.obtener(idAtleta, idComp);
    }

    @PostMapping
    public InscripcionResponseDTO crearInscripcion(
            @RequestBody(required = false) InscripcionRequestDTO inscripcion) {
        return inscripcionService.crear(inscripcion);
    }

    @PutMapping("/{idAtleta}/{idComp}")
    public InscripcionResponseDTO actualizarInscripcion(
            @PathVariable String idAtleta,
            @PathVariable String idComp,
            @RequestBody(required = false) InscripcionRequestDTO inscripcion) {
        return inscripcionService.actualizar(idAtleta, idComp, inscripcion);
    }

    @DeleteMapping("/{idAtleta}/{idComp}")
    public ResponseEntity<Void> eliminarInscripcion(
            @PathVariable String idAtleta,
            @PathVariable String idComp) {
        inscripcionService.eliminar(idAtleta, idComp);
        return ResponseEntity.noContent().build();
    }
}
