package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.MarcaRequestDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.ValidacionMarcaException;
import com.danilocs.web_final_project.model.Competencia;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorMarcaTest {

    private static final LocalDate INICIO_COMP = LocalDate.of(2024, 6, 1);
    private static final LocalDate FIN_COMP = LocalDate.of(2024, 6, 10);

    private final ValidadorMarca validador = new ValidadorMarca();

    private Competencia competencia(String estado) {
        return new Competencia("C004", "Juegos Nacionales", estado, INICIO_COMP, FIN_COMP, "ESTSC");
    }

    private String mensaje(Runnable accion) {
        return assertThrows(ValidacionMarcaException.class, accion::run).getMessage();
    }

    private String mensajeParametros(Runnable accion) {
        return assertThrows(ParametrosInvalidosException.class, accion::run).getMessage();
    }

    @Test
    void exigeCuerpoNoNulo() {
        assertEquals(ValidadorMarca.MENSAJE_SOLICITUD_INVALIDA,
                mensaje(() -> validador.validarCuerpo(null)));

        MarcaRequestDTO dto = new MarcaRequestDTO(
                "95051200123", "C004", 1, new BigDecimal("9.92"), 1, INICIO_COMP);
        assertEquals(dto, validador.validarCuerpo(dto));
    }

    @Test
    void validaPaginacionConValoresPorDefectoYLimites() {
        assertEquals(0, validador.validarPagina(null));
        assertEquals(0, validador.validarPagina(" "));
        assertEquals(2, validador.validarPagina(" 2 "));
        assertEquals(ValidadorMarca.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarPagina("-1")));
        assertEquals(ValidadorMarca.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarPagina("abc")));

        assertEquals(ValidadorMarca.TAMANO_POR_DEFECTO, validador.validarTamano(null));
        assertEquals(1, validador.validarTamano("1"));
        assertEquals(100, validador.validarTamano("100"));
        assertEquals(ValidadorMarca.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarTamano("0")));
        assertEquals(ValidadorMarca.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarTamano("101")));
        assertEquals(ValidadorMarca.MENSAJE_PARAMETROS_INVALIDOS,
                mensajeParametros(() -> validador.validarTamano("abc")));
    }

    @Test
    void validaFiltroDeTipoDePrueba() {
        assertNull(validador.validarFiltroTipoPrueba(null));
        assertNull(validador.validarFiltroTipoPrueba("   "));
        assertEquals(1, validador.validarFiltroTipoPrueba(" 1 "));
        assertEquals(ValidadorMarca.MENSAJE_FILTRO_TIPO_INVALIDO,
                mensajeParametros(() -> validador.validarFiltroTipoPrueba("0")));
        assertEquals(ValidadorMarca.MENSAJE_FILTRO_TIPO_INVALIDO,
                mensajeParametros(() -> validador.validarFiltroTipoPrueba("-1")));
        assertEquals(ValidadorMarca.MENSAJE_FILTRO_TIPO_INVALIDO,
                mensajeParametros(() -> validador.validarFiltroTipoPrueba("abc")));
    }

    @Test
    void validaValorObligatorioPositivoConDosDecimalesYMaximo() {
        assertEquals(ValidadorMarca.MENSAJE_VALOR_OBLIGATORIO,
                mensaje(() -> validador.validarValor(null)));

        assertEquals(ValidadorMarca.MENSAJE_VALOR_INVALIDO,
                mensaje(() -> validador.validarValor(BigDecimal.ZERO)));
        assertEquals(ValidadorMarca.MENSAJE_VALOR_INVALIDO,
                mensaje(() -> validador.validarValor(new BigDecimal("-1"))));
        assertEquals(ValidadorMarca.MENSAJE_VALOR_INVALIDO,
                mensaje(() -> validador.validarValor(new BigDecimal("9.901"))));
        assertEquals(ValidadorMarca.MENSAJE_VALOR_INVALIDO,
                mensaje(() -> validador.validarValor(new BigDecimal("100000000"))));

        assertEquals(new BigDecimal("9.9"), validador.validarValor(new BigDecimal("9.9")));
        assertEquals(new BigDecimal("9.90"), validador.validarValor(new BigDecimal("9.90")));
        assertEquals(new BigDecimal("9.900"), validador.validarValor(new BigDecimal("9.900")));
        assertEquals(new BigDecimal("99999999.99"),
                validador.validarValor(new BigDecimal("99999999.99")));
    }

    @Test
    void validaPuestoObligatorioEnteroEntreUnoYNovecientosNoventaYNueve() {
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_OBLIGATORIO,
                mensaje(() -> validador.validarPuesto(null)));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> validador.validarPuesto(0)));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> validador.validarPuesto(-1)));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> validador.validarPuesto(1000)));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> validador.validarPuesto(100099)));

        assertEquals(1, validador.validarPuesto(1));
        assertEquals(999, validador.validarPuesto(999));
    }

    @Test
    void reportaSoloElPrimerErrorAlValidarValorYPuesto() {
        assertEquals(ValidadorMarca.MENSAJE_VALOR_OBLIGATORIO,
                mensaje(() -> validador.validarValorYPuesto(null, null)));
        assertEquals(ValidadorMarca.MENSAJE_VALOR_INVALIDO,
                mensaje(() -> validador.validarValorYPuesto(new BigDecimal("-1"), 0)));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_OBLIGATORIO,
                mensaje(() -> validador.validarValorYPuesto(new BigDecimal("1.00"), null)));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> validador.validarValorYPuesto(new BigDecimal("1.00"), 0)));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> validador.validarValorYPuesto(new BigDecimal("1.00"), 1000)));
        assertDoesNotThrow(() -> validador.validarValorYPuesto(new BigDecimal("1.00"), 1));
    }

    @Test
    void soloPermiteCrearEnCompetenciasEnCursoOFinalizada() {
        assertDoesNotThrow(() -> validador.validarEstadoCompetencia(competencia("En curso")));
        assertDoesNotThrow(() -> validador.validarEstadoCompetencia(competencia("Finalizada")));
        assertEquals(ValidadorMarca.MENSAJE_COMPETENCIA_NO_HABILITADA,
                mensaje(() -> validador.validarEstadoCompetencia(competencia("Programada"))));
    }

    @Test
    void validaFechaDeRegistroOpcionalDentroDelRangoInclusive() {
        assertNull(validador.validarFechaRegistro(null, competencia("En curso")));
        assertEquals(INICIO_COMP, validador.validarFechaRegistro(INICIO_COMP, competencia("En curso")));
        assertEquals(FIN_COMP, validador.validarFechaRegistro(FIN_COMP, competencia("Finalizada")));

        assertEquals(ValidadorMarca.MENSAJE_FECHA_ANTERIOR,
                mensaje(() -> validador.validarFechaRegistro(
                        INICIO_COMP.minusDays(1), competencia("En curso"))));
        assertEquals(ValidadorMarca.MENSAJE_FECHA_POSTERIOR,
                mensaje(() -> validador.validarFechaRegistro(
                        FIN_COMP.plusDays(1), competencia("Finalizada"))));

        Competencia sinFechas = new Competencia("C004", "Juegos", "En curso", null, null, "ESTSC");
        assertEquals(INICIO_COMP.minusYears(1),
                validador.validarFechaRegistro(INICIO_COMP.minusYears(1), sinFechas));
        assertEquals(FIN_COMP.plusYears(1),
                validador.validarFechaRegistro(FIN_COMP.plusYears(1), sinFechas));
    }

    @Test
    void conservaLaFechaHeredadaNoModificadaYValidaSoloLaNueva() {
        LocalDate heredadaFueraDeRango = INICIO_COMP.minusYears(2);

        assertEquals(heredadaFueraDeRango, validador.validarFechaRegistroEdicion(
                heredadaFueraDeRango, heredadaFueraDeRango, competencia("En curso")));

        assertEquals(ValidadorMarca.MENSAJE_FECHA_ANTERIOR,
                mensaje(() -> validador.validarFechaRegistroEdicion(
                        INICIO_COMP.minusDays(1), heredadaFueraDeRango, competencia("En curso"))));
        assertEquals(ValidadorMarca.MENSAJE_FECHA_POSTERIOR,
                mensaje(() -> validador.validarFechaRegistroEdicion(
                        FIN_COMP.plusDays(1), heredadaFueraDeRango, competencia("En curso"))));

        assertEquals(INICIO_COMP, validador.validarFechaRegistroEdicion(
                INICIO_COMP, heredadaFueraDeRango, competencia("En curso")));
        assertNull(validador.validarFechaRegistroEdicion(
                null, heredadaFueraDeRango, competencia("En curso")));
        assertNull(validador.validarFechaRegistroEdicion(
                null, null, competencia("En curso")));
    }
}
