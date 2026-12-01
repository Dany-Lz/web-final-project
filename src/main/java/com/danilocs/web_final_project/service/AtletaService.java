package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.AtletaRequestDTO;
import com.danilocs.web_final_project.dto.PaginaAtletasDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionAtletaException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.PaisRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AtletaService {

    public static final int TAMANO_POR_DEFECTO = 10;
    public static final int TAMANO_MAXIMO = 100;

    private final AtletaRepository atletaRepository;
    private final PaisRepository paisRepository;
    private final ValidadorAtleta validadorAtleta;

    @PersistenceContext
    private EntityManager entityManager;

    public AtletaService(AtletaRepository atletaRepository, PaisRepository paisRepository,
                         ValidadorAtleta validadorAtleta) {
        this.atletaRepository = atletaRepository;
        this.paisRepository = paisRepository;
        this.validadorAtleta = validadorAtleta;
    }

    public PaginaAtletasDTO obtenerPagina(int page, int size, String busqueda) {
        if (page < 0) {
            throw new ParametrosInvalidosException("El número de página no puede ser negativo.");
        }
        if (size < 1 || size > TAMANO_MAXIMO) {
            throw new ParametrosInvalidosException("El tamaño de página debe estar entre 1 y 100.");
        }

        Page<Atleta> pagina = atletaRepository.buscarPaginado(construirPatron(busqueda), PageRequest.of(page, size));

        return new PaginaAtletasDTO(
                pagina.getContent(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }

    @Transactional
    public Atleta crear(AtletaRequestDTO dto) {
        AtletaRequestDTO datos = validadorAtleta.validarAlta(dto);
        if (atletaRepository.existsById(datos.numId())) {
            throw new ValidacionAtletaException("Ya existe un atleta con el ID " + datos.numId() + ".");
        }
        Pais pais = obtenerPais(datos);
        Atleta atleta = new Atleta(
                datos.numId(),
                datos.nombre(),
                datos.apellidos(),
                datos.fechaNacimiento(),
                datos.sexo(),
                datos.contacto(),
                datos.categoria(),
                pais);
        entityManager.persist(atleta);
        return atleta;
    }

    @Transactional
    public Atleta actualizar(String id, AtletaRequestDTO dto) {
        Atleta atleta = atletaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un atleta con el ID " + id + "."));
        AtletaRequestDTO datos = validadorAtleta.validarEdicion(dto);
        Pais pais = obtenerPais(datos);
        atleta.setNombre(datos.nombre());
        atleta.setApellidos(datos.apellidos());
        atleta.setFechaNacimiento(datos.fechaNacimiento());
        atleta.setSexo(datos.sexo());
        atleta.setContacto(datos.contacto());
        atleta.setCategoria(datos.categoria());
        atleta.setPais(pais);
        return atleta;
    }

    private Pais obtenerPais(AtletaRequestDTO datos) {
        return paisRepository.findById(datos.pais().id())
                .orElseThrow(() -> new ValidacionAtletaException("El país seleccionado no existe."));
    }

    static String construirPatron(String busqueda) {
        return BusquedaNormalizada.construirPatron(busqueda);
    }
}
