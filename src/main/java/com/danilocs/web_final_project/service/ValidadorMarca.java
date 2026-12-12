package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.MarcaRequestDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.ValidacionMarcaException;
import com.danilocs.web_final_project.model.Competencia;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Service
public class ValidadorMarca {

    public static final String ESTADO_EN_CURSO = "En curso";
    public static final String ESTADO_FINALIZADA = "Finalizada";

    public static final int TAMANO_POR_DEFECTO = 10;
    public static final int TAMANO_MAXIMO = 100;
    public static final int PUESTO_MAXIMO = 999;
    public static final BigDecimal VALOR_MAXIMO = new BigDecimal("99999999.99");

    public static final String MENSAJE_PARAMETROS_INVALIDOS =
            "Los parámetros de paginación no son válidos.";
    public static final String MENSAJE_FILTRO_TIPO_INVALIDO =
            "El filtro de tipo de prueba no es válido.";
    public static final String MENSAJE_SOLICITUD_INVALIDA = "La solicitud no es válida.";
    public static final String MENSAJE_INSCRIPCION_OBLIGATORIA = "La inscripción es obligatoria.";
    public static final String MENSAJE_INSCRIPCION_NO_EXISTE = "La inscripción indicada no existe.";
    public static final String MENSAJE_TIPO_OBLIGATORIO = "El tipo de prueba es obligatorio.";
    public static final String MENSAJE_TIPO_NO_EXISTE = "El tipo de prueba indicado no existe.";
    public static final String MENSAJE_COMPETENCIA_NO_HABILITADA =
            "Solo se pueden registrar marcas en competencias en estado \"En curso\" o \"Finalizada\".";
    public static final String MENSAJE_VALOR_OBLIGATORIO = "El valor de la marca es obligatorio.";
    public static final String MENSAJE_VALOR_INVALIDO =
            "El valor de la marca debe ser un número mayor que 0 con hasta 2 decimales.";
    public static final String MENSAJE_PUESTO_OBLIGATORIO = "El puesto es obligatorio.";
    public static final String MENSAJE_PUESTO_INVALIDO =
            "El puesto debe ser un entero entre 1 y 999.";
    public static final String MENSAJE_FECHA_ANTERIOR =
            "La fecha de registro no puede ser anterior a la fecha de inicio de la competencia.";
    public static final String MENSAJE_FECHA_POSTERIOR =
            "La fecha de registro no puede ser posterior a la fecha de fin previsto de la competencia.";
    public static final String MENSAJE_DUPLICADO =
            "Ya existe una marca de este tipo de prueba para la inscripción indicada.";
    public static final String MENSAJE_CODIGO_NO_DISPONIBLE =
            "No se pudo generar un código disponible para la marca.";

    public MarcaRequestDTO validarCuerpo(MarcaRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionMarcaException(MENSAJE_SOLICITUD_INVALIDA);
        }
        return dto;
    }

    public void validarInscripcion(String idAtleta, String idComp) {
        if (esBlanco(idAtleta) || esBlanco(idComp)) {
            throw new ValidacionMarcaException(MENSAJE_INSCRIPCION_OBLIGATORIA);
        }
    }

    public Integer validarTipoPrueba(Integer idTipoPrueba) {
        if (idTipoPrueba == null) {
            throw new ValidacionMarcaException(MENSAJE_TIPO_OBLIGATORIO);
        }
        return idTipoPrueba;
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

    public Integer validarFiltroTipoPrueba(String idTipoPrueba) {
        if (esBlanco(idTipoPrueba)) {
            return null;
        }
        try {
            int id = Integer.parseInt(idTipoPrueba.trim());
            if (id < 1) {
                throw new ParametrosInvalidosException(MENSAJE_FILTRO_TIPO_INVALIDO);
            }
            return id;
        } catch (NumberFormatException excepcion) {
            throw new ParametrosInvalidosException(MENSAJE_FILTRO_TIPO_INVALIDO);
        }
    }

    public BigDecimal validarValor(BigDecimal valor) {
        if (valor == null) {
            throw new ValidacionMarcaException(MENSAJE_VALOR_OBLIGATORIO);
        }
        boolean positivo = valor.compareTo(BigDecimal.ZERO) > 0;
        boolean dentroDelMaximo = valor.compareTo(VALOR_MAXIMO) <= 0;
        boolean hastaDosDecimales = valor.stripTrailingZeros().scale() <= 2;
        if (!positivo || !dentroDelMaximo || !hastaDosDecimales) {
            throw new ValidacionMarcaException(MENSAJE_VALOR_INVALIDO);
        }
        return valor;
    }

    public Integer validarPuesto(Integer puesto) {
        if (puesto == null) {
            throw new ValidacionMarcaException(MENSAJE_PUESTO_OBLIGATORIO);
        }
        if (puesto < 1 || puesto > PUESTO_MAXIMO) {
            throw new ValidacionMarcaException(MENSAJE_PUESTO_INVALIDO);
        }
        return puesto;
    }

    public void validarValorYPuesto(BigDecimal valor, Integer puesto) {
        validarValor(valor);
        validarPuesto(puesto);
    }

    public void validarEstadoCompetencia(Competencia competencia) {
        String estado = competencia == null ? null : competencia.getEstado();
        if (!ESTADO_EN_CURSO.equals(estado) && !ESTADO_FINALIZADA.equals(estado)) {
            throw new ValidacionMarcaException(MENSAJE_COMPETENCIA_NO_HABILITADA);
        }
    }

    public LocalDate validarFechaRegistro(LocalDate fechaRegistro, Competencia competencia) {
        if (fechaRegistro == null) {
            return null;
        }
        if (competencia != null && competencia.getFechaInicio() != null
                && fechaRegistro.isBefore(competencia.getFechaInicio())) {
            throw new ValidacionMarcaException(MENSAJE_FECHA_ANTERIOR);
        }
        if (competencia != null && competencia.getFechaFin() != null
                && fechaRegistro.isAfter(competencia.getFechaFin())) {
            throw new ValidacionMarcaException(MENSAJE_FECHA_POSTERIOR);
        }
        return fechaRegistro;
    }

    public LocalDate validarFechaRegistroEdicion(LocalDate fechaRegistro, LocalDate fechaHeredada,
                                                 Competencia competencia) {
        if (Objects.equals(fechaRegistro, fechaHeredada)) {
            return fechaHeredada;
        }
        return validarFechaRegistro(fechaRegistro, competencia);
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
