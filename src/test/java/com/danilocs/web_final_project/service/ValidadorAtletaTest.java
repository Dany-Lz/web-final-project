package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.AtletaRequestDTO;
import com.danilocs.web_final_project.dto.AtletaRequestDTO.PaisRef;
import com.danilocs.web_final_project.exceptions.ValidacionAtletaException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorAtletaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 6, 15);
    private static final Clock RELOJ = Clock.fixed(
            HOY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    private static final String MSG_ID_OBLIGATORIO = "El ID es obligatorio.";
    private static final String MSG_ID_FORMATO = "El ID debe contener exactamente 11 dígitos numéricos.";
    private static final String MSG_ID_FECHA = "El ID contiene una fecha de nacimiento inválida (YYMMDD).";
    private static final String MSG_ID_FUTURA = "La fecha del ID no puede ser futura.";
    private static final String MSG_NOMBRE_OBLIGATORIO = "El nombre es obligatorio.";
    private static final String MSG_NOMBRE_LONGITUD = "El nombre debe tener entre 2 y 50 caracteres.";
    private static final String MSG_NOMBRE_FORMATO = "El nombre solo puede contener letras y espacios.";
    private static final String MSG_APELLIDOS_OBLIGATORIO = "Los apellidos son obligatorios.";
    private static final String MSG_APELLIDOS_LONGITUD = "Los apellidos deben tener entre 2 y 50 caracteres.";
    private static final String MSG_APELLIDOS_FORMATO = "Los apellidos solo pueden contener letras y espacios.";
    private static final String MSG_FECHA_OBLIGATORIA = "La fecha de nacimiento es obligatoria.";
    private static final String MSG_FECHA_FUTURA = "La fecha de nacimiento no puede ser futura.";
    private static final String MSG_EDAD_MINIMA = "El atleta debe tener al menos 15 años.";
    private static final String MSG_EDAD_MAXIMA = "La edad no puede superar los 100 años.";
    private static final String MSG_SEXO_OBLIGATORIO = "El sexo es obligatorio.";
    private static final String MSG_SEXO_INVALIDO = "El sexo debe ser M o F.";
    private static final String MSG_CONTACTO_OBLIGATORIO = "El contacto es obligatorio.";
    private static final String MSG_CONTACTO_LONGITUD = "El contacto debe tener entre 5 y 20 caracteres.";
    private static final String MSG_CONTACTO_FORMATO =
            "El contacto solo puede contener números, guiones, paréntesis, espacios o +.";
    private static final String MSG_CONTACTO_DIGITO = "El contacto debe incluir al menos un número.";
    private static final String MSG_CATEGORIA_OBLIGATORIA = "La categoría es obligatoria.";
    private static final String MSG_CATEGORIA_INVALIDA =
            "La categoría debe ser Principiante, Amateur o Profesional.";
    private static final String MSG_PAIS_OBLIGATORIO = "El país es obligatorio.";

    private final ValidadorAtleta validador = new ValidadorAtleta(RELOJ);

    private AtletaRequestDTO valido() {
        return new AtletaRequestDTO(
                "90010112345", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", "5551234567", "Amateur", new PaisRef("CU"));
    }

    private AtletaRequestDTO conId(String id) {
        AtletaRequestDTO v = valido();
        return new AtletaRequestDTO(id, v.nombre(), v.apellidos(), v.fechaNacimiento(),
                v.sexo(), v.contacto(), v.categoria(), v.pais());
    }

    private AtletaRequestDTO conNombre(String nombre) {
        AtletaRequestDTO v = valido();
        return new AtletaRequestDTO(v.numId(), nombre, v.apellidos(), v.fechaNacimiento(),
                v.sexo(), v.contacto(), v.categoria(), v.pais());
    }

    private AtletaRequestDTO conApellidos(String apellidos) {
        AtletaRequestDTO v = valido();
        return new AtletaRequestDTO(v.numId(), v.nombre(), apellidos, v.fechaNacimiento(),
                v.sexo(), v.contacto(), v.categoria(), v.pais());
    }

    private AtletaRequestDTO conFecha(LocalDate fecha) {
        AtletaRequestDTO v = valido();
        return new AtletaRequestDTO(v.numId(), v.nombre(), v.apellidos(), fecha,
                v.sexo(), v.contacto(), v.categoria(), v.pais());
    }

    private AtletaRequestDTO conSexo(String sexo) {
        AtletaRequestDTO v = valido();
        return new AtletaRequestDTO(v.numId(), v.nombre(), v.apellidos(), v.fechaNacimiento(),
                sexo, v.contacto(), v.categoria(), v.pais());
    }

    private AtletaRequestDTO conContacto(String contacto) {
        AtletaRequestDTO v = valido();
        return new AtletaRequestDTO(v.numId(), v.nombre(), v.apellidos(), v.fechaNacimiento(),
                v.sexo(), contacto, v.categoria(), v.pais());
    }

    private AtletaRequestDTO conCategoria(String categoria) {
        AtletaRequestDTO v = valido();
        return new AtletaRequestDTO(v.numId(), v.nombre(), v.apellidos(), v.fechaNacimiento(),
                v.sexo(), v.contacto(), categoria, v.pais());
    }

    private AtletaRequestDTO conPais(PaisRef pais) {
        AtletaRequestDTO v = valido();
        return new AtletaRequestDTO(v.numId(), v.nombre(), v.apellidos(), v.fechaNacimiento(),
                v.sexo(), v.contacto(), v.categoria(), pais);
    }

    private void errorAlta(String esperado, AtletaRequestDTO dto) {
        ValidacionAtletaException ex = assertThrows(ValidacionAtletaException.class,
                () -> validador.validarAlta(dto));
        assertEquals(esperado, ex.getMessage());
    }

    private void errorEdicion(String esperado, AtletaRequestDTO dto) {
        ValidacionAtletaException ex = assertThrows(ValidacionAtletaException.class,
                () -> validador.validarEdicion(dto));
        assertEquals(esperado, ex.getMessage());
    }

    @Test
    void idEsObligatorio() {
        errorAlta(MSG_ID_OBLIGATORIO, conId(null));
        errorAlta(MSG_ID_OBLIGATORIO, conId(""));
        errorAlta(MSG_ID_OBLIGATORIO, conId("   "));
    }

    @Test
    void idDebeTenerExactamenteOnceDigitosNumericos() {
        errorAlta(MSG_ID_FORMATO, conId("9001011234"));
        errorAlta(MSG_ID_FORMATO, conId("900101123456"));
        errorAlta(MSG_ID_FORMATO, conId("9001011234A"));
        errorAlta(MSG_ID_FORMATO, conId("90010 12345"));
    }

    @Test
    void idConFechaDeCalendarioInvalida() {
        errorAlta(MSG_ID_FECHA, conId("90130112345"));
        errorAlta(MSG_ID_FECHA, conId("90000112345"));
        errorAlta(MSG_ID_FECHA, conId("90013212345"));
        errorAlta(MSG_ID_FECHA, conId("90010012345"));
    }

    @Test
    void idCon29DeFebreroRespetaAnioBisiesto() {
        assertDoesNotThrow(() -> validador.validarAlta(conId("00022912345")));
        errorAlta(MSG_ID_FECHA, conId("01022912345"));
    }

    @Test
    void idNoPuedeTenerFechaFutura() {
        assertDoesNotThrow(() -> validador.validarAlta(conId("26061512345")));
        errorAlta(MSG_ID_FUTURA, conId("26061612345"));
    }

    @Test
    void convencionDeSigloInterpretaAniosFuturosComoSigloAnterior() {
        assertDoesNotThrow(() -> validador.validarAlta(conId("27010112345")));
        assertDoesNotThrow(() -> validador.validarAlta(conId("99010112345")));
    }

    @Test
    void nombreEsObligatorio() {
        errorAlta(MSG_NOMBRE_OBLIGATORIO, conNombre(null));
        errorAlta(MSG_NOMBRE_OBLIGATORIO, conNombre(""));
        errorAlta(MSG_NOMBRE_OBLIGATORIO, conNombre("   "));
    }

    @Test
    void nombreRespetaLongitudDeDosACincuenta() {
        errorAlta(MSG_NOMBRE_LONGITUD, conNombre("A"));
        assertDoesNotThrow(() -> validador.validarAlta(conNombre("An")));
        assertDoesNotThrow(() -> validador.validarAlta(conNombre("A".repeat(50))));
        errorAlta(MSG_NOMBRE_LONGITUD, conNombre("A".repeat(51)));
    }

    @Test
    void nombreSoloAdmiteLetrasAcentuadasYEspacios() {
        assertDoesNotThrow(() -> validador.validarAlta(conNombre("María Ñúñez Ü")));
        errorAlta(MSG_NOMBRE_FORMATO, conNombre("Ana-María"));
        errorAlta(MSG_NOMBRE_FORMATO, conNombre("O'Brien"));
        errorAlta(MSG_NOMBRE_FORMATO, conNombre("Ana 2"));
    }

    @Test
    void apellidosEsObligatorio() {
        errorAlta(MSG_APELLIDOS_OBLIGATORIO, conApellidos(null));
        errorAlta(MSG_APELLIDOS_OBLIGATORIO, conApellidos(""));
        errorAlta(MSG_APELLIDOS_OBLIGATORIO, conApellidos("   "));
    }

    @Test
    void apellidosRespetaLongitudYFormato() {
        errorAlta(MSG_APELLIDOS_LONGITUD, conApellidos("P"));
        assertDoesNotThrow(() -> validador.validarAlta(conApellidos("Pérez")));
        assertDoesNotThrow(() -> validador.validarAlta(conApellidos("A".repeat(50))));
        errorAlta(MSG_APELLIDOS_LONGITUD, conApellidos("A".repeat(51)));
        errorAlta(MSG_APELLIDOS_FORMATO, conApellidos("Pérez-Sosa"));
    }

    @Test
    void fechaDeNacimientoEsObligatoria() {
        errorAlta(MSG_FECHA_OBLIGATORIA, conFecha(null));
    }

    @Test
    void fechaDeNacimientoNoPuedeSerFutura() {
        errorAlta(MSG_FECHA_FUTURA, conFecha(HOY.plusDays(1)));
    }

    @Test
    void edadMinimaEsQuinceAnios() {
        errorAlta(MSG_EDAD_MINIMA, conFecha(HOY.minusYears(14)));
        assertDoesNotThrow(() -> validador.validarAlta(conFecha(HOY.minusYears(15))));
    }

    @Test
    void edadMaximaEsCienAnios() {
        assertDoesNotThrow(() -> validador.validarAlta(conFecha(HOY.minusYears(100))));
        errorAlta(MSG_EDAD_MAXIMA, conFecha(HOY.minusYears(101)));
    }

    @Test
    void sexoEsObligatorio() {
        errorAlta(MSG_SEXO_OBLIGATORIO, conSexo(null));
        errorAlta(MSG_SEXO_OBLIGATORIO, conSexo(""));
        errorAlta(MSG_SEXO_OBLIGATORIO, conSexo("   "));
    }

    @Test
    void sexoSoloAdmiteMYF() {
        errorAlta(MSG_SEXO_INVALIDO, conSexo("X"));
        errorAlta(MSG_SEXO_INVALIDO, conSexo("MM"));
    }

    @Test
    void contactoEsObligatorio() {
        errorAlta(MSG_CONTACTO_OBLIGATORIO, conContacto(null));
        errorAlta(MSG_CONTACTO_OBLIGATORIO, conContacto(""));
        errorAlta(MSG_CONTACTO_OBLIGATORIO, conContacto("   "));
    }

    @Test
    void contactoRespetaLongitudDeCincoAVeinte() {
        errorAlta(MSG_CONTACTO_LONGITUD, conContacto("1234"));
        assertDoesNotThrow(() -> validador.validarAlta(conContacto("12345")));
        assertDoesNotThrow(() -> validador.validarAlta(conContacto("12345678901234567890")));
        errorAlta(MSG_CONTACTO_LONGITUD, conContacto("123456789012345678901"));
    }

    @Test
    void contactoSoloAdmiteCaracteresPermitidos() {
        errorAlta(MSG_CONTACTO_FORMATO, conContacto("abcde"));
    }

    @Test
    void contactoDebeIncluirAlMenosUnDigito() {
        errorAlta(MSG_CONTACTO_DIGITO, conContacto("-----"));
    }

    @Test
    void contactoAdmiteSignosEspaciosYParentesis() {
        assertDoesNotThrow(() -> validador.validarAlta(conContacto("+1 (234) 567-8901")));
    }

    @Test
    void categoriaEsObligatoria() {
        errorAlta(MSG_CATEGORIA_OBLIGATORIA, conCategoria(null));
        errorAlta(MSG_CATEGORIA_OBLIGATORIA, conCategoria(""));
        errorAlta(MSG_CATEGORIA_OBLIGATORIA, conCategoria("   "));
    }

    @Test
    void categoriaSoloAdmiteValoresDelNomenclador() {
        for (String categoria : List.of("Principiante", "Amateur", "Profesional")) {
            assertDoesNotThrow(() -> validador.validarAlta(conCategoria(categoria)));
        }
        errorAlta(MSG_CATEGORIA_INVALIDA, conCategoria("Senior"));
    }

    @Test
    void paisEsObligatorio() {
        errorAlta(MSG_PAIS_OBLIGATORIO, conPais(null));
        errorAlta(MSG_PAIS_OBLIGATORIO, conPais(new PaisRef(null)));
        errorAlta(MSG_PAIS_OBLIGATORIO, conPais(new PaisRef("")));
        errorAlta(MSG_PAIS_OBLIGATORIO, conPais(new PaisRef("   ")));
    }

    @Test
    void reportaElPrimerCampoInvalidoEnElOrdenDefinido() {
        errorAlta(MSG_ID_OBLIGATORIO, conId(null));

        AtletaRequestDTO nombreInvalido = new AtletaRequestDTO(
                "90010112345", null, null, null, null, null, null, null);
        errorAlta(MSG_NOMBRE_OBLIGATORIO, nombreInvalido);

        AtletaRequestDTO sexoInvalido = new AtletaRequestDTO(
                "90010112345", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                null, null, null, null);
        errorAlta(MSG_SEXO_OBLIGATORIO, sexoInvalido);

        AtletaRequestDTO contactoInvalido = new AtletaRequestDTO(
                "90010112345", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", null, null, null);
        errorAlta(MSG_CONTACTO_OBLIGATORIO, contactoInvalido);

        AtletaRequestDTO categoriaInvalida = new AtletaRequestDTO(
                "90010112345", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", "5551234567", null, null);
        errorAlta(MSG_CATEGORIA_OBLIGATORIA, categoriaInvalida);

        AtletaRequestDTO paisInvalido = new AtletaRequestDTO(
                "90010112345", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", "5551234567", "Amateur", null);
        errorAlta(MSG_PAIS_OBLIGATORIO, paisInvalido);
    }

    @Test
    void edicionIgnoraElFormatoDelId() {
        AtletaRequestDTO dto = new AtletaRequestDTO(
                "123", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", "5551234567", "Amateur", new PaisRef("CU"));

        assertDoesNotThrow(() -> validador.validarEdicion(dto));
    }

    @Test
    void edicionSigueValidandoElRestoDeCampos() {
        errorEdicion(MSG_NOMBRE_OBLIGATORIO, conNombre(null));
        errorEdicion(MSG_PAIS_OBLIGATORIO, conPais(null));
    }

    @Test
    void normalizaTrimYMayusculas() {
        AtletaRequestDTO dto = new AtletaRequestDTO(
                "90010112345", "  Ana  ", "  Pérez  ", LocalDate.of(1990, 1, 1),
                " m ", " 12345 ", "  Amateur  ", new PaisRef(" CU "));

        AtletaRequestDTO resultado = validador.validarAlta(dto);

        assertEquals("Ana", resultado.nombre());
        assertEquals("Pérez", resultado.apellidos());
        assertEquals("M", resultado.sexo());
        assertEquals("12345", resultado.contacto());
        assertEquals("Amateur", resultado.categoria());
        assertEquals("CU", resultado.pais().id());
    }
}
