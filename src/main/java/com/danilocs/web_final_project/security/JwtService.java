package com.danilocs.web_final_project.security;

import com.danilocs.web_final_project.model.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    public static final long DURACION_MINUTOS_POR_DEFECTO = 30;
    private static final int LONGITUD_MINIMA_SECRETO = 32;

    private final SecretKey clave;
    private final Duration duracion;
    private final Clock reloj;

    @Autowired
    public JwtService(
            @Value("${app.jwt.secreto}") String secreto,
            @Value("${app.jwt.duracion-minutos:" + DURACION_MINUTOS_POR_DEFECTO + "}") long duracionMinutos) {
        this(secreto, duracionMinutos, Clock.systemUTC());
    }

    JwtService(String secreto, long duracionMinutos, Clock reloj) {
        if (secreto == null
                || secreto.getBytes(StandardCharsets.UTF_8).length < LONGITUD_MINIMA_SECRETO) {
            throw new IllegalStateException(
                    "El secreto JWT debe tener al menos 32 caracteres.");
        }
        if (duracionMinutos <= 0) {
            throw new IllegalStateException(
                    "La duración del token debe ser mayor que cero.");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.duracion = Duration.ofMinutes(duracionMinutos);
        this.reloj = reloj;
    }

    public String generarToken(String usuario, Rol rol) {
        Instant ahora = reloj.instant();
        return Jwts.builder()
                .subject(usuario)
                .claim("rol", rol.name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    public String renovar(String token) {
        Claims datos = parsear(token);
        String rol = datos.get("rol", String.class);
        if (rol == null) {
            throw new JwtException("El token no contiene el rol.");
        }
        return generarToken(datos.getSubject(), Rol.valueOf(rol));
    }

    public boolean esValido(String token) {
        try {
            parsear(token);
            return true;
        } catch (JwtException | IllegalArgumentException excepcion) {
            return false;
        }
    }

    public String extraerUsuario(String token) {
        return parsear(token).getSubject();
    }

    public Rol extraerRol(String token) {
        String rol = parsear(token).get("rol", String.class);
        return rol == null ? null : Rol.valueOf(rol);
    }

    public Instant obtenerExpiracion(String token) {
        return parsear(token).getExpiration().toInstant();
    }

    public Duration getDuracion() {
        return duracion;
    }

    private Claims parsear(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .clock(() -> Date.from(reloj.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
