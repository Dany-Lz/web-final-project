package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionCompetenciaException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class ValidadorCompetencia {

    public static final String ESTADO_PROGRAMADA = "Programada";
    public static final String ESTADO_EN_CURSO = "En curso";
    public static final String ESTADO_FINALIZADA = "Finalizada";
    public static final String MENSAJE_SOLICITUD_INVALIDA = "La solicitud no es válida.";

    public CompetenciaRequestDTO validarAlta(CompetenciaRequestDTO dto) {
        CompetenciaRequestDTO datos = exigirDatos(dto);
        String nombre = validarNombre(datos.nombre());
        validarFechas(datos.fechaInicio(), datos.fechaFin());
        String idSede = validarSede(datos.idSede());
        return new CompetenciaRequestDTO(nombre, datos.fechaInicio(), datos.fechaFin(), idSede);
    }

    public CompetenciaRequestDTO validarEdicion(CompetenciaRequestDTO dto) {
        CompetenciaRequestDTO datos = exigirDatos(dto);
        String nombre = validarNombre(datos.nombre());
        validarFechas(datos.fechaInicio(), datos.fechaFin());
        String idSede = validarSede(datos.idSede());
        return new CompetenciaRequestDTO(nombre, datos.fechaInicio(), datos.fechaFin(), idSede);
    }

    public String validarNombre(String nombre) {
        if (esBlanco(nombre)) {
            throw new ValidacionCompetenciaException(
                    "El nombre de la competencia debe tener entre 1 y 100 caracteres.");
        }
        String normalizado = nombre.trim();
        if (normalizado.length() > 100) {
            throw new ValidacionCompetenciaException(
                    "El nombre de la competencia debe tener entre 1 y 100 caracteres.");
        }
        return normalizado;
    }

    public void validarFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaInicio == null) {
            throw new ValidacionCompetenciaException("La fecha de inicio es obligatoria.");
        }
        if (fechaFin == null) {
            throw new ValidacionCompetenciaException(
                    "La fecha de fin previsto es obligatoria.");
        }
        if (fechaFin.isBefore(fechaInicio)) {
            throw new ValidacionCompetenciaException(
                    "La fecha de fin previsto no puede ser anterior a la fecha de inicio.");
        }
    }

    public String validarSede(String idSede) {
        if (esBlanco(idSede)) {
            throw new ValidacionCompetenciaException("La sede es obligatoria.");
        }
        return idSede.trim();
    }

    public String validarEstado(String estado) {
        if (esBlanco(estado)) {
            throw new ValidacionCompetenciaException("El estado indicado no es válido.");
        }
        String normalizado = estado.trim();
        if (!ESTADO_PROGRAMADA.equals(normalizado)
                && !ESTADO_EN_CURSO.equals(normalizado)
                && !ESTADO_FINALIZADA.equals(normalizado)) {
            throw new ValidacionCompetenciaException("El estado indicado no es válido.");
        }
        return normalizado;
    }

    public void validarTransicion(String estadoActual, String estadoNuevo) {
        String nuevo = validarEstado(estadoNuevo);
        boolean permitida = (ESTADO_PROGRAMADA.equals(estadoActual) && ESTADO_EN_CURSO.equals(nuevo))
                || (ESTADO_EN_CURSO.equals(estadoActual) && ESTADO_FINALIZADA.equals(nuevo));
        if (!permitida) {
            throw new ValidacionCompetenciaException(
                    "La transición de estado solicitada no está permitida.");
        }
    }

    private CompetenciaRequestDTO exigirDatos(CompetenciaRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionCompetenciaException(MENSAJE_SOLICITUD_INVALIDA);
        }
        return dto;
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
