package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaListadoDTO;
import com.danilocs.web_final_project.dto.CompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.EstadoCompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.PaginaCompetenciasDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionCompetenciaException;
import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Sede;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.SedeRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class CompetenciaService {

    public static final int TAMANO_POR_DEFECTO = 10;
    public static final int TAMANO_MAXIMO = 100;
    public static final String MENSAJE_PARAMETROS_INVALIDOS =
            "Los parámetros de paginación no son válidos.";
    public static final String MENSAJE_CODIGO_NO_DISPONIBLE =
            "No se pudo generar un código disponible para la competencia.";
    public static final String MENSAJE_SEDE_NO_EXISTE = "La sede indicada no existe.";
    public static final String MENSAJE_BLOQUEO_EDICION =
            "Solo se pueden modificar la sede y las fechas mientras la competencia está \"Programada\".";
    public static final String MENSAJE_DEPENDENCIA_INSCRIPCIONES =
            "No se puede eliminar la competencia porque tiene inscripciones registradas.";

    private static final long NUMERO_MAXIMO = 9999L;

    private final CompetenciaRepository competenciaRepository;
    private final SedeRepository sedeRepository;
    private final ValidadorCompetencia validadorCompetencia;

    @PersistenceContext
    private EntityManager entityManager;

    public CompetenciaService(CompetenciaRepository competenciaRepository,
                              SedeRepository sedeRepository,
                              ValidadorCompetencia validadorCompetencia) {
        this.competenciaRepository = competenciaRepository;
        this.sedeRepository = sedeRepository;
        this.validadorCompetencia = validadorCompetencia;
    }

    @Transactional(readOnly = true)
    public PaginaCompetenciasDTO obtenerPagina(String pageParam, String sizeParam,
                                               String busqueda, String estado) {
        int page = interpretarEntero(pageParam, 0);
        int size = interpretarEntero(sizeParam, TAMANO_POR_DEFECTO);
        if (page < 0 || size < 1 || size > TAMANO_MAXIMO) {
            throw new ParametrosInvalidosException(MENSAJE_PARAMETROS_INVALIDOS);
        }
        String estadoFiltro = esBlanco(estado) ? null : validadorCompetencia.validarEstado(estado);

        Page<Competencia> pagina = competenciaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron(busqueda),
                estadoFiltro,
                PageRequest.of(page, size));

        List<CompetenciaListadoDTO> contenido = pagina.getContent().stream()
                .map(this::aListado)
                .toList();

        return new PaginaCompetenciasDTO(
                contenido,
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }

    @Transactional(readOnly = true)
    public CompetenciaResponseDTO obtener(String id) {
        return aRespuesta(buscarCompetencia(normalizarIdRuta(id)));
    }

    @Transactional
    public CompetenciaResponseDTO crear(CompetenciaRequestDTO dto) {
        CompetenciaRequestDTO datos = validadorCompetencia.validarAlta(dto);
        Sede sede = obtenerSede(datos.idSede());
        String id = generarId();

        Competencia competencia = new Competencia(
                id,
                datos.nombre(),
                ValidadorCompetencia.ESTADO_PROGRAMADA,
                datos.fechaInicio(),
                datos.fechaFin(),
                sede.getId());
        competencia.setSede(sede);

        try {
            entityManager.persist(competencia);
            entityManager.flush();
        } catch (RuntimeException excepcion) {
            if (esColisionDeCodigo(excepcion)) {
                throw new ValidacionCompetenciaException(MENSAJE_CODIGO_NO_DISPONIBLE);
            }
            throw excepcion;
        }
        return aRespuesta(competencia);
    }

    @Transactional
    public CompetenciaResponseDTO actualizar(String id, CompetenciaRequestDTO dto) {
        Competencia competencia = buscarCompetencia(normalizarIdRuta(id));
        if (dto == null) {
            throw new ValidacionCompetenciaException(ValidadorCompetencia.MENSAJE_SOLICITUD_INVALIDA);
        }
        String nombre = validadorCompetencia.validarNombre(dto.nombre());

        if (ValidadorCompetencia.ESTADO_PROGRAMADA.equals(competencia.getEstado())) {
            validadorCompetencia.validarFechas(dto.fechaInicio(), dto.fechaFin());
            String idSede = validadorCompetencia.validarSede(dto.idSede());
            Sede sede = obtenerSede(idSede);

            competencia.setNombre(nombre);
            competencia.setFechaInicio(dto.fechaInicio());
            competencia.setFechaFin(dto.fechaFin());
            competencia.setSede(sede);
        } else {
            if (cambiaSede(competencia, dto.idSede())
                    || cambiaFecha(competencia.getFechaInicio(), dto.fechaInicio())
                    || cambiaFecha(competencia.getFechaFin(), dto.fechaFin())) {
                throw new ValidacionCompetenciaException(MENSAJE_BLOQUEO_EDICION);
            }
            competencia.setNombre(nombre);
        }

        entityManager.flush();
        return aRespuesta(competencia);
    }

    @Transactional
    public CompetenciaResponseDTO cambiarEstado(String id, EstadoCompetenciaRequestDTO dto) {
        Competencia competencia = buscarCompetencia(normalizarIdRuta(id));
        if (dto == null) {
            throw new ValidacionCompetenciaException(ValidadorCompetencia.MENSAJE_SOLICITUD_INVALIDA);
        }
        String nuevoEstado = validadorCompetencia.validarEstado(dto.estado());
        validadorCompetencia.validarTransicion(competencia.getEstado(), nuevoEstado);

        competencia.setEstado(nuevoEstado);
        entityManager.flush();
        return aRespuesta(competencia);
    }

    @Transactional
    public void eliminar(String id) {
        Competencia competencia = buscarCompetencia(normalizarIdRuta(id));
        if (competenciaRepository.contarInscripciones(competencia.getId()) > 0) {
            throw new ValidacionCompetenciaException(MENSAJE_DEPENDENCIA_INSCRIPCIONES);
        }
        try {
            competenciaRepository.delete(competencia);
            competenciaRepository.flush();
        } catch (RuntimeException excepcion) {
            if (esDependenciaDeInscripciones(excepcion)) {
                throw new ValidacionCompetenciaException(MENSAJE_DEPENDENCIA_INSCRIPCIONES);
            }
            throw excepcion;
        }
    }

    private Competencia buscarCompetencia(String idNormalizado) {
        return competenciaRepository.findById(idNormalizado)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una competencia con el ID " + idNormalizado + "."));
    }

    private String generarId() {
        long siguiente = competenciaRepository.obtenerMaximoNumero() + 1;
        if (siguiente > NUMERO_MAXIMO) {
            throw new ValidacionCompetenciaException(MENSAJE_CODIGO_NO_DISPONIBLE);
        }
        return String.format("C%03d", siguiente);
    }

    private Sede obtenerSede(String idSede) {
        return sedeRepository.findById(idSede)
                .orElseThrow(() -> new ValidacionCompetenciaException(MENSAJE_SEDE_NO_EXISTE));
    }

    private static boolean cambiaSede(Competencia competencia, String idSede) {
        if (esBlanco(idSede)) {
            return false;
        }
        return !idSede.trim().equals(competencia.getIdSede());
    }

    private static boolean cambiaFecha(LocalDate actual, LocalDate solicitada) {
        return solicitada != null && !solicitada.equals(actual);
    }

    private static boolean esColisionDeCodigo(Throwable excepcion) {
        Throwable actual = excepcion;
        while (actual != null) {
            String detalle = actual.getMessage();
            if (detalle != null && detalle.contains("competencia_pkey")) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }

    private static boolean esDependenciaDeInscripciones(Throwable excepcion) {
        Throwable actual = excepcion;
        while (actual != null) {
            String detalle = actual.getMessage();
            if (detalle != null && detalle.contains("tiene inscripciones registradas")) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }

    private CompetenciaListadoDTO aListado(Competencia competencia) {
        Sede sede = competencia.getSede();
        Ciudad ciudad = sede == null ? null : sede.getCiudad();
        return new CompetenciaListadoDTO(
                competencia.getId(),
                competencia.getNombre(),
                competencia.getEstado(),
                competencia.getFechaInicio(),
                competencia.getFechaFin(),
                competencia.getIdSede(),
                sede == null ? null : sede.getNombre(),
                ciudad == null ? null : ciudad.getId(),
                ciudad == null ? null : ciudad.getNombre());
    }

    private CompetenciaResponseDTO aRespuesta(Competencia competencia) {
        Sede sede = competencia.getSede();
        Ciudad ciudad = sede == null ? null : sede.getCiudad();
        return new CompetenciaResponseDTO(
                competencia.getId(),
                competencia.getNombre(),
                competencia.getEstado(),
                competencia.getFechaInicio(),
                competencia.getFechaFin(),
                competencia.getIdSede(),
                sede == null ? null : sede.getNombre(),
                ciudad == null ? null : ciudad.getId(),
                ciudad == null ? null : ciudad.getNombre(),
                competenciaRepository.contarInscripciones(competencia.getId()));
    }

    private static String normalizarIdRuta(String id) {
        return id == null ? "" : id.trim();
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private static int interpretarEntero(String valor, int defecto) {
        if (valor == null || valor.isBlank()) {
            return defecto;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException excepcion) {
            throw new ParametrosInvalidosException(MENSAJE_PARAMETROS_INVALIDOS);
        }
    }
}
