package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.PaisRequestDTO;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.service.PaisService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/paises")
public class PaisController {

    private final PaisService paisService;

    public PaisController(PaisService paisService) {
        this.paisService = paisService;
    }

    @GetMapping
    public List<Pais> listarPaises() {
        return paisService.listar();
    }

    @GetMapping("/{id}")
    public Pais obtenerPais(@PathVariable String id) {
        return paisService.obtener(id);
    }

    @PostMapping
    public Pais crearPais(@RequestBody PaisRequestDTO pais) {
        return paisService.crear(pais);
    }

    @PutMapping("/{id}")
    public Pais actualizarPais(@PathVariable String id, @RequestBody PaisRequestDTO pais) {
        return paisService.actualizar(id, pais);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarPais(@PathVariable String id) {
        paisService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
