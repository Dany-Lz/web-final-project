package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CiudadRequestDTO;
import com.danilocs.web_final_project.dto.CiudadResponseDTO;
import com.danilocs.web_final_project.dto.PaginaCiudadesDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionCiudadException;
import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.CiudadRepository;
import com.danilocs.web_final_project.repository.PaisRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CiudadServiceTest {

    @Mock
    private CiudadRepository ciudadRepository;

    @Mock
    private PaisRepository paisRepository;

    @Spy
    private ValidadorCiudad validadorCiudad;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private CiudadService ciudadService;

    @BeforeEach
    void inyectarEntityManager() {
        ReflectionTestUtils.setField(ciudadService, "entityManager", entityManager);
    }

    private Pais pais(String id, String nombre) {
        return new Pais(id, nombre);
    }

    private Ciudad ciudad(String id, String nombre, Pais pais) {
        return new Ciudad(id, nombre, pais);
    }

    private Page<Ciudad> pagina(List<Ciudad> contenido, int page, int size, long total) {
        return new PageImpl<>(contenido, PageRequest.of(page, size), total);
    }

    @Test
    void usaTamanoPorDefectoDeDiez() {
        assertEquals(10, CiudadService.TAMANO_POR_DEFECTO);
    }

    @Test
    void parametrosVaciosUsanValoresPorDefecto() {
        when(ciudadRepository.buscarPaginado(isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(pagina(List.of(), 0, 10, 0));

        PaginaCiudadesDTO dto = ciudadService.obtenerPagina("", "  ", null);

        assertEquals(0, dto.page());
        assertEquals(10, dto.size());
        verify(ciudadRepository).buscarPaginado(isNull(), eq(PageRequest.of(0, 10)));
    }

    @Test
    void delegaPaginaYTamanoAlRepositorio() {
        when(ciudadRepository.buscarPaginado(any(), any()))
                .thenReturn(pagina(List.of(), 2, 5, 0));

        ciudadService.obtenerPagina("2", "5", null);

        verify(ciudadRepository).buscarPaginado(isNull(), eq(PageRequest.of(2, 5)));
    }

    @Test
    void normalizaElPatronDeBusqueda() {
        when(ciudadRepository.buscarPaginado(any(), any()))
                .thenReturn(pagina(List.of(), 0, 10, 0));

        ciudadService.obtenerPagina(null, null, "  Bogotá  ");

        verify(ciudadRepository).buscarPaginado(eq("%bogota%"), eq(PageRequest.of(0, 10)));
    }

    @Test
    void paginaFueraDeRangoDevuelveVacioConTotalesReales() {
        when(ciudadRepository.buscarPaginado(isNull(), eq(PageRequest.of(5, 10))))
                .thenReturn(pagina(List.of(), 5, 10, 12));

        PaginaCiudadesDTO dto = ciudadService.obtenerPagina("5", "10", null);

        assertTrue(dto.content().isEmpty());
        assertEquals(12L, dto.totalElements());
        assertEquals(2, dto.totalPages());
    }

    @Test
    void parametrosDePaginacionInvalidosLanzan400() {
        String mensaje = "Los parámetros de paginación no son válidos.";

        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> ciudadService.obtenerPagina("-1", "10", null)).getMessage());
        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> ciudadService.obtenerPagina("abc", "10", null)).getMessage());
        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> ciudadService.obtenerPagina("0", "0", null)).getMessage());
        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> ciudadService.obtenerPagina("0", "101", null)).getMessage());
        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> ciudadService.obtenerPagina("0", "x", null)).getMessage());

        verifyNoInteractions(ciudadRepository);
    }

    @Test
    void mapeaElPaisEnLaRespuesta() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        when(ciudadRepository.buscarPaginado(isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(pagina(List.of(bogota), 0, 10, 1));

        CiudadResponseDTO dto = ciudadService.obtenerPagina(null, null, null).content().get(0);

        assertEquals("BOG", dto.id());
        assertEquals("Bogotá", dto.nombre());
        assertEquals("COL", dto.idPais());
        assertEquals("Colombia", dto.nombrePais());
    }

    @Test
    void obtenerNormalizaElIdDeRuta() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        when(ciudadRepository.findById("BOG")).thenReturn(Optional.of(bogota));

        CiudadResponseDTO dto = ciudadService.obtener(" bog ");

        assertEquals("BOG", dto.id());
        verify(ciudadRepository).findById("BOG");
    }

    @Test
    void obtenerConFormatoInvalidoLanza404() {
        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> ciudadService.obtener("BO"));

        assertEquals("No existe una ciudad con el ID BO.", excepcion.getMessage());
        verifyNoInteractions(ciudadRepository);
    }

    @Test
    void obtenerInexistenteLanza404() {
        when(ciudadRepository.findById("ZZZ")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> ciudadService.obtener("zzz"));
    }

    @Test
    void crearCiudadValidaNormalizaYPersiste() {
        Pais colombia = pais("COL", "Colombia");
        when(ciudadRepository.existsById("BOG")).thenReturn(false);
        when(paisRepository.findById("COL")).thenReturn(Optional.of(colombia));
        when(ciudadRepository.existePorNombreNormalizadoEnPais("Bogotá", "COL")).thenReturn(false);

        CiudadResponseDTO dto = ciudadService.crear(
                new CiudadRequestDTO(" bog ", "  Bogotá  ", " col "));

        assertEquals("BOG", dto.id());
        assertEquals("Bogotá", dto.nombre());
        assertEquals("COL", dto.idPais());
        assertEquals("Colombia", dto.nombrePais());

        ArgumentCaptor<Ciudad> captor = ArgumentCaptor.forClass(Ciudad.class);
        verify(entityManager).persist(captor.capture());
        assertEquals("BOG", captor.getValue().getId());
        assertEquals("Bogotá", captor.getValue().getNombre());
        assertEquals("COL", captor.getValue().getIdPais());
    }

    @Test
    void crearConIdDuplicadoLanzaMensaje() {
        when(ciudadRepository.existsById("BOG")).thenReturn(true);

        ValidacionCiudadException excepcion = assertThrows(ValidacionCiudadException.class,
                () -> ciudadService.crear(new CiudadRequestDTO("BOG", "Bogotá", "COL")));

        assertEquals("Ya existe una ciudad con el ID BOG.", excepcion.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConNombreDuplicadoEnElPaisLanzaMensaje() {
        when(ciudadRepository.existsById("BOG")).thenReturn(false);
        when(paisRepository.findById("COL")).thenReturn(Optional.of(pais("COL", "Colombia")));
        when(ciudadRepository.existePorNombreNormalizadoEnPais("Bogotá", "COL")).thenReturn(true);

        ValidacionCiudadException excepcion = assertThrows(ValidacionCiudadException.class,
                () -> ciudadService.crear(new CiudadRequestDTO("BOG", "Bogotá", "COL")));

        assertEquals("Ya existe una ciudad con ese nombre en el país seleccionado.",
                excepcion.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConPaisInexistenteLanzaMensaje() {
        when(ciudadRepository.existsById("BOG")).thenReturn(false);
        when(paisRepository.findById("COL")).thenReturn(Optional.empty());

        ValidacionCiudadException excepcion = assertThrows(ValidacionCiudadException.class,
                () -> ciudadService.crear(new CiudadRequestDTO("BOG", "Bogotá", "COL")));

        assertEquals("El país indicado no existe.", excepcion.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void permiteElMismoNombreEnOtroPais() {
        Pais espana = pais("ESP", "España");
        when(ciudadRepository.existsById("BOG")).thenReturn(false);
        when(paisRepository.findById("ESP")).thenReturn(Optional.of(espana));
        when(ciudadRepository.existePorNombreNormalizadoEnPais("Bogotá", "ESP")).thenReturn(false);

        ciudadService.crear(new CiudadRequestDTO("BOG", "Bogotá", "ESP"));

        verify(ciudadRepository).existePorNombreNormalizadoEnPais("Bogotá", "ESP");
        verify(entityManager).persist(any(Ciudad.class));
    }

    @Test
    void crearConCuerpoNuloLanza400() {
        ValidacionCiudadException excepcion = assertThrows(ValidacionCiudadException.class,
                () -> ciudadService.crear(null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
    }

    @Test
    void actualizarCiudadValidaNormalizaYExcluyeLaPropia() {
        Ciudad existente = ciudad("BOG", "Vieja", pais("COL", "Colombia"));
        Pais colombia = pais("COL", "Colombia");
        when(ciudadRepository.findById("BOG")).thenReturn(Optional.of(existente));
        when(paisRepository.findById("COL")).thenReturn(Optional.of(colombia));
        when(ciudadRepository.existePorNombreNormalizadoEnPaisExcluyendo("Bogotá", "COL", "BOG"))
                .thenReturn(false);

        CiudadResponseDTO dto = ciudadService.actualizar(
                " bog ", new CiudadRequestDTO("XXX", "  Bogotá  ", " col "));

        assertEquals("BOG", dto.id());
        assertEquals("Bogotá", dto.nombre());
        assertEquals("COL", dto.idPais());
        verify(ciudadRepository).findById("BOG");
        verify(ciudadRepository).existePorNombreNormalizadoEnPaisExcluyendo("Bogotá", "COL", "BOG");
    }

    @Test
    void actualizarPuedeCambiarElPais() {
        Ciudad existente = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        Pais espana = pais("ESP", "España");
        when(ciudadRepository.findById("BOG")).thenReturn(Optional.of(existente));
        when(paisRepository.findById("ESP")).thenReturn(Optional.of(espana));
        when(ciudadRepository.existePorNombreNormalizadoEnPaisExcluyendo("Bogotá", "ESP", "BOG"))
                .thenReturn(false);

        CiudadResponseDTO dto = ciudadService.actualizar(
                "BOG", new CiudadRequestDTO(null, "Bogotá", "ESP"));

        assertEquals("ESP", dto.idPais());
        assertEquals("España", dto.nombrePais());
    }

    @Test
    void actualizarInexistenteLanza404AntesDeValidarElCuerpo() {
        when(ciudadRepository.findById("ZZZ")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> ciudadService.actualizar("zzz", null));
    }

    @Test
    void actualizarConCuerpoNuloLanza400() {
        when(ciudadRepository.findById("BOG"))
                .thenReturn(Optional.of(ciudad("BOG", "Bogotá", pais("COL", "Colombia"))));

        ValidacionCiudadException excepcion = assertThrows(ValidacionCiudadException.class,
                () -> ciudadService.actualizar("BOG", null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
    }

    @Test
    void eliminarCiudadExistenteSinSedes() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        when(ciudadRepository.findById("BOG")).thenReturn(Optional.of(bogota));

        ciudadService.eliminar(" bog ");

        verify(ciudadRepository).delete(bogota);
        verify(ciudadRepository).flush();
    }

    @Test
    void eliminarCiudadInexistenteLanza404() {
        when(ciudadRepository.findById("ZZZ")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> ciudadService.eliminar("zzz"));
    }

    @Test
    void eliminarCiudadConSedesTraduceLaFk() {
        Ciudad habana = ciudad("HAB", "La Habana", pais("CUB", "Cuba"));
        when(ciudadRepository.findById("HAB")).thenReturn(Optional.of(habana));
        doThrow(new DataIntegrityViolationException("no se pudo borrar",
                new RuntimeException("violates foreign key constraint \"sede_id_ciudad_fkey\"")))
                .when(ciudadRepository).flush();

        ValidacionCiudadException excepcion = assertThrows(ValidacionCiudadException.class,
                () -> ciudadService.eliminar("hab"));

        assertEquals(CiudadService.MENSAJE_DEPENDENCIA_SEDES, excepcion.getMessage());
    }

    @Test
    void verificarUnicidadDevuelveSiExisteEnElPais() {
        when(paisRepository.findById("COL")).thenReturn(Optional.of(pais("COL", "Colombia")));
        when(ciudadRepository.existePorNombreNormalizadoEnPais("Bogotá", "COL")).thenReturn(true);

        assertTrue(ciudadService.verificarUnicidad("Bogotá", "col", null).existe());
    }

    @Test
    void verificarUnicidadExcluyeLaPropiaCiudad() {
        when(paisRepository.findById("COL")).thenReturn(Optional.of(pais("COL", "Colombia")));
        when(ciudadRepository.existsById("BOG")).thenReturn(true);
        when(ciudadRepository.existePorNombreNormalizadoEnPaisExcluyendo("Bogotá", "COL", "BOG"))
                .thenReturn(false);

        assertFalse(ciudadService.verificarUnicidad("Bogotá", "COL", "bog").existe());
    }

    @Test
    void verificarUnicidadConIdExcluirInexistenteLanza404() {
        when(paisRepository.findById("COL")).thenReturn(Optional.of(pais("COL", "Colombia")));
        when(ciudadRepository.existsById("ZZZ")).thenReturn(false);

        assertThrows(RecursoNoEncontradoException.class,
                () -> ciudadService.verificarUnicidad("Bogotá", "COL", "ZZZ"));
    }

    @Test
    void verificarUnicidadConNombreOPaisInvalidoLanza400() {
        assertEquals("El nombre de la ciudad es obligatorio.",
                assertThrows(ValidacionCiudadException.class,
                        () -> ciudadService.verificarUnicidad("", "COL", null)).getMessage());
        assertEquals("El país es obligatorio.",
                assertThrows(ValidacionCiudadException.class,
                        () -> ciudadService.verificarUnicidad("Bogotá", "", null)).getMessage());
    }

    @Test
    void verificarUnicidadConPaisInexistenteLanza400() {
        when(paisRepository.findById("ZZZ")).thenReturn(Optional.empty());

        ValidacionCiudadException excepcion = assertThrows(ValidacionCiudadException.class,
                () -> ciudadService.verificarUnicidad("Bogotá", "ZZZ", null));

        assertEquals("El país indicado no existe.", excepcion.getMessage());
    }
}
