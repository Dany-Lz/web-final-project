package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.EntrenadorRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionEntrenadorException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorEntrenadorTest {

    private static final LocalDate HOY = LocalDate.of(2026, 6, 15);
    private static final Clock RELOJ = Clock.fixed(
            HOY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    private static final String MSG_CI_OBLIGATORIO = "El CI del entrenador es obligatorio.";
    private static final String MSG_CI_FORMATO = "El CI del entrenador debe tener 11 dígitos.";
    private static final String MSG_CI_FECHA = "El CI del entrenador no contiene una fecha válida.";
    private static final String MSG_CI_FUTURA =
            "El CI del entrenador no puede corresponder a una fecha futura.";
    private static final String MSG_NOMBRE_OBLIGATORIO = "El nombre del entrenador es obligatorio.";
    private static final String MSG_NOMBRE_LONGITUD =
            "El nombre del entrenador debe tener entre 2 y 50 caracteres.";
    private static final String MSG_NOMBRE_FORMATO =
            "El nombre del entrenador solo puede contener letras y espacios.";
    private static final String MSG_APELLIDOS_OBLIGATORIO =
            "Los apellidos del entrenador son obligatorios.";
    private static final String MSG_APELLIDOS_LONGITUD =
            "Los apellidos del entrenador deben tener entre 2 y 50 caracteres.";
    private static final String MSG_APELLIDOS_FORMATO =
            "Los apellidos del entrenador solo pueden contener letras y espacios.";
    private static final String MSG_DIRECCION_LONGITUD =
            "La dirección no puede superar los 200 caracteres.";
    private static final String MSG_SOLICITUD_INVALIDA = "La solicitud no es válida.";

    private final ValidadorEntrenador validador = new ValidadorEntrenador(RELOJ);

    private EntrenadorRequestDTO alta(String ci, String nombre, String apellidos, String direccion) {
        return new EntrenadorRequestDTO(ci, nombre, apellidos, direccion);
    }

    private String mensajeCi(String ci) {
        return assertThrows(ValidacionEntrenadorException.class,
                () -> validador.validarCi(ci)).getMessage();
    }

    private String mensajeAlta(String ci, String nombre, String apellidos, String direccion) {
        return assertThrows(ValidacionEntrenadorException.class,
                () -> validador.validarAlta(alta(ci, nombre, apellidos, direccion))).getMessage();
    }

    private String mensajeNombre(String nombre) {
        return assertThrows(ValidacionEntrenadorException.class,
                () -> validador.validarNombre(nombre)).getMessage();
    }

    private String mensajeApellidos(String apellidos) {
        return assertThrows(ValidacionEntrenadorException.class,
                () -> validador.validarApellidos(apellidos)).getMessage();
    }

    private String mensajeDireccion(String direccion) {
        return assertThrows(ValidacionEntrenadorException.class,
                () -> validador.validarDireccion(direccion)).getMessage();
    }

    @Test
    void validaCiObligatorio() {
        assertEquals(MSG_CI_OBLIGATORIO, mensajeCi(null));
        assertEquals(MSG_CI_OBLIGATORIO, mensajeCi(""));
        assertEquals(MSG_CI_OBLIGATORIO, mensajeCi("   "));
    }

    @Test
    void validaCiDeExactamenteOnceDigitos() {
        assertEquals(MSG_CI_FORMATO, mensajeCi("9001010000"));
        assertEquals(MSG_CI_FORMATO, mensajeCi("900101000011"));
        assertEquals(MSG_CI_FORMATO, mensajeCi("9001010000A"));
        assertEquals(MSG_CI_FORMATO, mensajeCi("9001 100001"));
    }

    @Test
    void rechazaCiConFechaDeCalendarioInvalida() {
        assertEquals(MSG_CI_FECHA, mensajeCi("90130100001"));
        assertEquals(MSG_CI_FECHA, mensajeCi("90023000001"));
        assertEquals(MSG_CI_FECHA, mensajeCi("90000000001"));
    }

    @Test
    void rechazaCiConFechaFutura() {
        assertEquals(MSG_CI_FUTURA, mensajeCi("26061600001"));
        assertEquals(MSG_CI_FUTURA, mensajeCi("26123100001"));
    }

    @Test
    void aceptaFechaValidaNoFuturaYNormalizaConTrim() {
        assertEquals("90010100001", validador.validarCi("90010100001"));
        assertEquals("26010100001", validador.validarCi("26010100001"));
        assertEquals("90010100001", validador.validarCi("  90010100001  "));
    }

    @Test
    void interpretaElSigloComoEnElIdDeAtleta() {
        assertEquals("27010100001", validador.validarCi("27010100001"));
        assertEquals("99010100001", validador.validarCi("99010100001"));
    }

    @Test
    void rechazaSolicitudNulaEnAltaYEdicion() {
        assertEquals(MSG_SOLICITUD_INVALIDA,
                assertThrows(ValidacionEntrenadorException.class,
                        () -> validador.validarAlta(null)).getMessage());
        assertEquals(MSG_SOLICITUD_INVALIDA,
                assertThrows(ValidacionEntrenadorException.class,
                        () -> validador.validarEdicion(null)).getMessage());
    }

    @Test
    void validaNombreObligatorioLongitudYFormato() {
        assertEquals(MSG_NOMBRE_OBLIGATORIO, mensajeNombre(null));
        assertEquals(MSG_NOMBRE_OBLIGATORIO, mensajeNombre("   "));
        assertEquals(MSG_NOMBRE_LONGITUD, mensajeNombre("A"));
        assertEquals(MSG_NOMBRE_LONGITUD, mensajeNombre("A".repeat(51)));
        assertEquals(MSG_NOMBRE_FORMATO, mensajeNombre("Ana2"));
        assertEquals(MSG_NOMBRE_FORMATO, mensajeNombre("Ana-María"));
        assertEquals(MSG_NOMBRE_FORMATO, mensajeNombre("O'Higgins"));
    }

    @Test
    void aceptaNombreDeDosYCincuentaLetrasAcentuadasYDieresis() {
        assertEquals("Ab", validador.validarNombre("Ab"));
        assertEquals("A".repeat(50), validador.validarNombre("A".repeat(50)));
        assertEquals("Ñandú", validador.validarNombre("Ñandú"));
        assertEquals("Ana Güira", validador.validarNombre("Ana Güira"));
    }

    @Test
    void colapsaEspaciosInternosEnNombreYApellidos() {
        assertEquals("Ana María", validador.validarNombre("  Ana   María  "));
        assertEquals("Pérez López", validador.validarApellidos(" Pérez   López "));
    }

    @Test
    void validaApellidosObligatoriosLongitudYFormato() {
        assertEquals(MSG_APELLIDOS_OBLIGATORIO, mensajeApellidos(null));
        assertEquals(MSG_APELLIDOS_OBLIGATORIO, mensajeApellidos("   "));
        assertEquals(MSG_APELLIDOS_LONGITUD, mensajeApellidos("A"));
        assertEquals(MSG_APELLIDOS_LONGITUD, mensajeApellidos("A".repeat(51)));
        assertEquals(MSG_APELLIDOS_FORMATO, mensajeApellidos("Pérez2"));
        assertEquals(MSG_APELLIDOS_FORMATO, mensajeApellidos("Pérez-López"));
        assertEquals(MSG_APELLIDOS_FORMATO, mensajeApellidos("O'Higgins"));
    }

    @Test
    void validaDireccionOpcionalYSuLongitud() {
        assertEquals(null, validador.validarDireccion(null));
        assertEquals(null, validador.validarDireccion("   "));
        assertEquals("Calle 1", validador.validarDireccion("  Calle 1  "));
        assertEquals("D".repeat(200), validador.validarDireccion("D".repeat(200)));
        assertEquals(MSG_DIRECCION_LONGITUD, mensajeDireccion("D".repeat(201)));
    }

    @Test
    void validaAltaEnElOrdenCiNombreApellidosDireccion() {
        assertEquals(MSG_CI_OBLIGATORIO, mensajeAlta(null, "", null, null));
        assertEquals(MSG_CI_FORMATO, mensajeAlta("123", "", null, null));
        assertEquals(MSG_NOMBRE_OBLIGATORIO, mensajeAlta("90010100001", "", null, null));
        assertEquals(MSG_APELLIDOS_OBLIGATORIO, mensajeAlta("90010100001", "Ana", "", null));
        assertEquals(MSG_DIRECCION_LONGITUD,
                mensajeAlta("90010100001", "Ana", "Pérez", "D".repeat(201)));
    }

    @Test
    void normalizaElAltaConTrimYColapso() {
        EntrenadorRequestDTO normalizado = validador.validarAlta(alta(
                " 90010100001 ", "  Ana   María ", " Pérez   López ", "  Calle 1  "));

        assertEquals("90010100001", normalizado.ci());
        assertEquals("Ana María", normalizado.nombre());
        assertEquals("Pérez López", normalizado.apellidos());
        assertEquals("Calle 1", normalizado.direccion());
    }

    @Test
    void laEdicionNoValidaElCiYNormalizaLosDemasCampos() {
        EntrenadorRequestDTO normalizado = validador.validarEdicion(
                new EntrenadorRequestDTO("ci-invalido", "  Ana   María ", " Pérez  López ", "  "));

        assertEquals("ci-invalido", normalizado.ci());
        assertEquals("Ana María", normalizado.nombre());
        assertEquals("Pérez López", normalizado.apellidos());
        assertEquals(null, normalizado.direccion());
    }

    @Test
    void laEdicionSigueValidandoNombreApellidosYDireccion() {
        assertEquals(MSG_NOMBRE_OBLIGATORIO,
                assertThrows(ValidacionEntrenadorException.class,
                        () -> validador.validarEdicion(
                                new EntrenadorRequestDTO("x", "", "Pérez", null))).getMessage());
        assertEquals(MSG_APELLIDOS_OBLIGATORIO,
                assertThrows(ValidacionEntrenadorException.class,
                        () -> validador.validarEdicion(
                                new EntrenadorRequestDTO("x", "Ana", "", null))).getMessage());
        assertEquals(MSG_DIRECCION_LONGITUD,
                assertThrows(ValidacionEntrenadorException.class,
                        () -> validador.validarEdicion(
                                new EntrenadorRequestDTO("x", "Ana", "Pérez", "D".repeat(201))))
                        .getMessage());
    }
}
