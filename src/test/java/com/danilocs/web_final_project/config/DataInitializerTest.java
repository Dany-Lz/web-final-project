package com.danilocs.web_final_project.config;

import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private DataInitializer inicializador(String usuario, String clave, String correo) {
        return new DataInitializer(usuarioRepository, passwordEncoder, usuario, clave, correo);
    }

    @Test
    void creaAdministradorCuandoNoExisteYHayCredenciales() {
        when(usuarioRepository.existsByRol(Rol.ADMINISTRADOR)).thenReturn(false);
        when(usuarioRepository.existsByUsuarioIgnoreCase("admin")).thenReturn(false);
        when(usuarioRepository.existsByCorreoIgnoreCase("admin@example.com")).thenReturn(false);
        when(passwordEncoder.encode("clave1234")).thenReturn("hash-bcrypt");

        inicializador("admin", "clave1234", "admin@example.com").run();

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertEquals("admin", guardado.getUsuario());
        assertEquals("admin@example.com", guardado.getCorreo());
        assertEquals(Rol.ADMINISTRADOR, guardado.getRol());
        assertTrue(guardado.isActivo());
        assertEquals("hash-bcrypt", guardado.getClaveHash());
        assertNotEquals("clave1234", guardado.getClaveHash());
    }

    @Test
    void creaElAdministradorUnaSolaVez() {
        when(usuarioRepository.existsByRol(Rol.ADMINISTRADOR)).thenReturn(false, true);
        when(usuarioRepository.existsByUsuarioIgnoreCase("admin")).thenReturn(false);
        when(usuarioRepository.existsByCorreoIgnoreCase("admin@example.com")).thenReturn(false);
        when(passwordEncoder.encode("clave1234")).thenReturn("hash-bcrypt");

        DataInitializer dataInitializer = inicializador("admin", "clave1234", "admin@example.com");
        dataInitializer.run();
        dataInitializer.run();

        verify(usuarioRepository, times(1)).save(any(Usuario.class));
    }

    @Test
    void noCreaAdministradorSiYaExisteUno() {
        when(usuarioRepository.existsByRol(Rol.ADMINISTRADOR)).thenReturn(true);

        inicializador("admin", "clave1234", "admin@example.com").run();

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void noCreaAdministradorSiFaltanVariables() {
        when(usuarioRepository.existsByRol(Rol.ADMINISTRADOR)).thenReturn(false);

        inicializador("admin", "", "admin@example.com").run();
        inicializador("", "clave1234", "").run();

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noCreaAdministradorSiLaClaveEsCorta() {
        when(usuarioRepository.existsByRol(Rol.ADMINISTRADOR)).thenReturn(false);

        inicializador("admin", "corta", "admin@example.com").run();

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noCreaAdministradorSiElUsuarioOCorreoYaExisten() {
        when(usuarioRepository.existsByRol(Rol.ADMINISTRADOR)).thenReturn(false);
        when(usuarioRepository.existsByUsuarioIgnoreCase("admin")).thenReturn(true);

        inicializador("admin", "clave1234", "admin@example.com").run();

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noActualizaLaClaveDeUnAdministradorExistente() {
        when(usuarioRepository.existsByRol(Rol.ADMINISTRADOR)).thenReturn(true);

        inicializador("admin", "otraClave1", "nuevo@example.com").run();

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(passwordEncoder, never()).encode(anyString());
    }
}
