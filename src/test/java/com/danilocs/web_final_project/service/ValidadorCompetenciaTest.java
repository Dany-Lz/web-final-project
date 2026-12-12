package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionCompetenciaException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorCompetenciaTest {

    private static final String MSG_NOMBRE =
            "El nombre de la competencia debe tener entre 1 y 100 caracteres.";
    private static final String MSG_INICIO = "La fecha de inicio es obligatoria.";
    private static final String MSG_FIN = "La fecha de fin previsto es obligatoria.";
    private static final String MSG_ORDEN =
            "La fecha de fin previsto no puede ser anterior a la fecha de inicio.";
    private static final String MSG_SEDE = "La sede es obligatoria.";
    private static final String MSG_ESTADO = "El estado indicado no es válido.";
    private static final String MSG_TRANSICION =
            "La transición de estado solicitada no está permitida.";
    private static final String MSG_SOLICITUD = "La solicitud no es válida.";

    private static final LocalDate INICIO = LocalDate.of(2026, 8, 15);
    private static final LocalDate FIN = LocalDate.of(2026, 8, 20);

    private final ValidadorCompetencia validador = new ValidadorCompetencia();

    private CompetenciaRequestDTO alta(String nombre, LocalDate inicio, LocalDate fin, String sede) {
        return new CompetenciaRequestDTO(nombre, inicio, fin, sede);
    }

    private String mensajeNombre(String nombre) {
        return assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarNombre(nombre)).getMessage();
    }

    private String mensajeFechas(LocalDate inicio, LocalDate fin) {
        return assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarFechas(inicio, fin)).getMessage();
    }

    private String mensajeSede(String sede) {
        return assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarSede(sede)).getMessage();
    }

    private String mensajeAlta(String nombre, LocalDate inicio, LocalDate fin, String sede) {
        return assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarAlta(alta(nombre, inicio, fin, sede))).getMessage();
    }

    private String mensajeEstado(String estado) {
        return assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarEstado(estado)).getMessage();
    }

    private String mensajeTransicion(String actual, String nuevo) {
        return assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarTransicion(actual, nuevo)).getMessage();
    }

    @Test
    void validaNombreObligatorioYLongitudDeUnoACien() {
        assertEquals(MSG_NOMBRE, mensajeNombre(null));
        assertEquals(MSG_NOMBRE, mensajeNombre(""));
        assertEquals(MSG_NOMBRE, mensajeNombre("   "));
        assertEquals(MSG_NOMBRE, mensajeNombre("N".repeat(101)));

        assertEquals("N", validador.validarNombre("N"));
        assertEquals("N".repeat(100), validador.validarNombre("N".repeat(100)));
    }

    @Test
    void aceptaCualquierCaracterEnElNombreYNormalizaConTrim() {
        assertEquals("Copa 2026 - Ñandú Güira", validador.validarNombre("  Copa 2026 - Ñandú Güira  "));
        assertEquals("A", validador.validarNombre(" A "));
    }

    @Test
    void validaFechasObligatoriasYOrden() {
        assertEquals(MSG_INICIO, mensajeFechas(null, FIN));
        assertEquals(MSG_FIN, mensajeFechas(INICIO, null));
        assertEquals(MSG_INICIO, mensajeFechas(null, null));
        assertEquals(MSG_ORDEN, mensajeFechas(INICIO, INICIO.minusDays(1)));
    }

    @Test
    void aceptaFechasIgualesYPasadas() {
        assertDoesNotThrow(() -> validador.validarFechas(INICIO, INICIO));
        assertDoesNotThrow(() -> validador.validarFechas(
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 2)));
    }

    @Test
    void validaSedeObligatoriaYNormalizaConTrim() {
        assertEquals(MSG_SEDE, mensajeSede(null));
        assertEquals(MSG_SEDE, mensajeSede("   "));
        assertEquals("ESTSC", validador.validarSede("  ESTSC  "));
    }

    @Test
    void validaElAltaEnElOrdenBodyNombreFechasSede() {
        assertEquals(MSG_SOLICITUD, assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarAlta(null)).getMessage());
        assertEquals(MSG_NOMBRE, mensajeAlta("", null, null, null));
        assertEquals(MSG_INICIO, mensajeAlta("Copa", null, FIN, null));
        assertEquals(MSG_FIN, mensajeAlta("Copa", INICIO, null, null));
        assertEquals(MSG_SEDE, mensajeAlta("Copa", INICIO, FIN, ""));
    }

    @Test
    void normalizaElAltaValida() {
        CompetenciaRequestDTO normalizada = validador.validarAlta(alta(
                "  Copa   de la Amistad  ", INICIO, FIN, "  ESTHB "));

        assertEquals("Copa   de la Amistad", normalizada.nombre());
        assertEquals(INICIO, normalizada.fechaInicio());
        assertEquals(FIN, normalizada.fechaFin());
        assertEquals("ESTHB", normalizada.idSede());
    }

    @Test
    void laEdicionValidaLosMismosCamposYObtieneElMismoOrden() {
        assertEquals(MSG_SOLICITUD, assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarEdicion(null)).getMessage());
        assertEquals(MSG_NOMBRE, assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarEdicion(alta("", INICIO, FIN, "ESTHB"))).getMessage());
        assertEquals(MSG_INICIO, assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarEdicion(alta("Copa", null, FIN, "ESTHB"))).getMessage());
        assertEquals(MSG_SEDE, assertThrows(ValidacionCompetenciaException.class,
                () -> validador.validarEdicion(alta("Copa", INICIO, FIN, " "))).getMessage());

        CompetenciaRequestDTO normalizada = validador.validarEdicion(alta(
                " Copa ", INICIO, FIN, " ESTHB "));
        assertEquals("Copa", normalizada.nombre());
        assertEquals("ESTHB", normalizada.idSede());
    }

    @Test
    void aceptaSoloLosTresEstadosExactosYNormalizaConTrim() {
        assertEquals("Programada", validador.validarEstado("Programada"));
        assertEquals("En curso", validador.validarEstado(" En curso "));
        assertEquals("Finalizada", validador.validarEstado("Finalizada"));

        assertEquals(MSG_ESTADO, mensajeEstado(null));
        assertEquals(MSG_ESTADO, mensajeEstado(""));
        assertEquals(MSG_ESTADO, mensajeEstado("programada"));
        assertEquals(MSG_ESTADO, mensajeEstado("En Curso"));
        assertEquals(MSG_ESTADO, mensajeEstado("Cancelada"));
    }

    @Test
    void permiteSoloLasTransicionesHaciaAdelante() {
        assertDoesNotThrow(() -> validador.validarTransicion("Programada", "En curso"));
        assertDoesNotThrow(() -> validador.validarTransicion("En curso", "Finalizada"));
    }

    @Test
    void rechazaMismoEstadoRetrocesoYSalto() {
        assertEquals(MSG_TRANSICION, mensajeTransicion("Programada", "Programada"));
        assertEquals(MSG_TRANSICION, mensajeTransicion("En curso", "En curso"));
        assertEquals(MSG_TRANSICION, mensajeTransicion("Finalizada", "Finalizada"));
        assertEquals(MSG_TRANSICION, mensajeTransicion("En curso", "Programada"));
        assertEquals(MSG_TRANSICION, mensajeTransicion("Finalizada", "En curso"));
        assertEquals(MSG_TRANSICION, mensajeTransicion("Programada", "Finalizada"));
        assertEquals(MSG_TRANSICION, mensajeTransicion(null, "En curso"));
    }

    @Test
    void validaElEstadoNuevoAntesDeLaTransicion() {
        assertEquals(MSG_ESTADO, mensajeTransicion("Programada", "Cancelada"));
        assertEquals(MSG_ESTADO, mensajeTransicion("Programada", null));
    }
}
