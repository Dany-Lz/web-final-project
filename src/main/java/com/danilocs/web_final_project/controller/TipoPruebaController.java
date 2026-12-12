package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.TipoPruebaDTO;
import com.danilocs.web_final_project.service.TipoPruebaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tipos-prueba")
public class TipoPruebaController {

    private final TipoPruebaService tipoPruebaService;

    public TipoPruebaController(TipoPruebaService tipoPruebaService) {
        this.tipoPruebaService = tipoPruebaService;
    }

    @GetMapping
    public List<TipoPruebaDTO> listarTiposPrueba() {
        return tipoPruebaService.listar();
    }
}
