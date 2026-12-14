package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.ProgresionMarcaDTO;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import com.danilocs.web_final_project.model.Marca;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculadoraProgresionTest {

    private static final String ID_ATLETA = "97010100456";

    private final CalculadoraProgresion calculadora = new CalculadoraProgresion();

    private Marca marca(String idMarca, String idComp, String valor, Integer puesto,
                        LocalDate fechaRegistro, String nombreComp, LocalDate inicioComp) {
        Marca marca = new Marca(idMarca, ID_ATLETA, idComp,
                valor == null ? null : new BigDecimal(valor), puesto, fechaRegistro, 1);
        Inscripcion inscripcion = new Inscripcion(
                new InscripcionId(ID_ATLETA, idComp), null, null, null, 0, null);
        inscripcion.setCompetencia(new Competencia(idComp, nombreComp, "Finalizada",
                inicioComp, null, "ESTSC"));
        marca.setInscripcion(inscripcion);
        return marca;
    }

    @Test
    void dejaLaPrimeraMarcaSinVariacionYConTendenciaPrimera() {
        List<ProgresionMarcaDTO> filas = calculadora.calcular(List.of(
                marca("M010", "C006", "9.80", 2, LocalDate.of(2024, 1, 16),
                        "Campeonato Mundial", LocalDate.of(2024, 1, 15))), "segundos");

        assertEquals(1, filas.size());
        assertNull(filas.get(0).variacion());
        assertEquals(CalculadoraProgresion.TENDENCIA_PRIMERA_MARCA, filas.get(0).tendencia());
    }

    @Test
    void calculaLaDiferenciaConSignoYDosDecimales() {
        assertEquals(new BigDecimal("0.43"),
                calculadora.calcularVariacion(new BigDecimal("10.35"), new BigDecimal("9.92")));
        assertEquals(new BigDecimal("-0.43"),
                calculadora.calcularVariacion(new BigDecimal("9.92"), new BigDecimal("10.35")));
        assertEquals(new BigDecimal("-0.08"),
                calculadora.calcularVariacion(new BigDecimal("9.925"), new BigDecimal("10.00")));
        assertEquals(2, calculadora.calcularVariacion(
                new BigDecimal("10"), new BigDecimal("9.5")).scale());
    }

    @Test
    void enSegundosYMinutosMenorEsMejor() {
        assertEquals(CalculadoraProgresion.TENDENCIA_MEJORA,
                calculadora.calcularTendencia(new BigDecimal("9.92"), new BigDecimal("10.00"),
                        CalculadoraProgresion.UNIDAD_SEGUNDOS));
        assertEquals(CalculadoraProgresion.TENDENCIA_EMPEORA,
                calculadora.calcularTendencia(new BigDecimal("10.35"), new BigDecimal("9.92"),
                        CalculadoraProgresion.UNIDAD_SEGUNDOS));
        assertEquals(CalculadoraProgresion.TENDENCIA_MEJORA,
                calculadora.calcularTendencia(new BigDecimal("3.50"), new BigDecimal("4.00"),
                        CalculadoraProgresion.UNIDAD_MINUTOS));
    }

    @Test
    void enMetrosYPuntosMayorEsMejor() {
        assertEquals(CalculadoraProgresion.TENDENCIA_MEJORA,
                calculadora.calcularTendencia(new BigDecimal("7.50"), new BigDecimal("7.20"),
                        CalculadoraProgresion.UNIDAD_METROS));
        assertEquals(CalculadoraProgresion.TENDENCIA_EMPEORA,
                calculadora.calcularTendencia(new BigDecimal("7.20"), new BigDecimal("7.50"),
                        CalculadoraProgresion.UNIDAD_METROS));
        assertEquals(CalculadoraProgresion.TENDENCIA_MEJORA,
                calculadora.calcularTendencia(new BigDecimal("120"), new BigDecimal("100"),
                        CalculadoraProgresion.UNIDAD_PUNTOS));
    }

    @Test
    void marcaValoresIgualesComoIgualSinImportarLaUnidad() {
        assertEquals(CalculadoraProgresion.TENDENCIA_IGUAL,
                calculadora.calcularTendencia(new BigDecimal("9.92"), new BigDecimal("9.92"),
                        CalculadoraProgresion.UNIDAD_SEGUNDOS));
        assertEquals(CalculadoraProgresion.TENDENCIA_IGUAL,
                calculadora.calcularTendencia(new BigDecimal("8.00"), new BigDecimal("8.00"),
                        CalculadoraProgresion.UNIDAD_METROS));
    }

    @Test
    void anteUnaUnidadDesconocidaAsumeQueMayorEsMejor() {
        assertEquals(CalculadoraProgresion.TENDENCIA_MEJORA,
                calculadora.calcularTendencia(new BigDecimal("2"), new BigDecimal("1"),
                        "unidad-heredada"));
    }

    @Test
    void encadenaLasVariacionesYConservaPuestoNuloYMetadatos() {
        List<ProgresionMarcaDTO> filas = calculadora.calcular(List.of(
                marca("M010", "C006", "9.80", 2, LocalDate.of(2024, 1, 16),
                        "Campeonato Mundial", LocalDate.of(2024, 1, 15)),
                marca("M020", "C007", "9.70", null, LocalDate.of(2026, 12, 15),
                        "Copa Panamericana", LocalDate.of(2026, 12, 12)),
                marca("M030", "C002", "9.70", 1, LocalDate.of(2026, 9, 11),
                        "Campeonato Nacional", LocalDate.of(2026, 9, 10))), "segundos");

        assertEquals(3, filas.size());

        assertNull(filas.get(0).variacion());
        assertEquals(CalculadoraProgresion.TENDENCIA_PRIMERA_MARCA, filas.get(0).tendencia());
        assertEquals(new BigDecimal("9.80"), filas.get(0).valorMarca());

        assertEquals(new BigDecimal("-0.10"), filas.get(1).variacion());
        assertEquals(CalculadoraProgresion.TENDENCIA_MEJORA, filas.get(1).tendencia());
        assertNull(filas.get(1).puesto());
        assertEquals("C007", filas.get(1).idComp());
        assertEquals("Copa Panamericana", filas.get(1).nombreComp());
        assertEquals(LocalDate.of(2026, 12, 12), filas.get(1).fechaInicioComp());
        assertEquals(LocalDate.of(2026, 12, 15), filas.get(1).fechaRegMarca());

        assertEquals(new BigDecimal("0.00"), filas.get(2).variacion());
        assertEquals(CalculadoraProgresion.TENDENCIA_IGUAL, filas.get(2).tendencia());
        assertEquals(1, filas.get(2).puesto());
    }

    @Test
    void devuelveListaVaciaSinMarcas() {
        assertTrue(calculadora.calcular(List.of(), "segundos").isEmpty());
    }
}
