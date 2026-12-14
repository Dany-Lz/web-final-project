package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario usuario(String nombre, String correo, Rol rol, boolean activo) {
        Usuario usuario = new Usuario(nombre, correo, "hash-" + nombre, rol);
        usuario.setActivo(activo);
        return usuarioRepository.save(usuario);
    }

    @Test
    void inicializaActivoYFechaDeCreacionAlGuardar() {
        Usuario guardado = usuarioRepository.save(
                new Usuario("AnaPrueba", "ana.prueba@example.com", "hash-ana", Rol.CONSULTOR));

        assertTrue(guardado.isActivo());
        assertNotNull(guardado.getFechaCreacion());
    }

    @Test
    void buscaPorUsuarioYCorreoSinDistinguirMayusculas() {
        usuario("UsuarioPrueba", "correo.prueba@example.com", Rol.ORGANIZADOR, true);

        Optional<Usuario> porUsuario = usuarioRepository.findByUsuarioIgnoreCase("usuarioprueba");
        Optional<Usuario> porCorreo = usuarioRepository.findByCorreoIgnoreCase("CORREO.PRUEBA@EXAMPLE.COM");

        assertTrue(porUsuario.isPresent());
        assertTrue(porCorreo.isPresent());
        assertEquals(porUsuario.get().getId(), porCorreo.get().getId());
        assertTrue(usuarioRepository.existsByUsuarioIgnoreCase("USUARIOPRUEBA"));
        assertTrue(usuarioRepository.existsByCorreoIgnoreCase("correo.prueba@example.com"));
    }

    @Test
    void cuentaSoloAdministradoresActivos() {
        long administradoresPrevios =
                usuarioRepository.countByRolAndActivoTrue(Rol.ADMINISTRADOR);

        usuario("AdminUno", "admin1@example.com", Rol.ADMINISTRADOR, true);
        usuario("AdminDos", "admin2@example.com", Rol.ADMINISTRADOR, false);
        usuario("Consultor", "consultor@example.com", Rol.CONSULTOR, true);

        assertEquals(
                administradoresPrevios + 1,
                usuarioRepository.countByRolAndActivoTrue(Rol.ADMINISTRADOR));
    }

    @Test
    void buscaOrganizadoresYAdministradoresActivos() {
        Usuario organizador = usuario(
                "OrganizadorCorreo", "organizador.correo@example.com", Rol.ORGANIZADOR, true);
        Usuario administrador = usuario(
                "AdminCorreo", "admin.correo@example.com", Rol.ADMINISTRADOR, true);
        Usuario organizadorInactivo = usuario(
                "OrganizadorInactivo", "organizador.inactivo@example.com", Rol.ORGANIZADOR, false);
        Usuario consultor = usuario(
                "ConsultorCorreo", "consultor.correo@example.com", Rol.CONSULTOR, true);

        Set<Long> ids = usuarioRepository.findAllByRolInAndActivoTrue(
                        List.of(Rol.ORGANIZADOR, Rol.ADMINISTRADOR))
                .stream()
                .map(Usuario::getId)
                .collect(Collectors.toSet());

        assertTrue(ids.contains(organizador.getId()));
        assertTrue(ids.contains(administrador.getId()));
        assertFalse(ids.contains(organizadorInactivo.getId()));
        assertFalse(ids.contains(consultor.getId()));
    }
}
