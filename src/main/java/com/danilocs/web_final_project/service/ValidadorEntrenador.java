package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.EntrenadorRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionEntrenadorException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

@Service
public class ValidadorEntrenador {

    public static final String MENSAJE_SOLICITUD_INVALIDA = "La solicitud no es válida.";

    private static final Pattern CI_PATTERN = Pattern.compile("^[0-9]{11}$");
    private static final Pattern NOMBRE_PATTERN = Pattern.compile("^[\\p{L} ]+$");

    private final Clock reloj;

    public ValidadorEntrenador() {
        this(Clock.systemDefaultZone());
    }

    ValidadorEntrenador(Clock reloj) {
        this.reloj = reloj;
    }

    public EntrenadorRequestDTO validarAlta(EntrenadorRequestDTO dto) {
        EntrenadorRequestDTO datos = exigirDatos(dto);
        String ci = validarCi(datos.ci());
        String nombre = validarNombre(datos.nombre());
        String apellidos = validarApellidos(datos.apellidos());
        String direccion = validarDireccion(datos.direccion());
        return new EntrenadorRequestDTO(ci, nombre, apellidos, direccion);
    }

    public EntrenadorRequestDTO validarEdicion(EntrenadorRequestDTO dto) {
        EntrenadorRequestDTO datos = exigirDatos(dto);
        String nombre = validarNombre(datos.nombre());
        String apellidos = validarApellidos(datos.apellidos());
        String direccion = validarDireccion(datos.direccion());
        return new EntrenadorRequestDTO(datos.ci(), nombre, apellidos, direccion);
    }

    public String validarCi(String ci) {
        if (esBlanco(ci)) {
            throw new ValidacionEntrenadorException("El CI del entrenador es obligatorio.");
        }
        String normalizado = ci.trim();
        if (!CI_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionEntrenadorException(
                    "El CI del entrenador debe tener 11 dígitos.");
        }
        LocalDate fecha = fechaDesdeCi(normalizado);
        if (fecha.isAfter(hoy())) {
            throw new ValidacionEntrenadorException(
                    "El CI del entrenador no puede corresponder a una fecha futura.");
        }
        return normalizado;
    }

    public String validarNombre(String nombre) {
        if (esBlanco(nombre)) {
            throw new ValidacionEntrenadorException("El nombre del entrenador es obligatorio.");
        }
        String normalizado = colapsarEspacios(nombre);
        if (normalizado.length() < 2 || normalizado.length() > 50) {
            throw new ValidacionEntrenadorException(
                    "El nombre del entrenador debe tener entre 2 y 50 caracteres.");
        }
        if (!NOMBRE_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionEntrenadorException(
                    "El nombre del entrenador solo puede contener letras y espacios.");
        }
        return normalizado;
    }

    public String validarApellidos(String apellidos) {
        if (esBlanco(apellidos)) {
            throw new ValidacionEntrenadorException("Los apellidos del entrenador son obligatorios.");
        }
        String normalizado = colapsarEspacios(apellidos);
        if (normalizado.length() < 2 || normalizado.length() > 50) {
            throw new ValidacionEntrenadorException(
                    "Los apellidos del entrenador deben tener entre 2 y 50 caracteres.");
        }
        if (!NOMBRE_PATTERN.matcher(normalizado).matches()) {
            throw new ValidacionEntrenadorException(
                    "Los apellidos del entrenador solo pueden contener letras y espacios.");
        }
        return normalizado;
    }

    public String validarDireccion(String direccion) {
        if (direccion == null) {
            return null;
        }
        String normalizada = direccion.trim();
        if (normalizada.isEmpty()) {
            return null;
        }
        if (normalizada.length() > 200) {
            throw new ValidacionEntrenadorException(
                    "La dirección no puede superar los 200 caracteres.");
        }
        return normalizada;
    }

    private EntrenadorRequestDTO exigirDatos(EntrenadorRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionEntrenadorException(MENSAJE_SOLICITUD_INVALIDA);
        }
        return dto;
    }

    private LocalDate fechaDesdeCi(String ci) {
        int anioCorto = Integer.parseInt(ci.substring(0, 2));
        int mes = Integer.parseInt(ci.substring(2, 4));
        int dia = Integer.parseInt(ci.substring(4, 6));
        int anio = (2000 + anioCorto <= hoy().getYear()) ? 2000 + anioCorto : 1900 + anioCorto;
        try {
            return LocalDate.of(anio, mes, dia);
        } catch (DateTimeException excepcion) {
            throw new ValidacionEntrenadorException(
                    "El CI del entrenador no contiene una fecha válida.");
        }
    }

    private LocalDate hoy() {
        return LocalDate.now(reloj);
    }

    private static String colapsarEspacios(String valor) {
        return valor.trim().replaceAll("\\s+", " ");
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
