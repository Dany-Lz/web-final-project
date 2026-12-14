package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.exceptions.ValidacionReporteException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.TipoPrueba;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.TipoPruebaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValidadorReporteTest {

    private static final String ID_COMP = "C004";
    private static final String ID_ATLETA = "95051200123";
    private static final Integer ID_TIPO = 1;

    @Mock
    private CompetenciaRepository competenciaRepository;

    @Mock
    private AtletaRepository atletaRepository;

    @Mock
    private TipoPruebaRepository tipoPruebaRepository;

    @InjectMocks
    private ValidadorReporte validador;

    private Competencia competencia(String estado) {
        return new Competencia(ID_COMP, "Juegos Nacionales", estado,
                LocalDate.of(2024, 6, 1), LocalDate.of(2024, 6, 10), "ESTSC");
    }

    private Atleta atleta() {
        return new Atleta(ID_ATLETA, "Juan", "Pérez Rodríguez",
                LocalDate.of(1997, 11, 21), "M", "5551234567", "Profesional", null);
    }

    private TipoPrueba tipoPrueba() {
        return new TipoPrueba(ID_TIPO, "100m planos", "segundos");
    }

    private String mensaje(Runnable accion) {
        return assertThrows(ValidacionReporteException.class, accion::run).getMessage();
    }

    @Test
    void trataLaCompetenciaOpcionalVaciaComoTodas() {
        assertNull(validador.validarFiltroCompetenciaOpcional(null));
        assertNull(validador.validarFiltroCompetenciaOpcional(""));
        assertNull(validador.validarFiltroCompetenciaOpcional("   "));

        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void recortaYValidaLaCompetenciaOpcionalExistente() {
        when(competenciaRepository.findById(ID_COMP)).thenReturn(Optional.of(competencia("En curso")));

        assertEquals(ID_COMP, validador.validarFiltroCompetenciaOpcional(" " + ID_COMP + " "));
    }

    @Test
    void aceptaCompetenciaOpcionalFinalizada() {
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia("Finalizada")));

        assertEquals(ID_COMP, validador.validarFiltroCompetenciaOpcional(ID_COMP));
    }

    @Test
    void rechazaCompetenciaOpcionalInexistente() {
        when(competenciaRepository.findById(ID_COMP)).thenReturn(Optional.empty());

        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_EXISTE,
                mensaje(() -> validador.validarFiltroCompetenciaOpcional(ID_COMP)));
    }

    @Test
    void rechazaCompetenciaOpcionalNoElegible() {
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia("Programada")));

        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_ELEGIBLE,
                mensaje(() -> validador.validarFiltroCompetenciaOpcional(ID_COMP)));
    }

    @Test
    void exigeCompetenciaObligatoriaParaElPodio() {
        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_OBLIGATORIA,
                mensaje(() -> validador.validarCompetenciaObligatoria(null)));
        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_OBLIGATORIA,
                mensaje(() -> validador.validarCompetenciaObligatoria("   ")));

        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void recortaYValidaLaCompetenciaObligatoriaExistente() {
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia("En curso")));

        assertEquals(ID_COMP, validador.validarCompetenciaObligatoria(" " + ID_COMP + " "));
    }

    @Test
    void rechazaCompetenciaObligatoriaInexistente() {
        when(competenciaRepository.findById(ID_COMP)).thenReturn(Optional.empty());

        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_EXISTE,
                mensaje(() -> validador.validarCompetenciaObligatoria(ID_COMP)));
    }

    @Test
    void rechazaCompetenciaObligatoriaNoElegible() {
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia("Programada")));

        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_ELEGIBLE,
                mensaje(() -> validador.validarCompetenciaObligatoria(ID_COMP)));
    }

    @Test
    void exigeAtletaObligatorioYExistente() {
        assertEquals(ValidadorReporte.MENSAJE_ATLETA_OBLIGATORIO,
                mensaje(() -> validador.validarAtleta(null)));
        assertEquals(ValidadorReporte.MENSAJE_ATLETA_OBLIGATORIO,
                mensaje(() -> validador.validarAtleta("   ")));

        when(atletaRepository.findById("000")).thenReturn(Optional.empty());
        assertEquals(ValidadorReporte.MENSAJE_ATLETA_NO_EXISTE,
                mensaje(() -> validador.validarAtleta("000")));
    }

    @Test
    void recortaYDevuelveElAtletaExistente() {
        Atleta atleta = atleta();
        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.of(atleta));

        assertSame(atleta, validador.validarAtleta(" " + ID_ATLETA + " "));
    }

    @Test
    void distingueTipoDePruebaVacioDeMalformado() {
        assertEquals(ValidadorReporte.MENSAJE_TIPO_OBLIGATORIO,
                mensaje(() -> validador.validarTipoPrueba(null)));
        assertEquals(ValidadorReporte.MENSAJE_TIPO_OBLIGATORIO,
                mensaje(() -> validador.validarTipoPrueba("   ")));
        assertEquals(ValidadorReporte.MENSAJE_PARAMETROS_INVALIDOS,
                mensaje(() -> validador.validarTipoPrueba("abc")));
        assertEquals(ValidadorReporte.MENSAJE_PARAMETROS_INVALIDOS,
                mensaje(() -> validador.validarTipoPrueba("0")));
        assertEquals(ValidadorReporte.MENSAJE_PARAMETROS_INVALIDOS,
                mensaje(() -> validador.validarTipoPrueba("-3")));

        verifyNoInteractions(tipoPruebaRepository);
    }

    @Test
    void rechazaTipoDePruebaInexistente() {
        when(tipoPruebaRepository.findById(99)).thenReturn(Optional.empty());

        assertEquals(ValidadorReporte.MENSAJE_TIPO_NO_EXISTE,
                mensaje(() -> validador.validarTipoPrueba("99")));
    }

    @Test
    void recortaYDevuelveElTipoDePruebaExistente() {
        TipoPrueba tipo = tipoPrueba();
        when(tipoPruebaRepository.findById(ID_TIPO)).thenReturn(Optional.of(tipo));

        assertSame(tipo, validador.validarTipoPrueba(" " + ID_TIPO + " "));
    }
}
