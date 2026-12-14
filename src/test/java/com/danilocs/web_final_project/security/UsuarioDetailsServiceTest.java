package com.danilocs.web_final_project.security;

import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioDetailsService usuarioDetailsService;

    private Usuario usuario(boolean activo) {
        Usuario usuario = new Usuario(
                "ana", "ana@example.com", "hash-guardado", Rol.ORGANIZADOR);
        usuario.setActivo(activo);
        return usuario;
    }

    @Test
    void cargaUnaCuentaActivaConSuRol() {
        when(usuarioRepository.findByUsuarioIgnoreCase("ANA"))
                .thenReturn(Optional.of(usuario(true)));

        UserDetails detalles = usuarioDetailsService.loadUserByUsername("  ANA  ");

        assertEquals("ana", detalles.getUsername());
        assertEquals("hash-guardado", detalles.getPassword());
        assertTrue(detalles.isEnabled());
        assertTrue(detalles.getAuthorities().stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ORGANIZADOR")));
    }

    @Test
    void marcaComoDeshabilitadaUnaCuentaInactiva() {
        when(usuarioRepository.findByUsuarioIgnoreCase("ana"))
                .thenReturn(Optional.of(usuario(false)));

        UserDetails detalles = usuarioDetailsService.loadUserByUsername("ana");

        assertFalse(detalles.isEnabled());
    }

    @Test
    void fallaSiLaCuentaNoExiste() {
        when(usuarioRepository.findByUsuarioIgnoreCase("fantasma"))
                .thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> usuarioDetailsService.loadUserByUsername("fantasma"));
    }
}
