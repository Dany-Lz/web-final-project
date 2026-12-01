package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CiudadRequestDTO;
import com.danilocs.web_final_project.dto.CiudadResponseDTO;
import com.danilocs.web_final_project.dto.PaginaCiudadesDTO;
import com.danilocs.web_final_project.dto.UnicidadCiudadDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionCiudadException;
import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.CiudadRepository;
import com.danilocs.web_final_project.repository.PaisRepository;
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
public class CiudadService {

    public static final int TAMANO_POR_DEFECTO = 10;
    public static final int TAMANO_MAXIMO = 100;
    public static final String MENSAJE_PARAMETROS_INVALIDOS =
            "Los parámetros de paginación no son válidos.";
    public static final String MENSAJE_DEPENDENCIA_SEDES =
            "No se puede eliminar la ciudad porque tiene sedes asociadas.";

    private static final Pattern ID_PATTERN = Pattern.compile("^[A-Z]{3,5}$");

    private final CiudadRepository ciudadRepository;
    private final PaisRepository paisRepository;
    private final ValidadorCiudad validadorCiudad;

    @PersistenceContext
    private EntityManager entityManager;

    public CiudadService(CiudadRepository ciudadRepository, PaisRepository paisRepository,
                         ValidadorCiudad validadorCiudad) {
        this.ciudadRepository = ciudadRepository;
        this.paisRepository = paisRepository;
        this.validadorCiudad = validadorCiudad;
    }

    @Transactional(readOnly = true)
    public PaginaCiudadesDTO obtenerPagina(String pageParam, String sizeParam, String busqueda) {
        int page = interpretarEntero(pageParam, 0);
        int size = interpretarEntero(sizeParam, TAMANO_POR_DEFECTO);
        if (page < 0 || size < 1 || size > TAMANO_MAXIMO) {
            throw new ParametrosInvalidosException(MENSAJE_PARAMETROS_INVALIDOS);
        }

        Page<Ciudad> pagina = ciudadRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron(busqueda),
                PageRequest.of(page, size));

        List<CiudadResponseDTO> contenido = pagina.getContent().stream()
                .map(this::aRespuesta)
                .toList();

        return new PaginaCiudadesDTO(
                contenido,
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }

    @Transactional(readOnly = true)
    public CiudadResponseDTO obtener(String id) {
        return aRespuesta(buscarCiudad(normalizarIdRuta(id)));
    }

    @Transactional
    public CiudadResponseDTO crear(CiudadRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionCiudadException(ValidadorCiudad.MENSAJE_SOLICITUD_INVALIDA);
        }
        String id = validadorCiudad.validarId(dto.id());
        if (ciudadRepository.existsById(id)) {
            throw new ValidacionCiudadException("Ya existe una ciudad con el ID " + id + ".");
        }
        String nombre = validadorCiudad.validarNombre(dto.nombre());
        Pais pais = obtenerPais(validadorCiudad.validarPais(dto.idPais()));
        if (ciudadRepository.existePorNombreNormalizadoEnPais(nombre, pais.getId())) {
            throw new ValidacionCiudadException(
                    "Ya existe una ciudad con ese nombre en el país seleccionado.");
        }

        Ciudad ciudad = new Ciudad(id, nombre, pais);
        entityManager.persist(ciudad);
        return aRespuesta(ciudad);
    }

    @Transactional
    public CiudadResponseDTO actualizar(String id, CiudadRequestDTO dto) {
        Ciudad ciudad = buscarCiudad(normalizarIdRuta(id));
        if (dto == null) {
            throw new ValidacionCiudadException(ValidadorCiudad.MENSAJE_SOLICITUD_INVALIDA);
        }
        String nombre = validadorCiudad.validarNombre(dto.nombre());
        Pais pais = obtenerPais(validadorCiudad.validarPais(dto.idPais()));
        if (ciudadRepository.existePorNombreNormalizadoEnPaisExcluyendo(
                nombre, pais.getId(), ciudad.getId())) {
            throw new ValidacionCiudadException(
                    "Ya existe una ciudad con ese nombre en el país seleccionado.");
        }

        ciudad.setNombre(nombre);
        ciudad.setPais(pais);
        return aRespuesta(ciudad);
    }

    @Transactional
    public void eliminar(String id) {
        Ciudad ciudad = buscarCiudad(normalizarIdRuta(id));
        try {
            ciudadRepository.delete(ciudad);
            ciudadRepository.flush();
        } catch (RuntimeException excepcion) {
            if (esDependenciaDeSedes(excepcion)) {
                throw new ValidacionCiudadException(MENSAJE_DEPENDENCIA_SEDES);
            }
            throw excepcion;
        }
    }

    @Transactional(readOnly = true)
    public UnicidadCiudadDTO verificarUnicidad(String nombre, String idPais, String idExcluir) {
        String nombreNormalizado = validadorCiudad.validarNombre(nombre);
        Pais pais = obtenerPais(validadorCiudad.validarPais(idPais));

        boolean existe;
        if (idExcluir == null || idExcluir.isBlank()) {
            existe = ciudadRepository.existePorNombreNormalizadoEnPais(
                    nombreNormalizado, pais.getId());
        } else {
            String idExcluirNormalizado = normalizarIdRuta(idExcluir);
            if (!ciudadRepository.existsById(idExcluirNormalizado)) {
                throw new RecursoNoEncontradoException(
                        "No existe una ciudad con el ID " + idExcluirNormalizado + ".");
            }
            existe = ciudadRepository.existePorNombreNormalizadoEnPaisExcluyendo(
                    nombreNormalizado, pais.getId(), idExcluirNormalizado);
        }
        return new UnicidadCiudadDTO(existe);
    }

    private Ciudad buscarCiudad(String idNormalizado) {
        return ciudadRepository.findById(idNormalizado)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una ciudad con el ID " + idNormalizado + "."));
    }

    private Pais obtenerPais(String idPais) {
        return paisRepository.findById(idPais)
                .orElseThrow(() -> new ValidacionCiudadException("El país indicado no existe."));
    }

    private CiudadResponseDTO aRespuesta(Ciudad ciudad) {
        Pais pais = ciudad.getPais();
        return new CiudadResponseDTO(
                ciudad.getId(),
                ciudad.getNombre(),
                pais.getId(),
                pais.getNombre());
    }

    private static String normalizarIdRuta(String id) {
        String normalizado = id == null ? "" : id.trim().toUpperCase(Locale.ROOT);
        if (!ID_PATTERN.matcher(normalizado).matches()) {
            throw new RecursoNoEncontradoException(
                    "No existe una ciudad con el ID " + normalizado + ".");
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

    private static boolean esDependenciaDeSedes(Throwable excepcion) {
        Throwable actual = excepcion;
        while (actual != null) {
            String detalle = actual.getMessage();
            if (detalle != null
                    && (detalle.contains("sede_id_ciudad_fkey")
                    || detalle.contains("sedes asociadas"))) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
