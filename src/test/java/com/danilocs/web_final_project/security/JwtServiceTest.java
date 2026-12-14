package com.danilocs.web_final_project.security;

import com.danilocs.web_final_project.model.Rol;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRETO =
            "secreto-de-pruebas-con-mas-de-32-caracteres-123456";
    private static final Instant AHORA = Instant.parse("2026-01-01T12:00:00Z");

    private JwtService servicioEn(Instant momento) {
        return new JwtService(SECRETO, 30, Clock.fixed(momento, ZoneOffset.UTC));
    }

    @Test
    void emiteTokenHs256ConSujetoRolYExpiracionDeTreintaMinutos() {
        JwtService servicio = servicioEn(AHORA);

        String token = servicio.generarToken("ana", Rol.ORGANIZADOR);

        assertTrue(servicio.esValido(token));
        assertEquals("ana", servicio.extraerUsuario(token));
        assertEquals(Rol.ORGANIZADOR, servicio.extraerRol(token));
        assertEquals(AHORA.plus(30, ChronoUnit.MINUTES), servicio.obtenerExpiracion(token));
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void rechazaTokenExpirado() {
        String token = servicioEn(AHORA).generarToken("ana", Rol.CONSULTOR);
        JwtService validador = servicioEn(AHORA.plus(31, ChronoUnit.MINUTES));

        assertFalse(validador.esValido(token));
    }

    @Test
    void renuevaUnTokenVigenteDesdeElMomentoDeUso() {
        String token = servicioEn(AHORA).generarToken("ana", Rol.ADMINISTRADOR);
        Instant diezMinutosDespues = AHORA.plus(10, ChronoUnit.MINUTES);
        JwtService renovador = servicioEn(diezMinutosDespues);

        String renovado = renovador.renovar(token);

        assertTrue(renovador.esValido(renovado));
        assertEquals("ana", renovador.extraerUsuario(renovado));
        assertEquals(Rol.ADMINISTRADOR, renovador.extraerRol(renovado));
        assertEquals(diezMinutosDespues.plus(30, ChronoUnit.MINUTES),
                renovador.obtenerExpiracion(renovado));
    }

    @Test
    void rechazaTokenInvalido() {
        JwtService servicio = servicioEn(AHORA);

        assertFalse(servicio.esValido("esto-no-es-un-jwt"));
        assertThrows(JwtException.class, () -> servicio.renovar("esto-no-es-un-jwt"));
    }

    @Test
    void fallaDeFormaControladaConSecretoCorto() {
        IllegalStateException excepcion = assertThrows(IllegalStateException.class,
                () -> new JwtService("corto", 30, Clock.systemUTC()));

        assertEquals("El secreto JWT debe tener al menos 32 caracteres.",
                excepcion.getMessage());
    }
}
