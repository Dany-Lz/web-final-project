package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.AtletaRequestDTO;
import com.danilocs.web_final_project.dto.AtletaRequestDTO.PaisRef;
import com.danilocs.web_final_project.dto.PaginaAtletasDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionAtletaException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.PaisRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AtletaServiceTest {

    @Mock
    private AtletaRepository atletaRepository;

    @Mock
    private PaisRepository paisRepository;

    @Mock
    private ValidadorAtleta validadorAtleta;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private AtletaService atletaService;

    @BeforeEach
    void inyectarEntityManager() {
        ReflectionTestUtils.setField(atletaService, "entityManager", entityManager);
    }

    @Test
    void usaTamanoPorDefectoDeDiez() {
        assertEquals(10, AtletaService.TAMANO_POR_DEFECTO);
    }

    @Test
    void normalizaElTerminoDeBusqueda() {
        assertEquals("%jose%", AtletaService.construirPatron("  JOSÉ  "));
        assertNull(AtletaService.construirPatron("   "));
        assertNull(AtletaService.construirPatron(null));
    }

    @Test
    void armaLaPaginaConLosMetadatos() {
        Atleta atleta = new Atleta();
        Page<Atleta> pagina = new PageImpl<>(List.of(atleta), PageRequest.of(1, 10), 35);
        when(atletaRepository.buscarPaginado(isNull(), eq(PageRequest.of(1, 10)))).thenReturn(pagina);

        PaginaAtletasDTO dto = atletaService.obtenerPagina(1, 10, null);

        assertEquals(1, dto.page());
        assertEquals(10, dto.size());
        assertEquals(35L, dto.totalElements());
        assertEquals(4, dto.totalPages());
        assertEquals(1, dto.content().size());
    }

    @Test
    void normalizaElPatronEnviadoAlRepositorio() {
        when(atletaRepository.buscarPaginado(any(), any()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        atletaService.obtenerPagina(0, 10, "  José  ");

        org.mockito.Mockito.verify(atletaRepository).buscarPaginado(eq("%jose%"), eq(PageRequest.of(0, 10)));
    }

    @Test
    void paginaFueraDeRangoDevuelveVacioConTotales() {
        Page<Atleta> pagina = new PageImpl<>(List.of(), PageRequest.of(5, 10), 12);
        when(atletaRepository.buscarPaginado(isNull(), eq(PageRequest.of(5, 10)))).thenReturn(pagina);

        PaginaAtletasDTO dto = atletaService.obtenerPagina(5, 10, null);

        assertTrue(dto.content().isEmpty());
        assertEquals(12L, dto.totalElements());
        assertEquals(2, dto.totalPages());
    }

    @Test
    void sinResultadosDevuelveTotalesEnCero() {
        when(atletaRepository.buscarPaginado(isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        PaginaAtletasDTO dto = atletaService.obtenerPagina(0, 10, null);

        assertTrue(dto.content().isEmpty());
        assertEquals(0L, dto.totalElements());
        assertEquals(0, dto.totalPages());
    }

    @Test
    void paginaNegativaEsInvalida() {
        assertThrows(ParametrosInvalidosException.class, () -> atletaService.obtenerPagina(-1, 10, null));
        verifyNoInteractions(atletaRepository);
    }

    @Test
    void tamanoFueraDeRangoEsInvalido() {
        assertThrows(ParametrosInvalidosException.class, () -> atletaService.obtenerPagina(0, 0, null));
        assertThrows(ParametrosInvalidosException.class, () -> atletaService.obtenerPagina(0, 101, null));
        verifyNoInteractions(atletaRepository);
    }

    private AtletaRequestDTO dtoValido() {
        return new AtletaRequestDTO(
                "90010112345", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", "5551234567", "Amateur", new PaisRef("CU"));
    }

    private Pais paisCuba() {
        return new Pais("CU", "Cuba");
    }

    private Atleta atletaExistente() {
        return new Atleta("90010112345", "Viejo", "Anterior", LocalDate.of(1980, 1, 1),
                "M", "5550000000", "Principiante", paisCuba());
    }

    @Test
    void crearValidoPersisteElAtleta() {
        AtletaRequestDTO dto = dtoValido();
        when(validadorAtleta.validarAlta(dto)).thenReturn(dto);
        when(atletaRepository.existsById("90010112345")).thenReturn(false);
        when(paisRepository.findById("CU")).thenReturn(Optional.of(paisCuba()));

        Atleta creado = atletaService.crear(dto);

        verify(entityManager).persist(creado);
        assertEquals("90010112345", creado.getNumId());
        assertEquals("Ana", creado.getNombre());
        assertEquals("Pérez", creado.getApellidos());
        assertEquals("CU", creado.getPais().getId());
    }

    @Test
    void crearConIdDuplicadoRechazaSinPersistir() {
        AtletaRequestDTO dto = dtoValido();
        when(validadorAtleta.validarAlta(dto)).thenReturn(dto);
        when(atletaRepository.existsById("90010112345")).thenReturn(true);

        assertThrows(ValidacionAtletaException.class, () -> atletaService.crear(dto));

        verify(entityManager, never()).persist(any());
        verify(paisRepository, never()).findById(any());
    }

    @Test
    void crearConPaisInexistenteRechazaSinPersistir() {
        AtletaRequestDTO dto = dtoValido();
        when(validadorAtleta.validarAlta(dto)).thenReturn(dto);
        when(atletaRepository.existsById("90010112345")).thenReturn(false);
        when(paisRepository.findById("CU")).thenReturn(Optional.empty());

        assertThrows(ValidacionAtletaException.class, () -> atletaService.crear(dto));

        verify(entityManager, never()).persist(any());
    }

    @Test
    void actualizarConIdInexistenteLanzaNoEncontrado() {
        AtletaRequestDTO dto = dtoValido();
        when(atletaRepository.findById("90010112345")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> atletaService.actualizar("90010112345", dto));
    }

    @Test
    void actualizarUsaElIdDeRutaEIgnoraElNumIdDelBody() {
        AtletaRequestDTO body = new AtletaRequestDTO(
                "11111111111", "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", "5551234567", "Amateur", new PaisRef("CU"));
        Atleta existente = atletaExistente();
        when(atletaRepository.findById("90010112345")).thenReturn(Optional.of(existente));
        when(validadorAtleta.validarEdicion(body)).thenReturn(body);
        when(paisRepository.findById("CU")).thenReturn(Optional.of(paisCuba()));

        Atleta actualizado = atletaService.actualizar("90010112345", body);

        assertEquals("90010112345", actualizado.getNumId());
        assertEquals("Ana", actualizado.getNombre());
        assertEquals("Pérez", actualizado.getApellidos());
        assertEquals("M", actualizado.getSexo());
        assertEquals("5551234567", actualizado.getContacto());
        assertEquals("Amateur", actualizado.getCategoria());
        verify(atletaRepository, never()).save(any());
    }
}
