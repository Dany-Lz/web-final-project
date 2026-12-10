package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.SedeRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionSedeException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class ValidadorSede {

    public static final String MENSAJE_SOLICITUD_INVALIDA = "La solicitud no es válida.";

    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Z]{3,5}$");
    private static final Pattern CIUDAD_PATTERN = Pattern.compile("^[A-Z]{3,5}$");
    private static final Pattern NOMBRE_PATTERN = Pattern.compile("^[\\p{L} .'’-]+$");
    private static final Pattern LETRA_PATTERN = Pattern.compile("\\p{L}");

    public SedeRequestDTO validarAlta(SedeRequestDTO dto) {
        SedeRequestDTO datos = exigirDatos(dto);
        String id = validarId(datos.id());
        String nombre = validarNombre(datos.nombre());
        String idCiudad = validarCiudad(datos.idCiudad());
        return new SedeRequestDTO(id, nombre, idCiudad);
    }

    public SedeRequestDTO validarEdicion(SedeRequestDTO dto) {
        SedeRequestDTO datos = exigirDatos(dto);
        String nombre = validarNombre(datos.nombre());
        String idCiudad = validarCiudad(datos.idCiudad());
        return new SedeRequestDTO(datos.id(), nombre, idCiudad);
    }

    public String validarId(String id) {
        if (esBlanco(id)) {
            throw new ValidacionSedeException("El ID de la sede es obligatorio.");
        }
        String normalizado = id.trim().toUpperCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionSedeException(
                    "El ID de la sede debe tener entre 3 y 5 letras (A-Z).");
        }
        return normalizado;
    }

    public String validarNombre(String nombre) {
        if (esBlanco(nombre)) {
            throw new ValidacionSedeException("El nombre de la sede es obligatorio.");
        }
        String normalizado = nombre.trim().replaceAll("\\s+", " ");
        if (normalizado.length() < 2 || normalizado.length() > 100) {
            throw new ValidacionSedeException(
                    "El nombre de la sede debe tener entre 2 y 100 caracteres.");
        }
        if (!NOMBRE_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionSedeException(
                    "El nombre de la sede solo puede contener letras, espacios, guiones, apóstrofos o puntos.");
        }
        if (!LETRA_PATTERN.matcher(normalizado).find()) {
            throw new ValidacionSedeException(
                    "El nombre de la sede debe contener al menos una letra.");
        }
        return normalizado;
    }

    public String validarCiudad(String idCiudad) {
        if (esBlanco(idCiudad)) {
            throw new ValidacionSedeException("La ciudad es obligatoria.");
        }
        String normalizado = idCiudad.trim().toUpperCase(Locale.ROOT);
        if (!CIUDAD_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionSedeException(
                    "La ciudad debe tener entre 3 y 5 letras (A-Z).");
        }
        return normalizado;
    }

    private SedeRequestDTO exigirDatos(SedeRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionSedeException(MENSAJE_SOLICITUD_INVALIDA);
        }
        return dto;
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
