package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaElegibleDTO;
import com.danilocs.web_final_project.dto.MedalleroDTO;
import com.danilocs.web_final_project.dto.PodioGrupoDTO;
import com.danilocs.web_final_project.dto.PodioMarcaDTO;
import com.danilocs.web_final_project.dto.ProgresionDTO;
import com.danilocs.web_final_project.dto.ProgresionMarcaDTO;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.Marca;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.model.TipoPrueba;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.InscripcionRepository;
import com.danilocs.web_final_project.repository.MarcaRepository;
import com.danilocs.web_final_project.repository.MedallasPaisProjection;
import com.danilocs.web_final_project.repository.PaisRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReporteService {

    private final PaisRepository paisRepository;
    private final InscripcionRepository inscripcionRepository;
    private final MarcaRepository marcaRepository;
    private final CompetenciaRepository competenciaRepository;
    private final ValidadorReporte validadorReporte;
    private final CalculadoraProgresion calculadoraProgresion;

    public ReporteService(PaisRepository paisRepository,
                          InscripcionRepository inscripcionRepository,
                          MarcaRepository marcaRepository,
                          CompetenciaRepository competenciaRepository,
                          ValidadorReporte validadorReporte,
                          CalculadoraProgresion calculadoraProgresion) {
        this.paisRepository = paisRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.marcaRepository = marcaRepository;
        this.competenciaRepository = competenciaRepository;
        this.validadorReporte = validadorReporte;
        this.calculadoraProgresion = calculadoraProgresion;
    }

    @Transactional(readOnly = true)
    public List<MedalleroDTO> obtenerMedallero(String idComp) {
        String filtro = validadorReporte.validarFiltroCompetenciaOpcional(idComp);

        List<Pais> paises = paisRepository.findAllByOrderByNombreAscIdAsc();
        Map<String, Long> totales = inscripcionRepository.sumarMedallasPorPais(filtro).stream()
                .collect(Collectors.toMap(
                        MedallasPaisProjection::getIdPais,
                        fila -> fila.getTotalMedallas() == null ? 0L : fila.getTotalMedallas(),
                        Long::sum,
                        LinkedHashMap::new));

        return paises.stream()
                .map(pais -> new MedalleroDTO(
                        pais.getId(),
                        pais.getNombre(),
                        totales.getOrDefault(pais.getId(), 0L)))
                .sorted(Comparator.comparingLong(MedalleroDTO::totalMedallas).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PodioGrupoDTO> obtenerPodio(String idComp) {
        String filtro = validadorReporte.validarCompetenciaObligatoria(idComp);

        Map<Integer, List<PodioMarcaDTO>> marcasPorPrueba = new LinkedHashMap<>();
        Map<Integer, TipoPrueba> pruebaPorId = new LinkedHashMap<>();

        for (Marca marca : marcaRepository.buscarPodio(filtro)) {
            Integer idTipoPrueba = marca.getIdTipoPrueba();
            TipoPrueba tipoPrueba = marca.getTipoPrueba();
            pruebaPorId.putIfAbsent(idTipoPrueba, tipoPrueba);
            marcasPorPrueba
                    .computeIfAbsent(idTipoPrueba, id -> new ArrayList<>())
                    .add(aPodioMarca(marca, tipoPrueba));
        }

        List<PodioGrupoDTO> grupos = new ArrayList<>(marcasPorPrueba.size());
        for (Map.Entry<Integer, List<PodioMarcaDTO>> entrada : marcasPorPrueba.entrySet()) {
            TipoPrueba tipoPrueba = pruebaPorId.get(entrada.getKey());
            grupos.add(new PodioGrupoDTO(
                    entrada.getKey(),
                    tipoPrueba == null ? null : tipoPrueba.getNombre(),
                    tipoPrueba == null ? null : tipoPrueba.getUnidadMedida(),
                    List.copyOf(entrada.getValue())));
        }
        return grupos;
    }

    @Transactional(readOnly = true)
    public ProgresionDTO obtenerProgresion(String idAtleta, String idTipoPrueba) {
        Atleta atleta = validadorReporte.validarAtleta(idAtleta);
        TipoPrueba tipoPrueba = validadorReporte.validarTipoPrueba(idTipoPrueba);

        List<Marca> marcas = marcaRepository.buscarProgresion(
                atleta.getNumId(), tipoPrueba.getIdTipoPrueba());
        List<ProgresionMarcaDTO> filas = calculadoraProgresion.calcular(
                marcas, tipoPrueba.getUnidadMedida());

        return new ProgresionDTO(
                atleta.getNumId(),
                atleta.getNombre(),
                atleta.getApellidos(),
                atleta.getNumId(),
                tipoPrueba.getIdTipoPrueba(),
                tipoPrueba.getNombre(),
                tipoPrueba.getUnidadMedida(),
                filas);
    }

    @Transactional(readOnly = true)
    public List<CompetenciaElegibleDTO> obtenerCompetenciasElegibles() {
        return competenciaRepository.buscarElegibles().stream()
                .map(this::aCompetenciaElegible)
                .toList();
    }

    private PodioMarcaDTO aPodioMarca(Marca marca, TipoPrueba tipoPrueba) {
        Inscripcion inscripcion = marca.getInscripcion();
        Atleta atleta = inscripcion == null ? null : inscripcion.getAtleta();
        Pais pais = atleta == null ? null : atleta.getPais();

        return new PodioMarcaDTO(
                marca.getIdMarca(),
                marca.getPuesto(),
                atleta == null ? null : atleta.getNumId(),
                atleta == null ? null : atleta.getNombre(),
                atleta == null ? null : atleta.getApellidos(),
                pais == null ? null : pais.getId(),
                pais == null ? null : pais.getNombre(),
                marca.getValorMarca(),
                tipoPrueba == null ? null : tipoPrueba.getUnidadMedida());
    }

    private CompetenciaElegibleDTO aCompetenciaElegible(Competencia competencia) {
        return new CompetenciaElegibleDTO(
                competencia.getId(),
                competencia.getNombre(),
                competencia.getEstado(),
                competencia.getFechaInicio());
    }
}
