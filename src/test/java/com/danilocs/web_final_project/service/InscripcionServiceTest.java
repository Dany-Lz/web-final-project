package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.InscripcionRequestDTO;
import com.danilocs.web_final_project.dto.InscripcionResponseDTO;
import com.danilocs.web_final_project.dto.PaginaInscripcionesDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionInscripcionException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Entrenador;
import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.EntrenadorRepository;
import com.danilocs.web_final_project.repository.InscripcionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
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
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InscripcionServiceTest {

    private static final String ID_ATLETA = "95051200123";
    private static final String ID_COMP = "C003";
    private static final String CI_ENTRENADOR = "75031000001";
    private static final LocalDate INICIO_COMP = LocalDate.of(2026, 10, 5);
    private static final LocalDate FIN_COMP = LocalDate.of(2026, 10, 10);

    @Mock
    private InscripcionRepository inscripcionRepository;

    @Mock
    private AtletaRepository atletaRepository;

    @Mock
    private CompetenciaRepository competenciaRepository;

    @Mock
    private EntrenadorRepository entrenadorRepository;

    @Spy
    private ValidadorInscripcion validadorInscripcion;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private InscripcionService inscripcionService;

    @BeforeEach
    void inyectarEntityManager() {
        ReflectionTestUtils.setField(inscripcionService, "entityManager", entityManager);
    }

    private Atleta atleta() {
        return new Atleta(ID_ATLETA, "Juan", "Pérez Rodríguez",
                LocalDate.of(1997, 11, 21), "M", "5551234567", "Profesional", null);
    }

    private Competencia competencia(String estado, LocalDate inicio, LocalDate fin) {
        return new Competencia(ID_COMP, "Copa de la Amistad", estado, inicio, fin, "ESTSC");
    }

    private Entrenador entrenador() {
        return new Entrenador(CI_ENTRENADOR, "Pedro", "Entrenador", "Calle 1");
    }

    private Inscripcion inscripcion(LocalDate fechaInicio, LocalDate fechaFin,
                                     String resultado, Integer medallas, Boolean estaCompleta) {
        Inscripcion inscripcion = new Inscripcion(
                new InscripcionId(ID_ATLETA, ID_COMP), fechaInicio, fechaFin,
                resultado, medallas, entrenador());
        inscripcion.setAtleta(atleta());
        inscripcion.setCompetencia(competencia("En curso", INICIO_COMP, FIN_COMP));
        ReflectionTestUtils.setField(inscripcion, "estaCompleta", estaCompleta);
        return inscripcion;
    }

    private void refrescarConEstaCompleta(Boolean valor) {
        doAnswer(invocacion -> {
            Inscripcion inscripcion = invocacion.getArgument(0, Inscripcion.class);
            ReflectionTestUtils.setField(inscripcion, "estaCompleta", valor);
            return null;
        }).when(entityManager).refresh(any(Inscripcion.class));
    }

    @Test
    void listaConValoresPorDefectoYMetadatosDePagina() {
        Inscripcion inscripcion = inscripcion(
                INICIO_COMP, null, "Participante", 0, false);
        Page<Inscripcion> pagina = new PageImpl<>(
                List.of(inscripcion), PageRequest.of(0, 10), 1);
        when(inscripcionRepository.buscarPaginado(
                isNull(), isNull(), isNull(), isNull(), isNull(),
                eq(PageRequest.of(0, 10)))).thenReturn(pagina);

        PaginaInscripcionesDTO resultado = inscripcionService.obtenerPagina(
                null, null, null, null, null, null, null);

        assertEquals(0, resultado.page());
        assertEquals(10, resultado.size());
        assertEquals(1, resultado.totalElements());
        assertEquals(1, resultado.totalPages());
        assertEquals(1, resultado.content().size());
        assertEquals("Juan Pérez Rodríguez", resultado.content().get(0).nombreAtleta());
        assertEquals("Copa de la Amistad", resultado.content().get(0).nombreComp());
        assertEquals("En curso", resultado.content().get(0).estadoComp());
        assertEquals("Pedro Entrenador", resultado.content().get(0).nombreEntrenador());
        assertEquals(CI_ENTRENADOR, resultado.content().get(0).ciEntrenador());
        assertEquals(false, resultado.content().get(0).estaCompleta());
    }

    @Test
    void listaConBusquedaYFiltrosNormalizados() {
        when(inscripcionRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron(" Pérez "),
                "C003", "En curso", "Ganador", Boolean.FALSE,
                PageRequest.of(1, 5)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(1, 5), 0));

        inscripcionService.obtenerPagina(
                "1", "5", " Pérez ", " C003 ", " En curso ", " Ganador ", "false");

        verify(inscripcionRepository).buscarPaginado(
                BusquedaNormalizada.construirPatron(" Pérez "),
                "C003", "En curso", "Ganador", Boolean.FALSE,
                PageRequest.of(1, 5));
    }

    @Test
    void detalleDevuelveLaInscripcionConMarcasAsociadas() {
        Inscripcion inscripcion = inscripcion(
                INICIO_COMP, FIN_COMP, "Ganador", 2, true);
        when(inscripcionRepository.findById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(Optional.of(inscripcion));
        when(inscripcionRepository.contarMarcas(ID_ATLETA, ID_COMP)).thenReturn(2L);

        InscripcionResponseDTO resultado = inscripcionService.obtener(
                " " + ID_ATLETA + " ", " " + ID_COMP + " ");

        assertEquals(ID_ATLETA, resultado.idAtleta());
        assertEquals(ID_COMP, resultado.idComp());
        assertEquals("Ganador", resultado.resultado());
        assertEquals(2L, resultado.marcasAsociadas());
        assertTrue(resultado.estaCompleta());
    }

    @Test
    void detalleInexistenteResponde404() {
        when(inscripcionRepository.findById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(Optional.empty());

        RecursoNoEncontradoException excepcion = assertThrows(
                RecursoNoEncontradoException.class,
                () -> inscripcionService.obtener(ID_ATLETA, ID_COMP));

        assertEquals(ValidadorInscripcion.MENSAJE_NO_ENCONTRADA, excepcion.getMessage());
    }

    @Test
    void creaAplicandoValoresPorDefectoYRefrescaEstaCompleta() {
        InscripcionRequestDTO dto = new InscripcionRequestDTO(
                ID_ATLETA, ID_COMP, INICIO_COMP, null, null, null, CI_ENTRENADOR);
        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.of(atleta()));
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia("Programada", INICIO_COMP, FIN_COMP)));
        when(entrenadorRepository.findById(CI_ENTRENADOR))
                .thenReturn(Optional.of(entrenador()));
        when(inscripcionRepository.existsById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(false);
        when(inscripcionRepository.contarMarcas(ID_ATLETA, ID_COMP)).thenReturn(0L);
        refrescarConEstaCompleta(false);

        InscripcionResponseDTO resultado = inscripcionService.crear(dto);

        assertEquals(ID_ATLETA, resultado.idAtleta());
        assertEquals(ID_COMP, resultado.idComp());
        assertEquals(INICIO_COMP, resultado.fechaInicioInsc());
        assertNull(resultado.fechaFinReal());
        assertEquals("Participante", resultado.resultado());
        assertEquals(0, resultado.cantMedallas());
        assertEquals(false, resultado.estaCompleta());
        assertEquals(CI_ENTRENADOR, resultado.ciEntrenador());
        verify(entityManager).persist(any(Inscripcion.class));
        verify(entityManager).flush();
        verify(entityManager).refresh(any(Inscripcion.class));
    }

    @Test
    void creaRechazaAtletaInexistenteAntesDeConsultarLaCompetencia() {
        InscripcionRequestDTO dto = new InscripcionRequestDTO(
                ID_ATLETA, ID_COMP, INICIO_COMP, null, null, null, null);
        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.empty());

        ValidacionInscripcionException excepcion = assertThrows(
                ValidacionInscripcionException.class,
                () -> inscripcionService.crear(dto));

        assertEquals(ValidadorInscripcion.MENSAJE_ATLETA_NO_EXISTE, excepcion.getMessage());
        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void creaRechazaCompetenciaInexistenteYNoProgramada() {
        InscripcionRequestDTO dto = new InscripcionRequestDTO(
                ID_ATLETA, ID_COMP, INICIO_COMP, null, null, null, null);
        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.of(atleta()));
        when(competenciaRepository.findById(ID_COMP)).thenReturn(Optional.empty());

        assertEquals(ValidadorInscripcion.MENSAJE_COMPETENCIA_NO_EXISTE,
                assertThrows(ValidacionInscripcionException.class,
                        () -> inscripcionService.crear(dto)).getMessage());

        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia("En curso", INICIO_COMP, FIN_COMP)));

        assertEquals(ValidadorInscripcion.MENSAJE_COMPETENCIA_NO_PROGRAMADA,
                assertThrows(ValidacionInscripcionException.class,
                        () -> inscripcionService.crear(dto)).getMessage());
    }

    @Test
    void creaRechazaFechasYResultadosInvalidosEnElOrdenEsperado() {
        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.of(atleta()));
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia("Programada", INICIO_COMP, FIN_COMP)));

        InscripcionRequestDTO inicioAnterior = new InscripcionRequestDTO(
                ID_ATLETA, ID_COMP, INICIO_COMP.minusDays(1), null, null, null, null);
        assertEquals(ValidadorInscripcion.MENSAJE_FECHA_INICIO_ANTERIOR,
                assertThrows(ValidacionInscripcionException.class,
                        () -> inscripcionService.crear(inicioAnterior)).getMessage());

        InscripcionRequestDTO finEnProgramada = new InscripcionRequestDTO(
                ID_ATLETA, ID_COMP, INICIO_COMP, FIN_COMP, null, null, null);
        assertEquals(ValidadorInscripcion.MENSAJE_FIN_EN_PROGRAMADA,
                assertThrows(ValidacionInscripcionException.class,
                        () -> inscripcionService.crear(finEnProgramada)).getMessage());

        InscripcionRequestDTO ganadorSinFin = new InscripcionRequestDTO(
                ID_ATLETA, ID_COMP, INICIO_COMP, null, "Ganador", null, null);
        assertEquals(ValidadorInscripcion.MENSAJE_RESULTADO_SIN_FIN,
                assertThrows(ValidacionInscripcionException.class,
                        () -> inscripcionService.crear(ganadorSinFin)).getMessage());

        InscripcionRequestDTO medallasNegativas = new InscripcionRequestDTO(
                ID_ATLETA, ID_COMP, INICIO_COMP, null, null, -1, null);
        assertEquals(ValidadorInscripcion.MENSAJE_MEDALLAS_INVALIDAS,
                assertThrows(ValidacionInscripcionException.class,
                        () -> inscripcionService.crear(medallasNegativas)).getMessage());

        verify(entityManager, never()).persist(any(Inscripcion.class));
    }

    @Test
    void creaRechazaEntrenadorInexistenteYDuplicado() {
        InscripcionRequestDTO dto = new InscripcionRequestDTO(
                ID_ATLETA, ID_COMP, INICIO_COMP, null, null, null, CI_ENTRENADOR);
        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.of(atleta()));
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia("Programada", INICIO_COMP, FIN_COMP)));
        when(entrenadorRepository.findById(CI_ENTRENADOR)).thenReturn(Optional.empty());

        assertEquals(ValidadorInscripcion.MENSAJE_ENTRENADOR_NO_EXISTE,
                assertThrows(ValidacionInscripcionException.class,
                        () -> inscripcionService.crear(dto)).getMessage());

        when(entrenadorRepository.findById(CI_ENTRENADOR))
                .thenReturn(Optional.of(entrenador()));
        when(inscripcionRepository.existsById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(true);

        assertEquals(ValidadorInscripcion.MENSAJE_DUPLICADO,
                assertThrows(ValidacionInscripcionException.class,
                        () -> inscripcionService.crear(dto)).getMessage());

        verify(entityManager, never()).persist(any(Inscripcion.class));
    }

    @Test
    void actualizaIgnorandoLaIdentidadDelCuerpoYRespetaLaRuta() {
        Inscripcion existente = inscripcion(
                INICIO_COMP, null, "Participante", 0, false);
        when(inscripcionRepository.findById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(Optional.of(existente));
        when(entrenadorRepository.findById(CI_ENTRENADOR))
                .thenReturn(Optional.of(entrenador()));
        when(inscripcionRepository.contarMarcas(ID_ATLETA, ID_COMP)).thenReturn(1L);
        refrescarConEstaCompleta(true);

        InscripcionRequestDTO dto = new InscripcionRequestDTO(
                "99999999999", "C999", INICIO_COMP, FIN_COMP, "Ganador", 3, CI_ENTRENADOR);

        InscripcionResponseDTO resultado = inscripcionService.actualizar(
                ID_ATLETA, ID_COMP, dto);

        assertEquals(ID_ATLETA, resultado.idAtleta());
        assertEquals(ID_COMP, resultado.idComp());
        assertEquals(FIN_COMP, resultado.fechaFinReal());
        assertEquals("Ganador", resultado.resultado());
        assertEquals(3, resultado.cantMedallas());
        assertEquals(true, resultado.estaCompleta());
        assertEquals(1L, resultado.marcasAsociadas());
        verify(entityManager).flush();
    }

    @Test
    void actualizarInexistenteResponde404AntesDeValidarElCuerpo() {
        when(inscripcionRepository.findById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(Optional.empty());

        assertEquals(ValidadorInscripcion.MENSAJE_NO_ENCONTRADA,
                assertThrows(RecursoNoEncontradoException.class,
                        () -> inscripcionService.actualizar(ID_ATLETA, ID_COMP, null))
                        .getMessage());
    }

    @Test
    void eliminaLaInscripcionExistente() {
        Inscripcion existente = inscripcion(
                INICIO_COMP, null, "Participante", 0, false);
        when(inscripcionRepository.findById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(Optional.of(existente));

        inscripcionService.eliminar(ID_ATLETA, ID_COMP);

        verify(inscripcionRepository).delete(existente);
        verify(inscripcionRepository).flush();
    }

    @Test
    void eliminarInexistenteResponde404SinModificarNada() {
        when(inscripcionRepository.findById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> inscripcionService.eliminar(ID_ATLETA, ID_COMP));

        verify(inscripcionRepository, never()).delete(any());
        verify(inscripcionRepository, never()).flush();
    }
}
