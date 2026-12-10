package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.PaginaSedesDTO;
import com.danilocs.web_final_project.dto.SedeRequestDTO;
import com.danilocs.web_final_project.dto.SedeResponseDTO;
import com.danilocs.web_final_project.dto.UnicidadSedeDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionSedeException;
import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.model.Sede;
import com.danilocs.web_final_project.repository.CiudadRepository;
import com.danilocs.web_final_project.repository.SedeRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class SedeService {

    public static final int TAMANO_POR_DEFECTO = 10;
    public static final int TAMANO_MAXIMO = 100;
    public static final String MENSAJE_PARAMETROS_INVALIDOS =
            "Los parámetros de paginación no son válidos.";
    public static final String MENSAJE_DEPENDENCIA_COMPETENCIAS =
            "No se puede eliminar la sede porque tiene competencias asociadas.";

    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Z]{3,5}$");

    private final SedeRepository sedeRepository;
    private final CiudadRepository ciudadRepository;
    private final ValidadorSede validadorSede;

    @PersistenceContext
    private EntityManager entityManager;

    public SedeService(SedeRepository sedeRepository, CiudadRepository ciudadRepository,
                       ValidadorSede validadorSede) {
        this.sedeRepository = sedeRepository;
        this.ciudadRepository = ciudadRepository;
        this.validadorSede = validadorSede;
    }

    @Transactional(readOnly = true)
    public PaginaSedesDTO obtenerPagina(String pageParam, String sizeParam, String busqueda) {
        int page = interpretarEntero(pageParam, 0);
        int size = interpretarEntero(sizeParam, TAMANO_POR_DEFECTO);
        if (page < 0 || size < 1 || size > TAMANO_MAXIMO) {
            throw new ParametrosInvalidosException(MENSAJE_PARAMETROS_INVALIDOS);
        }

        Page<Sede> pagina = sedeRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron(busqueda),
                PageRequest.of(page, size));

        List<SedeResponseDTO> contenido = pagina.getContent().stream()
                .map(this::aRespuesta)
                .toList();

        return new PaginaSedesDTO(
                contenido,
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }

    @Transactional(readOnly = true)
    public SedeResponseDTO obtener(String id) {
        return aRespuesta(buscarSede(normalizarIdRuta(id)));
    }

    @Transactional
    public SedeResponseDTO crear(SedeRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionSedeException(ValidadorSede.MENSAJE_SOLICITUD_INVALIDA);
        }
        String id = validadorSede.validarId(dto.id());
        if (sedeRepository.existsById(id)) {
            throw new ValidacionSedeException("Ya existe una sede con el ID " + id + ".");
        }
        String nombre = validadorSede.validarNombre(dto.nombre());
        String idCiudad = validadorSede.validarCiudad(dto.idCiudad());
        Ciudad ciudad = obtenerCiudad(idCiudad);
        if (sedeRepository.existePorNombreNormalizadoEnCiudad(nombre, idCiudad)) {
            throw new ValidacionSedeException(
                    "Ya existe una sede con ese nombre en la ciudad seleccionada.");
        }

        Sede sede = new Sede(id, nombre, ciudad);
        entityManager.persist(sede);
        return aRespuesta(sede);
    }

    @Transactional
    public SedeResponseDTO actualizar(String id, SedeRequestDTO dto) {
        Sede sede = buscarSede(normalizarIdRuta(id));
        if (dto == null) {
            throw new ValidacionSedeException(ValidadorSede.MENSAJE_SOLICITUD_INVALIDA);
        }
        String nombre = validadorSede.validarNombre(dto.nombre());
        String idCiudad = validadorSede.validarCiudad(dto.idCiudad());
        Ciudad ciudad = obtenerCiudad(idCiudad);
        if (sedeRepository.existePorNombreNormalizadoEnCiudadExcluyendo(
                nombre, idCiudad, sede.getId())) {
            throw new ValidacionSedeException(
                    "Ya existe una sede con ese nombre en la ciudad seleccionada.");
        }

        sede.setNombre(nombre);
        sede.setCiudad(ciudad);
        return aRespuesta(sede);
    }

    @Transactional
    public void eliminar(String id) {
        Sede sede = buscarSede(normalizarIdRuta(id));
        try {
            sedeRepository.delete(sede);
            sedeRepository.flush();
        } catch (RuntimeException excepcion) {
            if (esDependenciaDeCompetencias(excepcion)) {
                throw new ValidacionSedeException(MENSAJE_DEPENDENCIA_COMPETENCIAS);
            }
            throw excepcion;
        }
    }

    @Transactional(readOnly = true)
    public UnicidadSedeDTO verificarUnicidad(String nombre, String idCiudad, String idExcluir) {
        String nombreNormalizado = validadorSede.validarNombre(nombre);
        String idCiudadNormalizado = validadorSede.validarCiudad(idCiudad);
        obtenerCiudad(idCiudadNormalizado);

        boolean existe;
        if (idExcluir == null || idExcluir.isBlank()) {
            existe = sedeRepository.existePorNombreNormalizadoEnCiudad(
                    nombreNormalizado, idCiudadNormalizado);
        } else {
            Sede sedeExcluida = buscarSede(normalizarIdRuta(idExcluir));
            existe = sedeRepository.existePorNombreNormalizadoEnCiudadExcluyendo(
                    nombreNormalizado, idCiudadNormalizado, sedeExcluida.getId());
        }
        return new UnicidadSedeDTO(existe);
    }

    private Sede buscarSede(String idNormalizado) {
        return sedeRepository.findById(idNormalizado)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una sede con el ID " + idNormalizado + "."));
    }

    private Ciudad obtenerCiudad(String idCiudad) {
        return ciudadRepository.findById(idCiudad)
                .orElseThrow(() -> new ValidacionSedeException("La ciudad indicada no existe."));
    }

    private SedeResponseDTO aRespuesta(Sede sede) {
        Ciudad ciudad = sede.getCiudad();
        Pais pais = ciudad.getPais();
        return new SedeResponseDTO(
                sede.getId(),
                sede.getNombre(),
                ciudad.getId(),
                ciudad.getNombre(),
                pais.getNombre());
    }

    private static String normalizarIdRuta(String id) {
        String normalizado = id == null ? "" : id.trim().toUpperCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(normalizado).matches()) {
            throw new RecursoNoEncontradoException(
                    "No existe una sede con el ID " + normalizado + ".");
        }
        return normalizado;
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

    private static boolean esDependenciaDeCompetencias(Throwable excepcion) {
        Throwable actual = excepcion;
        while (actual != null) {
            String detalle = actual.getMessage();
            if (detalle != null
                    && (detalle.contains("competencia_id_sede_fkey")
                    || detalle.contains("competencias asociadas"))) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
