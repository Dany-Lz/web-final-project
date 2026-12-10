package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.PaginaSedesDTO;
import com.danilocs.web_final_project.dto.SedeRequestDTO;
import com.danilocs.web_final_project.dto.SedeResponseDTO;
import com.danilocs.web_final_project.dto.UnicidadSedeDTO;
import com.danilocs.web_final_project.service.SedeService;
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
@RequestMapping("/api/sedes")
public class SedeController {

    private final SedeService sedeService;

    public SedeController(SedeService sedeService) {
        this.sedeService = sedeService;
    }

    @GetMapping
    public PaginaSedesDTO listarSedes(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String busqueda) {
        return sedeService.obtenerPagina(page, size, busqueda);
    }

    @GetMapping("/unicidad")
    public UnicidadSedeDTO verificarUnicidad(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String idCiudad,
            @RequestParam(required = false) String idExcluir) {
        return sedeService.verificarUnicidad(nombre, idCiudad, idExcluir);
    }

    @GetMapping("/{id}")
    public SedeResponseDTO obtenerSede(@PathVariable String id) {
        return sedeService.obtener(id);
    }

    @PostMapping
    public SedeResponseDTO crearSede(@RequestBody(required = false) SedeRequestDTO sede) {
        return sedeService.crear(sede);
    }

    @PutMapping("/{id}")
    public SedeResponseDTO actualizarSede(@PathVariable String id,
                                          @RequestBody(required = false) SedeRequestDTO sede) {
        return sedeService.actualizar(id, sede);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarSede(@PathVariable String id) {
        sedeService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
