package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.SedeRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionSedeException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorSedeTest {

    private final ValidadorSede validador = new ValidadorSede();

    private SedeRequestDTO alta(String id, String nombre, String idCiudad) {
        return new SedeRequestDTO(id, nombre, idCiudad);
    }

    private String mensajeAlta(String id, String nombre, String idCiudad) {
        return assertThrows(ValidacionSedeException.class,
                () -> validador.validarAlta(alta(id, nombre, idCiudad))).getMessage();
    }

    private String mensajeId(String id) {
        return assertThrows(ValidacionSedeException.class,
                () -> validador.validarId(id)).getMessage();
    }

    private String mensajeNombre(String nombre) {
        return assertThrows(ValidacionSedeException.class,
                () -> validador.validarNombre(nombre)).getMessage();
    }

    private String mensajeCiudad(String idCiudad) {
        return assertThrows(ValidacionSedeException.class,
                () -> validador.validarCiudad(idCiudad)).getMessage();
    }

    @Test
    void rechazaSolicitudNula() {
        assertEquals("La solicitud no es válida.",
                assertThrows(ValidacionSedeException.class,
                        () -> validador.validarAlta(null)).getMessage());
    }

    @Test
    void validaIdObligatorio() {
        assertEquals("El ID de la sede es obligatorio.", mensajeId(null));
        assertEquals("El ID de la sede es obligatorio.", mensajeId(""));
        assertEquals("El ID de la sede es obligatorio.", mensajeId("   "));
    }

    @Test
    void validaIdDeTresACincoLetras() {
        assertEquals("El ID de la sede debe tener entre 3 y 5 letras (A-Z).", mensajeId("ES"));
        assertEquals("El ID de la sede debe tener entre 3 y 5 letras (A-Z).", mensajeId("ESTADX"));
        assertEquals("El ID de la sede debe tener entre 3 y 5 letras (A-Z).", mensajeId("ES1"));
        assertEquals("El ID de la sede debe tener entre 3 y 5 letras (A-Z).", mensajeId("E S"));
        assertEquals("El ID de la sede debe tener entre 3 y 5 letras (A-Z).", mensajeId("ÉST"));
    }

    @Test
    void aceptaIdsDeTresCuatroYCincoLetrasYNormalizaMinusculas() {
        assertEquals("EST", validador.validarId("est"));
        assertEquals("ESTX", validador.validarId("EstX"));
        assertEquals("ESTX", validador.validarId(" estx "));
    }

    @Test
    void normalizaElIdDelAltaConTrimYMayusculas() {
        SedeRequestDTO normalizado = validador.validarAlta(alta(" estx ", "Estadio de Prueba", "HAB"));

        assertEquals("ESTX", normalizado.id());
    }

    @Test
    void reportaElIdAntesQueLosDemasCampos() {
        assertEquals("El ID de la sede es obligatorio.", mensajeAlta(null, "", null));
        assertEquals("El ID de la sede debe tener entre 3 y 5 letras (A-Z).",
                mensajeAlta("ES", "", null));
    }

    @Test
    void validaNombreObligatorioYLongitud() {
        assertEquals("El nombre de la sede es obligatorio.", mensajeNombre(null));
        assertEquals("El nombre de la sede es obligatorio.", mensajeNombre("   "));
        assertEquals("El nombre de la sede debe tener entre 2 y 100 caracteres.",
                mensajeNombre("A"));
        assertEquals("El nombre de la sede debe tener entre 2 y 100 caracteres.",
                mensajeNombre("A".repeat(101)));
    }

    @Test
    void admiteNombreDeDosYDeCienCaracteres() {
        assertEquals("Ab", validador.validarNombre("Ab"));
        assertEquals("A".repeat(100), validador.validarNombre("A".repeat(100)));
    }

    @Test
    void exigeAlMenosUnaLetraEnElNombre() {
        assertEquals("El nombre de la sede debe contener al menos una letra.",
                mensajeNombre("---"));
    }

    @Test
    void rechazaCaracteresNoPermitidosEnElNombre() {
        assertEquals("El nombre de la sede solo puede contener letras, espacios, guiones, apóstrofos o puntos.",
                mensajeNombre("Estadio 1"));
    }

    @Test
    void permiteLetrasAcentuadasEneDieresisGuionesApostrofosYPuntos() {
        assertEquals("Ñuñoa", validador.validarNombre("Ñuñoa"));
        assertEquals("Münster-Oeste", validador.validarNombre("Münster-Oeste"));
        assertEquals("O'Higgins.", validador.validarNombre("O'Higgins."));
        assertEquals("São Paulo", validador.validarNombre("São Paulo"));
    }

    @Test
    void colapsaEspaciosInternosMultiplesEnElNombre() {
        assertEquals("Estadio de Prueba",
                validador.validarNombre("  Estadio   de    Prueba  "));
    }

    @Test
    void respetaElOrdenLongitudFormatoLetraDelNombre() {
        assertEquals("El nombre de la sede debe tener entre 2 y 100 caracteres.",
                mensajeAlta("ESTX", "A", "HAB"));
        assertEquals("El nombre de la sede solo puede contener letras, espacios, guiones, apóstrofos o puntos.",
                mensajeAlta("ESTX", "Estadio1", "HAB"));
        assertEquals("El nombre de la sede debe contener al menos una letra.",
                mensajeAlta("ESTX", "---", "HAB"));
    }

    @Test
    void validaCiudadObligatoria() {
        assertEquals("La ciudad es obligatoria.", mensajeCiudad(null));
        assertEquals("La ciudad es obligatoria.", mensajeCiudad(""));
        assertEquals("La ciudad es obligatoria.", mensajeCiudad("   "));
    }

    @Test
    void validaCiudadDeTresACincoLetras() {
        assertEquals("La ciudad debe tener entre 3 y 5 letras (A-Z).", mensajeCiudad("HA"));
        assertEquals("La ciudad debe tener entre 3 y 5 letras (A-Z).", mensajeCiudad("HABANA"));
        assertEquals("La ciudad debe tener entre 3 y 5 letras (A-Z).", mensajeCiudad("H4B"));
        assertEquals("La ciudad debe tener entre 3 y 5 letras (A-Z).", mensajeCiudad("H B"));
        assertEquals("La ciudad debe tener entre 3 y 5 letras (A-Z).", mensajeCiudad("HÁB"));
    }

    @Test
    void aceptaCiudadesDeTresCuatroYCincoLetrasYNormalizaMinusculas() {
        assertEquals("HAB", validador.validarCiudad("hab"));
        assertEquals("SCU", validador.validarCiudad("Scu"));
        assertEquals("CDMX", validador.validarCiudad(" cdmx "));
        assertEquals("MADRI", validador.validarCiudad(" Madri "));
    }

    @Test
    void normalizaLaCiudadDelAltaConTrimYMayusculas() {
        SedeRequestDTO normalizado = validador.validarAlta(
                alta("ESTX", "Estadio de Prueba", " hab "));

        assertEquals("HAB", normalizado.idCiudad());
    }

    @Test
    void reportaLaCiudadDespuesDelNombre() {
        assertEquals("El nombre de la sede es obligatorio.",
                mensajeAlta("ESTX", "", ""));
        assertEquals("La ciudad es obligatoria.",
                mensajeAlta("ESTX", "Estadio de Prueba", ""));
    }

    @Test
    void validaEdicionSinExigirElIdYNormalizaNombreYCiudad() {
        SedeRequestDTO normalizado = validador.validarEdicion(
                new SedeRequestDTO("1", "  Estadio   de Prueba ", " hab "));

        assertEquals("1", normalizado.id());
        assertEquals("Estadio de Prueba", normalizado.nombre());
        assertEquals("HAB", normalizado.idCiudad());
    }

    @Test
    void edicionSigueValidandoNombreYCiudad() {
        assertEquals("El nombre de la sede es obligatorio.",
                assertThrows(ValidacionSedeException.class,
                        () -> validador.validarEdicion(
                                new SedeRequestDTO("ESTX", "", "HAB"))).getMessage());
        assertEquals("La ciudad es obligatoria.",
                assertThrows(ValidacionSedeException.class,
                        () -> validador.validarEdicion(
                                new SedeRequestDTO("ESTX", "Estadio de Prueba", ""))).getMessage());
    }
}
