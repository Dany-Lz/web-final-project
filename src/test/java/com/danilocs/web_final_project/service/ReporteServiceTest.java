package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaElegibleDTO;
import com.danilocs.web_final_project.dto.MedalleroDTO;
import com.danilocs.web_final_project.dto.PodioGrupoDTO;
import com.danilocs.web_final_project.dto.PodioMarcaDTO;
import com.danilocs.web_final_project.dto.ProgresionDTO;
import com.danilocs.web_final_project.exceptions.ValidacionReporteException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import com.danilocs.web_final_project.model.Marca;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.model.TipoPrueba;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.InscripcionRepository;
import com.danilocs.web_final_project.repository.MarcaRepository;
import com.danilocs.web_final_project.repository.MedallasPaisProjection;
import com.danilocs.web_final_project.repository.PaisRepository;
import com.danilocs.web_final_project.repository.TipoPruebaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    private static final String ID_COMP = "C004";
    private static final String ID_ATLETA = "97010100456";
    private static final Integer ID_TIPO = 1;

    @Mock
    private PaisRepository paisRepository;

    @Mock
    private InscripcionRepository inscripcionRepository;

    @Mock
    private MarcaRepository marcaRepository;

    @Mock
    private CompetenciaRepository competenciaRepository;

    @Mock
    private AtletaRepository atletaRepository;

    @Mock
    private TipoPruebaRepository tipoPruebaRepository;

    private ReporteService service;

    @BeforeEach
    void crearServicio() {
        ValidadorReporte validador = new ValidadorReporte(
                competenciaRepository, atletaRepository, tipoPruebaRepository);
        service = new ReporteService(paisRepository, inscripcionRepository, marcaRepository,
                competenciaRepository, validador, new CalculadoraProgresion());
    }

    private Competencia competencia(String id, String nombre, String estado, LocalDate inicio) {
        return new Competencia(id, nombre, estado, inicio, inicio == null ? null : inicio.plusDays(5),
                "ESTSC");
    }

    private Atleta atleta(String id, String nombre, String apellidos,
                          String idPais, String nombrePais) {
        return new Atleta(id, nombre, apellidos, LocalDate.of(2000, 1, 1),
                "M", "5551234567", "Amateur", new Pais(idPais, nombrePais));
    }

    private Marca marca(String idMarca, String idComp, BigDecimal valor, Integer puesto,
                        Integer idTipo, String nombreTipo, String unidad,
                        String nombreComp, LocalDate inicioComp, Atleta atleta) {
        Marca marca = new Marca(idMarca, atleta.getNumId(), idComp, valor, puesto, null, idTipo);
        Inscripcion inscripcion = new Inscripcion(
                new InscripcionId(atleta.getNumId(), idComp), null, null, null, 0, null);
        inscripcion.setAtleta(atleta);
        inscripcion.setCompetencia(competencia(idComp, nombreComp, "Finalizada", inicioComp));
        marca.setInscripcion(inscripcion);
        marca.setTipoPrueba(new TipoPrueba(idTipo, nombreTipo, unidad));
        return marca;
    }

    private MedallasPaisProjection medallas(String idPais, Long total) {
        return new MedallasPaisProjection() {
            @Override
            public String getIdPais() {
                return idPais;
            }

            @Override
            public Long getTotalMedallas() {
                return total;
            }
        };
    }

    private Atleta atletaAna() {
        return atleta(ID_ATLETA, "Ana", "Martínez Sánchez", "MEX", "México");
    }

    private Marca marcaProgresion(String idMarca, String idComp, String valor, Integer puesto,
                                  String nombreComp, LocalDate inicioComp, LocalDate registro) {
        Marca marca = marca(idMarca, idComp, valor == null ? null : new BigDecimal(valor), puesto,
                ID_TIPO, "100m planos", "segundos", nombreComp, inicioComp, atletaAna());
        marca.setFechaRegMarca(registro);
        return marca;
    }

    @Test
    void medalleroSinFiltroIncluyePaisesEnCeroYOrdenaPorTotal() {
        when(paisRepository.findAllByOrderByNombreAscIdAsc()).thenReturn(List.of(
                new Pais("CUB", "Cuba"),
                new Pais("ESP", "España"),
                new Pais("MEX", "México"),
                new Pais("VEN", "Venezuela")));
        when(inscripcionRepository.sumarMedallasPorPais(null)).thenReturn(List.of(
                medallas("MEX", 4L),
                medallas("CUB", 3L)));

        List<MedalleroDTO> medallero = service.obtenerMedallero(null);

        assertEquals(List.of("MEX", "CUB", "ESP", "VEN"),
                medallero.stream().map(MedalleroDTO::idPais).toList());
        assertEquals(List.of(4L, 3L, 0L, 0L),
                medallero.stream().map(MedalleroDTO::totalMedallas).toList());
        verify(inscripcionRepository).sumarMedallasPorPais(null);
    }

    @Test
    void medalleroConIdCompEnBlancoConsultaTodas() {
        when(paisRepository.findAllByOrderByNombreAscIdAsc())
                .thenReturn(List.of(new Pais("CUB", "Cuba")));
        when(inscripcionRepository.sumarMedallasPorPais(null))
                .thenReturn(List.of(medallas("CUB", 2L)));

        List<MedalleroDTO> medallero = service.obtenerMedallero("   ");

        assertEquals(1, medallero.size());
        assertEquals(2L, medallero.get(0).totalMedallas());
        verifyNoInteractions(competenciaRepository);
    }

    @Test
    void medalleroAcotaALaCompetenciaIndicada() {
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia(ID_COMP, "Juegos Nacionales",
                        "En curso", LocalDate.of(2024, 6, 1))));
        when(paisRepository.findAllByOrderByNombreAscIdAsc()).thenReturn(List.of(
                new Pais("CUB", "Cuba"),
                new Pais("MEX", "México")));
        when(inscripcionRepository.sumarMedallasPorPais(ID_COMP))
                .thenReturn(List.of(medallas("CUB", 4L)));

        List<MedalleroDTO> medallero = service.obtenerMedallero(" " + ID_COMP + " ");

        assertEquals(List.of("CUB", "MEX"),
                medallero.stream().map(MedalleroDTO::idPais).toList());
        assertEquals(4L, medallero.get(0).totalMedallas());
        assertEquals(0L, medallero.get(1).totalMedallas());
        verify(inscripcionRepository).sumarMedallasPorPais(ID_COMP);
    }

    @Test
    void medalleroRechazaCompetenciaInexistenteONoElegible() {
        when(competenciaRepository.findById("NOEXI")).thenReturn(Optional.empty());
        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_EXISTE,
                mensaje(() -> service.obtenerMedallero("NOEXI")));

        when(competenciaRepository.findById("C003"))
                .thenReturn(Optional.of(competencia("C003", "Torneo Internacional",
                        "Programada", LocalDate.of(2026, 10, 5))));
        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_ELEGIBLE,
                mensaje(() -> service.obtenerMedallero("C003")));

        verifyNoInteractions(paisRepository, inscripcionRepository);
    }

    @Test
    void podioAgrupaPorPruebaYNoRecortaEmpatesNiValoresNulos() {
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia(ID_COMP, "Juegos Nacionales",
                        "En curso", LocalDate.of(2024, 6, 1))));
        Atleta juan = atleta("95051200123", "Juan", "Pérez Rodríguez", "CUB", "Cuba");
        Atleta maria = atleta("98032000234", "María", "López Hernández", "CUB", "Cuba");
        Atleta ana = atleta("97010100456", "Ana", "Martínez Sánchez", "MEX", "México");
        Atleta luis = atleta("92021000567", "Luis", "Fernández Díaz", "ESP", "España");
        Atleta sofia = atleta("98071500890", "Sofía", "Ramírez Morales", "MEX", "México");

        when(marcaRepository.buscarPodio(ID_COMP)).thenReturn(List.of(
                marca("M002", ID_COMP, new BigDecimal("9.92"), 1, 1, "100m planos",
                        "segundos", "Juegos Nacionales", LocalDate.of(2024, 6, 1), juan),
                marca("M004", ID_COMP, new BigDecimal("10.35"), 2, 1, "100m planos",
                        "segundos", "Juegos Nacionales", LocalDate.of(2024, 6, 1), maria),
                marca("M005", ID_COMP, new BigDecimal("7.50"), 1, 2, "Salto largo",
                        "metros", "Juegos Nacionales", LocalDate.of(2024, 6, 1), ana),
                marca("M006", ID_COMP, new BigDecimal("7.50"), 1, 2, "Salto largo",
                        "metros", "Juegos Nacionales", LocalDate.of(2024, 6, 1), luis),
                marca("M007", ID_COMP, null, 3, 2, "Salto largo",
                        "metros", "Juegos Nacionales", LocalDate.of(2024, 6, 1), sofia)));

        List<PodioGrupoDTO> grupos = service.obtenerPodio(ID_COMP);

        assertEquals(2, grupos.size());
        assertEquals(1, grupos.get(0).idTipoPrueba());
        assertEquals("100m planos", grupos.get(0).nombrePrueba());
        assertEquals(List.of("M002", "M004"),
                grupos.get(0).marcas().stream().map(PodioMarcaDTO::idMarca).toList());

        assertEquals(2, grupos.get(1).idTipoPrueba());
        assertEquals(List.of("M005", "M006", "M007"),
                grupos.get(1).marcas().stream().map(PodioMarcaDTO::idMarca).toList());

        PodioMarcaDTO primera = grupos.get(0).marcas().get(0);
        assertEquals(1, primera.puesto());
        assertEquals("Juan", primera.nombreAtleta());
        assertEquals("Pérez Rodríguez", primera.apellidosAtleta());
        assertEquals("CUB", primera.idPais());
        assertEquals("Cuba", primera.nombrePais());
        assertEquals(new BigDecimal("9.92"), primera.valorMarca());
        assertEquals("segundos", primera.unidadMedida());

        PodioMarcaDTO sinValor = grupos.get(1).marcas().get(2);
        assertNull(sinValor.valorMarca());
        assertEquals(3, sinValor.puesto());
    }

    @Test
    void podioSinMarcasDevuelveListaVacia() {
        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia(ID_COMP, "Juegos Nacionales",
                        "En curso", LocalDate.of(2024, 6, 1))));
        when(marcaRepository.buscarPodio(ID_COMP)).thenReturn(List.of());

        assertTrue(service.obtenerPodio(ID_COMP).isEmpty());
    }

    @Test
    void podioExigeCompetenciaYRechazaProgramada() {
        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_OBLIGATORIA,
                mensaje(() -> service.obtenerPodio("   ")));
        verifyNoInteractions(competenciaRepository, marcaRepository);

        when(competenciaRepository.findById(ID_COMP))
                .thenReturn(Optional.of(competencia(ID_COMP, "Juegos Nacionales",
                        "Programada", LocalDate.of(2026, 10, 5))));
        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_ELEGIBLE,
                mensaje(() -> service.obtenerPodio(ID_COMP)));
        verifyNoInteractions(marcaRepository);
    }

    @Test
    void progresionConstruyeCabeceraYAplicaVariacionYTendencia() {
        Atleta ana = atletaAna();
        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.of(ana));
        when(tipoPruebaRepository.findById(ID_TIPO))
                .thenReturn(Optional.of(new TipoPrueba(ID_TIPO, "100m planos", "segundos")));
        when(marcaRepository.buscarProgresion(ID_ATLETA, ID_TIPO)).thenReturn(List.of(
                marcaProgresion("M010", "C006", "9.80", 2, "Campeonato Mundial",
                        LocalDate.of(2024, 1, 15), LocalDate.of(2024, 1, 16)),
                marcaProgresion("M020", "C007", "9.70", null, "Copa Panamericana",
                        LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 15))));

        ProgresionDTO progresion = service.obtenerProgresion(" " + ID_ATLETA + " ", " 1 ");

        assertEquals(ID_ATLETA, progresion.idAtleta());
        assertEquals("Ana", progresion.nombreAtleta());
        assertEquals("Martínez Sánchez", progresion.apellidosAtleta());
        assertEquals(ID_ATLETA, progresion.ciAtleta());
        assertEquals(ID_TIPO, progresion.idTipoPrueba());
        assertEquals("100m planos", progresion.nombrePrueba());
        assertEquals("segundos", progresion.unidadMedida());
        assertEquals(2, progresion.marcas().size());

        assertNull(progresion.marcas().get(0).variacion());
        assertEquals(CalculadoraProgresion.TENDENCIA_PRIMERA_MARCA,
                progresion.marcas().get(0).tendencia());
        assertEquals(new BigDecimal("-0.10"), progresion.marcas().get(1).variacion());
        assertEquals(CalculadoraProgresion.TENDENCIA_MEJORA,
                progresion.marcas().get(1).tendencia());
        assertNull(progresion.marcas().get(1).puesto());
    }

    @Test
    void progresionSinMarcasDevuelveCabeceraYListaVacia() {
        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.of(atletaAna()));
        when(tipoPruebaRepository.findById(ID_TIPO))
                .thenReturn(Optional.of(new TipoPrueba(ID_TIPO, "100m planos", "segundos")));
        when(marcaRepository.buscarProgresion(ID_ATLETA, ID_TIPO)).thenReturn(List.of());

        ProgresionDTO progresion = service.obtenerProgresion(ID_ATLETA, "1");

        assertEquals("Ana", progresion.nombreAtleta());
        assertTrue(progresion.marcas().isEmpty());
    }

    @Test
    void progresionValidaPrimeroAlAtletaYLuegoAlTipo() {
        assertEquals(ValidadorReporte.MENSAJE_ATLETA_OBLIGATORIO,
                mensaje(() -> service.obtenerProgresion(null, "abc")));
        verifyNoInteractions(tipoPruebaRepository, marcaRepository);

        when(atletaRepository.findById("000")).thenReturn(Optional.empty());
        assertEquals(ValidadorReporte.MENSAJE_ATLETA_NO_EXISTE,
                mensaje(() -> service.obtenerProgresion("000", "abc")));
        verifyNoInteractions(tipoPruebaRepository, marcaRepository);

        when(atletaRepository.findById(ID_ATLETA)).thenReturn(Optional.of(atletaAna()));
        assertEquals(ValidadorReporte.MENSAJE_PARAMETROS_INVALIDOS,
                mensaje(() -> service.obtenerProgresion(ID_ATLETA, "0")));
        assertEquals(ValidadorReporte.MENSAJE_TIPO_NO_EXISTE,
                mensaje(() -> service.obtenerProgresion(ID_ATLETA, "99")));
        verifyNoInteractions(marcaRepository);
    }

    @Test
    void competenciasElegiblesMapeaTodasLasColumnas() {
        when(competenciaRepository.buscarElegibles()).thenReturn(List.of(
                competencia("C007", "Copa Panamericana", "En curso", LocalDate.of(2026, 12, 12)),
                competencia("C002", "Campeonato Nacional", "Finalizada", LocalDate.of(2026, 9, 10))));

        List<CompetenciaElegibleDTO> competencias = service.obtenerCompetenciasElegibles();

        assertEquals(List.of("C007", "C002"),
                competencias.stream().map(CompetenciaElegibleDTO::idComp).toList());
        assertEquals("Copa Panamericana", competencias.get(0).nombreComp());
        assertEquals("En curso", competencias.get(0).estado());
        assertEquals(LocalDate.of(2026, 12, 12), competencias.get(0).fechaInicio());
    }

    @Test
    void todosLosMetodosPublicosSonTransaccionalesDeSoloLectura() {
        for (Method metodo : ReporteService.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(metodo.getModifiers())) {
                continue;
            }
            Transactional transaccional = metodo.getAnnotation(Transactional.class);
            assertNotNull(transaccional, "Falta @Transactional en " + metodo.getName());
            assertTrue(transaccional.readOnly(), "El método " + metodo.getName() + " debe ser readOnly");
        }
    }

    private String mensaje(Runnable accion) {
        return assertThrows(ValidacionReporteException.class, accion::run).getMessage();
    }
}
