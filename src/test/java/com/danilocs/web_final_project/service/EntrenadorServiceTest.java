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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntrenadorServiceTest {

    @Mock
    private EntrenadorRepository entrenadorRepository;

    @Spy
    private ValidadorEntrenador validadorEntrenador;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private EntrenadorService entrenadorService;

    @BeforeEach
    void inyectarEntityManager() {
        ReflectionTestUtils.setField(entrenadorService, "entityManager", entityManager);
    }

    private Entrenador entrenador(String ci, String nombre, String apellidos) {
        return new Entrenador(ci, nombre, apellidos, null);
    }

    private Page<Entrenador> pagina(List<Entrenador> contenido, int page, int size, long total) {
        return new PageImpl<>(contenido, PageRequest.of(page, size), total);
    }

    @Test
    void usaValoresPorDefectoDePaginaYBusqueda() {
        assertEquals(10, EntrenadorService.TAMANO_POR_DEFECTO);
        assertEquals(100, EntrenadorService.TAMANO_MAXIMO);
        when(entrenadorRepository.buscarPaginado(isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(pagina(List.of(), 0, 10, 0));

        PaginaEntrenadoresDTO dto = entrenadorService.obtenerPagina("", "  ", null);

        assertEquals(0, dto.page());
        assertEquals(10, dto.size());
        assertEquals(0L, dto.totalElements());
        assertTrue(dto.content().isEmpty());
        verify(entrenadorRepository).buscarPaginado(isNull(), eq(PageRequest.of(0, 10)));
    }

    @Test
    void delegaPaginaTamanoYPatronNormalizado() {
        when(entrenadorRepository.buscarPaginado(eq("%munoz%"), eq(PageRequest.of(2, 5))))
                .thenReturn(pagina(List.of(), 2, 5, 0));

        entrenadorService.obtenerPagina("2", "5", "  Muñoz  ");

        verify(entrenadorRepository).buscarPaginado(eq("%munoz%"), eq(PageRequest.of(2, 5)));
    }

    @Test
    void parametrosDePaginacionInvalidosLanzanMensajeExacto() {
        String mensaje = "Los parámetros de paginación no son válidos.";

        assertEquals(mensaje, assertThrowsParametrosInvalidos("-1", "10"));
        assertEquals(mensaje, assertThrowsParametrosInvalidos("abc", "10"));
        assertEquals(mensaje, assertThrowsParametrosInvalidos("0", "0"));
        assertEquals(mensaje, assertThrowsParametrosInvalidos("0", "101"));
        assertEquals(mensaje, assertThrowsParametrosInvalidos("0", "x"));

        verifyNoInteractions(entrenadorRepository);
    }

    private String assertThrowsParametrosInvalidos(String page, String size) {
        return org.junit.jupiter.api.Assertions.assertThrows(ParametrosInvalidosException.class,
                () -> entrenadorService.obtenerPagina(page, size, null)).getMessage();
    }

    @Test
    void paginaFueraDeRangoDevuelveVacioConTotalesReales() {
        when(entrenadorRepository.buscarPaginado(isNull(), eq(PageRequest.of(5, 10))))
                .thenReturn(pagina(List.of(), 5, 10, 12));

        PaginaEntrenadoresDTO dto = entrenadorService.obtenerPagina("5", "10", null);

        assertTrue(dto.content().isEmpty());
        assertEquals(12L, dto.totalElements());
        assertEquals(2, dto.totalPages());
    }

    @Test
    void mapeaContenidoConInscripcionesAsociadas() {
        Entrenador ana = entrenador("75031000001", "Ana", "Pérez");
        Entrenador luis = entrenador("80122500002", "Luis", "Gómez");
        when(entrenadorRepository.buscarPaginado(isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(pagina(List.of(ana, luis), 0, 10, 2));
        when(entrenadorRepository.contarInscripciones("75031000001")).thenReturn(2L);
        when(entrenadorRepository.contarInscripciones("80122500002")).thenReturn(0L);

        PaginaEntrenadoresDTO dto = entrenadorService.obtenerPagina(null, null, null);

        assertEquals(2, dto.content().size());
        assertEquals(new EntrenadorResponseDTO(
                "75031000001", "Ana", "Pérez", null, 2L), dto.content().get(0));
        assertEquals(0L, dto.content().get(1).inscripcionesAsociadas());
    }

    @Test
    void consultaNormalizaElCiYDevuelveElConteo() {
        Entrenador ana = entrenador("75031000001", "Ana", "Pérez");
        when(entrenadorRepository.findById("75031000001")).thenReturn(Optional.of(ana));
        when(entrenadorRepository.contarInscripciones("75031000001")).thenReturn(3L);

        EntrenadorResponseDTO dto = entrenadorService.obtener(" 75031000001 ");

        assertEquals("75031000001", dto.ci());
        assertEquals("Ana", dto.nombre());
        assertEquals("Pérez", dto.apellidos());
        assertEquals(3L, dto.inscripcionesAsociadas());
        verify(entrenadorRepository).findById("75031000001");
    }

    @Test
    void consultaInexistenteLanza404() {
        when(entrenadorRepository.findById("75031000001")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = org.junit.jupiter.api.Assertions.assertThrows(
                RecursoNoEncontradoException.class, () -> entrenadorService.obtener("75031000001"));

        assertEquals("No existe un entrenador con el CI 75031000001.", excepcion.getMessage());
    }

    @Test
    void consultaConCiMalformadoLanza404SinConsultarElRepositorio() {
        RecursoNoEncontradoException excepcion = org.junit.jupiter.api.Assertions.assertThrows(
                RecursoNoEncontradoException.class, () -> entrenadorService.obtener(" 123 "));

        assertEquals("No existe un entrenador con el CI 123.", excepcion.getMessage());
        verifyNoInteractions(entrenadorRepository);
    }

    @Test
    void crearEntrenadorValidoNormalizaYPersiste() {
        when(entrenadorRepository.existsById("75031000001")).thenReturn(false);
        when(entrenadorRepository.contarInscripciones("75031000001")).thenReturn(0L);

        EntrenadorResponseDTO dto = entrenadorService.crear(new EntrenadorRequestDTO(
                " 75031000001 ", "  Ana   María ", "  Pérez  Gómez ", "  Calle 1 "));

        assertEquals("75031000001", dto.ci());
        assertEquals("Ana María", dto.nombre());
        assertEquals("Pérez Gómez", dto.apellidos());
        assertEquals("Calle 1", dto.direccion());
        assertEquals(0L, dto.inscripcionesAsociadas());

        ArgumentCaptor<Entrenador> captor = ArgumentCaptor.forClass(Entrenador.class);
        verify(entityManager).persist(captor.capture());
        assertEquals("Ana María", captor.getValue().getNombre());
        assertEquals("Pérez Gómez", captor.getValue().getApellidos());
    }

    @Test
    void crearConCiDuplicadoLanzaMensajeAntesDeValidarElNombre() {
        when(entrenadorRepository.existsById("75031000001")).thenReturn(true);

        ValidacionEntrenadorException excepcion = assertThrows(ValidacionEntrenadorException.class,
                () -> entrenadorService.crear(new EntrenadorRequestDTO(
                        "75031000001", "", "", null)));

        assertEquals("Ya existe un entrenador con el CI 75031000001.", excepcion.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConCuerpoNuloLanza400SinConsultarElRepositorio() {
        ValidacionEntrenadorException excepcion = assertThrows(ValidacionEntrenadorException.class,
                () -> entrenadorService.crear(null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
        verifyNoInteractions(entrenadorRepository);
    }

    @Test
    void crearConNombreInvalidoFallaAntesDeValidarApellidos() {
        when(entrenadorRepository.existsById("75031000001")).thenReturn(false);

        ValidacionEntrenadorException excepcion = assertThrows(ValidacionEntrenadorException.class,
                () -> entrenadorService.crear(new EntrenadorRequestDTO(
                        "75031000001", "", "", null)));

        assertEquals("El nombre del entrenador es obligatorio.", excepcion.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConDireccionLargaFallaSinPersistir() {
        when(entrenadorRepository.existsById("75031000001")).thenReturn(false);

        ValidacionEntrenadorException excepcion = assertThrows(ValidacionEntrenadorException.class,
                () -> entrenadorService.crear(new EntrenadorRequestDTO(
                        "75031000001", "Ana", "Pérez", "a".repeat(201))));

        assertEquals("La dirección no puede superar los 200 caracteres.", excepcion.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConDireccionVaciaLaGuardaComoAusente() {
        when(entrenadorRepository.existsById("75031000001")).thenReturn(false);
        when(entrenadorRepository.contarInscripciones("75031000001")).thenReturn(0L);

        EntrenadorResponseDTO dto = entrenadorService.crear(new EntrenadorRequestDTO(
                "75031000001", "Ana", "Pérez", "   "));

        assertNull(dto.direccion());
        ArgumentCaptor<Entrenador> captor = ArgumentCaptor.forClass(Entrenador.class);
        verify(entityManager).persist(captor.capture());
        assertNull(captor.getValue().getDireccion());
    }

    @Test
    void actualizarCambiaLosCamposEIgnoraElCiDelCuerpo() {
        Entrenador existente = entrenador("75031000001", "Ana", "Pérez");
        when(entrenadorRepository.findById("75031000001")).thenReturn(Optional.of(existente));
        when(entrenadorRepository.contarInscripciones("75031000001")).thenReturn(2L);

        EntrenadorResponseDTO dto = entrenadorService.actualizar(" 75031000001 ",
                new EntrenadorRequestDTO("999", "  Luis   Alberto ", "Gómez  Díaz", " Calle 5 "));

        assertEquals("75031000001", dto.ci());
        assertEquals("Luis Alberto", dto.nombre());
        assertEquals("Gómez Díaz", dto.apellidos());
        assertEquals("Calle 5", dto.direccion());
        assertEquals(2L, dto.inscripcionesAsociadas());
        assertEquals("75031000001", existente.getCi());
        assertEquals("Luis Alberto", existente.getNombre());
    }

    @Test
    void actualizarInexistenteLanza404AntesDeValidarElCuerpo() {
        when(entrenadorRepository.findById("75031000001")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> entrenadorService.actualizar("75031000001", null));

        assertEquals("No existe un entrenador con el CI 75031000001.", excepcion.getMessage());
    }

    @Test
    void actualizarConCuerpoNuloLanza400() {
        when(entrenadorRepository.findById("75031000001"))
                .thenReturn(Optional.of(entrenador("75031000001", "Ana", "Pérez")));

        ValidacionEntrenadorException excepcion = assertThrows(ValidacionEntrenadorException.class,
                () -> entrenadorService.actualizar("75031000001", null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
    }

    @Test
    void actualizarConNombreInvalidoFallaAntesDeValidarApellidos() {
        when(entrenadorRepository.findById("75031000001"))
                .thenReturn(Optional.of(entrenador("75031000001", "Ana", "Pérez")));

        ValidacionEntrenadorException excepcion = assertThrows(ValidacionEntrenadorException.class,
                () -> entrenadorService.actualizar("75031000001",
                        new EntrenadorRequestDTO(null, "", "", null)));

        assertEquals("El nombre del entrenador es obligatorio.", excepcion.getMessage());
    }

    @Test
    void actualizarConDireccionLargaFalla() {
        when(entrenadorRepository.findById("75031000001"))
                .thenReturn(Optional.of(entrenador("75031000001", "Ana", "Pérez")));

        ValidacionEntrenadorException excepcion = assertThrows(ValidacionEntrenadorException.class,
                () -> entrenadorService.actualizar("75031000001",
                        new EntrenadorRequestDTO(null, "Ana", "Pérez", "a".repeat(201))));

        assertEquals("La dirección no puede superar los 200 caracteres.", excepcion.getMessage());
    }

    @Test
    void actualizarConCiDeRutaMalformadoLanza404SinConsultarElRepositorio() {
        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> entrenadorService.actualizar("abc",
                        new EntrenadorRequestDTO(null, "Ana", "Pérez", null)));

        assertEquals("No existe un entrenador con el CI abc.", excepcion.getMessage());
        verifyNoInteractions(entrenadorRepository);
    }

    @Test
    void eliminarDesasignaInscripcionesYLuegoBorraElEntrenador() {
        Entrenador existente = entrenador("75031000001", "Ana", "Pérez");
        when(entrenadorRepository.findById("75031000001")).thenReturn(Optional.of(existente));

        entrenadorService.eliminar(" 75031000001 ");

        InOrder orden = inOrder(entrenadorRepository);
        orden.verify(entrenadorRepository).desasignarInscripciones("75031000001");
        orden.verify(entrenadorRepository).delete(existente);
        orden.verify(entrenadorRepository).flush();
    }

    @Test
    void eliminarEntrenadorSinInscripcionesTambienBorra() {
        Entrenador existente = entrenador("85060500004", "Luis", "Gómez");
        when(entrenadorRepository.findById("85060500004")).thenReturn(Optional.of(existente));
        when(entrenadorRepository.desasignarInscripciones("85060500004")).thenReturn(0);

        entrenadorService.eliminar("85060500004");

        verify(entrenadorRepository).delete(existente);
        verify(entrenadorRepository).flush();
    }

    @Test
    void eliminarInexistenteLanza404SinDesasignar() {
        when(entrenadorRepository.findById("75031000001")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> entrenadorService.eliminar("75031000001"));

        assertEquals("No existe un entrenador con el CI 75031000001.", excepcion.getMessage());
        verify(entrenadorRepository, never()).desasignarInscripciones(any());
        verify(entrenadorRepository, never()).delete(any());
    }

    @Test
    void eliminarConCiMalformadoLanza404SinConsultarElRepositorio() {
        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> entrenadorService.eliminar("abc"));

        assertEquals("No existe un entrenador con el CI abc.", excepcion.getMessage());
        verifyNoInteractions(entrenadorRepository);
    }

    @Test
    void eliminarSiFallaElFlushPropagaLaExcepcionParaRevertirLaTransaccion() {
        Entrenador existente = entrenador("75031000001", "Ana", "Pérez");
        when(entrenadorRepository.findById("75031000001")).thenReturn(Optional.of(existente));
        doThrow(new DataIntegrityViolationException("fallo al borrar"))
                .when(entrenadorRepository).flush();

        assertThrows(DataIntegrityViolationException.class,
                () -> entrenadorService.eliminar("75031000001"));

        verify(entrenadorRepository).desasignarInscripciones("75031000001");
        verify(entrenadorRepository).delete(existente);
    }
}
