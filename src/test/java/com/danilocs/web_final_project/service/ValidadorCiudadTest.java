package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CiudadRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionCiudadException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorCiudadTest {

    private final ValidadorCiudad validador = new ValidadorCiudad();

    private CiudadRequestDTO alta(String id, String nombre, String idPais) {
        return new CiudadRequestDTO(id, nombre, idPais);
    }

    private String mensajeAlta(String id, String nombre, String idPais) {
        return assertThrows(ValidacionCiudadException.class,
                () -> validador.validarAlta(alta(id, nombre, idPais))).getMessage();
    }

    private String mensajeNombre(String nombre) {
        return assertThrows(ValidacionCiudadException.class,
                () -> validador.validarNombre(nombre)).getMessage();
    }

    private String mensajePais(String idPais) {
        return assertThrows(ValidacionCiudadException.class,
                () -> validador.validarPais(idPais)).getMessage();
    }

    @Test
    void rechazaSolicitudNula() {
        assertEquals("La solicitud no es válida.",
                assertThrows(ValidacionCiudadException.class,
                        () -> validador.validarAlta(null)).getMessage());
    }

    @Test
    void validaIdObligatorioYFormatoDeTresACincoLetras() {
        assertEquals("El ID de la ciudad es obligatorio.", mensajeAlta("", "Bogotá", "COL"));
        assertEquals("El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).",
                mensajeAlta("BO", "Bogotá", "COL"));
        assertEquals("El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).",
                mensajeAlta("BOGOTA", "Bogotá", "COL"));
        assertEquals("El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).",
                mensajeAlta("BO1", "Bogotá", "COL"));
    }

    @Test
    void normalizaElIdConTrimYMayusculas() {
        CiudadRequestDTO normalizado = validador.validarAlta(alta(" bog ", "Bogotá", "col"));

        assertEquals("BOG", normalizado.id());
        assertEquals("COL", normalizado.idPais());
    }

    @Test
    void aceptaIdsDeTresCuatroYCincoLetras() {
        assertEquals("HAB", validador.validarId("hab"));
        assertEquals("SCU", validador.validarId("SCU"));
        assertEquals("CDMX", validador.validarId("CDMX"));
        assertEquals("MADRI", validador.validarId(" madri "));
    }

    @Test
    void validaNombreObligatorioYLongitud() {
        assertEquals("El nombre de la ciudad es obligatorio.", mensajeNombre("   "));
        assertEquals("El nombre de la ciudad debe tener entre 2 y 100 caracteres.",
                mensajeNombre("A"));
        assertEquals("El nombre de la ciudad debe tener entre 2 y 100 caracteres.",
                mensajeNombre("A".repeat(101)));
    }

    @Test
    void admiteNombreDeDosYDeCienCaracteres() {
        assertEquals("Ab", validador.validarNombre("Ab"));
        assertEquals("A".repeat(100), validador.validarNombre("A".repeat(100)));
    }

    @Test
    void exigeAlMenosUnaLetraEnElNombre() {
        assertEquals("El nombre de la ciudad debe contener al menos una letra.",
                mensajeNombre("---"));
    }

    @Test
    void rechazaCaracteresNoPermitidosEnElNombre() {
        assertEquals("El nombre de la ciudad solo puede contener letras, espacios, guiones, apóstrofos o puntos.",
                mensajeNombre("Bogotá 1"));
    }

    @Test
    void permiteLetrasAcentuadasEneDieresisGuionesApostrofosYPuntos() {
        assertEquals("Ñuñoa", validador.validarNombre("Ñuñoa"));
        assertEquals("Münster-Oeste", validador.validarNombre("Münster-Oeste"));
        assertEquals("O'Higgins.", validador.validarNombre("O'Higgins."));
        assertEquals("São Paulo", validador.validarNombre("São Paulo"));
    }

    @Test
    void colapsaEspaciosInternosMultiples() {
        assertEquals("Ciudad de México", validador.validarNombre("  Ciudad   de    México  "));
    }

    @Test
    void validaPaisObligatorioYFormatoDeTresLetras() {
        assertEquals("El país es obligatorio.", mensajePais(""));
        assertEquals("El país debe tener exactamente 3 letras (A-Z).", mensajePais("CO"));
        assertEquals("El país debe tener exactamente 3 letras (A-Z).", mensajePais("COLO"));
        assertEquals("El país debe tener exactamente 3 letras (A-Z).", mensajePais("C0L"));
    }

    @Test
    void normalizaElPaisConTrimYMayusculas() {
        assertEquals("COL", validador.validarPais(" col "));
    }

    @Test
    void validaEdicionSinExigirIdYNormalizaNombreYPais() {
        CiudadRequestDTO normalizado = validador.validarEdicion(
                new CiudadRequestDTO(null, "  Bogotá   D.C. ", " col "));

        assertEquals(null, normalizado.id());
        assertEquals("Bogotá D.C.", normalizado.nombre());
        assertEquals("COL", normalizado.idPais());
    }

    @Test
    void respetaElOrdenDeValidacionDelAlta() {
        assertEquals("El ID de la ciudad es obligatorio.", mensajeAlta(null, "", null));
        assertEquals("El nombre de la ciudad es obligatorio.", mensajeAlta("BOG", "", null));
        assertEquals("El país es obligatorio.", mensajeAlta("BOG", "Bogotá", null));
    }
}
