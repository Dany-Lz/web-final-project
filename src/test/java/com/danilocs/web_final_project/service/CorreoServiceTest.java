package com.danilocs.web_final_project.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CorreoServiceTest {

    private static final String CORREO_USUARIO = "remitente@example.com";
    private static final String CLAVE_CORREO = "clave-smtp-secreta";

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private UsuarioRepository usuarioRepository;

    private final Session sesion = Session.getInstance(new Properties());

    private CorreoService servicio() {
        return servicio(CORREO_USUARIO, CLAVE_CORREO, 1000);
    }

    private CorreoService servicio(String usuario, String clave, long esperaMs) {
        return new CorreoService(
                mailSender, usuarioRepository, usuario, clave, "Athelon", esperaMs);
    }

    private UsuarioResponseDTO cuenta() {
        return new UsuarioResponseDTO(
                1L, "ana", "ana@example.com", Rol.ORGANIZADOR, true);
    }

    private CompetenciaResponseDTO competencia() {
        return new CompetenciaResponseDTO(
                "C001", "Copa", "Programada",
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba", 2L);
    }

    private Usuario usuario(String nombre, String correo, Rol rol) {
        Usuario usuario = new Usuario(nombre, correo, "hash", rol);
        usuario.setId(1L);
        return usuario;
    }

    private void prepararMensajes() {
        lenient().when(mailSender.createMimeMessage())
                .thenAnswer(invocacion -> new MimeMessage(sesion));
    }

    @Test
    void enviaAltaConAsuntoRemitenteYDestinatario() throws Exception {
        prepararMensajes();

        ResultadoCorreo resultado = servicio().avisarAlta(cuenta());

        assertEquals(ResultadoCorreo.ENVIADO, resultado);
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage mensaje = captor.getValue();
        assertEquals("Bienvenido a Athelon", mensaje.getSubject());
        assertEquals("ana@example.com", mensaje.getAllRecipients()[0].toString());
        assertEquals("Athelon", ((InternetAddress) mensaje.getFrom()[0]).getPersonal());
        String contenido = (String) mensaje.getContent();
        assertTrue(contenido.contains("ana"));
        assertFalse(contenido.contains("http"));
    }

    @Test
    void devuelveNoConfirmadoSinConfiguracionYSinEnviar() {
        ResultadoCorreo resultado = servicio("", "", 1000).avisarAlta(cuenta());

        assertEquals(ResultadoCorreo.NO_CONFIRMADO, resultado);
        verifyNoInteractions(mailSender);
    }

    @Test
    void devuelveNoConfirmadoSiLaCuentaNoTieneCorreo() {
        UsuarioResponseDTO sinCorreo = new UsuarioResponseDTO(
                2L, "sin-correo", " ", Rol.CONSULTOR, true);

        ResultadoCorreo resultado = servicio().avisarAlta(sinCorreo);

        assertEquals(ResultadoCorreo.NO_CONFIRMADO, resultado);
        verifyNoInteractions(mailSender);
    }

    @Test
    void devuelveNoConfirmadoSiElEnvioFalla() {
        prepararMensajes();
        doThrow(new MailSendException("fallo"))
                .when(mailSender).send(any(MimeMessage.class));

        ResultadoCorreo resultado = servicio().avisarAlta(cuenta());

        assertEquals(ResultadoCorreo.NO_CONFIRMADO, resultado);
    }

    @Test
    void devuelveNoConfirmadoCuandoVenceElPlazo() {
        prepararMensajes();
        doAnswer(invocacion -> {
            Thread.sleep(300);
            return null;
        }).when(mailSender).send(any(MimeMessage.class));
        CorreoService correoService = servicio(CORREO_USUARIO, CLAVE_CORREO, 50);

        ResultadoCorreo resultado = correoService.avisarAlta(cuenta());
        correoService.cerrar();

        assertEquals(ResultadoCorreo.NO_CONFIRMADO, resultado);
    }

    @Test
    void devuelveSinDestinatariosSiNoHayOrganizadoresNiAdministradoresActivos() {
        when(usuarioRepository.findAllByRolInAndActivoTrue(
                List.of(Rol.ORGANIZADOR, Rol.ADMINISTRADOR)))
                .thenReturn(List.of());

        ResultadoCorreo resultado = servicio().avisarCompetencia(competencia());

        assertEquals(ResultadoCorreo.SIN_DESTINATARIOS, resultado);
        verifyNoInteractions(mailSender);
    }

    @Test
    void avisaAOrganizadoresYAdministradoresActivosIncluidoElActor() throws Exception {
        prepararMensajes();
        Usuario organizador = usuario("organizador", "organizador@example.com", Rol.ORGANIZADOR);
        Usuario administrador = usuario("admin", "admin@example.com", Rol.ADMINISTRADOR);
        when(usuarioRepository.findAllByRolInAndActivoTrue(
                List.of(Rol.ORGANIZADOR, Rol.ADMINISTRADOR)))
                .thenReturn(List.of(organizador, administrador));

        ResultadoCorreo resultado = servicio().avisarCompetencia(competencia());

        assertEquals(ResultadoCorreo.ENVIADO, resultado);
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(2)).send(captor.capture());
        Set<String> destinatarios = captor.getAllValues().stream()
                .map(mensaje -> {
                    try {
                        return mensaje.getAllRecipients()[0].toString();
                    } catch (Exception excepcion) {
                        throw new IllegalStateException(excepcion);
                    }
                })
                .collect(Collectors.toSet());
        assertEquals(Set.of("organizador@example.com", "admin@example.com"), destinatarios);
    }

    @Test
    void devuelveNoConfirmadoSiAlgunDestinatarioFalla() {
        prepararMensajes();
        Usuario organizador = usuario("organizador", "organizador@example.com", Rol.ORGANIZADOR);
        Usuario administrador = usuario("admin", "admin@example.com", Rol.ADMINISTRADOR);
        when(usuarioRepository.findAllByRolInAndActivoTrue(
                List.of(Rol.ORGANIZADOR, Rol.ADMINISTRADOR)))
                .thenReturn(List.of(organizador, administrador));
        doNothing().doThrow(new MailSendException("fallo"))
                .when(mailSender).send(any(MimeMessage.class));

        ResultadoCorreo resultado = servicio().avisarCompetencia(competencia());

        assertEquals(ResultadoCorreo.NO_CONFIRMADO, resultado);
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    void noRegistraCredencialesNiElCuerpoCuandoFallaElEnvio() {
        prepararMensajes();
        Logger logger = (Logger) LoggerFactory.getLogger(CorreoService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        doThrow(new MailSendException("fallo"))
                .when(mailSender).send(any(MimeMessage.class));

        try {
            assertEquals(ResultadoCorreo.NO_CONFIRMADO, servicio().avisarAlta(cuenta()));
        } finally {
            logger.detachAppender(appender);
        }

        String registros = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.joining("\n"));
        assertFalse(registros.contains(CLAVE_CORREO));
        assertFalse(registros.contains(CORREO_USUARIO));
        assertFalse(registros.contains("Hola ana"));
    }
}
