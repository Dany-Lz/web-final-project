package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.MarcaRequestDTO;
import com.danilocs.web_final_project.dto.MarcaResponseDTO;
import com.danilocs.web_final_project.dto.PaginaMarcasDTO;
import com.danilocs.web_final_project.service.MarcaService;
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
@RequestMapping("/api/marcas")
public class MarcaController {

    private final MarcaService marcaService;

    public MarcaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    public PaginaMarcasDTO listarMarcas(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) String idTipoPrueba) {
        return marcaService.obtenerPagina(page, size, busqueda, idTipoPrueba);
    }

    @GetMapping("/{idMarca}")
    public MarcaResponseDTO obtenerMarca(@PathVariable String idMarca) {
        return marcaService.obtener(idMarca);
    }

    @PostMapping
    public MarcaResponseDTO crearMarca(
            @RequestBody(required = false) MarcaRequestDTO marca) {
        return marcaService.crear(marca);
    }

    @PutMapping("/{idMarca}")
    public MarcaResponseDTO actualizarMarca(
            @PathVariable String idMarca,
            @RequestBody(required = false) MarcaRequestDTO marca) {
        return marcaService.actualizar(idMarca, marca);
    }

    @DeleteMapping("/{idMarca}")
    public ResponseEntity<Void> eliminarMarca(@PathVariable String idMarca) {
        marcaService.eliminar(idMarca);
        return ResponseEntity.noContent().build();
    }
}
