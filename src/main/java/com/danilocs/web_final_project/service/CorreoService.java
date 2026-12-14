package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import jakarta.annotation.PreDestroy;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

@Service
public class CorreoService {

    private static final Logger LOG = LoggerFactory.getLogger(CorreoService.class);

    private final JavaMailSender mailSender;
    private final UsuarioRepository usuarioRepository;
    private final String correoUsuario;
    private final String claveCorreo;
    private final String remitenteNombre;
    private final long tiempoEsperaMs;
    private final ExecutorService ejecutor;

    public CorreoService(JavaMailSender mailSender,
                         UsuarioRepository usuarioRepository,
                         @Value("${spring.mail.username:}") String correoUsuario,
                         @Value("${spring.mail.password:}") String claveCorreo,
                         @Value("${app.correo.remitente-nombre:Athelon}") String remitenteNombre,
                         @Value("${app.correo.tiempo-espera-ms:2000}") long tiempoEsperaMs) {
        this.mailSender = mailSender;
        this.usuarioRepository = usuarioRepository;
        this.correoUsuario = correoUsuario;
        this.claveCorreo = claveCorreo;
        this.remitenteNombre = remitenteNombre == null || remitenteNombre.isBlank()
                ? "Athelon"
                : remitenteNombre;
        this.tiempoEsperaMs = Math.max(1, tiempoEsperaMs);
        this.ejecutor = Executors.newCachedThreadPool(hilo -> {
            Thread trabajador = new Thread(hilo, "correo-athelon");
            trabajador.setDaemon(true);
            return trabajador;
        });
    }

    public ResultadoCorreo avisarAlta(UsuarioResponseDTO cuenta) {
        return avisarCuenta(cuenta, "alta", PlantillasCorreo::bienvenida);
    }

    public ResultadoCorreo avisarReseteo(UsuarioResponseDTO cuenta) {
        return avisarCuenta(cuenta, "reseteo", PlantillasCorreo::reseteo);
    }

    public ResultadoCorreo avisarCambioClave(UsuarioResponseDTO cuenta) {
        return avisarCuenta(cuenta, "cambio de contraseña", PlantillasCorreo::cambioClave);
    }

    public ResultadoCorreo avisarCompetencia(CompetenciaResponseDTO competencia) {
        try {
            if (competencia == null) {
                LOG.warn("No se pudo preparar el aviso de competencia: datos ausentes.");
                return ResultadoCorreo.NO_CONFIRMADO;
            }

            List<Usuario> destinatarios;
            try {
                destinatarios = usuarioRepository.findAllByRolInAndActivoTrue(
                        List.of(Rol.ORGANIZADOR, Rol.ADMINISTRADOR));
            } catch (RuntimeException excepcion) {
                LOG.warn("No se pudieron obtener los destinatarios del aviso de competencia: {}",
                        excepcion.getClass().getSimpleName());
                return ResultadoCorreo.NO_CONFIRMADO;
            }

            if (destinatarios == null || destinatarios.isEmpty()) {
                return ResultadoCorreo.SIN_DESTINATARIOS;
            }
            if (configuracionIncompleta()) {
                LOG.warn("Configuración de correo incompleta; no se envió el aviso de competencia.");
                return ResultadoCorreo.NO_CONFIRMADO;
            }

            PlantillasCorreo.MensajeCorreo mensaje =
                    PlantillasCorreo.competencia(competencia);
            return enviarConPlazo(() -> {
                boolean todosEnviados = true;
                for (Usuario destinatario : destinatarios) {
                    if (destinatario == null || esBlanco(destinatario.getCorreo())) {
                        todosEnviados = false;
                        LOG.warn("Se omitió un destinatario sin correo en el aviso de competencia.");
                        continue;
                    }
                    try {
                        enviar(destinatario.getCorreo(), mensaje);
                    } catch (Exception excepcion) {
                        todosEnviados = false;
                        LOG.warn("No se pudo enviar el aviso de competencia a {}: {}",
                                destinatario.getUsuario(),
                                excepcion.getClass().getSimpleName());
                    }
                }
                return todosEnviados;
            }, "competencia");
        } catch (RuntimeException excepcion) {
            LOG.warn("No se pudo preparar el aviso de competencia: {}",
                    excepcion.getClass().getSimpleName());
            return ResultadoCorreo.NO_CONFIRMADO;
        }
    }

    @PreDestroy
    public void cerrar() {
        ejecutor.shutdownNow();
    }

    private ResultadoCorreo avisarCuenta(UsuarioResponseDTO cuenta,
                                         String tipo,
                                         Function<UsuarioResponseDTO,
                                                 PlantillasCorreo.MensajeCorreo> plantilla) {
        try {
            if (cuenta == null || esBlanco(cuenta.correo())) {
                LOG.warn("No se pudo enviar el aviso de {}: la cuenta no tiene correo.", tipo);
                return ResultadoCorreo.NO_CONFIRMADO;
            }
            if (configuracionIncompleta()) {
                LOG.warn("Configuración de correo incompleta; no se envió el aviso de {}.", tipo);
                return ResultadoCorreo.NO_CONFIRMADO;
            }

            PlantillasCorreo.MensajeCorreo mensaje = plantilla.apply(cuenta);
            return enviarConPlazo(() -> {
                enviar(cuenta.correo(), mensaje);
                return true;
            }, tipo);
        } catch (RuntimeException excepcion) {
            LOG.warn("No se pudo preparar el aviso de {}: {}", tipo,
                    excepcion.getClass().getSimpleName());
            return ResultadoCorreo.NO_CONFIRMADO;
        }
    }

    private ResultadoCorreo enviarConPlazo(Callable<Boolean> envio, String tipo) {
        Future<Boolean> futuro;
        try {
            futuro = ejecutor.submit(envio);
        } catch (RuntimeException excepcion) {
            LOG.warn("No se pudo programar el aviso de {}: {}", tipo,
                    excepcion.getClass().getSimpleName());
            return ResultadoCorreo.NO_CONFIRMADO;
        }

        try {
            Boolean resultado = futuro.get(tiempoEsperaMs, TimeUnit.MILLISECONDS);
            return Boolean.TRUE.equals(resultado)
                    ? ResultadoCorreo.ENVIADO
                    : ResultadoCorreo.NO_CONFIRMADO;
        } catch (TimeoutException excepcion) {
            LOG.warn("El aviso de {} no se confirmó en {} ms.", tipo, tiempoEsperaMs);
            return ResultadoCorreo.NO_CONFIRMADO;
        } catch (InterruptedException excepcion) {
            Thread.currentThread().interrupt();
            LOG.warn("La espera del aviso de {} fue interrumpida.", tipo);
            return ResultadoCorreo.NO_CONFIRMADO;
        } catch (ExecutionException excepcion) {
            Throwable causa = excepcion.getCause() == null ? excepcion : excepcion.getCause();
            LOG.warn("No se pudo enviar el aviso de {}: {}", tipo, causa.getClass().getSimpleName());
            return ResultadoCorreo.NO_CONFIRMADO;
        } catch (RuntimeException excepcion) {
            LOG.warn("No se pudo enviar el aviso de {}: {}", tipo,
                    excepcion.getClass().getSimpleName());
            return ResultadoCorreo.NO_CONFIRMADO;
        }
    }

    private void enviar(String destino, PlantillasCorreo.MensajeCorreo mensaje)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage mime = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mime, false, "UTF-8");
        helper.setFrom(new InternetAddress(correoUsuario, remitenteNombre, "UTF-8"));
        helper.setTo(destino);
        helper.setSubject(mensaje.asunto());
        helper.setText(mensaje.cuerpo(), false);
        mailSender.send(mime);
    }

    private boolean configuracionIncompleta() {
        return esBlanco(correoUsuario) || esBlanco(claveCorreo);
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
