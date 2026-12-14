package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CambioClaveRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.exceptions.ConflictoUsuarioException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionUsuarioException;
import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioService = new UsuarioService(usuarioRepository, passwordEncoder);
    }

    private Usuario usuario(Long id, String nombre, Rol rol, boolean activo) {
        Usuario usuario = new Usuario(
                nombre,
                nombre + "@example.com",
                passwordEncoder.encode("claveActual1"),
                rol);
        usuario.setId(id);
        usuario.setActivo(activo);
        return usuario;
    }

    private UsuarioRequestDTO solicitud(String nombre, String correo, String clave, Rol rol) {
        return new UsuarioRequestDTO(nombre, correo, clave, rol);
    }

    @Test
    void creaCuentaActivaConRolElegidoYClaveHasheada() {
        when(usuarioRepository.existsByUsuarioIgnoreCase("Ana.Perez")).thenReturn(false);
        when(usuarioRepository.existsByCorreoIgnoreCase("ANA@EXAMPLE.COM")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> {
            Usuario guardado = invocacion.getArgument(0);
            guardado.setId(1L);
            return guardado;
        });

        UsuarioResponseDTO respuesta = usuarioService.crear(
                solicitud("  Ana.Perez  ", "  ANA@EXAMPLE.COM  ", "claveSegura1", Rol.ORGANIZADOR));

        assertEquals(1L, respuesta.id());
        assertEquals("Ana.Perez", respuesta.usuario());
        assertEquals("ANA@EXAMPLE.COM", respuesta.correo());
        assertEquals(Rol.ORGANIZADOR, respuesta.rol());
        assertTrue(respuesta.activo());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertNotEquals("claveSegura1", guardado.getClaveHash());
        assertTrue(passwordEncoder.matches("claveSegura1", guardado.getClaveHash()));
    }

    @Test
    void usaConsultorComoRolPorDefecto() {
        when(usuarioRepository.existsByUsuarioIgnoreCase("nuevo")).thenReturn(false);
        when(usuarioRepository.existsByCorreoIgnoreCase("nuevo@example.com")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        UsuarioResponseDTO respuesta = usuarioService.crear(
                solicitud("nuevo", "nuevo@example.com", "clave1234", null));

        assertEquals(Rol.CONSULTOR, respuesta.rol());
    }

    @Test
    void rechazaUsuarioDuplicadoSinDistinguirMayusculas() {
        when(usuarioRepository.existsByUsuarioIgnoreCase("ANA")).thenReturn(true);

        ConflictoUsuarioException excepcion = assertThrows(ConflictoUsuarioException.class,
                () -> usuarioService.crear(solicitud("ANA", "ana@example.com", "clave1234", null)));

        assertEquals("Ya existe una cuenta con ese nombre de usuario.", excepcion.getMessage());
        verify(usuarioRepository, never()).existsByCorreoIgnoreCase(anyString());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void rechazaCorreoDuplicadoSinDistinguirMayusculas() {
        when(usuarioRepository.existsByUsuarioIgnoreCase("ana")).thenReturn(false);
        when(usuarioRepository.existsByCorreoIgnoreCase("ANA@EXAMPLE.COM")).thenReturn(true);

        ConflictoUsuarioException excepcion = assertThrows(ConflictoUsuarioException.class,
                () -> usuarioService.crear(solicitud("ana", "ANA@EXAMPLE.COM", "clave1234", null)));

        assertEquals("Ya existe una cuenta con ese correo electrónico.", excepcion.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void rechazaDatosInvalidosAntesDeConsultarLaBase() {
        assertThrows(ValidacionUsuarioException.class, () -> usuarioService.crear(null));
        assertThrows(ValidacionUsuarioException.class,
                () -> usuarioService.crear(solicitud("ab", "ana@example.com", "clave1234", null)));
        assertThrows(ValidacionUsuarioException.class,
                () -> usuarioService.crear(solicitud("ana", "correo-invalido", "clave1234", null)));
        assertThrows(ValidacionUsuarioException.class,
                () -> usuarioService.crear(solicitud("ana", "ana@example.com", "corta", null)));

        verify(usuarioRepository, never()).existsByUsuarioIgnoreCase(anyString());
    }

    @Test
    void listaCuentasComoRespuestasSinClave() {
        Usuario primera = usuario(1L, "ana", Rol.CONSULTOR, true);
        Usuario segunda = usuario(2L, "bruno", Rol.ORGANIZADOR, false);
        when(usuarioRepository.findAllByOrderByUsuarioAsc()).thenReturn(List.of(primera, segunda));

        List<UsuarioResponseDTO> cuentas = usuarioService.listar();

        assertEquals(2, cuentas.size());
        assertEquals("ana", cuentas.get(0).usuario());
        assertEquals(Rol.CONSULTOR, cuentas.get(0).rol());
        assertTrue(cuentas.get(0).activo());
        assertFalse(cuentas.get(1).activo());
    }

    @Test
    void impideCambiarElRolDelUnicoAdministradorActivo() {
        Usuario administrador = usuario(1L, "admin", Rol.ADMINISTRADOR, true);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(administrador));
        when(usuarioRepository.countByRolAndActivoTrue(Rol.ADMINISTRADOR)).thenReturn(1L);

        ValidacionUsuarioException excepcion = assertThrows(ValidacionUsuarioException.class,
                () -> usuarioService.cambiarRol(1L, Rol.CONSULTOR));

        assertEquals("No se puede dejar el sistema sin un administrador activo.", excepcion.getMessage());
        assertEquals(Rol.ADMINISTRADOR, administrador.getRol());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void cambiaElRolCuandoQuedaOtroAdministradorActivo() {
        Usuario administrador = usuario(1L, "admin", Rol.ADMINISTRADOR, true);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(administrador));
        when(usuarioRepository.countByRolAndActivoTrue(Rol.ADMINISTRADOR)).thenReturn(2L);
        when(usuarioRepository.save(administrador)).thenReturn(administrador);

        UsuarioResponseDTO respuesta = usuarioService.cambiarRol(1L, Rol.ORGANIZADOR);

        assertEquals(Rol.ORGANIZADOR, respuesta.rol());
    }

    @Test
    void impideDesactivarLaPropiaCuenta() {
        Usuario administrador = usuario(1L, "admin", Rol.ADMINISTRADOR, true);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(administrador));

        ValidacionUsuarioException excepcion = assertThrows(ValidacionUsuarioException.class,
                () -> usuarioService.cambiarEstado(1L, false, "ADMIN"));

        assertEquals("No puedes desactivar tu propia cuenta.", excepcion.getMessage());
        assertTrue(administrador.isActivo());
        verify(usuarioRepository, never()).countByRolAndActivoTrue(Rol.ADMINISTRADOR);
    }

    @Test
    void impideDesactivarAlUnicoAdministradorActivo() {
        Usuario administrador = usuario(1L, "admin", Rol.ADMINISTRADOR, true);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(administrador));
        when(usuarioRepository.countByRolAndActivoTrue(Rol.ADMINISTRADOR)).thenReturn(1L);

        assertThrows(ValidacionUsuarioException.class,
                () -> usuarioService.cambiarEstado(1L, false, "otro"));

        assertTrue(administrador.isActivo());
    }

    @Test
    void reactivaYDesactivaCuentasNoAdministradoras() {
        Usuario consultor = usuario(2L, "consultor", Rol.CONSULTOR, true);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(consultor));
        when(usuarioRepository.save(consultor)).thenReturn(consultor);

        UsuarioResponseDTO desactivada = usuarioService.cambiarEstado(2L, false, "admin");
        assertFalse(desactivada.activo());

        consultor.setActivo(false);
        UsuarioResponseDTO reactivada = usuarioService.cambiarEstado(2L, true, "admin");
        assertTrue(reactivada.activo());
    }

    @Test
    void informaCuandoLaCuentaNoExiste() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> usuarioService.cambiarRol(9L, Rol.CONSULTOR));
        assertThrows(RecursoNoEncontradoException.class,
                () -> usuarioService.cambiarEstado(9L, false, "admin"));
        assertThrows(RecursoNoEncontradoException.class,
                () -> usuarioService.resetearClave(9L, "claveNueva1"));
    }

    @Test
    void reseteaLaClaveConHashYValidaElMinimo() {
        Usuario consultor = usuario(3L, "consultor", Rol.CONSULTOR, true);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(consultor));
        when(usuarioRepository.save(consultor)).thenReturn(consultor);

        UsuarioResponseDTO respuesta = usuarioService.resetearClave(3L, "nuevaClave1");

        assertEquals("consultor", respuesta.usuario());
        assertTrue(respuesta.activo());
        assertTrue(passwordEncoder.matches("nuevaClave1", consultor.getClaveHash()));
        assertThrows(ValidacionUsuarioException.class,
                () -> usuarioService.resetearClave(3L, "corta"));
    }

    @Test
    void cambiaLaClavePropiaExigiendoLaActual() {
        Usuario consultor = usuario(4L, "consultor", Rol.CONSULTOR, true);
        when(usuarioRepository.findByUsuarioIgnoreCase("consultor")).thenReturn(Optional.of(consultor));
        when(usuarioRepository.save(consultor)).thenReturn(consultor);

        UsuarioResponseDTO respuesta = usuarioService.cambiarClavePropia("consultor",
                new CambioClaveRequestDTO("claveActual1", "nuevaClave1"));

        assertEquals("consultor", respuesta.usuario());
        assertTrue(respuesta.activo());
        assertTrue(passwordEncoder.matches("nuevaClave1", consultor.getClaveHash()));
    }

    @Test
    void rechazaCambioDeClaveConActualIncorrectaONuevaCorta() {
        Usuario consultor = usuario(4L, "consultor", Rol.CONSULTOR, true);
        when(usuarioRepository.findByUsuarioIgnoreCase("consultor")).thenReturn(Optional.of(consultor));

        assertThrows(ValidacionUsuarioException.class, () -> usuarioService.cambiarClavePropia(
                "consultor", new CambioClaveRequestDTO("incorrecta", "nuevaClave1")));
        assertThrows(ValidacionUsuarioException.class, () -> usuarioService.cambiarClavePropia(
                "consultor", new CambioClaveRequestDTO("claveActual1", "corta")));
        assertThrows(ValidacionUsuarioException.class, () -> usuarioService.cambiarClavePropia(
                "consultor", new CambioClaveRequestDTO("", "nuevaClave1")));
    }

    @Test
    void rechazaCambioDeClaveSiLaCuentaNoExisteOEstaInactiva() {
        when(usuarioRepository.findByUsuarioIgnoreCase("fantasma")).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> usuarioService.cambiarClavePropia(
                "fantasma", new CambioClaveRequestDTO("claveActual1", "nuevaClave1")));

        Usuario inactivo = usuario(5L, "inactivo", Rol.CONSULTOR, false);
        when(usuarioRepository.findByUsuarioIgnoreCase("inactivo")).thenReturn(Optional.of(inactivo));
        assertThrows(RecursoNoEncontradoException.class, () -> usuarioService.cambiarClavePropia(
                "inactivo", new CambioClaveRequestDTO("claveActual1", "nuevaClave1")));
    }
}
