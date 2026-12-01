package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.CiudadRequestDTO;
import com.danilocs.web_final_project.dto.CiudadResponseDTO;
import com.danilocs.web_final_project.dto.PaginaCiudadesDTO;
import com.danilocs.web_final_project.dto.UnicidadCiudadDTO;
import com.danilocs.web_final_project.service.CiudadService;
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
@RequestMapping("/api/ciudades")
public class CiudadController {

    private final CiudadService ciudadService;

    public CiudadController(CiudadService ciudadService) {
        this.ciudadService = ciudadService;
    }

    @GetMapping
    public PaginaCiudadesDTO listarCiudades(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String busqueda) {
        return ciudadService.obtenerPagina(page, size, busqueda);
    }

    @GetMapping("/unicidad")
    public UnicidadCiudadDTO verificarUnicidad(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String idPais,
            @RequestParam(required = false) String idExcluir) {
        return ciudadService.verificarUnicidad(nombre, idPais, idExcluir);
    }

    @GetMapping("/{id}")
    public CiudadResponseDTO obtenerCiudad(@PathVariable String id) {
        return ciudadService.obtener(id);
    }

    @PostMapping
    public CiudadResponseDTO crearCiudad(@RequestBody(required = false) CiudadRequestDTO ciudad) {
        return ciudadService.crear(ciudad);
    }

    @PutMapping("/{id}")
    public CiudadResponseDTO actualizarCiudad(@PathVariable String id,
                                              @RequestBody(required = false) CiudadRequestDTO ciudad) {
        return ciudadService.actualizar(id, ciudad);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarCiudad(@PathVariable String id) {
        ciudadService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
