package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.model.Rol;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class PlantillasCorreo {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private PlantillasCorreo() {
    }

    public record MensajeCorreo(String asunto, String cuerpo) {
    }

    public static MensajeCorreo bienvenida(UsuarioResponseDTO cuenta) {
        String cuerpo = """
                Hola %s:

                Se creó una cuenta en Athelon con el rol %s.

                Si no reconoces esta cuenta, contacta al administrador.
                """.formatted(nombre(cuenta), rol(cuenta));
        return new MensajeCorreo("Bienvenido a Athelon", cuerpo);
    }

    public static MensajeCorreo reseteo(UsuarioResponseDTO cuenta) {
        String cuerpo = """
                Hola %s:

                Un administrador restableció la contraseña de tu cuenta en Athelon.

                Si no solicitaste este cambio, contacta al administrador.
                """.formatted(nombre(cuenta));
        return new MensajeCorreo("Contraseña restablecida en Athelon", cuerpo);
    }

    public static MensajeCorreo cambioClave(UsuarioResponseDTO cuenta) {
        String cuerpo = """
                Hola %s:

                Tu contraseña en Athelon se actualizó correctamente.

                Si no realizaste este cambio, contacta al administrador.
                """.formatted(nombre(cuenta));
        return new MensajeCorreo("Contraseña actualizada en Athelon", cuerpo);
    }

    public static MensajeCorreo competencia(CompetenciaResponseDTO competencia) {
        String nombre = texto(competencia == null ? null : competencia.nombre(), "Sin nombre");
        String estado = texto(competencia == null ? null : competencia.estado(), "Sin estado");
        String asunto = switch (estado) {
            case "Programada" -> "Competencia programada: " + nombre;
            case "Finalizada" -> "Competencia finalizada: " + nombre;
            default -> "Actualización de competencia: " + nombre;
        };
        String cuerpo = """
                La competencia %s quedó en estado %s.

                Fechas: %s a %s.
                Sede: %s.
                """.formatted(
                nombre,
                estado,
                fecha(competencia == null ? null : competencia.fechaInicio()),
                fecha(competencia == null ? null : competencia.fechaFin()),
                texto(competencia == null ? null : competencia.nombreSede(), "No indicada"));
        return new MensajeCorreo(asunto, cuerpo);
    }

    private static String nombre(UsuarioResponseDTO cuenta) {
        return texto(cuenta == null ? null : cuenta.usuario(), "usuario");
    }

    private static String rol(UsuarioResponseDTO cuenta) {
        Rol rol = cuenta == null ? null : cuenta.rol();
        if (rol == null) {
            return "Sin rol";
        }
        return switch (rol) {
            case CONSULTOR -> "Consultor";
            case ORGANIZADOR -> "Organizador";
            case ADMINISTRADOR -> "Administrador";
        };
    }

    private static String fecha(LocalDate fecha) {
        return fecha == null ? "Sin fecha" : FORMATO_FECHA.format(fecha);
    }

    private static String texto(String valor, String respaldo) {
        return valor == null || valor.isBlank() ? respaldo : valor.trim();
    }
}
