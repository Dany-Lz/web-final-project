package com.danilocs.web_final_project.config;

import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DataInitializer.class);
    static final int LONGITUD_MINIMA_CLAVE = 8;
    static final int LONGITUD_MAXIMA_CLAVE = 72;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String usuarioInicial;
    private final String claveInicial;
    private final String correoInicial;

    public DataInitializer(UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${ADMIN_INICIAL_USUARIO:}") String usuarioInicial,
                           @Value("${ADMIN_INICIAL_CLAVE:}") String claveInicial,
                           @Value("${ADMIN_INICIAL_CORREO:}") String correoInicial) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioInicial = usuarioInicial;
        this.claveInicial = claveInicial;
        this.correoInicial = correoInicial;
    }

    @Override
    @Transactional
    public void run(String... args) {
        boolean hayAdministrador = usuarioRepository.existsByRol(Rol.ADMINISTRADOR);
        if (hayAdministrador) {
            LOG.info("Ya existe un administrador; no se crea el administrador inicial.");
            return;
        }
        if (esBlanco(usuarioInicial) || esBlanco(claveInicial) || esBlanco(correoInicial)) {
            LOG.warn("No hay un administrador activo. Configure ADMIN_INICIAL_USUARIO, "
                    + "ADMIN_INICIAL_CLAVE y ADMIN_INICIAL_CORREO para crear el administrador inicial.");
            return;
        }
        if (claveInicial.length() < LONGITUD_MINIMA_CLAVE
                || claveInicial.length() > LONGITUD_MAXIMA_CLAVE) {
            LOG.warn("No se creó el administrador inicial: la contraseña debe tener "
                    + "entre 8 y 72 caracteres.");
            return;
        }
        String usuario = usuarioInicial.trim();
        String correo = correoInicial.trim();
        if (usuarioRepository.existsByUsuarioIgnoreCase(usuario)
                || usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            LOG.warn("No se creó el administrador inicial: el usuario o el correo ya existen.");
            return;
        }
        Usuario administrador = new Usuario(
                usuario, correo, passwordEncoder.encode(claveInicial), Rol.ADMINISTRADOR);
        administrador.setActivo(true);
        usuarioRepository.save(administrador);
        LOG.info("Administrador inicial creado con el usuario '{}'.", usuario);
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.trim().isEmpty();
    }
}
