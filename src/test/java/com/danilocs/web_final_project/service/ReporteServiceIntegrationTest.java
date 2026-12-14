package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaElegibleDTO;
import com.danilocs.web_final_project.dto.MedalleroDTO;
import com.danilocs.web_final_project.dto.PodioGrupoDTO;
import com.danilocs.web_final_project.dto.PodioMarcaDTO;
import com.danilocs.web_final_project.dto.ProgresionDTO;
import com.danilocs.web_final_project.dto.ProgresionMarcaDTO;
import com.danilocs.web_final_project.exceptions.ValidacionReporteException;
import com.danilocs.web_final_project.model.Marca;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.MarcaRepository;
import com.danilocs.web_final_project.repository.PaisRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReporteServiceIntegrationTest {

    private static final String ATLETA = "97010100456";
    private static final String OTRO_ATLETA = "95051200123";
    private static final Integer TIPO_100M = 1;
    private static final Set<String> ESTADOS_ELEGIBLES = Set.of("En curso", "Finalizada");

    @Autowired
    private ReporteService reporteService;

    @Autowired
    private PaisRepository paisRepository;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void medalleroIncluyeTodoElCatalogoYOrdenaDeFormaDeterminista() {
        List<MedalleroDTO> medallero = reporteService.obtenerMedallero(null);
        List<Pais> catalogo = paisRepository.findAllByOrderByNombreAscIdAsc();

        assertEquals(catalogo.size(), medallero.size());
        assertEquals(catalogo.stream().map(Pais::getId).collect(Collectors.toSet()),
                medallero.stream().map(MedalleroDTO::idPais).collect(Collectors.toSet()));

        Map<String, Integer> posicionCatalogo = new HashMap<>();
        for (int i = 0; i < catalogo.size(); i++) {
            posicionCatalogo.put(catalogo.get(i).getId(), i);
        }

        long sumaBaseDatos = sumaMedallasBaseDatos();
        assertEquals(sumaBaseDatos,
                medallero.stream().mapToLong(MedalleroDTO::totalMedallas).sum());

        for (int i = 0; i < medallero.size(); i++) {
            MedalleroDTO actual = medallero.get(i);
            assertTrue(actual.totalMedallas() >= 0);
            if (i == 0) {
                continue;
            }
            MedalleroDTO anterior = medallero.get(i - 1);
            assertTrue(anterior.totalMedallas() >= actual.totalMedallas(),
                    "Las medallas deben ir de mayor a menor");
            if (anterior.totalMedallas() == actual.totalMedallas()) {
                assertTrue(
                        posicionCatalogo.get(anterior.idPais())
                                < posicionCatalogo.get(actual.idPais()),
                        "Los empates conservan el orden nombre/id del catálogo");
            }
        }
    }

    @Test
    void medalleroFiltraPorCompetenciaYTrataMedallasNulasComoCero() {
        entityManager.createNativeQuery(
                        "UPDATE inscripcion SET cant_medallas = NULL WHERE id_comp = 'C004'")
                .executeUpdate();

        List<MedalleroDTO> medallero = reporteService.obtenerMedallero("C004");
        List<Pais> catalogo = paisRepository.findAllByOrderByNombreAscIdAsc();

        assertEquals(catalogo.size(), medallero.size());
        assertEquals(catalogo.stream().map(Pais::getId).toList(),
                medallero.stream().map(MedalleroDTO::idPais).toList());
        assertTrue(medallero.stream().allMatch(fila -> fila.totalMedallas() == 0L));
    }

    @Test
    void podioAgrupaPorPruebaSinRecortarEmpatesNiValoresNulos() {
        marcaRepository.saveAndFlush(new Marca("T9M1", OTRO_ATLETA, "C004",
                new BigDecimal("9.92"), 1, null, TIPO_100M));
        marcaRepository.saveAndFlush(new Marca("T9M2", OTRO_ATLETA, "C004",
                null, 2, null, 2));
        entityManager.flush();
        entityManager.clear();

        List<PodioGrupoDTO> grupos = reporteService.obtenerPodio("C004");

        assertFalse(grupos.isEmpty());
        assertTrue(grupos.stream().allMatch(grupo -> !grupo.marcas().isEmpty()));
        assertTrue(grupos.stream().allMatch(grupo -> grupo.nombrePrueba() != null));
        assertTrue(grupos.stream().allMatch(grupo -> grupo.unidadMedida() != null));

        List<PodioMarcaDTO> marcas = grupos.stream()
                .flatMap(grupo -> grupo.marcas().stream())
                .toList();
        assertTrue(marcas.stream().allMatch(marca -> marca.puesto() != null));
        assertTrue(marcas.stream().allMatch(marca -> marca.puesto() >= 1
                && marca.puesto() <= 3));

        PodioMarcaDTO empate = marcas.stream()
                .filter(marca -> "T9M1".equals(marca.idMarca()))
                .findFirst()
                .orElseThrow();
        assertEquals(1, empate.puesto());
        assertEquals("Cuba", empate.nombrePais());
        assertEquals(new BigDecimal("9.92"), empate.valorMarca());
        long primeros = marcas.stream().filter(marca -> marca.puesto() == 1).count();
        assertTrue(primeros >= 2, "El empate no debe recortarse");

        PodioMarcaDTO sinValor = marcas.stream()
                .filter(marca -> "T9M2".equals(marca.idMarca()))
                .findFirst()
                .orElseThrow();
        assertNull(sinValor.valorMarca());
        assertEquals(2, sinValor.puesto());
        assertNotNull(sinValor.unidadMedida());
    }

    @Test
    void progresionOrdenaPorFechaDeCompetenciaYCalculaVariacion() {
        marcaRepository.saveAndFlush(new Marca("T9P1", ATLETA, "C002",
                new BigDecimal("10.90"), 1, LocalDate.of(2026, 9, 11), TIPO_100M));
        marcaRepository.saveAndFlush(new Marca("T9P2", ATLETA, "C001",
                new BigDecimal("11.00"), 1, LocalDate.of(2026, 8, 20), TIPO_100M));
        marcaRepository.saveAndFlush(new Marca("T9P3", ATLETA, "C001",
                new BigDecimal("11.10"), 1, null, TIPO_100M));
        entityManager.flush();
        entityManager.clear();
        entityManager.createNativeQuery(
                        "UPDATE competencia SET fecha_inicio_comp = NULL WHERE id_comp = 'C001'")
                .executeUpdate();

        ProgresionDTO progresion = reporteService.obtenerProgresion(ATLETA, "1");

        assertEquals(ATLETA, progresion.idAtleta());
        assertEquals(ATLETA, progresion.ciAtleta());
        assertEquals("100m planos", progresion.nombrePrueba());
        assertEquals("segundos", progresion.unidadMedida());
        assertFalse(progresion.marcas().isEmpty());

        List<ProgresionMarcaDTO> marcas = progresion.marcas();
        assertTrue(marcas.stream().allMatch(marca -> marca.valorMarca() != null));

        ProgresionMarcaDTO primera = marcas.get(0);
        assertNull(primera.variacion());
        assertEquals(CalculadoraProgresion.TENDENCIA_PRIMERA_MARCA, primera.tendencia());

        boolean fechaNulaVista = false;
        for (int i = 0; i < marcas.size(); i++) {
            ProgresionMarcaDTO actual = marcas.get(i);
            if (actual.fechaInicioComp() == null) {
                fechaNulaVista = true;
            } else {
                assertFalse(fechaNulaVista,
                        "Las competencias sin fecha deben quedar al final");
            }

            if (i == 0) {
                continue;
            }
            ProgresionMarcaDTO anterior = marcas.get(i - 1);
            BigDecimal esperada = actual.valorMarca()
                    .subtract(anterior.valorMarca())
                    .setScale(2, RoundingMode.HALF_UP);
            assertEquals(esperada, actual.variacion());
            assertNotNull(actual.tendencia());
        }

        ProgresionMarcaDTO ultima = marcas.get(marcas.size() - 1);
        assertEquals("T9P3", ultima.idMarca());
        assertNull(ultima.fechaInicioComp());
    }

    @Test
    void competenciasElegiblesSoloDevuelveEnCursoOFinalizada() {
        List<CompetenciaElegibleDTO> competencias =
                reporteService.obtenerCompetenciasElegibles();

        assertFalse(competencias.isEmpty());
        assertTrue(competencias.stream()
                .allMatch(competencia -> ESTADOS_ELEGIBLES.contains(competencia.estado())));
        assertFalse(competencias.stream()
                .anyMatch(competencia -> "C003".equals(competencia.idComp())));
    }

    @Test
    void reportesRechazanCompetenciasProgramadas() {
        ValidacionReporteException medallero = assertThrows(
                ValidacionReporteException.class,
                () -> reporteService.obtenerMedallero("C003"));
        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_ELEGIBLE,
                medallero.getMessage());

        ValidacionReporteException podio = assertThrows(
                ValidacionReporteException.class,
                () -> reporteService.obtenerPodio("C003"));
        assertEquals(ValidadorReporte.MENSAJE_COMPETENCIA_NO_ELEGIBLE,
                podio.getMessage());

        assertThrows(ValidacionReporteException.class,
                () -> reporteService.obtenerProgresion(ATLETA, "999"));
    }

    private long sumaMedallasBaseDatos() {
        Object resultado = entityManager.createNativeQuery("""
                        SELECT COALESCE(SUM(i.cant_medallas), 0)
                        FROM inscripcion i
                        JOIN competencia c ON c.id_comp = i.id_comp
                        WHERE c.estado IN ('En curso', 'Finalizada')
                        """).getSingleResult();
        return ((Number) resultado).longValue();
    }
}
