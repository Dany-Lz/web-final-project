package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.dto.CompetenciaElegibleDTO;
import com.danilocs.web_final_project.dto.MedalleroDTO;
import com.danilocs.web_final_project.dto.PodioGrupoDTO;
import com.danilocs.web_final_project.dto.ProgresionDTO;
import com.danilocs.web_final_project.service.ReporteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/medallero")
    public List<MedalleroDTO> obtenerMedallero(
            @RequestParam(required = false) String idComp) {
        return reporteService.obtenerMedallero(idComp);
    }

    @GetMapping("/podio")
    public List<PodioGrupoDTO> obtenerPodio(
            @RequestParam(required = false) String idComp) {
        return reporteService.obtenerPodio(idComp);
    }

    @GetMapping("/progresion")
    public ProgresionDTO obtenerProgresion(
            @RequestParam(required = false) String idAtleta,
            @RequestParam(required = false) String idTipoPrueba) {
        return reporteService.obtenerProgresion(idAtleta, idTipoPrueba);
    }

    @GetMapping("/competencias")
    public List<CompetenciaElegibleDTO> obtenerCompetenciasElegibles() {
        return reporteService.obtenerCompetenciasElegibles();
    }
}
