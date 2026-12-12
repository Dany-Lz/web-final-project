package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.InscripcionListadoDTO;
import com.danilocs.web_final_project.dto.InscripcionRequestDTO;
import com.danilocs.web_final_project.dto.InscripcionResponseDTO;
import com.danilocs.web_final_project.dto.PaginaInscripcionesDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionInscripcionException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Entrenador;
import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.EntrenadorRepository;
import com.danilocs.web_final_project.repository.InscripcionRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class InscripcionService {

    private final InscripcionRepository inscripcionRepository;
    private final AtletaRepository atletaRepository;
    private final CompetenciaRepository competenciaRepository;
    private final EntrenadorRepository entrenadorRepository;
    private final ValidadorInscripcion validadorInscripcion;

    @PersistenceContext
    private EntityManager entityManager;

    public InscripcionService(InscripcionRepository inscripcionRepository,
                              AtletaRepository atletaRepository,
                              CompetenciaRepository competenciaRepository,
                              EntrenadorRepository entrenadorRepository,
                              ValidadorInscripcion validadorInscripcion) {
        this.inscripcionRepository = inscripcionRepository;
        this.atletaRepository = atletaRepository;
        this.competenciaRepository = competenciaRepository;
        this.entrenadorRepository = entrenadorRepository;
        this.validadorInscripcion = validadorInscripcion;
    }

    @Transactional(readOnly = true)
    public PaginaInscripcionesDTO obtenerPagina(String pageParam, String sizeParam,
                                                 String busqueda, String idComp,
                                                 String estadoComp, String resultado,
                                                 String completada) {
        int page = validadorInscripcion.validarPagina(pageParam);
        int size = validadorInscripcion.validarTamano(sizeParam);
        String idCompFiltro = validadorInscripcion.validarFiltroCompetencia(idComp);
        String estadoFiltro = validadorInscripcion.validarFiltroEstado(estadoComp);
        String resultadoFiltro = validadorInscripcion.validarFiltroResultado(resultado);
        Boolean completadaFiltro = validadorInscripcion.validarFiltroCompletada(completada);

        Page<Inscripcion> pagina = inscripcionRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron(busqueda),
                idCompFiltro,
                estadoFiltro,
                resultadoFiltro,
                completadaFiltro,
                PageRequest.of(page, size));

        List<InscripcionListadoDTO> contenido = pagina.getContent().stream()
                .map(this::aListado)
                .toList();

        return new PaginaInscripcionesDTO(
                contenido,
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }

    @Transactional(readOnly = true)
    public InscripcionResponseDTO obtener(String idAtleta, String idComp) {
        return aRespuesta(buscarInscripcion(idAtleta, idComp));
    }

    @Transactional
    public InscripcionResponseDTO crear(InscripcionRequestDTO dto) {
        InscripcionRequestDTO datos = validadorInscripcion.validarCuerpo(dto);

        String idAtleta = validadorInscripcion.validarIdAtleta(datos.idAtleta());
        Atleta atleta = atletaRepository.findById(idAtleta)
                .orElseThrow(() -> new ValidacionInscripcionException(
                        ValidadorInscripcion.MENSAJE_ATLETA_NO_EXISTE));

        String idComp = validadorInscripcion.validarIdCompetencia(datos.idComp());
        Competencia competencia = competenciaRepository.findById(idComp)
                .orElseThrow(() -> new ValidacionInscripcionException(
                        ValidadorInscripcion.MENSAJE_COMPETENCIA_NO_EXISTE));
        validadorInscripcion.validarCompetenciaProgramada(competencia);

        LocalDate fechaInicio = validadorInscripcion.validarFechaInicio(
                datos.fechaInicioInsc(), competencia);
        LocalDate fechaFin = validadorInscripcion.validarFechaFin(
                datos.fechaFinReal(), fechaInicio, competencia);
        String resultado = validadorInscripcion.validarResultado(
                datos.resultado(), fechaFin);
        Integer medallas = validadorInscripcion.validarMedallas(datos.cantMedallas());
        Entrenador entrenador = obtenerEntrenador(
                validadorInscripcion.validarCiEntrenador(datos.ciEntrenador()));

        InscripcionId id = new InscripcionId(idAtleta, idComp);
        if (inscripcionRepository.existsById(id)) {
            throw new ValidacionInscripcionException(ValidadorInscripcion.MENSAJE_DUPLICADO);
        }

        Inscripcion inscripcion = new Inscripcion(
                id, fechaInicio, fechaFin, resultado, medallas, entrenador);
        inscripcion.setAtleta(atleta);
        inscripcion.setCompetencia(competencia);

        try {
            entityManager.persist(inscripcion);
            entityManager.flush();
            entityManager.refresh(inscripcion);
        } catch (RuntimeException excepcion) {
            if (esDuplicado(excepcion)) {
                throw new ValidacionInscripcionException(ValidadorInscripcion.MENSAJE_DUPLICADO);
            }
            throw excepcion;
        }
        return aRespuesta(inscripcion);
    }

    @Transactional
    public InscripcionResponseDTO actualizar(String idAtleta, String idComp,
                                              InscripcionRequestDTO dto) {
        Inscripcion inscripcion = buscarInscripcion(idAtleta, idComp);
        InscripcionRequestDTO datos = validadorInscripcion.validarCuerpo(dto);
        Competencia competencia = inscripcion.getCompetencia();

        LocalDate fechaInicio = validadorInscripcion.validarFechaInicio(
                datos.fechaInicioInsc(), competencia);
        LocalDate fechaFin = validadorInscripcion.validarFechaFin(
                datos.fechaFinReal(), fechaInicio, competencia);
        String resultado = validadorInscripcion.validarResultado(
                datos.resultado(), fechaFin);
        Integer medallas = validadorInscripcion.validarMedallas(datos.cantMedallas());
        Entrenador entrenador = obtenerEntrenador(
                validadorInscripcion.validarCiEntrenador(datos.ciEntrenador()));

        inscripcion.setFechaInicioInsc(fechaInicio);
        inscripcion.setFechaFinReal(fechaFin);
        inscripcion.setResultado(resultado);
        inscripcion.setCantMedallas(medallas);
        inscripcion.setEntrenador(entrenador);

        entityManager.flush();
        entityManager.refresh(inscripcion);
        return aRespuesta(inscripcion);
    }

    @Transactional
    public void eliminar(String idAtleta, String idComp) {
        Inscripcion inscripcion = buscarInscripcion(idAtleta, idComp);
        inscripcionRepository.delete(inscripcion);
        inscripcionRepository.flush();
    }

    private Inscripcion buscarInscripcion(String idAtleta, String idComp) {
        InscripcionId id = new InscripcionId(normalizarIdRuta(idAtleta), normalizarIdRuta(idComp));
        return inscripcionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        ValidadorInscripcion.MENSAJE_NO_ENCONTRADA));
    }

    private Entrenador obtenerEntrenador(String ciEntrenador) {
        if (ciEntrenador == null) {
            return null;
        }
        return entrenadorRepository.findById(ciEntrenador)
                .orElseThrow(() -> new ValidacionInscripcionException(
                        ValidadorInscripcion.MENSAJE_ENTRENADOR_NO_EXISTE));
    }

    private InscripcionListadoDTO aListado(Inscripcion inscripcion) {
        Atleta atleta = inscripcion.getAtleta();
        Competencia competencia = inscripcion.getCompetencia();
        Entrenador entrenador = inscripcion.getEntrenador();
        return new InscripcionListadoDTO(
                inscripcion.getId().getIdAtleta(),
                nombreCompleto(atleta),
                inscripcion.getId().getIdComp(),
                competencia == null ? null : competencia.getNombre(),
                competencia == null ? null : competencia.getEstado(),
                inscripcion.getFechaInicioInsc(),
                inscripcion.getFechaFinReal(),
                inscripcion.getResultado(),
                inscripcion.getEstaCompleta(),
                inscripcion.getCantMedallas(),
                inscripcion.getCiEntren(),
                nombreCompleto(entrenador));
    }

    private InscripcionResponseDTO aRespuesta(Inscripcion inscripcion) {
        Atleta atleta = inscripcion.getAtleta();
        Competencia competencia = inscripcion.getCompetencia();
        Entrenador entrenador = inscripcion.getEntrenador();
        String idAtleta = inscripcion.getId().getIdAtleta();
        String idComp = inscripcion.getId().getIdComp();
        return new InscripcionResponseDTO(
                idAtleta,
                nombreCompleto(atleta),
                idComp,
                competencia == null ? null : competencia.getNombre(),
                competencia == null ? null : competencia.getEstado(),
                inscripcion.getFechaInicioInsc(),
                inscripcion.getFechaFinReal(),
                inscripcion.getResultado(),
                inscripcion.getEstaCompleta(),
                inscripcion.getCantMedallas(),
                inscripcion.getCiEntren(),
                nombreCompleto(entrenador),
                inscripcionRepository.contarMarcas(idAtleta, idComp));
    }

    private static String nombreCompleto(Atleta atleta) {
        if (atleta == null) {
            return null;
        }
        return (atleta.getNombre() + " " + atleta.getApellidos()).trim();
    }

    private static String nombreCompleto(Entrenador entrenador) {
        if (entrenador == null) {
            return null;
        }
        return (entrenador.getNombre() + " " + entrenador.getApellidos()).trim();
    }

    private static String normalizarIdRuta(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static boolean esDuplicado(Throwable excepcion) {
        Throwable actual = excepcion;
        while (actual != null) {
            String detalle = actual.getMessage();
            if (detalle != null && detalle.contains("inscripcion_pkey")) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
