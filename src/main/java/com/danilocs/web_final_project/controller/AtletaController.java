package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.AtletaRequestDTO;
import com.danilocs.web_final_project.dto.PaginaAtletasDTO;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.service.AtletaService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/atletas")
public class AtletaController {

    private final AtletaRepository atletaRepository;
    private final AtletaService atletaService;

    public AtletaController(AtletaRepository atletaRepository, AtletaService atletaService) {
        this.atletaRepository = atletaRepository;
        this.atletaService = atletaService;
    }

    // 1. LEER TODOS (GET) - paginado y con búsqueda
    @GetMapping
    public PaginaAtletasDTO listarAtletas(
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "El número de página no puede ser negativo.")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "El tamaño de página debe ser al menos 1.")
            @Max(value = 100, message = "El tamaño de página no puede superar 100.")
            int size,
            @RequestParam(required = false) String busqueda) {
        return atletaService.obtenerPagina(page, size, busqueda);
    }

    // 2. LEER POR ID (GET)
    @GetMapping("/{id}")
    public ResponseEntity<Atleta> obtenerAtleta(@PathVariable String id) {
        Optional<Atleta> atleta = atletaRepository.findById(id);
        return atleta.map(ResponseEntity::ok)
                     .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 3. CREAR (POST)
    @PostMapping
    public Atleta crearAtleta(@RequestBody AtletaRequestDTO atleta) {
        return atletaService.crear(atleta);
    }

    // 4. MODIFICAR (PUT)
    @PutMapping("/{id}")
    public ResponseEntity<Atleta> actualizarAtleta(@PathVariable String id,
                                                   @RequestBody AtletaRequestDTO atletaDetalles) {
        return ResponseEntity.ok(atletaService.actualizar(id, atletaDetalles));
    }

    // 5. ELIMINAR (DELETE)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarAtleta(@PathVariable String id) {
        if (atletaRepository.existsById(id)) {
            atletaRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
