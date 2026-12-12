package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.MarcaRequestDTO;
import com.danilocs.web_final_project.dto.MarcaResponseDTO;
import com.danilocs.web_final_project.dto.PaginaMarcasDTO;
import com.danilocs.web_final_project.exceptions.ParametrosInvalidosException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionMarcaException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import com.danilocs.web_final_project.model.Marca;
import com.danilocs.web_final_project.model.TipoPrueba;
import com.danilocs.web_final_project.repository.InscripcionRepository;
import com.danilocs.web_final_project.repository.MarcaRepository;
import com.danilocs.web_final_project.repository.TipoPruebaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarcaServiceTest {

    private static final String ID_MARCA = "M002";
    private static final String ID_ATLETA = "95051200123";
    private static final String ID_COMP = "C004";
    private static final Integer ID_TIPO = 1;
    private static final LocalDate INICIO_COMP = LocalDate.of(2024, 6, 1);
    private static final LocalDate FIN_COMP = LocalDate.of(2024, 6, 10);

    @Mock
    private MarcaRepository marcaRepository;

    @Mock
    private InscripcionRepository inscripcionRepository;

    @Mock
    private TipoPruebaRepository tipoPruebaRepository;

    @Spy
    private ValidadorMarca validadorMarca;

    @InjectMocks
    private MarcaService marcaService;

    private Atleta atleta() {
        return new Atleta(ID_ATLETA, "Juan", "Pérez Rodríguez",
                LocalDate.of(1997, 11, 21), "M", "5551234567", "Profesional", null);
    }

    private Competencia competencia(String estado, LocalDate inicio, LocalDate fin) {
        return new Competencia(ID_COMP, "Juegos Nacionales", estado, inicio, fin, "ESTSC");
    }

    private Inscripcion inscripcion(String estado) {
        Inscripcion inscripcion = new Inscripcion(
                new InscripcionId(ID_ATLETA, ID_COMP), INICIO_COMP, null, "Participante", 0, null);
        inscripcion.setAtleta(atleta());
        inscripcion.setCompetencia(competencia(estado, INICIO_COMP, FIN_COMP));
        return inscripcion;
    }

    private TipoPrueba tipoPrueba() {
        return new TipoPrueba(ID_TIPO, "100m planos", "segundos");
    }

    private Marca marca(String id, BigDecimal valor, Integer puesto, LocalDate fecha) {
        Marca marca = new Marca(id, ID_ATLETA, ID_COMP, valor, puesto, fecha, ID_TIPO);
        marca.setInscripcion(inscripcion("En curso"));
        marca.setTipoPrueba(tipoPrueba());
        return marca;
    }

    private MarcaRequestDTO dto(BigDecimal valor, Integer puesto, LocalDate fecha) {
        return new MarcaRequestDTO(ID_ATLETA, ID_COMP, ID_TIPO, valor, puesto, fecha);
    }

    private String mensaje(Runnable accion) {
        return assertThrows(ValidacionMarcaException.class, accion::run).getMessage();
    }

    private void prepararAlta(Competencia competencia, boolean duplicado) {
        Inscripcion inscripcion = new Inscripcion(
                new InscripcionId(ID_ATLETA, ID_COMP), INICIO_COMP, null, "Participante", 0, null);
        inscripcion.setAtleta(atleta());
        inscripcion.setCompetencia(competencia);
        when(inscripcionRepository.findById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(Optional.of(inscripcion));
        lenient().when(tipoPruebaRepository.findById(ID_TIPO))
                .thenReturn(Optional.of(tipoPrueba()));
        lenient().when(marcaRepository.existeDuplicado(ID_ATLETA, ID_COMP, ID_TIPO))
                .thenReturn(duplicado);
    }

    @Test
    void listadoAplicaDefaultsYDevuelveMetadatosYFilas() {
        Marca marca = marca(ID_MARCA, new BigDecimal("9.92"), 1, INICIO_COMP);
        when(marcaRepository.buscarPaginado(isNull(), isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(new PageImpl<>(List.of(marca), PageRequest.of(0, 10), 1));

        PaginaMarcasDTO pagina = marcaService.obtenerPagina(null, null, null, null);

        assertEquals(0, pagina.page());
        assertEquals(10, pagina.size());
        assertEquals(1L, pagina.totalElements());
        assertEquals(1, pagina.totalPages());
        assertEquals(1, pagina.content().size());
        MarcaResponseDTO fila = pagina.content().get(0);
        assertEquals(ID_MARCA, fila.idMarca());
        assertEquals(ID_ATLETA, fila.idAtleta());
        assertEquals("Juan", fila.nombreAtleta());
        assertEquals("Pérez Rodríguez", fila.apellidosAtleta());
        assertEquals(ID_ATLETA, fila.ciAtleta());
        assertEquals("Juegos Nacionales", fila.nombreComp());
        assertEquals("En curso", fila.estadoComp());
        assertEquals("100m planos", fila.nombreTipoPrueba());
        assertEquals("segundos", fila.unidadMedida());
        assertEquals(new BigDecimal("9.92"), fila.valorMarca());
        assertEquals(1, fila.puesto());
        assertEquals(INICIO_COMP, fila.fechaRegMarca());
    }

    @Test
    void listadoAplicaBusquedaFiltroYPaginacion() {
        when(tipoPruebaRepository.existsById(2)).thenReturn(true);
        when(marcaRepository.buscarPaginado("%perez%", 2, PageRequest.of(1, 20)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(1, 20), 0));

        PaginaMarcasDTO pagina = marcaService.obtenerPagina("1", "20", "  perez ", "2");

        assertEquals(1, pagina.page());
        assertEquals(20, pagina.size());
        assertEquals(0, pagina.totalElements());
        verify(tipoPruebaRepository).existsById(2);
        verify(marcaRepository).buscarPaginado("%perez%", 2, PageRequest.of(1, 20));
    }

    @Test
    void listadoFueraDeRangoDevuelveVacioConLosTotalesReales() {
        when(marcaRepository.buscarPaginado(isNull(), isNull(), eq(PageRequest.of(99, 2))))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(99, 2), 6));

        PaginaMarcasDTO pagina = marcaService.obtenerPagina("99", "2", null, null);

        assertTrue(pagina.content().isEmpty());
        assertEquals(6L, pagina.totalElements());
        assertEquals(3, pagina.totalPages());
    }

    @Test
    void listadoRechazaParametrosYFiltrosInvalidos() {
        assertThrows(ParametrosInvalidosException.class,
                () -> marcaService.obtenerPagina("-1", "10", null, null));
        assertThrows(ParametrosInvalidosException.class,
                () -> marcaService.obtenerPagina("0", "101", null, null));
        assertThrows(ParametrosInvalidosException.class,
                () -> marcaService.obtenerPagina("0", "10", null, "abc"));

        when(tipoPruebaRepository.existsById(99)).thenReturn(false);
        assertEquals(ValidadorMarca.MENSAJE_FILTRO_TIPO_INVALIDO,
                mensaje(() -> marcaService.obtenerPagina("0", "10", null, "99")));
    }

    @Test
    void detalleDevuelveElContratoCompleto() {
        when(marcaRepository.findById(ID_MARCA))
                .thenReturn(Optional.of(marca(ID_MARCA, new BigDecimal("9.92"), 1, INICIO_COMP)));

        MarcaResponseDTO dto = marcaService.obtener(ID_MARCA);

        assertEquals(ID_MARCA, dto.idMarca());
        assertEquals(ID_ATLETA, dto.idAtleta());
        assertEquals("Juan", dto.nombreAtleta());
        assertEquals("Pérez Rodríguez", dto.apellidosAtleta());
        assertEquals(ID_ATLETA, dto.ciAtleta());
        assertEquals(ID_COMP, dto.idComp());
        assertEquals("Juegos Nacionales", dto.nombreComp());
        assertEquals("En curso", dto.estadoComp());
        assertEquals(ID_TIPO, dto.idTipoPrueba());
        assertEquals("100m planos", dto.nombreTipoPrueba());
        assertEquals("segundos", dto.unidadMedida());
        assertEquals(new BigDecimal("9.92"), dto.valorMarca());
        assertEquals(1, dto.puesto());
        assertEquals(INICIO_COMP, dto.fechaRegMarca());
    }

    @Test
    void detalleDevuelve404ConIdInvalidoODeLongitudDistintaDeCinco() {
        assertEquals("No existe una marca con el ID M1.",
                assertThrows(RecursoNoEncontradoException.class,
                        () -> marcaService.obtener("M1")).getMessage());
        assertEquals("No existe una marca con el ID M12345.",
                assertThrows(RecursoNoEncontradoException.class,
                        () -> marcaService.obtener("M12345")).getMessage());
        assertEquals("No existe una marca con el ID .",
                assertThrows(RecursoNoEncontradoException.class,
                        () -> marcaService.obtener(null)).getMessage());
        verifyNoInteractions(marcaRepository);
    }

    @Test
    void detalleDevuelve404CuandoLaMarcaNoExiste() {
        when(marcaRepository.findById("M9999")).thenReturn(Optional.empty());

        assertEquals("No existe una marca con el ID M9999.",
                assertThrows(RecursoNoEncontradoException.class,
                        () -> marcaService.obtener(" M9999 ")).getMessage());
    }

    @Test
    void altaCreaLaMarcaConIdGeneradoYDevuelveElRecurso() {
        prepararAlta(competencia("En curso", INICIO_COMP, FIN_COMP), false);
        when(marcaRepository.obtenerMaximoNumero()).thenReturn(12L);
        when(marcaRepository.saveAndFlush(any(Marca.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        MarcaResponseDTO creada = marcaService.crear(
                dto(new BigDecimal("9.92"), 1, INICIO_COMP));

        assertEquals("M013", creada.idMarca());
        assertEquals(new BigDecimal("9.92"), creada.valorMarca());
        assertEquals(1, creada.puesto());
        assertEquals(INICIO_COMP, creada.fechaRegMarca());
        assertEquals("Juegos Nacionales", creada.nombreComp());
        assertEquals("100m planos", creada.nombreTipoPrueba());

        ArgumentCaptor<Marca> captor = ArgumentCaptor.forClass(Marca.class);
        verify(marcaRepository).saveAndFlush(captor.capture());
        Marca guardada = captor.getValue();
        assertEquals("M013", guardada.getIdMarca());
        assertEquals(ID_ATLETA, guardada.getIdAtleta());
        assertEquals(ID_COMP, guardada.getIdComp());
        assertEquals(ID_TIPO, guardada.getIdTipoPrueba());
    }

    @Test
    void altaRechazaInscripcionObligatoriaEInscripcionInexistente() {
        assertEquals(ValidadorMarca.MENSAJE_INSCRIPCION_OBLIGATORIA,
                mensaje(() -> marcaService.crear(new MarcaRequestDTO(
                        null, ID_COMP, ID_TIPO, new BigDecimal("9.92"), 1, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_INSCRIPCION_OBLIGATORIA,
                mensaje(() -> marcaService.crear(new MarcaRequestDTO(
                        ID_ATLETA, "  ", ID_TIPO, new BigDecimal("9.92"), 1, INICIO_COMP))));
        verifyNoInteractions(inscripcionRepository);

        when(inscripcionRepository.findById(new InscripcionId(ID_ATLETA, ID_COMP)))
                .thenReturn(Optional.empty());
        assertEquals(ValidadorMarca.MENSAJE_INSCRIPCION_NO_EXISTE,
                mensaje(() -> marcaService.crear(
                        dto(new BigDecimal("9.92"), 1, INICIO_COMP))));
    }

    @Test
    void altaRechazaTipoObligatorioEInexistente() {
        prepararAlta(competencia("En curso", INICIO_COMP, FIN_COMP), false);
        assertEquals(ValidadorMarca.MENSAJE_TIPO_OBLIGATORIO,
                mensaje(() -> marcaService.crear(new MarcaRequestDTO(
                        ID_ATLETA, ID_COMP, null, new BigDecimal("9.92"), 1, INICIO_COMP))));

        when(tipoPruebaRepository.findById(99)).thenReturn(Optional.empty());
        assertEquals(ValidadorMarca.MENSAJE_TIPO_NO_EXISTE,
                mensaje(() -> marcaService.crear(new MarcaRequestDTO(
                        ID_ATLETA, ID_COMP, 99, new BigDecimal("9.92"), 1, INICIO_COMP))));
    }

    @Test
    void altaSoloPermiteCompetenciasEnCursoOFinalizada() {
        prepararAlta(competencia("Programada", INICIO_COMP, FIN_COMP), false);

        assertEquals(ValidadorMarca.MENSAJE_COMPETENCIA_NO_HABILITADA,
                mensaje(() -> marcaService.crear(
                        dto(new BigDecimal("9.92"), 1, INICIO_COMP))));
        verify(marcaRepository, never()).saveAndFlush(any());
    }

    @Test
    void altaValidaValorPuestoYFechaEnOrden() {
        prepararAlta(competencia("En curso", INICIO_COMP, FIN_COMP), false);

        assertEquals(ValidadorMarca.MENSAJE_VALOR_OBLIGATORIO,
                mensaje(() -> marcaService.crear(dto(null, null, INICIO_COMP.minusDays(5)))));
        assertEquals(ValidadorMarca.MENSAJE_VALOR_INVALIDO,
                mensaje(() -> marcaService.crear(dto(BigDecimal.ZERO, 0, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_OBLIGATORIO,
                mensaje(() -> marcaService.crear(dto(new BigDecimal("9.92"), null, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> marcaService.crear(dto(new BigDecimal("9.92"), 0, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> marcaService.crear(dto(new BigDecimal("9.92"), 1000, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_FECHA_ANTERIOR,
                mensaje(() -> marcaService.crear(
                        dto(new BigDecimal("9.92"), 1, INICIO_COMP.minusDays(1)))));
        assertEquals(ValidadorMarca.MENSAJE_FECHA_POSTERIOR,
                mensaje(() -> marcaService.crear(
                        dto(new BigDecimal("9.92"), 1, FIN_COMP.plusDays(1)))));
        verify(marcaRepository, never()).saveAndFlush(any());
    }

    @Test
    void altaRechazaDuplicadoYNoGuarda() {
        prepararAlta(competencia("En curso", INICIO_COMP, FIN_COMP), true);

        assertEquals(ValidadorMarca.MENSAJE_DUPLICADO,
                mensaje(() -> marcaService.crear(
                        dto(new BigDecimal("9.92"), 1, INICIO_COMP))));
        verify(marcaRepository, never()).saveAndFlush(any());
    }

    @Test
    void altaRechazaCuandoNoHayCodigoDisponible() {
        prepararAlta(competencia("En curso", INICIO_COMP, FIN_COMP), false);
        when(marcaRepository.obtenerMaximoNumero()).thenReturn(999L);

        assertEquals(ValidadorMarca.MENSAJE_CODIGO_NO_DISPONIBLE,
                mensaje(() -> marcaService.crear(
                        dto(new BigDecimal("9.92"), 1, INICIO_COMP))));
        verify(marcaRepository, never()).saveAndFlush(any());
    }

    @Test
    void edicionIgnoraIdentidadInscripcionYTipoDelCuerpo() {
        Marca existente = marca(ID_MARCA, new BigDecimal("9.80"), 2, INICIO_COMP);
        existente.getInscripcion().setCompetencia(
                competencia("Programada", INICIO_COMP, FIN_COMP));
        when(marcaRepository.findById(ID_MARCA)).thenReturn(Optional.of(existente));

        MarcaResponseDTO actualizada = marcaService.actualizar(
                ID_MARCA,
                new MarcaRequestDTO("99999999999", "C999", 3,
                        new BigDecimal("10.50"), 1, FIN_COMP));

        assertEquals(ID_MARCA, actualizada.idMarca());
        assertEquals(ID_ATLETA, actualizada.idAtleta());
        assertEquals(ID_COMP, actualizada.idComp());
        assertEquals(ID_TIPO, actualizada.idTipoPrueba());
        assertEquals(new BigDecimal("10.50"), actualizada.valorMarca());
        assertEquals(1, actualizada.puesto());
        assertEquals(FIN_COMP, actualizada.fechaRegMarca());
        verify(marcaRepository).flush();
    }

    @Test
    void edicionConservaLaFechaHeredadaFueraDeRangoSiNoSeModifica() {
        LocalDate heredada = INICIO_COMP.minusYears(2);
        Marca existente = marca(ID_MARCA, new BigDecimal("9.80"), 2, heredada);
        when(marcaRepository.findById(ID_MARCA)).thenReturn(Optional.of(existente));

        MarcaResponseDTO actualizada = marcaService.actualizar(
                ID_MARCA, dto(new BigDecimal("10.50"), 1, heredada));

        assertEquals(heredada, actualizada.fechaRegMarca());
        verify(marcaRepository).flush();
    }

    @Test
    void edicionDevuelve404ConIdInvalidoONoExistente() {
        assertEquals("No existe una marca con el ID M1.",
                assertThrows(RecursoNoEncontradoException.class,
                        () -> marcaService.actualizar("M1", dto(new BigDecimal("1.00"), 1, null)))
                        .getMessage());
        verifyNoInteractions(marcaRepository);

        when(marcaRepository.findById("M9999")).thenReturn(Optional.empty());
        assertEquals("No existe una marca con el ID M9999.",
                assertThrows(RecursoNoEncontradoException.class,
                        () -> marcaService.actualizar("M9999", dto(new BigDecimal("1.00"), 1, null)))
                        .getMessage());
    }

    @Test
    void edicionValidaValorPuestoYFecha() {
        when(marcaRepository.findById(ID_MARCA))
                .thenReturn(Optional.of(marca(ID_MARCA, new BigDecimal("9.80"), 2, INICIO_COMP)));

        assertEquals(ValidadorMarca.MENSAJE_VALOR_OBLIGATORIO,
                mensaje(() -> marcaService.actualizar(ID_MARCA, dto(null, null, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_VALOR_INVALIDO,
                mensaje(() -> marcaService.actualizar(
                        ID_MARCA, dto(BigDecimal.ZERO, 0, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_OBLIGATORIO,
                mensaje(() -> marcaService.actualizar(
                        ID_MARCA, dto(new BigDecimal("1.00"), null, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> marcaService.actualizar(
                        ID_MARCA, dto(new BigDecimal("1.00"), 0, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_PUESTO_INVALIDO,
                mensaje(() -> marcaService.actualizar(
                        ID_MARCA, dto(new BigDecimal("1.00"), 1000, INICIO_COMP))));
        assertEquals(ValidadorMarca.MENSAJE_FECHA_ANTERIOR,
                mensaje(() -> marcaService.actualizar(
                        ID_MARCA, dto(new BigDecimal("1.00"), 1, INICIO_COMP.minusDays(1)))));
        assertEquals(ValidadorMarca.MENSAJE_FECHA_POSTERIOR,
                mensaje(() -> marcaService.actualizar(
                        ID_MARCA, dto(new BigDecimal("1.00"), 1, FIN_COMP.plusDays(1)))));
        verify(marcaRepository, never()).flush();
    }

    @Test
    void borradoEliminaLaMarcaExistente() {
        Marca existente = marca(ID_MARCA, new BigDecimal("9.80"), 2, INICIO_COMP);
        when(marcaRepository.findById(ID_MARCA)).thenReturn(Optional.of(existente));

        marcaService.eliminar(ID_MARCA);

        verify(marcaRepository).delete(existente);
        verify(marcaRepository).flush();
    }

    @Test
    void borradoDevuelve404ConIdInvalidoONoExistente() {
        assertEquals("No existe una marca con el ID M1.",
                assertThrows(RecursoNoEncontradoException.class,
                        () -> marcaService.eliminar("M1")).getMessage());
        verifyNoInteractions(marcaRepository);

        when(marcaRepository.findById("M9999")).thenReturn(Optional.empty());
        assertEquals("No existe una marca con el ID M9999.",
                assertThrows(RecursoNoEncontradoException.class,
                        () -> marcaService.eliminar("M9999")).getMessage());
    }

    @Test
    void altaMapeaDatosHeredadosNulosSinCorregirlos() {
        Marca heredada = marca("MZZZ9", null, null, null);
        when(marcaRepository.buscarPaginado(isNull(), isNull(), eq(PageRequest.of(0, 10))))
                .thenReturn(new PageImpl<>(List.of(heredada), PageRequest.of(0, 10), 1));

        MarcaResponseDTO fila = marcaService.obtenerPagina(null, null, null, null)
                .content().get(0);

        assertEquals("MZZZ9", fila.idMarca());
        assertNull(fila.valorMarca());
        assertNull(fila.puesto());
        assertNull(fila.fechaRegMarca());
    }
}
