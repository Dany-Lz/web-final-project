package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.ProgresionMarcaDTO;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Marca;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class CalculadoraProgresion {

    public static final String TENDENCIA_PRIMERA_MARCA = "Primera marca";
    public static final String TENDENCIA_MEJORA = "Mejora";
    public static final String TENDENCIA_EMPEORA = "Empeora";
    public static final String TENDENCIA_IGUAL = "Igual";

    public static final String UNIDAD_SEGUNDOS = "segundos";
    public static final String UNIDAD_MINUTOS = "minutos";
    public static final String UNIDAD_METROS = "metros";
    public static final String UNIDAD_PUNTOS = "puntos";

    public List<ProgresionMarcaDTO> calcular(List<Marca> marcas, String unidadMedida) {
        List<ProgresionMarcaDTO> resultado = new ArrayList<>(marcas.size());
        BigDecimal anterior = null;
        for (Marca marca : marcas) {
            BigDecimal valor = marca.getValorMarca();
            BigDecimal variacion = null;
            String tendencia = TENDENCIA_PRIMERA_MARCA;
            if (anterior != null && valor != null) {
                variacion = calcularVariacion(valor, anterior);
                tendencia = calcularTendencia(valor, anterior, unidadMedida);
            }
            resultado.add(new ProgresionMarcaDTO(
                    marca.getIdMarca(),
                    marca.getIdComp(),
                    nombreCompetencia(marca),
                    fechaInicioCompetencia(marca),
                    marca.getFechaRegMarca(),
                    valor,
                    marca.getPuesto(),
                    variacion,
                    tendencia));
            anterior = valor;
        }
        return resultado;
    }

    public BigDecimal calcularVariacion(BigDecimal actual, BigDecimal anterior) {
        return actual.subtract(anterior).setScale(2, RoundingMode.HALF_UP);
    }

    public String calcularTendencia(BigDecimal actual, BigDecimal anterior, String unidadMedida) {
        int comparacion = actual.compareTo(anterior);
        if (comparacion == 0) {
            return TENDENCIA_IGUAL;
        }
        boolean menorEsMejor = UNIDAD_SEGUNDOS.equals(unidadMedida)
                || UNIDAD_MINUTOS.equals(unidadMedida);
        boolean mejora = menorEsMejor ? comparacion < 0 : comparacion > 0;
        return mejora ? TENDENCIA_MEJORA : TENDENCIA_EMPEORA;
    }

    private static Competencia competenciaDe(Marca marca) {
        if (marca.getInscripcion() == null) {
            return null;
        }
        return marca.getInscripcion().getCompetencia();
    }

    private static String nombreCompetencia(Marca marca) {
        Competencia competencia = competenciaDe(marca);
        return competencia == null ? null : competencia.getNombre();
    }

    private static java.time.LocalDate fechaInicioCompetencia(Marca marca) {
        Competencia competencia = competenciaDe(marca);
        return competencia == null ? null : competencia.getFechaInicio();
    }
}
