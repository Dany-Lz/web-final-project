package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.PaisRequestDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionPaisException;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.PaisRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaisService {

    public static final String MENSAJE_DEPENDENCIA_ATLETAS =
            "No se puede eliminar el país porque tiene atletas asociados.";
    public static final String MENSAJE_DEPENDENCIA_CIUDADES =
            "No se puede eliminar el país porque tiene ciudades asociadas.";

    private final PaisRepository paisRepository;
    private final ValidadorPais validadorPais;

    @PersistenceContext
    private EntityManager entityManager;

    public PaisService(PaisRepository paisRepository, ValidadorPais validadorPais) {
        this.paisRepository = paisRepository;
        this.validadorPais = validadorPais;
    }

    @Transactional(readOnly = true)
    public List<Pais> listar() {
        return paisRepository.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public Pais obtener(String id) {
        return paisRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un país con el ID " + id + "."));
    }

    @Transactional
    public Pais crear(PaisRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionPaisException("Los datos del país son obligatorios.");
        }
        String id = validadorPais.validarId(dto.id());
        if (paisRepository.existsById(id)) {
            throw new ValidacionPaisException("Ya existe un país con el ID " + id + ".");
        }
        String nombre = validadorPais.validarNombre(dto.nombre());
        if (paisRepository.existePorNombreNormalizado(nombre)) {
            throw new ValidacionPaisException("Ya existe un país con ese nombre.");
        }
        Pais pais = new Pais(id, nombre);
        entityManager.persist(pais);
        return pais;
    }

    @Transactional
    public Pais actualizar(String id, PaisRequestDTO dto) {
        Pais pais = paisRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un país con el ID " + id + "."));
        if (dto == null) {
            throw new ValidacionPaisException("Los datos del país son obligatorios.");
        }
        String nombre = validadorPais.validarNombre(dto.nombre());
        if (paisRepository.existePorNombreNormalizadoExcluyendo(nombre, id)) {
            throw new ValidacionPaisException("Ya existe un país con ese nombre.");
        }
        pais.setNombre(nombre);
        return pais;
    }

    @Transactional
    public void eliminar(String id) {
        Pais pais = paisRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un país con el ID " + id + "."));
        try {
            paisRepository.delete(pais);
            paisRepository.flush();
        } catch (RuntimeException excepcion) {
            String mensaje = mensajeDeDependencia(excepcion);
            if (mensaje != null) {
                throw new ValidacionPaisException(mensaje);
            }
            throw excepcion;
        }
    }

    private String mensajeDeDependencia(Throwable excepcion) {
        Throwable actual = excepcion;
        while (actual != null) {
            String detalle = actual.getMessage();
            if (detalle != null) {
                if (detalle.contains("atletas asociados")) {
                    return MENSAJE_DEPENDENCIA_ATLETAS;
                }
                if (detalle.contains("ciudades asociadas")) {
                    return MENSAJE_DEPENDENCIA_CIUDADES;
                }
            }
            actual = actual.getCause();
        }
        return null;
    }
}
