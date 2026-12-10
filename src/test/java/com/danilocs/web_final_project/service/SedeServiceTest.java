package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.PaginaSedesDTO;
import com.danilocs.web_final_project.dto.SedeRequestDTO;
import com.danilocs.web_final_project.dto.SedeResponseDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionSedeException;
import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.model.Sede;
import com.danilocs.web_final_project.repository.CiudadRepository;
import com.danilocs.web_final_project.repository.SedeRepository;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SedeServiceTest {

    @Mock
    private SedeRepository sedeRepository;

    @Mock
    private CiudadRepository ciudadRepository;

    @Spy
    private ValidadorSede validadorSede;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private SedeService sedeService;

    @BeforeEach
    void inyectarEntityManager() {
        ReflectionTestUtils.setField(sedeService, "entityManager", entityManager);
    }

    private Pais pais(String id, String nombre) {
        return new Pais(id, nombre);
    }

    private Ciudad ciudad(String id, String nombre, Pais pais) {
        return new Ciudad(id, nombre, pais);
    }

    private Sede sede(String id, String nombre, Ciudad ciudad) {
        return new Sede(id, nombre, ciudad);
    }

    private Page<Sede> pagina(List<Sede> contenido, int page, int size, long total) {
        return new PageImpl<>(contenido, PageRequest.of(page, size), total);
    }

    @Test
    void usaTamanoPorDefectoDeDiez() {
        assertEquals(10, SedeService.TAMANO_POR_DEFECTO);
        assertEquals(100, SedeService.TAMANO_MAXIMO);
    }

    @Test
    void parametrosVaciosUsanValoresPorDefecto() {
        when(sedeRepository.buscarPaginado(isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(pagina(List.of(), 0, 10, 0));

        PaginaSedesDTO dto = sedeService.obtenerPagina("", "  ", null);

        assertEquals(0, dto.page());
        assertEquals(10, dto.size());
        assertEquals(0L, dto.totalElements());
        verify(sedeRepository).buscarPaginado(isNull(), eq(PageRequest.of(0, 10)));
    }

    @Test
    void delegaPaginaTamanoYBusquedaNormalizada() {
        when(sedeRepository.buscarPaginado(any(), any()))
                .thenReturn(pagina(List.of(), 2, 5, 0));

        sedeService.obtenerPagina("2", "5", "  España  ");

        verify(sedeRepository).buscarPaginado(eq("%espana%"), eq(PageRequest.of(2, 5)));
    }

    @Test
    void paginaFueraDeRangoDevuelveVacioConTotalesReales() {
        when(sedeRepository.buscarPaginado(isNull(), eq(PageRequest.of(5, 10))))
                .thenReturn(pagina(List.of(), 5, 10, 12));

        PaginaSedesDTO dto = sedeService.obtenerPagina("5", "10", null);

        assertTrue(dto.content().isEmpty());
        assertEquals(12L, dto.totalElements());
        assertEquals(2, dto.totalPages());
    }

    @Test
    void parametrosDePaginacionInvalidosLanzan400() {
        String mensaje = "Los parámetros de paginación no son válidos.";

        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> sedeService.obtenerPagina("-1", "10", null)).getMessage());
        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> sedeService.obtenerPagina("abc", "10", null)).getMessage());
        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> sedeService.obtenerPagina("0", "0", null)).getMessage());
        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> sedeService.obtenerPagina("0", "101", null)).getMessage());
        assertEquals(mensaje, assertThrows(ParametrosInvalidosException.class,
                () -> sedeService.obtenerPagina("0", "x", null)).getMessage());

        verifyNoInteractions(sedeRepository);
    }

    @Test
    void mapeaCiudadYPaisEnLaRespuesta() {
        Sede estadio = sede("EST", "Estadio", ciudad("BOG", "Bogotá", pais("COL", "Colombia")));
        when(sedeRepository.buscarPaginado(isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(pagina(List.of(estadio), 0, 10, 1));

        SedeResponseDTO dto = sedeService.obtenerPagina(null, null, null).content().get(0);

        assertEquals("EST", dto.id());
        assertEquals("Estadio", dto.nombre());
        assertEquals("BOG", dto.idCiudad());
        assertEquals("Bogotá", dto.nombreCiudad());
        assertEquals("Colombia", dto.nombrePais());
    }

    @Test
    void obtenerNormalizaElIdDeRuta() {
        Sede estadio = sede("EST", "Estadio", ciudad("BOG", "Bogotá", pais("COL", "Colombia")));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(estadio));

        SedeResponseDTO dto = sedeService.obtener(" est ");

        assertEquals("EST", dto.id());
        verify(sedeRepository).findById("EST");
    }

    @Test
    void obtenerConFormatoInvalidoLanza404() {
        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> sedeService.obtener("ES"));

        assertEquals("No existe una sede con el ID ES.", excepcion.getMessage());
        verifyNoInteractions(sedeRepository);
    }

    @Test
    void obtenerInexistenteLanza404() {
        when(sedeRepository.findById("ZZZ")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> sedeService.obtener("zzz"));

        assertEquals("No existe una sede con el ID ZZZ.", excepcion.getMessage());
    }

    @Test
    void crearSedeValidaNormalizaYPersiste() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        when(sedeRepository.existsById("EST")).thenReturn(false);
        when(ciudadRepository.findById("BOG")).thenReturn(Optional.of(bogota));
        when(sedeRepository.existePorNombreNormalizadoEnCiudad("Estadio", "BOG")).thenReturn(false);

        SedeResponseDTO dto = sedeService.crear(
                new SedeRequestDTO(" est ", "  Estadio  ", " bog "));

        assertEquals("EST", dto.id());
        assertEquals("Estadio", dto.nombre());
        assertEquals("BOG", dto.idCiudad());
        assertEquals("Bogotá", dto.nombreCiudad());
        assertEquals("Colombia", dto.nombrePais());

        ArgumentCaptor<Sede> captor = ArgumentCaptor.forClass(Sede.class);
        verify(entityManager).persist(captor.capture());
        assertEquals("EST", captor.getValue().getId());
        assertEquals("Estadio", captor.getValue().getNombre());
        assertEquals("BOG", captor.getValue().getIdCiudad());
    }

    @Test
    void crearConIdDuplicadoLanzaMensajeAntesDeValidarNombre() {
        when(sedeRepository.existsById("EST")).thenReturn(true);

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.crear(new SedeRequestDTO("EST", "", "BOG")));

        assertEquals("Ya existe una sede con el ID EST.", excepcion.getMessage());
        verifyNoInteractions(ciudadRepository);
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConNombreDuplicadoEnLaCiudadLanzaMensaje() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        when(sedeRepository.existsById("EST")).thenReturn(false);
        when(ciudadRepository.findById("BOG")).thenReturn(Optional.of(bogota));
        when(sedeRepository.existePorNombreNormalizadoEnCiudad("Estadio", "BOG")).thenReturn(true);

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.crear(new SedeRequestDTO("EST", "Estadio", "BOG")));

        assertEquals("Ya existe una sede con ese nombre en la ciudad seleccionada.",
                excepcion.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void permiteElMismoNombreEnOtraCiudad() {
        Ciudad medellin = ciudad("MED", "Medellín", pais("COL", "Colombia"));
        when(sedeRepository.existsById("EST")).thenReturn(false);
        when(ciudadRepository.findById("MED")).thenReturn(Optional.of(medellin));
        when(sedeRepository.existePorNombreNormalizadoEnCiudad("Estadio", "MED")).thenReturn(false);

        sedeService.crear(new SedeRequestDTO("EST", "Estadio", "MED"));

        verify(sedeRepository).existePorNombreNormalizadoEnCiudad("Estadio", "MED");
        verify(entityManager).persist(any(Sede.class));
    }

    @Test
    void crearConCiudadInexistenteLanzaMensajeAntesDeComprobarUnicidad() {
        when(sedeRepository.existsById("EST")).thenReturn(false);
        when(ciudadRepository.findById("ZZZ")).thenReturn(Optional.empty());

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.crear(new SedeRequestDTO("EST", "Estadio", "ZZZ")));

        assertEquals("La ciudad indicada no existe.", excepcion.getMessage());
        verify(sedeRepository, never()).existePorNombreNormalizadoEnCiudad(anyString(), anyString());
    }

    @Test
    void crearConNombreInvalidoFallaAntesDeComprobarCiudad() {
        when(sedeRepository.existsById("EST")).thenReturn(false);

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.crear(new SedeRequestDTO("EST", "", "BO")));

        assertEquals("El nombre de la sede es obligatorio.", excepcion.getMessage());
        verifyNoInteractions(ciudadRepository);
    }

    @Test
    void crearConCiudadInvalidaFallaAntesDeComprobarExistencia() {
        when(sedeRepository.existsById("EST")).thenReturn(false);

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.crear(new SedeRequestDTO("EST", "Estadio", "BO")));

        assertEquals("La ciudad debe tener entre 3 y 5 letras (A-Z).", excepcion.getMessage());
        verifyNoInteractions(ciudadRepository);
    }

    @Test
    void crearConCuerpoNuloLanza400() {
        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.crear(null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
    }

    @Test
    void actualizarSedeValidaCambiaNombreYCiudadEIgnoraElIdDelCuerpo() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        Sede existente = sede("EST", "Viejo", bogota);
        Ciudad medellin = ciudad("MED", "Medellín", pais("COL", "Colombia"));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(existente));
        when(ciudadRepository.findById("MED")).thenReturn(Optional.of(medellin));
        when(sedeRepository.existePorNombreNormalizadoEnCiudadExcluyendo("Nuevo", "MED", "EST"))
                .thenReturn(false);

        SedeResponseDTO dto = sedeService.actualizar(
                " est ", new SedeRequestDTO("NO-VALIDO", "  Nuevo  ", " med "));

        assertEquals("EST", dto.id());
        assertEquals("Nuevo", dto.nombre());
        assertEquals("MED", dto.idCiudad());
        assertEquals("Medellín", dto.nombreCiudad());
        assertEquals("EST", existente.getId());
        verify(sedeRepository).existePorNombreNormalizadoEnCiudadExcluyendo("Nuevo", "MED", "EST");
    }

    @Test
    void actualizarExcluyeLaPropiaSedeEnLaUnicidad() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        Sede existente = sede("EST", "Estadio", bogota);
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(existente));
        when(ciudadRepository.findById("BOG")).thenReturn(Optional.of(bogota));
        when(sedeRepository.existePorNombreNormalizadoEnCiudadExcluyendo("Estadio", "BOG", "EST"))
                .thenReturn(false);

        sedeService.actualizar("EST", new SedeRequestDTO("EST", "Estadio", "BOG"));

        verify(sedeRepository).existePorNombreNormalizadoEnCiudadExcluyendo(
                "Estadio", "BOG", "EST");
    }

    @Test
    void actualizarConNombreDuplicadoEnLaCiudadDestinoLanzaMensaje() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        Ciudad medellin = ciudad("MED", "Medellín", pais("COL", "Colombia"));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(sede("EST", "Viejo", bogota)));
        when(ciudadRepository.findById("MED")).thenReturn(Optional.of(medellin));
        when(sedeRepository.existePorNombreNormalizadoEnCiudadExcluyendo("Nuevo", "MED", "EST"))
                .thenReturn(true);

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.actualizar("EST", new SedeRequestDTO("EST", "Nuevo", "MED")));

        assertEquals("Ya existe una sede con ese nombre en la ciudad seleccionada.",
                excepcion.getMessage());
    }

    @Test
    void actualizarConCiudadInexistenteLanzaMensajeAntesDeComprobarUnicidad() {
        Ciudad bogota = ciudad("BOG", "Bogotá", pais("COL", "Colombia"));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(sede("EST", "Viejo", bogota)));
        when(ciudadRepository.findById("ZZZ")).thenReturn(Optional.empty());

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.actualizar("EST", new SedeRequestDTO("EST", "Nuevo", "ZZZ")));

        assertEquals("La ciudad indicada no existe.", excepcion.getMessage());
        verify(sedeRepository, never()).existePorNombreNormalizadoEnCiudadExcluyendo(
                anyString(), anyString(), anyString());
    }

    @Test
    void actualizarInexistenteLanza404AntesDeValidarElCuerpo() {
        when(sedeRepository.findById("ZZZ")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> sedeService.actualizar("zzz", null));
    }

    @Test
    void actualizarConCuerpoNuloLanza400() {
        when(sedeRepository.findById("EST"))
                .thenReturn(Optional.of(sede("EST", "Estadio",
                        ciudad("BOG", "Bogotá", pais("COL", "Colombia")))));

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.actualizar("EST", null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
    }

    @Test
    void eliminarSedeExistenteSinCompetencias() {
        Sede estadio = sede("EST", "Estadio", ciudad("BOG", "Bogotá", pais("COL", "Colombia")));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(estadio));

        sedeService.eliminar(" est ");

        verify(sedeRepository).delete(estadio);
        verify(sedeRepository).flush();
    }

    @Test
    void eliminarSedeInexistenteLanza404() {
        when(sedeRepository.findById("ZZZ")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> sedeService.eliminar("zzz"));
    }

    @Test
    void eliminarSedeConCompetenciasTraduceLaFk() {
        Sede estadio = sede("EST", "Estadio", ciudad("BOG", "Bogotá", pais("COL", "Colombia")));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(estadio));
        doThrow(new DataIntegrityViolationException("no se pudo borrar",
                new RuntimeException("violates foreign key constraint \"competencia_id_sede_fkey\"")))
                .when(sedeRepository).flush();

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.eliminar("est"));

        assertEquals(SedeService.MENSAJE_DEPENDENCIA_COMPETENCIAS, excepcion.getMessage());
    }

    @Test
    void eliminarSedeConMensajeDeCompetenciasAsociadasTraduceLaFk() {
        Sede estadio = sede("EST", "Estadio", ciudad("BOG", "Bogotá", pais("COL", "Colombia")));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(estadio));
        doThrow(new DataIntegrityViolationException("no se pudo borrar",
                new RuntimeException("la sede tiene competencias asociadas")))
                .when(sedeRepository).flush();

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.eliminar("EST"));

        assertEquals(SedeService.MENSAJE_DEPENDENCIA_COMPETENCIAS, excepcion.getMessage());
    }

    @Test
    void eliminarPropagaOtrosErrores() {
        Sede estadio = sede("EST", "Estadio", ciudad("BOG", "Bogotá", pais("COL", "Colombia")));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(estadio));
        doThrow(new IllegalStateException("otro error")).when(sedeRepository).flush();

        assertThrows(IllegalStateException.class, () -> sedeService.eliminar("EST"));
    }

    @Test
    void verificarUnicidadDevuelveSiExisteEnLaCiudad() {
        when(ciudadRepository.findById("BOG"))
                .thenReturn(Optional.of(ciudad("BOG", "Bogotá", pais("COL", "Colombia"))));
        when(sedeRepository.existePorNombreNormalizadoEnCiudad("Estadio", "BOG")).thenReturn(true);

        assertTrue(sedeService.verificarUnicidad("  Estadio  ", " bog ", null).existe());
    }

    @Test
    void verificarUnicidadDevuelveFalseCuandoNoExiste() {
        when(ciudadRepository.findById("BOG"))
                .thenReturn(Optional.of(ciudad("BOG", "Bogotá", pais("COL", "Colombia"))));
        when(sedeRepository.existePorNombreNormalizadoEnCiudad("Estadio", "BOG")).thenReturn(false);

        assertFalse(sedeService.verificarUnicidad("Estadio", "BOG", null).existe());
    }

    @Test
    void verificarUnicidadExcluyeLaPropiaSede() {
        Sede estadio = sede("EST", "Estadio", ciudad("BOG", "Bogotá", pais("COL", "Colombia")));
        when(ciudadRepository.findById("BOG")).thenReturn(Optional.of(estadio.getCiudad()));
        when(sedeRepository.findById("EST")).thenReturn(Optional.of(estadio));
        when(sedeRepository.existePorNombreNormalizadoEnCiudadExcluyendo("Estadio", "BOG", "EST"))
                .thenReturn(false);

        assertFalse(sedeService.verificarUnicidad("Estadio", "BOG", " est ").existe());
        verify(sedeRepository).findById("EST");
    }

    @Test
    void verificarUnicidadConIdExcluirVacioEquivaleAAusente() {
        when(ciudadRepository.findById("BOG"))
                .thenReturn(Optional.of(ciudad("BOG", "Bogotá", pais("COL", "Colombia"))));
        when(sedeRepository.existePorNombreNormalizadoEnCiudad("Estadio", "BOG")).thenReturn(true);

        assertTrue(sedeService.verificarUnicidad("Estadio", "BOG", "  ").existe());
        verify(sedeRepository, never()).findById(anyString());
    }

    @Test
    void verificarUnicidadConIdExcluirInexistenteLanza404() {
        when(ciudadRepository.findById("BOG"))
                .thenReturn(Optional.of(ciudad("BOG", "Bogotá", pais("COL", "Colombia"))));
        when(sedeRepository.findById("ZZZ")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> sedeService.verificarUnicidad("Estadio", "BOG", "zzz"));

        assertEquals("No existe una sede con el ID ZZZ.", excepcion.getMessage());
        verify(sedeRepository, never()).existePorNombreNormalizadoEnCiudadExcluyendo(
                anyString(), anyString(), anyString());
    }

    @Test
    void verificarUnicidadConIdExcluirMalformadoLanza404() {
        when(ciudadRepository.findById("BOG"))
                .thenReturn(Optional.of(ciudad("BOG", "Bogotá", pais("COL", "Colombia"))));

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> sedeService.verificarUnicidad("Estadio", "BOG", "ES"));

        assertEquals("No existe una sede con el ID ES.", excepcion.getMessage());
    }

    @Test
    void verificarUnicidadConNombreInvalidoLanza400AntesDeConsultarCiudad() {
        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.verificarUnicidad("", "BOG", null));

        assertEquals("El nombre de la sede es obligatorio.", excepcion.getMessage());
        verifyNoInteractions(ciudadRepository);
    }

    @Test
    void verificarUnicidadConCiudadInvalidaLanza400() {
        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.verificarUnicidad("Estadio", "BO", null));

        assertEquals("La ciudad debe tener entre 3 y 5 letras (A-Z).", excepcion.getMessage());
        verifyNoInteractions(ciudadRepository);
    }

    @Test
    void verificarUnicidadConCiudadInexistenteLanza400() {
        when(ciudadRepository.findById("ZZZ")).thenReturn(Optional.empty());

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.verificarUnicidad("Estadio", "ZZZ", null));

        assertEquals("La ciudad indicada no existe.", excepcion.getMessage());
    }
}
