package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.model.Rol;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlantillasCorreoTest {

    private UsuarioResponseDTO cuenta() {
        return new UsuarioResponseDTO(
                1L, "ana", "ana@example.com", Rol.ORGANIZADOR, true);
    }

    private CompetenciaResponseDTO competencia(String estado) {
        return new CompetenciaResponseDTO(
                "C001", "Copa", estado,
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba", 2L);
    }

    @Test
    void bienvenidaIncluyeUsuarioRolYNoExponeClavesNiEnlaces() {
        PlantillasCorreo.MensajeCorreo mensaje = PlantillasCorreo.bienvenida(cuenta());

        assertTrue(mensaje.asunto().contains("Bienvenido"));
        assertTrue(mensaje.cuerpo().contains("ana"));
        assertTrue(mensaje.cuerpo().contains("Organizador"));
        assertFalse(mensaje.cuerpo().contains("http"));
        assertFalse(mensaje.cuerpo().contains("clave"));
    }

    @Test
    void reseteoYCambioPropioSoloConfirmanElHecho() {
        PlantillasCorreo.MensajeCorreo reseteo = PlantillasCorreo.reseteo(cuenta());
        PlantillasCorreo.MensajeCorreo cambio = PlantillasCorreo.cambioClave(cuenta());

        assertTrue(reseteo.asunto().contains("restablecida"));
        assertTrue(reseteo.cuerpo().contains("ana"));
        assertTrue(cambio.asunto().contains("actualizada"));
        assertTrue(cambio.cuerpo().contains("ana"));
        assertFalse(reseteo.cuerpo().contains("http"));
        assertFalse(cambio.cuerpo().contains("http"));
    }

    @Test
    void competenciaProgramadaIncluyeNombreFechasYSede() {
        PlantillasCorreo.MensajeCorreo mensaje =
                PlantillasCorreo.competencia(competencia("Programada"));

        assertTrue(mensaje.asunto().contains("programada"));
        assertTrue(mensaje.cuerpo().contains("Copa"));
        assertTrue(mensaje.cuerpo().contains("01/05/2030"));
        assertTrue(mensaje.cuerpo().contains("02/05/2030"));
        assertTrue(mensaje.cuerpo().contains("Estadio Guillermón Moncada"));
        assertFalse(mensaje.cuerpo().contains("http"));
    }

    @Test
    void competenciaFinalizadaUsaSuPropioAsunto() {
        PlantillasCorreo.MensajeCorreo mensaje =
                PlantillasCorreo.competencia(competencia("Finalizada"));

        assertTrue(mensaje.asunto().contains("finalizada"));
        assertTrue(mensaje.cuerpo().contains("Finalizada"));
    }
}
