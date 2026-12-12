package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.InscripcionRequestDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.ValidacionInscripcionException;
import com.danilocs.web_final_project.model.Competencia;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class ValidadorInscripcion {

    public static final String ESTADO_PROGRAMADA = "Programada";
    public static final String ESTADO_EN_CURSO = "En curso";
    public static final String ESTADO_FINALIZADA = "Finalizada";

    public static final String RESULTADO_PARTICIPANTE = "Participante";
    public static final String RESULTADO_FINALISTA = "Finalista";
    public static final String RESULTADO_GANADOR = "Ganador";

    public static final int TAMANO_POR_DEFECTO = 10;
    public static final int TAMANO_MAXIMO = 100;
    public static final int MEDALLAS_POR_DEFECTO = 0;

    public static final String MENSAJE_SOLICITUD_INVALIDA = "La solicitud no es válida.";
    public static final String MENSAJE_PARAMETROS_INVALIDOS =
            "Los parámetros de paginación no son válidos.";
    public static final String MENSAJE_FILTROS_INVALIDOS = "Los filtros indicados no son válidos.";
    public static final String MENSAJE_ATLETA_OBLIGATORIO = "El atleta es obligatorio.";
    public static final String MENSAJE_ATLETA_NO_EXISTE = "El atleta indicado no existe.";
    public static final String MENSAJE_COMPETENCIA_OBLIGATORIA = "La competencia es obligatoria.";
    public static final String MENSAJE_COMPETENCIA_NO_EXISTE = "La competencia indicada no existe.";
    public static final String MENSAJE_COMPETENCIA_NO_PROGRAMADA =
            "Solo se pueden inscribir atletas en competencias en estado \"Programada\".";
    public static final String MENSAJE_FECHA_INICIO_OBLIGATORIA =
            "La fecha de inicio de la inscripción es obligatoria.";
    public static final String MENSAJE_FECHA_INICIO_ANTERIOR =
            "La fecha de inicio de la inscripción no puede ser anterior a la fecha de inicio de la competencia.";
    public static final String MENSAJE_FECHA_INICIO_POSTERIOR =
            "La fecha de inicio de la inscripción no puede ser posterior a la fecha de fin previsto de la competencia.";
    public static final String MENSAJE_FECHA_FIN_ANTERIOR =
            "La fecha de fin real no puede ser anterior a la fecha de inicio de la inscripción.";
    public static final String MENSAJE_FECHA_FIN_POSTERIOR =
            "La fecha de fin real no puede ser posterior a la fecha de fin previsto de la competencia.";
    public static final String MENSAJE_FIN_EN_PROGRAMADA =
            "No se puede registrar fecha de fin real mientras la competencia está \"Programada\".";
    public static final String MENSAJE_RESULTADO_INVALIDO =
            "El resultado debe ser \"Participante\", \"Finalista\" o \"Ganador\".";
    public static final String MENSAJE_RESULTADO_SIN_FIN =
            "Para asignar resultado \"Ganador\" o \"Finalista\" debe registrar la fecha de fin real.";
    public static final String MENSAJE_MEDALLAS_INVALIDAS =
            "La cantidad de medallas debe ser un entero mayor o igual que 0.";
    public static final String MENSAJE_ENTRENADOR_NO_EXISTE = "El entrenador indicado no existe.";
    public static final String MENSAJE_DUPLICADO =
            "Ya existe una inscripción para este atleta en esta competencia.";
    public static final String MENSAJE_NO_ENCONTRADA =
            "No existe una inscripción para el atleta indicado en la competencia indicada.";

    public InscripcionRequestDTO validarCuerpo(InscripcionRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionInscripcionException(MENSAJE_SOLICITUD_INVALIDA);
        }
        return dto;
    }

    public String validarIdAtleta(String idAtleta) {
        if (esBlanco(idAtleta)) {
            throw new ValidacionInscripcionException(MENSAJE_ATLETA_OBLIGATORIO);
        }
        return idAtleta.trim();
    }

    public String validarIdCompetencia(String idComp) {
        if (esBlanco(idComp)) {
            throw new ValidacionInscripcionException(MENSAJE_COMPETENCIA_OBLIGATORIA);
        }
        return idComp.trim();
    }

    public void validarCompetenciaProgramada(Competencia competencia) {
        if (!ESTADO_PROGRAMADA.equals(competencia.getEstado())) {
            throw new ValidacionInscripcionException(MENSAJE_COMPETENCIA_NO_PROGRAMADA);
        }
    }

    public LocalDate validarFechaInicio(LocalDate fechaInicioInsc, Competencia competencia) {
        if (fechaInicioInsc == null) {
            throw new ValidacionInscripcionException(MENSAJE_FECHA_INICIO_OBLIGATORIA);
        }
        if (competencia.getFechaInicio() != null
                && fechaInicioInsc.isBefore(competencia.getFechaInicio())) {
            throw new ValidacionInscripcionException(MENSAJE_FECHA_INICIO_ANTERIOR);
        }
        if (competencia.getFechaFin() != null
                && fechaInicioInsc.isAfter(competencia.getFechaFin())) {
            throw new ValidacionInscripcionException(MENSAJE_FECHA_INICIO_POSTERIOR);
        }
        return fechaInicioInsc;
    }

    public LocalDate validarFechaFin(LocalDate fechaFinReal, LocalDate fechaInicioInsc,
                                     Competencia competencia) {
        if (fechaFinReal == null) {
            return null;
        }
        if (ESTADO_PROGRAMADA.equals(competencia.getEstado())) {
            throw new ValidacionInscripcionException(MENSAJE_FIN_EN_PROGRAMADA);
        }
        if (fechaInicioInsc != null && fechaFinReal.isBefore(fechaInicioInsc)) {
            throw new ValidacionInscripcionException(MENSAJE_FECHA_FIN_ANTERIOR);
        }
        if (competencia.getFechaFin() != null && fechaFinReal.isAfter(competencia.getFechaFin())) {
            throw new ValidacionInscripcionException(MENSAJE_FECHA_FIN_POSTERIOR);
        }
        return fechaFinReal;
    }

    public String validarResultado(String resultado, LocalDate fechaFinReal) {
        String normalizado = esBlanco(resultado) ? RESULTADO_PARTICIPANTE : resultado.trim();
        if (!RESULTADO_PARTICIPANTE.equals(normalizado)
                && !RESULTADO_FINALISTA.equals(normalizado)
                && !RESULTADO_GANADOR.equals(normalizado)) {
            throw new ValidacionInscripcionException(MENSAJE_RESULTADO_INVALIDO);
        }
        if (fechaFinReal == null
                && (RESULTADO_GANADOR.equals(normalizado)
                || RESULTADO_FINALISTA.equals(normalizado))) {
            throw new ValidacionInscripcionException(MENSAJE_RESULTADO_SIN_FIN);
        }
        return normalizado;
    }

    public Integer validarMedallas(Integer cantMedallas) {
        if (cantMedallas == null) {
            return MEDALLAS_POR_DEFECTO;
        }
        if (cantMedallas < 0) {
            throw new ValidacionInscripcionException(MENSAJE_MEDALLAS_INVALIDAS);
        }
        return cantMedallas;
    }

    public String validarCiEntrenador(String ciEntrenador) {
        if (esBlanco(ciEntrenador)) {
            return null;
        }
        return ciEntrenador.trim();
    }

    public int validarPagina(String pageParam) {
        int page = interpretarEntero(pageParam, 0);
        if (page < 0) {
            throw new ParametrosInvalidosException(MENSAJE_PARAMETROS_INVALIDOS);
        }
        return page;
    }

    public int validarTamano(String sizeParam) {
        int size = interpretarEntero(sizeParam, TAMANO_POR_DEFECTO);
        if (size < 1 || size > TAMANO_MAXIMO) {
            throw new ParametrosInvalidosException(MENSAJE_PARAMETROS_INVALIDOS);
        }
        return size;
    }

    public String validarFiltroCompetencia(String idComp) {
        return esBlanco(idComp) ? null : idComp.trim();
    }

    public String validarFiltroEstado(String estadoComp) {
        if (esBlanco(estadoComp)) {
            return null;
        }
        String normalizado = estadoComp.trim();
        if (!ESTADO_PROGRAMADA.equals(normalizado)
                && !ESTADO_EN_CURSO.equals(normalizado)
                && !ESTADO_FINALIZADA.equals(normalizado)) {
            throw new ValidacionInscripcionException(MENSAJE_FILTROS_INVALIDOS);
        }
        return normalizado;
    }

    public String validarFiltroResultado(String resultado) {
        if (esBlanco(resultado)) {
            return null;
        }
        String normalizado = resultado.trim();
        if (!RESULTADO_PARTICIPANTE.equals(normalizado)
                && !RESULTADO_FINALISTA.equals(normalizado)
                && !RESULTADO_GANADOR.equals(normalizado)) {
            throw new ValidacionInscripcionException(MENSAJE_FILTROS_INVALIDOS);
        }
        return normalizado;
    }

    public Boolean validarFiltroCompletada(String completada) {
        if (esBlanco(completada)) {
            return null;
        }
        String normalizado = completada.trim();
        if ("true".equals(normalizado)) {
            return Boolean.TRUE;
        }
        if ("false".equals(normalizado)) {
            return Boolean.FALSE;
        }
        throw new ValidacionInscripcionException(MENSAJE_FILTROS_INVALIDOS);
    }

    private static int interpretarEntero(String valor, int defecto) {
        if (esBlanco(valor)) {
            return defecto;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException excepcion) {
            throw new ParametrosInvalidosException(MENSAJE_PARAMETROS_INVALIDOS);
        }
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }
}
