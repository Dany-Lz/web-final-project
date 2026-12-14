package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.exceptions.ValidacionReporteException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.TipoPrueba;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.TipoPruebaRepository;
import org.springframework.stereotype.Service;

@Service
public class ValidadorReporte {

    public static final String ESTADO_EN_CURSO = "En curso";
    public static final String ESTADO_FINALIZADA = "Finalizada";

    public static final String MENSAJE_COMPETENCIA_OBLIGATORIA = "La competencia es obligatoria.";
    public static final String MENSAJE_COMPETENCIA_NO_EXISTE = "La competencia indicada no existe.";
    public static final String MENSAJE_COMPETENCIA_NO_ELEGIBLE =
            "Solo se pueden generar reportes de competencias en estado \"En curso\" o \"Finalizada\".";
    public static final String MENSAJE_ATLETA_OBLIGATORIO = "El atleta es obligatorio.";
    public static final String MENSAJE_ATLETA_NO_EXISTE = "El atleta indicado no existe.";
    public static final String MENSAJE_TIPO_OBLIGATORIO = "El tipo de prueba es obligatorio.";
    public static final String MENSAJE_TIPO_NO_EXISTE = "El tipo de prueba indicado no existe.";
    public static final String MENSAJE_PARAMETROS_INVALIDOS =
            "Los parámetros del reporte no son válidos.";

    private final CompetenciaRepository competenciaRepository;
    private final AtletaRepository atletaRepository;
    private final TipoPruebaRepository tipoPruebaRepository;

    public ValidadorReporte(CompetenciaRepository competenciaRepository,
                            AtletaRepository atletaRepository,
                            TipoPruebaRepository tipoPruebaRepository) {
        this.competenciaRepository = competenciaRepository;
        this.atletaRepository = atletaRepository;
        this.tipoPruebaRepository = tipoPruebaRepository;
    }

    public String validarFiltroCompetenciaOpcional(String idComp) {
        if (esBlanco(idComp)) {
            return null;
        }
        String id = idComp.trim();
        validarCompetenciaExistenteYFiltrable(id);
        return id;
    }

    public String validarCompetenciaObligatoria(String idComp) {
        if (esBlanco(idComp)) {
            throw new ValidacionReporteException(MENSAJE_COMPETENCIA_OBLIGATORIA);
        }
        String id = idComp.trim();
        validarCompetenciaExistenteYFiltrable(id);
        return id;
    }

    public Atleta validarAtleta(String idAtleta) {
        if (esBlanco(idAtleta)) {
            throw new ValidacionReporteException(MENSAJE_ATLETA_OBLIGATORIO);
        }
        return atletaRepository.findById(idAtleta.trim())
                .orElseThrow(() -> new ValidacionReporteException(MENSAJE_ATLETA_NO_EXISTE));
    }

    public TipoPrueba validarTipoPrueba(String idTipoPrueba) {
        if (esBlanco(idTipoPrueba)) {
            throw new ValidacionReporteException(MENSAJE_TIPO_OBLIGATORIO);
        }
        int id = interpretarIdTipoPrueba(idTipoPrueba.trim());
        return tipoPruebaRepository.findById(id)
                .orElseThrow(() -> new ValidacionReporteException(MENSAJE_TIPO_NO_EXISTE));
    }

    private void validarCompetenciaExistenteYFiltrable(String idComp) {
        Competencia competencia = competenciaRepository.findById(idComp)
                .orElseThrow(() -> new ValidacionReporteException(MENSAJE_COMPETENCIA_NO_EXISTE));
        String estado = competencia.getEstado();
        if (!ESTADO_EN_CURSO.equals(estado) && !ESTADO_FINALIZADA.equals(estado)) {
            throw new ValidacionReporteException(MENSAJE_COMPETENCIA_NO_ELEGIBLE);
        }
    }

    private static int interpretarIdTipoPrueba(String valor) {
        try {
            int id = Integer.parseInt(valor);
            if (id < 1) {
                throw new ValidacionReporteException(MENSAJE_PARAMETROS_INVALIDOS);
            }
            return id;
        } catch (NumberFormatException excepcion) {
            throw new ValidacionReporteException(MENSAJE_PARAMETROS_INVALIDOS);
        }
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
