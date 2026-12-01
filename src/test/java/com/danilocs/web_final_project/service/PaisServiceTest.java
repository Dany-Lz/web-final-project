package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.PaisRequestDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionPaisException;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.PaisRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaisServiceTest {

    @Mock
    private PaisRepository paisRepository;

    @Spy
    private ValidadorPais validadorPais;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private PaisService paisService;

    @BeforeEach
    void inyectarEntityManager() {
        ReflectionTestUtils.setField(paisService, "entityManager", entityManager);
    }

    @Test
    void listaOrdenadoPorNombre() {
        List<Pais> paises = List.of(new Pais("CUB", "Cuba"), new Pais("ESP", "España"));
        when(paisRepository.findAllByOrderByNombreAsc()).thenReturn(paises);

        assertEquals(paises, paisService.listar());
    }

    @Test
    void obtenerExistenteDevuelveElPais() {
        Pais pais = new Pais("CUB", "Cuba");
        when(paisRepository.findById("CUB")).thenReturn(Optional.of(pais));

        assertEquals(pais, paisService.obtener("CUB"));
    }

    @Test
    void obtenerInexistenteLanzaNoEncontrado() {
        when(paisRepository.findById("ZZZ")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> paisService.obtener("ZZZ"));
    }

    @Test
    void crearValidoNormalizaYPersiste() {
        when(paisRepository.existsById("CUB")).thenReturn(false);
        when(paisRepository.existePorNombreNormalizado("Cuba")).thenReturn(false);

        Pais creado = paisService.crear(new PaisRequestDTO("  cub  ", "  Cuba  "));

        assertEquals("CUB", creado.getId());
        assertEquals("Cuba", creado.getNombre());
        verify(entityManager).persist(creado);
    }

    @Test
    void crearConIdDuplicadoRechazaAntesDeValidarElNombre() {
        when(paisRepository.existsById("CUB")).thenReturn(true);

        ValidacionPaisException ex = assertThrows(ValidacionPaisException.class,
                () -> paisService.crear(new PaisRequestDTO("CUB", "Otra Cuba")));

        assertEquals("Ya existe un país con el ID CUB.", ex.getMessage());
        verify(paisRepository, never()).existePorNombreNormalizado(any());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConNombreDuplicadoRechazaSinPersistir() {
        when(paisRepository.existsById("CUB")).thenReturn(false);
        when(paisRepository.existePorNombreNormalizado("Cuba")).thenReturn(true);

        ValidacionPaisException ex = assertThrows(ValidacionPaisException.class,
                () -> paisService.crear(new PaisRequestDTO("CUB", "Cuba")));

        assertEquals("Ya existe un país con ese nombre.", ex.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConIdInvalidoNoTocaElRepositorio() {
        assertThrows(ValidacionPaisException.class,
                () -> paisService.crear(new PaisRequestDTO("CU", "Cuba")));

        verifyNoInteractions(paisRepository);
    }

    @Test
    void crearConNombreInvalidoNoPersiste() {
        when(paisRepository.existsById("CUB")).thenReturn(false);

        assertThrows(ValidacionPaisException.class,
                () -> paisService.crear(new PaisRequestDTO("CUB", "C")));

        verify(entityManager, never()).persist(any());
    }

    @Test
    void actualizarInexistenteLanzaNoEncontrado() {
        when(paisRepository.findById("CUB")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> paisService.actualizar("CUB", new PaisRequestDTO("OTR", "Cuba")));
    }

    @Test
    void actualizarUsaElIdDeRutaEIgnoraElIdDelBody() {
        Pais existente = new Pais("CUB", "Cuba");
        when(paisRepository.findById("CUB")).thenReturn(Optional.of(existente));
        when(paisRepository.existePorNombreNormalizadoExcluyendo("Cuba", "CUB")).thenReturn(false);

        Pais actualizado = paisService.actualizar("CUB", new PaisRequestDTO("XXX", "  Cuba  "));

        assertEquals("CUB", actualizado.getId());
        assertEquals("Cuba", actualizado.getNombre());
        verify(paisRepository).existePorNombreNormalizadoExcluyendo("Cuba", "CUB");
    }

    @Test
    void actualizarNoValidaElFormatoDelIdDelBody() {
        Pais existente = new Pais("CUB", "Cuba");
        when(paisRepository.findById("CUB")).thenReturn(Optional.of(existente));
        when(paisRepository.existePorNombreNormalizadoExcluyendo("Cuba", "CUB")).thenReturn(false);

        Pais actualizado = paisService.actualizar("CUB", new PaisRequestDTO("1", "Cuba"));

        assertEquals("CUB", actualizado.getId());
    }

    @Test
    void actualizarConNombreDuplicadoNoModificaElRegistro() {
        Pais existente = new Pais("CUB", "Cuba");
        when(paisRepository.findById("CUB")).thenReturn(Optional.of(existente));
        when(paisRepository.existePorNombreNormalizadoExcluyendo("España", "CUB")).thenReturn(true);

        assertThrows(ValidacionPaisException.class,
                () -> paisService.actualizar("CUB", new PaisRequestDTO("XXX", "España")));

        assertEquals("Cuba", existente.getNombre());
    }

    @Test
    void eliminarInexistenteLanzaNoEncontrado() {
        when(paisRepository.findById("ZZZ")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> paisService.eliminar("ZZZ"));
    }

    @Test
    void eliminarSinDependenciasBorraElPais() {
        Pais pais = new Pais("QAA", "Q Pais Borrable");
        when(paisRepository.findById("QAA")).thenReturn(Optional.of(pais));

        paisService.eliminar("QAA");

        verify(paisRepository).delete(pais);
        verify(paisRepository).flush();
    }

    @Test
    void eliminarConAtletasTraduceElMensajeDelTrigger() {
        Pais pais = new Pais("CUB", "Cuba");
        when(paisRepository.findById("CUB")).thenReturn(Optional.of(pais));
        doThrow(new DataIntegrityViolationException(
                "ERROR: No se puede eliminar el país porque tiene atletas asociados."))
                .when(paisRepository).flush();

        ValidacionPaisException ex = assertThrows(ValidacionPaisException.class,
                () -> paisService.eliminar("CUB"));

        assertEquals(PaisService.MENSAJE_DEPENDENCIA_ATLETAS, ex.getMessage());
    }

    @Test
    void eliminarConCiudadesTraduceElMensajeDelTrigger() {
        Pais pais = new Pais("QAB", "Q Pais ConCiudades");
        when(paisRepository.findById("QAB")).thenReturn(Optional.of(pais));
        doThrow(new DataIntegrityViolationException(
                "ERROR: No se puede eliminar el país porque tiene ciudades asociadas."))
                .when(paisRepository).flush();

        ValidacionPaisException ex = assertThrows(ValidacionPaisException.class,
                () -> paisService.eliminar("QAB"));

        assertEquals(PaisService.MENSAJE_DEPENDENCIA_CIUDADES, ex.getMessage());
    }

    @Test
    void eliminarConAtletasYCiudadesPrevaleceElMensajeDeAtletas() {
        Pais pais = new Pais("QAC", "Q Pais ConAmbas");
        when(paisRepository.findById("QAC")).thenReturn(Optional.of(pais));
        doThrow(new RuntimeException(new DataIntegrityViolationException(
                "ERROR: No se puede eliminar el país porque tiene atletas asociados.")))
                .when(paisRepository).flush();

        ValidacionPaisException ex = assertThrows(ValidacionPaisException.class,
                () -> paisService.eliminar("QAC"));

        assertEquals(PaisService.MENSAJE_DEPENDENCIA_ATLETAS, ex.getMessage());
    }
}
