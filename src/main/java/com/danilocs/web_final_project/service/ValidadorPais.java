package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.PaisRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionPaisException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class ValidadorPais {

    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Z]{3}$");
    private static final Pattern NOMBRE_PATTERN =
            Pattern.compile("^[\\p{L} .'’-]+$");

    public PaisRequestDTO validarAlta(PaisRequestDTO dto) {
        PaisRequestDTO datos = exigirDatos(dto);
        String id = validarId(datos.id());
        String nombre = validarNombre(datos.nombre());
        return new PaisRequestDTO(id, nombre);
    }

    public PaisRequestDTO validarEdicion(PaisRequestDTO dto) {
        PaisRequestDTO datos = exigirDatos(dto);
        String nombre = validarNombre(datos.nombre());
        return new PaisRequestDTO(datos.id(), nombre);
    }

    public String validarId(String id) {
        if (esBlanco(id)) {
            throw new ValidacionPaisException("El ID del país es obligatorio.");
        }
        String normalizado = id.trim().toUpperCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionPaisException("El ID del país debe tener exactamente 3 letras (A-Z).");
        }
        return normalizado;
    }

    public String validarNombre(String nombre) {
        if (esBlanco(nombre)) {
            throw new ValidacionPaisException("El nombre del país es obligatorio.");
        }
        String normalizado = nombre.trim();
        if (normalizado.length() < 2 || normalizado.length() > 100) {
            throw new ValidacionPaisException("El nombre del país debe tener entre 2 y 100 caracteres.");
        }
        if (!NOMBRE_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionPaisException(
                    "El nombre del país solo puede contener letras, espacios, guiones, apóstrofos o puntos.");
        }
        return normalizado;
    }

    private PaisRequestDTO exigirDatos(PaisRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionPaisException("Los datos del país son obligatorios.");
        }
        return dto;
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
