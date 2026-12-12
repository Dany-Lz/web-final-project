package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaListadoDTO;
import com.danilocs.web_final_project.dto.CompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.EstadoCompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.PaginaCompetenciasDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionCompetenciaException;
import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.model.Sede;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
class CompetenciaServiceTest {

    private static final Pais CUBA = new Pais("CUB", "Cuba");
    private static final Ciudad SANTIAGO = new Ciudad("SCU", "Santiago de Cuba", CUBA);
    private static final Sede ESTADIO = new Sede("ESTSC", "Estadio Guillermón Moncada", SANTIAGO);
    private static final Ciudad HABANA = new Ciudad("HAB", "La Habana", CUBA);
    private static final Sede VICTORIA = new Sede("ESTVC", "Estadio Victoria", HABANA);

    @Mock
    private CompetenciaRepository competenciaRepository;

    @Mock
    private SedeRepository sedeRepository;

    @Spy
    private ValidadorCompetencia validadorCompetencia;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private CompetenciaService competenciaService;

    @BeforeEach
    void inyectarEntityManager() {
        ReflectionTestUtils.setField(competenciaService, "entityManager", entityManager);
    }

    private Competencia competencia(String id, String nombre, String estado,
                                    LocalDate inicio, LocalDate fin) {
        Competencia competencia = new Competencia(id, nombre, estado, inicio, fin, ESTADIO.getId());
        competencia.setSede(ESTADIO);
        return competencia;
    }

    private Page<Competencia> pagina(List<Competencia> contenido, int page, int size, long total) {
        return new PageImpl<>(contenido, PageRequest.of(page, size), total);
    }

    @Test
    void usaValoresPorDefectoDePaginaYBusqueda() {
        assertEquals(10, CompetenciaService.TAMANO_POR_DEFECTO);
        assertEquals(100, CompetenciaService.TAMANO_MAXIMO);
        when(competenciaRepository.buscarPaginado(isNull(), isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(pagina(List.of(), 0, 10, 0));

        PaginaCompetenciasDTO dto = competenciaService.obtenerPagina("", "  ", null, null);

        assertEquals(0, dto.page());
        assertEquals(10, dto.size());
        assertEquals(0L, dto.totalElements());
        assertTrue(dto.content().isEmpty());
        verify(competenciaRepository).buscarPaginado(isNull(), isNull(), eq(PageRequest.of(0, 10)));
    }

    @Test
    void delegaPaginaTamanoPatronYEstadoNormalizados() {
        when(competenciaRepository.buscarPaginado(eq("%guillermon%"), eq("En curso"),
                eq(PageRequest.of(2, 5))))
                .thenReturn(pagina(List.of(), 2, 5, 0));

        competenciaService.obtenerPagina("2", "5", "  GuillerMón  ", " En curso ");

        verify(competenciaRepository).buscarPaginado(eq("%guillermon%"), eq("En curso"),
                eq(PageRequest.of(2, 5)));
    }

    @Test
    void parametrosDePaginacionInvalidosLanzanMensajeExacto() {
        String mensaje = "Los parámetros de paginación no son válidos.";

        assertEquals(mensaje, assertThrowsParametrosInvalidos("-1", "10"));
        assertEquals(mensaje, assertThrowsParametrosInvalidos("abc", "10"));
        assertEquals(mensaje, assertThrowsParametrosInvalidos("0", "0"));
        assertEquals(mensaje, assertThrowsParametrosInvalidos("0", "101"));
        assertEquals(mensaje, assertThrowsParametrosInvalidos("0", "x"));

        verifyNoInteractions(competenciaRepository);
    }

    private String assertThrowsParametrosInvalidos(String page, String size) {
        return assertThrows(ParametrosInvalidosException.class,
                () -> competenciaService.obtenerPagina(page, size, null, null)).getMessage();
    }

    @Test
    void estadoDeFiltroInvalidoLanzaMensajeExacto() {
        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.obtenerPagina(null, null, null, "Pendiente"));

        assertEquals("El estado indicado no es válido.", excepcion.getMessage());
        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void paginaFueraDeRangoDevuelveVacioConTotalesReales() {
        when(competenciaRepository.buscarPaginado(isNull(), isNull(), eq(PageRequest.of(5, 10))))
                .thenReturn(pagina(List.of(), 5, 10, 12));

        PaginaCompetenciasDTO dto = competenciaService.obtenerPagina("5", "10", null, null);

        assertTrue(dto.content().isEmpty());
        assertEquals(12L, dto.totalElements());
        assertEquals(2, dto.totalPages());
    }

    @Test
    void mapeaElContenidoSinContarInscripciones() {
        Competencia ana = competencia("C001", "Copa Ñandú",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.buscarPaginado(isNull(), isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(pagina(List.of(ana), 0, 10, 1));

        PaginaCompetenciasDTO dto = competenciaService.obtenerPagina(null, null, null, null);

        assertEquals(1, dto.content().size());
        assertEquals(new CompetenciaListadoDTO(
                "C001", "Copa Ñandú", "Programada",
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba"),
                dto.content().get(0));
        verify(competenciaRepository, never()).contarInscripciones(any());
    }

    @Test
    void consultaNormalizaElIdYDevuelveElDetalleConInscripciones() {
        Competencia competencia = competencia("C001", "Copa Ñandú",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(competencia));
        when(competenciaRepository.contarInscripciones("C001")).thenReturn(3L);

        CompetenciaResponseDTO dto = competenciaService.obtener(" C001 ");

        assertEquals(new CompetenciaResponseDTO(
                "C001", "Copa Ñandú", "Programada",
                LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2),
                "ESTSC", "Estadio Guillermón Moncada", "SCU", "Santiago de Cuba", 3L), dto);
        verify(competenciaRepository).findById("C001");
    }

    @Test
    void consultaInexistenteLanza404ConMensajeExacto() {
        when(competenciaRepository.findById("C999")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> competenciaService.obtener("C999"));

        assertEquals("No existe una competencia con el ID C999.", excepcion.getMessage());
    }

    @Test
    void muestraLosDatosHeredadosSinRecalcularEstadoNiFechas() {
        Competencia heredada = competencia("C003", "Competencia Heredada",
                "Programada", LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 12));
        when(competenciaRepository.findById("C003")).thenReturn(Optional.of(heredada));
        when(competenciaRepository.contarInscripciones("C003")).thenReturn(1L);

        CompetenciaResponseDTO dto = competenciaService.obtener("C003");

        assertEquals("Programada", dto.estado());
        assertEquals(LocalDate.of(2024, 1, 10), dto.fechaInicio());
        assertEquals(LocalDate.of(2024, 1, 12), dto.fechaFin());
    }

    @Test
    void creaEnProgramadaConIdAutomaticoYEstadoProgramada() {
        when(sedeRepository.findById("ESTSC")).thenReturn(Optional.of(ESTADIO));
        when(competenciaRepository.obtenerMaximoNumero()).thenReturn(6L);
        when(competenciaRepository.contarInscripciones("C007")).thenReturn(0L);

        CompetenciaResponseDTO dto = competenciaService.crear(new CompetenciaRequestDTO(
                "  Copa Ñandú ", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2), " ESTSC "));

        assertEquals("C007", dto.id());
        assertEquals("Copa Ñandú", dto.nombre());
        assertEquals("Programada", dto.estado());
        assertEquals("ESTSC", dto.idSede());
        assertEquals("Estadio Guillermón Moncada", dto.nombreSede());
        assertEquals("SCU", dto.idCiudad());
        assertEquals("Santiago de Cuba", dto.nombreCiudad());
        assertEquals(0L, dto.inscripcionesAsociadas());

        ArgumentCaptor<Competencia> captor = ArgumentCaptor.forClass(Competencia.class);
        verify(entityManager).persist(captor.capture());
        assertEquals("C007", captor.getValue().getId());
        assertEquals("Copa Ñandú", captor.getValue().getNombre());
        assertEquals("Programada", captor.getValue().getEstado());
        assertEquals(LocalDate.of(2030, 5, 1), captor.getValue().getFechaInicio());
        assertEquals(LocalDate.of(2030, 5, 2), captor.getValue().getFechaFin());
        assertEquals("ESTSC", captor.getValue().getIdSede());
        verify(entityManager).flush();
    }

    @Test
    void crearConCuerpoNuloLanzaSolicitudInvalida() {
        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.crear(null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
        verifyNoInteractions(competenciaRepository, sedeRepository);
    }

    @Test
    void crearConNombreInvalidoFallaAntesDeConsultarLaSedeOGenerarElId() {
        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.crear(new CompetenciaRequestDTO(
                        "   ", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2), "ESTSC")));

        assertEquals("El nombre de la competencia debe tener entre 1 y 100 caracteres.",
                excepcion.getMessage());
        verifyNoInteractions(competenciaRepository, sedeRepository);
    }

    @Test
    void crearConFechasInvalidasFallaAntesDeConsultarLaSede() {
        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.crear(new CompetenciaRequestDTO(
                        "Copa", LocalDate.of(2030, 5, 2), LocalDate.of(2030, 5, 1), "ESTSC")));

        assertEquals("La fecha de fin previsto no puede ser anterior a la fecha de inicio.",
                excepcion.getMessage());
        verifyNoInteractions(competenciaRepository, sedeRepository);
    }

    @Test
    void crearConSedeInexistenteLanza400SinGenerarElId() {
        when(sedeRepository.findById("EX999")).thenReturn(Optional.empty());

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.crear(new CompetenciaRequestDTO(
                        "Copa", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2), "EX999")));

        assertEquals("La sede indicada no existe.", excepcion.getMessage());
        verify(competenciaRepository, never()).obtenerMaximoNumero();
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearCuandoSeAgotaElCodigoLanza400SinPersistir() {
        when(sedeRepository.findById("ESTSC")).thenReturn(Optional.of(ESTADIO));
        when(competenciaRepository.obtenerMaximoNumero()).thenReturn(9999L);

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.crear(new CompetenciaRequestDTO(
                        "Copa", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2), "ESTSC")));

        assertEquals("No se pudo generar un código disponible para la competencia.",
                excepcion.getMessage());
        verify(entityManager, never()).persist(any());
    }

    @Test
    void crearConColisionDeCodigoLanza400Legible() {
        when(sedeRepository.findById("ESTSC")).thenReturn(Optional.of(ESTADIO));
        when(competenciaRepository.obtenerMaximoNumero()).thenReturn(6L);
        doThrow(new DataIntegrityViolationException(
                "duplicate key value violates unique constraint \"competencia_pkey\""))
                .when(entityManager).persist(any());

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.crear(new CompetenciaRequestDTO(
                        "Copa", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2), "ESTSC")));

        assertEquals("No se pudo generar un código disponible para la competencia.",
                excepcion.getMessage());
    }

    @Test
    void actualizarEnProgramadaCambiaNombreFechasYSede() {
        Competencia existente = competencia("C001", "Copa Original",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));
        when(sedeRepository.findById("ESTVC")).thenReturn(Optional.of(VICTORIA));
        when(competenciaRepository.contarInscripciones("C001")).thenReturn(2L);

        CompetenciaResponseDTO dto = competenciaService.actualizar(" C001 ",
                new CompetenciaRequestDTO("  Copa Nueva ", LocalDate.of(2030, 6, 1),
                        LocalDate.of(2030, 6, 3), " ESTVC "));

        assertEquals("Copa Nueva", dto.nombre());
        assertEquals(LocalDate.of(2030, 6, 1), dto.fechaInicio());
        assertEquals(LocalDate.of(2030, 6, 3), dto.fechaFin());
        assertEquals("ESTVC", dto.idSede());
        assertEquals("Estadio Victoria", dto.nombreSede());
        assertEquals("La Habana", dto.nombreCiudad());
        assertEquals("Programada", dto.estado());
        assertEquals(2L, dto.inscripcionesAsociadas());
        assertEquals("ESTVC", existente.getIdSede());
        assertEquals(VICTORIA, existente.getSede());
    }

    @Test
    void actualizarEnProgramadaConSedeInexistenteLanza400() {
        Competencia existente = competencia("C001", "Copa Original",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));
        when(sedeRepository.findById("EX999")).thenReturn(Optional.empty());

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.actualizar("C001", new CompetenciaRequestDTO(
                        "Copa Nueva", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2), "EX999")));

        assertEquals("La sede indicada no existe.", excepcion.getMessage());
        assertEquals("Copa Original", existente.getNombre());
    }

    @Test
    void actualizarInexistenteLanza404AntesDeValidarElCuerpo() {
        when(competenciaRepository.findById("C001")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> competenciaService.actualizar("C001", null));

        assertEquals("No existe una competencia con el ID C001.", excepcion.getMessage());
    }

    @Test
    void actualizarConCuerpoNuloLanzaSolicitudInvalida() {
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(competencia(
                "C001", "Copa", "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2))));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.actualizar("C001", null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
    }

    @Test
    void actualizarFueraDeProgramadaSoloCambiaElNombreCuandoSedeYFechasCoinciden() {
        Competencia existente = competencia("C001", "Copa Original",
                "En curso", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));
        when(competenciaRepository.contarInscripciones("C001")).thenReturn(1L);

        CompetenciaResponseDTO dto = competenciaService.actualizar("C001",
                new CompetenciaRequestDTO("  Copa Corregida ", LocalDate.of(2030, 5, 1),
                        LocalDate.of(2030, 5, 2), "ESTSC"));

        assertEquals("Copa Corregida", dto.nombre());
        assertEquals("En curso", dto.estado());
        assertEquals(LocalDate.of(2030, 5, 1), dto.fechaInicio());
        assertEquals(LocalDate.of(2030, 5, 2), dto.fechaFin());
        assertEquals("ESTSC", existente.getIdSede());
        verifyNoInteractions(sedeRepository);
    }

    @Test
    void actualizarFueraDeProgramadaAceptaLosCamposAusentesComoSinCambio() {
        Competencia existente = competencia("C001", "Copa Original",
                "Finalizada", LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 12));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));
        when(competenciaRepository.contarInscripciones("C001")).thenReturn(1L);

        CompetenciaResponseDTO dto = competenciaService.actualizar("C001",
                new CompetenciaRequestDTO("  Copa Corregida ", null, null, null));

        assertEquals("Copa Corregida", dto.nombre());
        assertEquals("Finalizada", dto.estado());
        assertEquals(LocalDate.of(2024, 1, 10), dto.fechaInicio());
        assertEquals(LocalDate.of(2024, 1, 12), dto.fechaFin());
        verifyNoInteractions(sedeRepository);
    }

    @Test
    void actualizarFueraDeProgramadaRechazaCambioDeSede() {
        Competencia existente = competencia("C001", "Copa Original",
                "En curso", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.actualizar("C001", new CompetenciaRequestDTO(
                        "Copa Nueva", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2), "ESTVC")));

        assertEquals("Solo se pueden modificar la sede y las fechas mientras la competencia está \"Programada\".",
                excepcion.getMessage());
        assertEquals("Copa Original", existente.getNombre());
        assertEquals("ESTSC", existente.getIdSede());
        assertEquals("En curso", existente.getEstado());
    }

    @Test
    void actualizarFueraDeProgramadaRechazaCambioDeFechaInicio() {
        Competencia existente = competencia("C001", "Copa Original",
                "En curso", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.actualizar("C001", new CompetenciaRequestDTO(
                        "Copa Nueva", LocalDate.of(2030, 4, 1), null, null)));

        assertEquals("Solo se pueden modificar la sede y las fechas mientras la competencia está \"Programada\".",
                excepcion.getMessage());
        assertEquals(LocalDate.of(2030, 5, 1), existente.getFechaInicio());
    }

    @Test
    void actualizarFueraDeProgramadaRechazaCambioDeFechaFin() {
        Competencia existente = competencia("C001", "Copa Original",
                "Finalizada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.actualizar("C001", new CompetenciaRequestDTO(
                        "Copa Nueva", null, LocalDate.of(2030, 6, 2), null)));

        assertEquals("Solo se pueden modificar la sede y las fechas mientras la competencia está \"Programada\".",
                excepcion.getMessage());
        assertEquals(LocalDate.of(2030, 5, 2), existente.getFechaFin());
    }

    @Test
    void cambiarEstadoDeProgramadaAEnCursoSinRecalcularFechas() {
        Competencia existente = competencia("C001", "Copa",
                "Programada", LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 12));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));
        when(competenciaRepository.contarInscripciones("C001")).thenReturn(2L);

        CompetenciaResponseDTO dto = competenciaService.cambiarEstado(" C001 ",
                new EstadoCompetenciaRequestDTO(" En curso "));

        assertEquals("En curso", dto.estado());
        assertEquals(LocalDate.of(2024, 1, 10), dto.fechaInicio());
        assertEquals(LocalDate.of(2024, 1, 12), dto.fechaFin());
        assertEquals(2L, dto.inscripcionesAsociadas());
        assertEquals("En curso", existente.getEstado());
    }

    @Test
    void cambiarEstadoDeEnCursoAFinalizadaSinRecalcularFechas() {
        Competencia existente = competencia("C004", "Copa Vieja",
                "En curso", LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 3));
        when(competenciaRepository.findById("C004")).thenReturn(Optional.of(existente));
        when(competenciaRepository.contarInscripciones("C004")).thenReturn(1L);

        CompetenciaResponseDTO dto = competenciaService.cambiarEstado("C004",
                new EstadoCompetenciaRequestDTO("Finalizada"));

        assertEquals("Finalizada", dto.estado());
        assertEquals(LocalDate.of(2024, 2, 1), dto.fechaInicio());
        assertEquals(LocalDate.of(2024, 2, 3), dto.fechaFin());
    }

    @Test
    void cambiarEstadoAlMismoEstadoLanza400YConservaElActual() {
        Competencia existente = competencia("C001", "Copa",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.cambiarEstado("C001",
                        new EstadoCompetenciaRequestDTO("Programada")));

        assertEquals("La transición de estado solicitada no está permitida.", excepcion.getMessage());
        assertEquals("Programada", existente.getEstado());
    }

    @Test
    void cambiarEstadoConRetrocesoLanza400() {
        Competencia existente = competencia("C004", "Copa",
                "En curso", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C004")).thenReturn(Optional.of(existente));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.cambiarEstado("C004",
                        new EstadoCompetenciaRequestDTO("Programada")));

        assertEquals("La transición de estado solicitada no está permitida.", excepcion.getMessage());
        assertEquals("En curso", existente.getEstado());
    }

    @Test
    void cambiarEstadoConSaltoLanza400() {
        Competencia existente = competencia("C001", "Copa",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.cambiarEstado("C001",
                        new EstadoCompetenciaRequestDTO("Finalizada")));

        assertEquals("La transición de estado solicitada no está permitida.", excepcion.getMessage());
        assertEquals("Programada", existente.getEstado());
    }

    @Test
    void cambiarEstadoConEstadoInvalidoLanza400() {
        Competencia existente = competencia("C001", "Copa",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.cambiarEstado("C001",
                        new EstadoCompetenciaRequestDTO("Pendiente")));

        assertEquals("El estado indicado no es válido.", excepcion.getMessage());
        assertEquals("Programada", existente.getEstado());
    }

    @Test
    void cambiarEstadoConCuerpoNuloLanzaSolicitudInvalida() {
        Competencia existente = competencia("C001", "Copa",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.cambiarEstado("C001", null));

        assertEquals("La solicitud no es válida.", excepcion.getMessage());
        assertEquals("Programada", existente.getEstado());
    }

    @Test
    void cambiarEstadoInexistenteLanza404AntesDeValidarElCuerpo() {
        when(competenciaRepository.findById("C001")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> competenciaService.cambiarEstado("C001", null));

        assertEquals("No existe una competencia con el ID C001.", excepcion.getMessage());
    }

    @Test
    void eliminarSinInscripcionesBorraLaCompetencia() {
        Competencia existente = competencia("C007", "Copa Temporal",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C007")).thenReturn(Optional.of(existente));
        when(competenciaRepository.contarInscripciones("C007")).thenReturn(0L);

        competenciaService.eliminar(" C007 ");

        verify(competenciaRepository).delete(existente);
        verify(competenciaRepository).flush();
    }

    @Test
    void eliminarConInscripcionesLanza400YNoBorra() {
        Competencia existente = competencia("C001", "Copa",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C001")).thenReturn(Optional.of(existente));
        when(competenciaRepository.contarInscripciones("C001")).thenReturn(1L);

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.eliminar("C001"));

        assertEquals("No se puede eliminar la competencia porque tiene inscripciones registradas.",
                excepcion.getMessage());
        verify(competenciaRepository, never()).delete(any());
        verify(competenciaRepository, never()).flush();
    }

    @Test
    void eliminarInexistenteLanza404SinContarInscripciones() {
        when(competenciaRepository.findById("C999")).thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(RecursoNoEncontradoException.class,
                () -> competenciaService.eliminar("C999"));

        assertEquals("No existe una competencia con el ID C999.", excepcion.getMessage());
        verify(competenciaRepository, never()).contarInscripciones(any());
        verify(competenciaRepository, never()).delete(any());
    }

    @Test
    void eliminarSiElTriggerFallaSeTraduceAMensajeLegible() {
        Competencia existente = competencia("C007", "Copa Temporal",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));
        when(competenciaRepository.findById("C007")).thenReturn(Optional.of(existente));
        when(competenciaRepository.contarInscripciones("C007")).thenReturn(0L);
        doThrow(new DataIntegrityViolationException(
                "No se puede eliminar la competencia porque tiene inscripciones registradas."))
                .when(competenciaRepository).flush();

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.eliminar("C007"));

        assertEquals("No se puede eliminar la competencia porque tiene inscripciones registradas.",
                excepcion.getMessage());
        verify(competenciaRepository).delete(existente);
    }
}
