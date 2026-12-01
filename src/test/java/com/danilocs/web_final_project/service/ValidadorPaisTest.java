package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.PaisRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionPaisException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorPaisTest {

    private static final String MSG_ID_OBLIGATORIO = "El ID del país es obligatorio.";
    private static final String MSG_ID_FORMATO = "El ID del país debe tener exactamente 3 letras (A-Z).";
    private static final String MSG_NOMBRE_OBLIGATORIO = "El nombre del país es obligatorio.";
    private static final String MSG_NOMBRE_LONGITUD = "El nombre del país debe tener entre 2 y 100 caracteres.";
    private static final String MSG_NOMBRE_FORMATO =
            "El nombre del país solo puede contener letras, espacios, guiones, apóstrofos o puntos.";
    private static final String MSG_DATOS_OBLIGATORIOS = "Los datos del país son obligatorios.";

    private final ValidadorPais validador = new ValidadorPais();

    private void errorAlta(String esperado, PaisRequestDTO dto) {
        ValidacionPaisException ex = assertThrows(ValidacionPaisException.class,
                () -> validador.validarAlta(dto));
        assertEquals(esperado, ex.getMessage());
    }

    private void errorEdicion(String esperado, PaisRequestDTO dto) {
        ValidacionPaisException ex = assertThrows(ValidacionPaisException.class,
                () -> validador.validarEdicion(dto));
        assertEquals(esperado, ex.getMessage());
    }

    @Test
    void datosNulosSonRechazados() {
        errorAlta(MSG_DATOS_OBLIGATORIOS, null);
        errorEdicion(MSG_DATOS_OBLIGATORIOS, null);
    }

    @Test
    void idEsObligatorio() {
        errorAlta(MSG_ID_OBLIGATORIO, new PaisRequestDTO(null, "Cuba"));
        errorAlta(MSG_ID_OBLIGATORIO, new PaisRequestDTO("", "Cuba"));
        errorAlta(MSG_ID_OBLIGATORIO, new PaisRequestDTO("   ", "Cuba"));
    }

    @Test
    void idDebeTenerExactamenteTresLetras() {
        errorAlta(MSG_ID_FORMATO, new PaisRequestDTO("CU", "Cuba"));
        errorAlta(MSG_ID_FORMATO, new PaisRequestDTO("CUBA", "Cuba"));
        errorAlta(MSG_ID_FORMATO, new PaisRequestDTO("C1B", "Cuba"));
        errorAlta(MSG_ID_FORMATO, new PaisRequestDTO("C B", "Cuba"));
        errorAlta(MSG_ID_FORMATO, new PaisRequestDTO("ÁBC", "Cuba"));
    }

    @Test
    void idSeNormalizaConTrimYMayusculas() {
        PaisRequestDTO resultado = validador.validarAlta(new PaisRequestDTO("  cub  ", "Cuba"));

        assertEquals("CUB", resultado.id());
    }

    @Test
    void nombreEsObligatorio() {
        errorAlta(MSG_NOMBRE_OBLIGATORIO, new PaisRequestDTO("CUB", null));
        errorAlta(MSG_NOMBRE_OBLIGATORIO, new PaisRequestDTO("CUB", ""));
        errorAlta(MSG_NOMBRE_OBLIGATORIO, new PaisRequestDTO("CUB", "   "));
    }

    @Test
    void nombreRespetaLongitudDeDosACien() {
        errorAlta(MSG_NOMBRE_LONGITUD, new PaisRequestDTO("CUB", "A"));
        assertDoesNotThrow(() -> validador.validarAlta(new PaisRequestDTO("CUB", "An")));
        assertDoesNotThrow(() -> validador.validarAlta(new PaisRequestDTO("CUB", "A".repeat(100))));
        errorAlta(MSG_NOMBRE_LONGITUD, new PaisRequestDTO("CUB", "A".repeat(101)));
    }

    @Test
    void nombreAdmiteLetrasAcentuadasEspaciosGuionesApostrofosYPuntos() {
        List<String> validos = List.of(
                "Costa de Marfil",
                "Guinea-Bisáu",
                "Côte d'Ivoire",
                "Bosnia y Herzegovina",
                "Timor-Leste",
                "EE.UU.",
                "Myanmar’s");

        for (String nombre : validos) {
            assertDoesNotThrow(() -> validador.validarAlta(new PaisRequestDTO("CUB", nombre)));
        }
    }

    @Test
    void nombreRechazaCaracteresNoPermitidos() {
        for (String nombre : List.of("Cuba1", "Cuba@", "Cuba_", "Cuba/", "Cuba#")) {
            errorAlta(MSG_NOMBRE_FORMATO, new PaisRequestDTO("CUB", nombre));
        }
    }

    @Test
    void nombreSeNormalizaConTrim() {
        PaisRequestDTO resultado = validador.validarAlta(new PaisRequestDTO("CUB", "  Cuba  "));

        assertEquals("Cuba", resultado.nombre());
    }

    @Test
    void reportaElPrimerCampoInvalidoEnElOrdenIdNombre() {
        errorAlta(MSG_ID_OBLIGATORIO, new PaisRequestDTO(null, null));
        errorAlta(MSG_ID_FORMATO, new PaisRequestDTO("C1", "X"));
        errorAlta(MSG_NOMBRE_OBLIGATORIO, new PaisRequestDTO("CUB", null));
        errorAlta(MSG_NOMBRE_LONGITUD, new PaisRequestDTO("CUB", "A"));
    }

    @Test
    void edicionIgnoraElFormatoYNormalizacionDelId() {
        PaisRequestDTO resultado = validador.validarEdicion(new PaisRequestDTO("1", "  Cuba  "));

        assertEquals("1", resultado.id());
        assertEquals("Cuba", resultado.nombre());
    }

    @Test
    void edicionSigueValidandoElNombre() {
        errorEdicion(MSG_NOMBRE_OBLIGATORIO, new PaisRequestDTO("CUB", null));
        errorEdicion(MSG_NOMBRE_FORMATO, new PaisRequestDTO("CUB", "Cuba1"));
    }
}
