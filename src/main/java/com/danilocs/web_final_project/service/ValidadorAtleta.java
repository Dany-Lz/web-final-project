package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.AtletaRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionAtletaException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Period;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class ValidadorAtleta {

    private static final Pattern ID_PATTERN = Pattern.compile("^[0-9]{11}$");
    private static final Pattern NOMBRE_PATTERN = Pattern.compile("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ ]+$");
    private static final Pattern CONTACTO_PATTERN = Pattern.compile("^[0-9()+\\- ]+$");
    private static final Pattern DIGITO_PATTERN = Pattern.compile("\\d");
    private static final Set<String> CATEGORIAS = Set.of("Principiante", "Amateur", "Profesional");
    private static final Set<String> SEXOS = Set.of("M", "F");

    private final Clock reloj;

    public ValidadorAtleta() {
        this(Clock.systemDefaultZone());
    }

    ValidadorAtleta(Clock reloj) {
        this.reloj = reloj;
    }

    public AtletaRequestDTO validarAlta(AtletaRequestDTO dto) {
        AtletaRequestDTO datos = exigirDatos(dto);
        validarId(datos.numId());
        return validarCamposComunes(datos);
    }

    public AtletaRequestDTO validarEdicion(AtletaRequestDTO dto) {
        return validarCamposComunes(exigirDatos(dto));
    }

    private AtletaRequestDTO exigirDatos(AtletaRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionAtletaException("Los datos del atleta son obligatorios.");
        }
        return dto;
    }

    private void validarId(String id) {
        if (esBlanco(id)) {
            throw new ValidacionAtletaException("El ID es obligatorio.");
        }
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new ValidacionAtletaException("El ID debe contener exactamente 11 dígitos numéricos.");
        }
        if (fechaDesdeId(id).isAfter(hoy())) {
            throw new ValidacionAtletaException("La fecha del ID no puede ser futura.");
        }
    }

    private LocalDate fechaDesdeId(String id) {
        int anioCorto = Integer.parseInt(id.substring(0, 2));
        int mes = Integer.parseInt(id.substring(2, 4));
        int dia = Integer.parseInt(id.substring(4, 6));
        int anio = (2000 + anioCorto <= hoy().getYear()) ? 2000 + anioCorto : 1900 + anioCorto;
        try {
            return LocalDate.of(anio, mes, dia);
        } catch (DateTimeException excepcion) {
            throw new ValidacionAtletaException("El ID contiene una fecha de nacimiento inválida (YYMMDD).");
        }
    }

    private AtletaRequestDTO validarCamposComunes(AtletaRequestDTO dto) {
        String nombre = trim(dto.nombre());
        if (esBlanco(nombre)) {
            throw new ValidacionAtletaException("El nombre es obligatorio.");
        }
        if (nombre.length() < 2 || nombre.length() > 50) {
            throw new ValidacionAtletaException("El nombre debe tener entre 2 y 50 caracteres.");
        }
        if (!NOMBRE_PATTERN.matcher(nombre).matches()) {
            throw new ValidacionAtletaException("El nombre solo puede contener letras y espacios.");
        }

        String apellidos = trim(dto.apellidos());
        if (esBlanco(apellidos)) {
            throw new ValidacionAtletaException("Los apellidos son obligatorios.");
        }
        if (apellidos.length() < 2 || apellidos.length() > 50) {
            throw new ValidacionAtletaException("Los apellidos deben tener entre 2 y 50 caracteres.");
        }
        if (!NOMBRE_PATTERN.matcher(apellidos).matches()) {
            throw new ValidacionAtletaException("Los apellidos solo pueden contener letras y espacios.");
        }

        LocalDate fechaNacimiento = dto.fechaNacimiento();
        if (fechaNacimiento == null) {
            throw new ValidacionAtletaException("La fecha de nacimiento es obligatoria.");
        }
        LocalDate hoy = hoy();
        if (fechaNacimiento.isAfter(hoy)) {
            throw new ValidacionAtletaException("La fecha de nacimiento no puede ser futura.");
        }
        int edad = Period.between(fechaNacimiento, hoy).getYears();
        if (edad < 15) {
            throw new ValidacionAtletaException("El atleta debe tener al menos 15 años.");
        }
        if (edad > 100) {
            throw new ValidacionAtletaException("La edad no puede superar los 100 años.");
        }

        String sexo = trim(dto.sexo());
        if (esBlanco(sexo)) {
            throw new ValidacionAtletaException("El sexo es obligatorio.");
        }
        sexo = sexo.toUpperCase(Locale.ROOT);
        if (!SEXOS.contains(sexo)) {
            throw new ValidacionAtletaException("El sexo debe ser M o F.");
        }

        String contacto = trim(dto.contacto());
        if (esBlanco(contacto)) {
            throw new ValidacionAtletaException("El contacto es obligatorio.");
        }
        if (contacto.length() < 5 || contacto.length() > 20) {
            throw new ValidacionAtletaException("El contacto debe tener entre 5 y 20 caracteres.");
        }
        if (!CONTACTO_PATTERN.matcher(contacto).matches()) {
            throw new ValidacionAtletaException(
                    "El contacto solo puede contener números, guiones, paréntesis, espacios o +.");
        }
        if (!DIGITO_PATTERN.matcher(contacto).find()) {
            throw new ValidacionAtletaException("El contacto debe incluir al menos un número.");
        }

        String categoria = trim(dto.categoria());
        if (esBlanco(categoria)) {
            throw new ValidacionAtletaException("La categoría es obligatoria.");
        }
        if (!CATEGORIAS.contains(categoria)) {
            throw new ValidacionAtletaException(
                    "La categoría debe ser Principiante, Amateur o Profesional.");
        }

        if (dto.pais() == null || esBlanco(dto.pais().id())) {
            throw new ValidacionAtletaException("El país es obligatorio.");
        }

        return new AtletaRequestDTO(
                dto.numId(),
                nombre,
                apellidos,
                fechaNacimiento,
                sexo,
                contacto,
                categoria,
                new AtletaRequestDTO.PaisRef(trim(dto.pais().id())));
    }

    private LocalDate hoy() {
        return LocalDate.now(reloj);
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private static String trim(String valor) {
        return valor == null ? null : valor.trim();
    }
}
