package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.InscripcionRequestDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.ValidacionInscripcionException;
import com.danilocs.web_final_project.model.Competencia;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorInscripcionTest {

    private static final LocalDate INICIO_COMP = LocalDate.of(2026, 10, 5);
    private static final LocalDate FIN_COMP = LocalDate.of(2026, 10, 10);

    private final ValidadorInscripcion validador = new ValidadorInscripcion();

    private Competencia competencia(String estado) {
        return new Competencia("C003", "Copa", estado, INICIO_COMP, FIN_COMP, "ESTSC");
    }

    private String mensaje(Runnable accion) {
        return assertThrows(ValidacionInscripcionException.class, accion::run).getMessage();
    }

    private String mensajeParametros(Runnable accion) {
        return assertThrows(ParametrosInvalidosException.class, accion::run).getMessage();
    }

    @Test
    void exigeCuerpoNoNulo() {
        assertEquals(ValidadorInscripcion.MENSAJE_SOLICITUD_INVALIDA,
                mensaje(() -> validador.validarCuerpo(null)));

        InscripcionRequestDTO dto = new InscripcionRequestDTO(
                "95051200123", "C003", INICIO_COMP, null, "Participante", 0, null);
        assertEquals(dto, validador.validarCuerpo(dto));
    }

    @Test
    void exigeAtletaYCompetenciaYNormalizaConTrim() {
        assertEquals(ValidadorInscripcion.MENSAJE_ATLETA_OBLIGATORIO,
                mensaje(() -> validador.validarIdAtleta(null)));
        assertEquals(ValidadorInscripcion.MENSAJE_ATLETA_OBLIGATORIO,
                mensaje(() -> validador.validarIdAtleta("   ")));
        assertEquals("95051200123", validador.validarIdAtleta(" 95051200123 "));

        assertEquals(ValidadorInscripcion.MENSAJE_COMPETENCIA_OBLIGATORIA,
                mensaje(() -> validador.validarIdCompetencia(null)));
        assertEquals(ValidadorInscripcion.MENSAJE_COMPETENCIA_OBLIGATORIA,
                mensaje(() -> validador.validarIdCompetencia(" ")));
        assertEquals("C003", validador.validarIdCompetencia(" C003 "));
    }

    @Test
    void soloAceptaCompetenciaProgramadaParaInscribir() {
        assertDoesNotThrow(() -> validador.validarCompetenciaProgramada(competencia("Programada")));
        assertEquals(ValidadorInscripcion.MENSAJE_COMPETENCIA_NO_PROGRAMADA,
                mensaje(() -> validador.validarCompetenciaProgramada(competencia("En curso"))));
        assertEquals(ValidadorInscripcion.MENSAJE_COMPETENCIA_NO_PROGRAMADA,
                mensaje(() -> validador.validarCompetenciaProgramada(competencia("Finalizada"))));
    }

    @Test
    void validaFechaDeInicioObligatoriaYDentroDelRangoInclusivo() {
        assertEquals(ValidadorInscripcion.MENSAJE_FECHA_INICIO_OBLIGATORIA,
                mensaje(() -> validador.validarFechaInicio(null, competencia("Programada"))));
        assertEquals(ValidadorInscripcion.MENSAJE_FECHA_INICIO_ANTERIOR,
                mensaje(() -> validador.validarFechaInicio(
                        INICIO_COMP.minusDays(1), competencia("Programada"))));
        assertEquals(ValidadorInscripcion.MENSAJE_FECHA_INICIO_POSTERIOR,
                mensaje(() -> validador.validarFechaInicio(
                        FIN_COMP.plusDays(1), competencia("Programada"))));

        assertEquals(INICIO_COMP, validador.validarFechaInicio(INICIO_COMP, competencia("Programada")));
        assertEquals(FIN_COMP, validador.validarFechaInicio(FIN_COMP, competencia("Programada")));
    }

    @Test
    void omiteLaComparacionDeFechasDeCompetenciaCuandoSonNulas() {
        Competencia sinFechas = new Competencia("C003", "Copa", "Programada", null, null, "ESTSC");

        assertEquals(INICIO_COMP.minusYears(1),
                validador.validarFechaInicio(INICIO_COMP.minusYears(1), sinFechas));
        assertEquals(FIN_COMP.plusYears(1),
                validador.validarFechaFin(FIN_COMP.plusYears(1),
                        INICIO_COMP.minusYears(1), new Competencia(
                                "C003", "Copa", "En curso", null, null, "ESTSC")));
    }

    @Test
    void validaFechaDeFinOpcionalSegunEstadoYRango() {
        assertNull(validador.validarFechaFin(null, INICIO_COMP, competencia("Programada")));

        assertEquals(ValidadorInscripcion.MENSAJE_FIN_EN_PROGRAMADA,
                mensaje(() -> validador.validarFechaFin(
                        INICIO_COMP, INICIO_COMP, competencia("Programada"))));

        assertEquals(ValidadorInscripcion.MENSAJE_FECHA_FIN_ANTERIOR,
                mensaje(() -> validador.validarFechaFin(
                        INICIO_COMP.minusDays(1), INICIO_COMP, competencia("En curso"))));
        assertEquals(ValidadorInscripcion.MENSAJE_FECHA_FIN_POSTERIOR,
                mensaje(() -> validador.validarFechaFin(
                        FIN_COMP.plusDays(1), INICIO_COMP, competencia("Finalizada"))));

        assertEquals(INICIO_COMP, validador.validarFechaFin(
                INICIO_COMP, INICIO_COMP, competencia("En curso")));
        assertEquals(FIN_COMP, validador.validarFechaFin(
                FIN_COMP, INICIO_COMP, competencia("Finalizada")));
    }

    @Test
    void usaParticipantePorDefectoYAceptaSoloLosTresResultados() {
        assertEquals(ValidadorInscripcion.RESULTADO_PARTICIPANTE,
                validador.validarResultado(null, null));
        assertEquals(ValidadorInscripcion.RESULTADO_PARTICIPANTE,
                validador.validarResultado("   ", null));
        assertEquals(ValidadorInscripcion.RESULTADO_PARTICIPANTE,
                validador.validarResultado(" Participante ", null));
        assertEquals(ValidadorInscripcion.RESULTADO_FINALISTA,
                validador.validarResultado("Finalista", FIN_COMP));
        assertEquals(ValidadorInscripcion.RESULTADO_GANADOR,
                validador.validarResultado("Ganador", FIN_COMP));

        assertEquals(ValidadorInscripcion.MENSAJE_RESULTADO_INVALIDO,
                mensaje(() -> validador.validarResultado("Campeón", FIN_COMP)));
        assertEquals(ValidadorInscripcion.MENSAJE_RESULTADO_INVALIDO,
                mensaje(() -> validador.validarResultado("Campeón", null)));
    }

    @Test
    void exigeFechaDeFinParaGanadorYFinalista() {
        assertEquals(ValidadorInscripcion.MENSAJE_RESULTADO_SIN_FIN,
                mensaje(() -> validador.validarResultado("Ganador", null)));
        assertEquals(ValidadorInscripcion.MENSAJE_RESULTADO_SIN_FIN,
                mensaje(() -> validador.validarResultado("Finalista", null)));
        assertDoesNotThrow(() -> validador.validarResultado("Participante", null));
    }

    @Test
    void validaMedallasConCeroPorDefectoYNoNegativas() {
        assertEquals(0, validador.validarMedallas(null));
        assertEquals(0, validador.validarMedallas(0));
        assertEquals(3, validador.validarMedallas(3));

        assertEquals(ValidadorInscripcion.MENSAJE_MEDALLAS_INVALIDAS,
                mensaje(() -> validador.validarMedallas(-1)));
    }

    @Test
    void aceptaEntrenadorOpcionalYNormalizaConTrim() {
        assertNull(validador.validarCiEntrenador(null));
        assertNull(validador.validarCiEntrenador("   "));
        assertEquals("75031000001", validador.validarCiEntrenador(" 75031000001 "));
    }

    @Test
    void validaFiltrosDeEstadoResultadoYCompletada() {
        assertNull(validador.validarFiltroEstado(null));
        assertNull(validador.validarFiltroEstado(" "));
        assertEquals("Programada", validador.validarFiltroEstado(" Programada "));
        assertEquals("En curso", validador.validarFiltroEstado("En curso"));
        assertEquals("Finalizada", validador.validarFiltroEstado("Finalizada"));
        assertEquals(ValidadorInscripcion.MENSAJE_FILTROS_INVALIDOS,
                mensaje(() -> validador.validarFiltroEstado("Cancelada")));

        assertNull(validador.validarFiltroResultado(null));
        assertEquals("Ganador", validador.validarFiltroResultado(" Ganador "));
        assertEquals(ValidadorInscripcion.MENSAJE_FILTROS_INVALIDOS,
                mensaje(() -> validador.validarFiltroResultado("Campeón")));

        assertNull(validador.validarFiltroCompletada(null));
        assertEquals(Boolean.TRUE, validador.validarFiltroCompletada(" true "));
        assertEquals(Boolean.FALSE, validador.validarFiltroCompletada("false"));
        assertEquals(ValidadorInscripcion.MENSAJE_FILTROS_INVALIDOS,
                mensaje(() -> validador.validarFiltroCompletada("1")));
    }

    @Test
    void validaFiltroDeCompetenciaConTrim() {
        assertNull(validador.validarFiltroCompetencia(null));
        assertNull(validador.validarFiltroCompetencia("  "));
        assertEquals("C003", validador.validarFiltroCompetencia(" C003 "));
    }

    @Test
    void validaPaginacionConValoresPorDefectoYLimites() {
        assertEquals(0, validador.validarPagina(null));
        assertEquals(0, validador.validarPagina(" "));
        assertEquals(2, validador.validarPagina(" 2 "));
        assertEquals(ValidadorInscripcion.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarPagina("-1")));
        assertEquals(ValidadorInscripcion.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarPagina("abc")));

        assertEquals(ValidadorInscripcion.TAMANO_POR_DEFECTO,
                validador.validarTamano(null));
        assertEquals(1, validador.validarTamano("1"));
        assertEquals(100, validador.validarTamano("100"));
        assertEquals(ValidadorInscripcion.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarTamano("0")));
        assertEquals(ValidadorInscripcion.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarTamano("101")));
        assertEquals(ValidadorInscripcion.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarTamano("abc")));
    }
}
