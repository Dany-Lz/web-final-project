package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CiudadRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionCiudadException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class ValidadorCiudad {

    public static final String MENSAJE_SOLICITUD_INVALIDA = "La solicitud no es válida.";

    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Z]{3,5}$");
    private static final Pattern PAIS_PATTERN = Pattern.compile("^[A-Z]{3}$");
    private static final Pattern NOMBRE_PATTERN = Pattern.compile("^[\\p{L} .'’-]+$");
    private static final Pattern LETRA_PATTERN = Pattern.compile("\\p{L}");

    public CiudadRequestDTO validarAlta(CiudadRequestDTO dto) {
        CiudadRequestDTO datos = exigirDatos(dto);
        String id = validarId(datos.id());
        String nombre = validarNombre(datos.nombre());
        String idPais = validarPais(datos.idPais());
        return new CiudadRequestDTO(id, nombre, idPais);
    }

    public CiudadRequestDTO validarEdicion(CiudadRequestDTO dto) {
        CiudadRequestDTO datos = exigirDatos(dto);
        String nombre = validarNombre(datos.nombre());
        String idPais = validarPais(datos.idPais());
        return new CiudadRequestDTO(datos.id(), nombre, idPais);
    }

    public String validarId(String id) {
        if (esBlanco(id)) {
            throw new ValidacionCiudadException("El ID de la ciudad es obligatorio.");
        }
        String normalizado = id.trim().toUpperCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionCiudadException(
                    "El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).");
        }
        return normalizado;
    }

    public String validarNombre(String nombre) {
        if (esBlanco(nombre)) {
            throw new ValidacionCiudadException("El nombre de la ciudad es obligatorio.");
        }
        String normalizado = nombre.trim().replaceAll("\\s+", " ");
        if (normalizado.length() < 2 || normalizado.length() > 100) {
            throw new ValidacionCiudadException(
                    "El nombre de la ciudad debe tener entre 2 y 100 caracteres.");
        }
        if (!NOMBRE_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionCiudadException(
                    "El nombre de la ciudad solo puede contener letras, espacios, guiones, apóstrofos o puntos.");
        }
        if (!LETRA_PATTERN.matcher(normalizado).find()) {
            throw new ValidacionCiudadException(
                    "El nombre de la ciudad debe contener al menos una letra.");
        }
        return normalizado;
    }

    public String validarPais(String idPais) {
        if (esBlanco(idPais)) {
            throw new ValidacionCiudadException("El país es obligatorio.");
        }
        String normalizado = idPais.trim().toUpperCase(Locale.ROOT);
        if (!PAIS_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionCiudadException(
                    "El país debe tener exactamente 3 letras (A-Z).");
        }
        return normalizado;
    }

    private CiudadRequestDTO exigirDatos(CiudadRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionCiudadException(MENSAJE_SOLICITUD_INVALIDA);
        }
        return dto;
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
