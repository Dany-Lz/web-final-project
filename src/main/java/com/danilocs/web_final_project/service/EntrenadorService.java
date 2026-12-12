package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.EntrenadorRequestDTO;
import com.danilocs.web_final_project.dto.EntrenadorResponseDTO;
import com.danilocs.web_final_project.dto.PaginaEntrenadoresDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionEntrenadorException;
import com.danilocs.web_final_project.model.Entrenador;
import com.danilocs.web_final_project.repository.EntrenadorRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class EntrenadorService {

    public static final int TAMANO_POR_DEFECTO = 10;
    public static final int TAMANO_MAXIMO = 100;
    public static final String MENSAJE_PARAMETROS_INVALIDOS =
            "Los parámetros de paginación no son válidos.";

    private static final Pattern CI_PATTERN = Pattern.compile("^[0-9]{11}$");

    private final EntrenadorRepository entrenadorRepository;
    private final ValidadorEntrenador validadorEntrenador;

    @PersistenceContext
    private EntityManager entityManager;

    public EntrenadorService(EntrenadorRepository entrenadorRepository,
                             ValidadorEntrenador validadorEntrenador) {
        this.entrenadorRepository = entrenadorRepository;
        this.validadorEntrenador = validadorEntrenador;
    }

    @Transactional(readOnly = true)
    public PaginaEntrenadoresDTO obtenerPagina(String pageParam, String sizeParam, String busqueda) {
        int page = interpretarEntero(pageParam, 0);
        int size = interpretarEntero(sizeParam, TAMANO_POR_DEFECTO);
        if (page < 0 || size < 1 || size > TAMANO_MAXIMO) {
            throw new ParametrosInvalidosException(MENSAJE_PARAMETROS_INVALIDOS);
        }

        Page<Entrenador> pagina = entrenadorRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron(busqueda),
                PageRequest.of(page, size));

        List<EntrenadorResponseDTO> contenido = pagina.getContent().stream()
                .map(this::aRespuesta)
                .toList();

        return new PaginaEntrenadoresDTO(
                contenido,
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }

    @Transactional(readOnly = true)
    public EntrenadorResponseDTO obtener(String ci) {
        return aRespuesta(buscarEntrenador(normalizarCiRuta(ci)));
    }

    @Transactional
    public EntrenadorResponseDTO crear(EntrenadorRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionEntrenadorException(ValidadorEntrenador.MENSAJE_SOLICITUD_INVALIDA);
        }
        String ci = validadorEntrenador.validarCi(dto.ci());
        if (entrenadorRepository.existsById(ci)) {
            throw new ValidacionEntrenadorException(
                    "Ya existe un entrenador con el CI " + ci + ".");
        }
        String nombre = validadorEntrenador.validarNombre(dto.nombre());
        String apellidos = validadorEntrenador.validarApellidos(dto.apellidos());
        String direccion = validadorEntrenador.validarDireccion(dto.direccion());

        Entrenador entrenador = new Entrenador(ci, nombre, apellidos, direccion);
        entityManager.persist(entrenador);
        return aRespuesta(entrenador);
    }

    @Transactional
    public EntrenadorResponseDTO actualizar(String ci, EntrenadorRequestDTO dto) {
        Entrenador entrenador = buscarEntrenador(normalizarCiRuta(ci));
        if (dto == null) {
            throw new ValidacionEntrenadorException(ValidadorEntrenador.MENSAJE_SOLICITUD_INVALIDA);
        }
        String nombre = validadorEntrenador.validarNombre(dto.nombre());
        String apellidos = validadorEntrenador.validarApellidos(dto.apellidos());
        String direccion = validadorEntrenador.validarDireccion(dto.direccion());

        entrenador.setNombre(nombre);
        entrenador.setApellidos(apellidos);
        entrenador.setDireccion(direccion);
        return aRespuesta(entrenador);
    }

    @Transactional
    public void eliminar(String ci) {
        Entrenador entrenador = buscarEntrenador(normalizarCiRuta(ci));
        entrenadorRepository.desasignarInscripciones(entrenador.getCi());
        entrenadorRepository.delete(entrenador);
        entrenadorRepository.flush();
    }

    private Entrenador buscarEntrenador(String ciNormalizado) {
        return entrenadorRepository.findById(ciNormalizado)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un entrenador con el CI " + ciNormalizado + "."));
    }

    private EntrenadorResponseDTO aRespuesta(Entrenador entrenador) {
        return new EntrenadorResponseDTO(
                entrenador.getCi(),
                entrenador.getNombre(),
                entrenador.getApellidos(),
                entrenador.getDireccion(),
                entrenadorRepository.contarInscripciones(entrenador.getCi()));
    }

    private static String normalizarCiRuta(String ci) {
        String normalizado = ci == null ? "" : ci.trim();
        if (!CI_PATTERN.matcher(normalizado).matches()) {
            throw new RecursoNoEncontradoException(
                    "No existe un entrenador con el CI " + normalizado + ".");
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
}
