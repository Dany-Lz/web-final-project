package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.model.Marca;
import com.danilocs.web_final_project.model.Competencia;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ReporteRepositoryTest {

    @Autowired
    private PaisRepository paisRepository;

    @Autowired
    private InscripcionRepository inscripcionRepository;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private CompetenciaRepository competenciaRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void listaTodosLosPaisesDelCatalogoOrdenadosPorNombreEId() {
        List<Pais> paises = paisRepository.findAllByOrderByNombreAscIdAsc();
        List<String> ids = paises.stream().map(Pais::getId).toList();

        assertEquals(paisRepository.count(), ids.size());
        assertTrue(ids.indexOf("CUB") < ids.indexOf("ESP"));
        assertTrue(ids.indexOf("ESP") < ids.indexOf("MEX"));
        assertTrue(ids.indexOf("MEX") < ids.indexOf("VEN"));
    }

    @Test
    void sumaMedallasPorPaisSoloDeCompetenciasElegibles() {
        Map<String, Long> totales = totales(inscripcionRepository.sumarMedallasPorPais(null));

        assertEquals(4L, totales.get("CUB"));
        assertEquals(3L, totales.get("MEX"));
        assertEquals(0L, totales.get("ESP"));
        assertFalse(totales.containsKey("VEN"));
    }

    @Test
    void acotaLaSumaAUnaCompetenciaYNoCuentaLasProgramadas() {
        Map<String, Long> soloC004 = totales(inscripcionRepository.sumarMedallasPorPais("C004"));

        assertEquals(1, soloC004.size());
        assertEquals(4L, soloC004.get("CUB"));

        entityManager.createNativeQuery(
                        "UPDATE inscripcion SET cant_medallas = 7 WHERE id_comp = 'C003'")
                .executeUpdate();

        assertEquals(0L, totales(inscripcionRepository.sumarMedallasPorPais(null)).get("ESP"));
        assertTrue(totales(inscripcionRepository.sumarMedallasPorPais("C003")).isEmpty());
    }

    @Test
    void trataLaCantidadDeMedallasNulaComoCero() {
        entityManager.createNativeQuery(
                        "UPDATE inscripcion SET cant_medallas = NULL "
                                + "WHERE id_comp = 'C004' AND id_atleta = '95051200123'")
                .executeUpdate();

        Map<String, Long> soloC004 = totales(inscripcionRepository.sumarMedallasPorPais("C004"));

        assertEquals(1L, soloC004.get("CUB"));
    }

    @Test
    void devuelveSoloLasMarcasDelPodioDeLaCompetencia() {
        List<String> idsC004 = idsDe(marcaRepository.buscarPodio("C004"));
        List<String> idsC006 = idsDe(marcaRepository.buscarPodio("C006"));

        assertEquals(List.of("M002", "M004"), idsC004);
        assertEquals(List.of("M010"), idsC006);
        assertTrue(marcaRepository.buscarPodio("C007").isEmpty());
    }

    @Test
    void incluyeEmpatesYValoresNulosYDescartaPuestosFueraDelRango() {
        marcaRepository.saveAndFlush(new Marca("M091", "95051200123", "C004",
                null, 3, null, 2));
        marcaRepository.saveAndFlush(new Marca("M092", "98032000234", "C004",
                new BigDecimal("5.00"), 3, LocalDate.of(2024, 6, 2), 2));
        marcaRepository.saveAndFlush(new Marca("M093", "95051200123", "C004",
                new BigDecimal("6.00"), null, null, 3));
        marcaRepository.saveAndFlush(new Marca("M094", "98032000234", "C004",
                new BigDecimal("6.10"), 4, null, 3));

        List<Marca> podio = marcaRepository.buscarPodio("C004");

        assertEquals(List.of("M002", "M004", "M092", "M091"), idsDe(podio));
        assertNull(podio.get(3).getValorMarca());
    }

    @Test
    void ordenaLaProgresionPorFechaDeCompetenciaYDeRegistroConNulosAlFinal() {
        marcaRepository.saveAndFlush(new Marca("M095", "97010100456", "C001",
                new BigDecimal("11.00"), 1, null, 1));
        marcaRepository.saveAndFlush(new Marca("M096", "97010100456", "C002",
                new BigDecimal("10.90"), 1, LocalDate.of(2026, 9, 11), 1));
        marcaRepository.saveAndFlush(new Marca("M099", "97010100456", "C001",
                new BigDecimal("11.20"), 2, LocalDate.of(2026, 8, 20), 1));
        entityManager.createNativeQuery(
                        "UPDATE competencia SET fecha_inicio_comp = NULL WHERE id_comp = 'C001'")
                .executeUpdate();

        List<String> ids = idsDe(marcaRepository.buscarProgresion("97010100456", 1));

        assertEquals(List.of("M008", "M096", "M099", "M095"), ids);
    }

    @Test
    void excluyeValoresNulosYCompetenciasProgramadasDeLaProgresion() {
        marcaRepository.saveAndFlush(new Marca("M097", "97010100456", "C001",
                null, 100, null, 1));
        marcaRepository.saveAndFlush(new Marca("M098", "92021000567", "C003",
                new BigDecimal("9.90"), 1, LocalDate.of(2026, 10, 6), 1));

        assertEquals(List.of("M008"), idsDe(marcaRepository.buscarProgresion("97010100456", 1)));
        assertEquals(List.of("M010"), idsDe(marcaRepository.buscarProgresion("92021000567", 1)));
    }

    @Test
    void listaSoloCompetenciasElegiblesOrdenadasPorFechaDescendenteYNombre() {
        List<Competencia> elegibles = competenciaRepository.buscarElegibles();
        List<String> ids = elegibles.stream().map(Competencia::getId).toList();

        assertFalse(ids.contains("C003"));
        assertTrue(elegibles.stream().noneMatch(c -> "Programada".equals(c.getEstado())));
        assertTrue(ids.indexOf("C002") < ids.indexOf("C001"));
        assertTrue(ids.indexOf("C001") < ids.indexOf("C005"));
        assertTrue(ids.indexOf("C005") < ids.indexOf("C004"));
        assertTrue(ids.indexOf("C004") < ids.indexOf("C006"));

        for (int i = 1; i < elegibles.size(); i++) {
            LocalDate anterior = elegibles.get(i - 1).getFechaInicio();
            LocalDate actual = elegibles.get(i).getFechaInicio();
            if (anterior == null || actual == null) {
                assertNull(actual, "Las fechas nulas deben quedar al final");
                continue;
            }
            assertFalse(actual.isAfter(anterior),
                    "Las fechas deben ir de la más reciente a la más antigua");
        }
    }

    private List<String> idsDe(List<Marca> marcas) {
        return marcas.stream().map(Marca::getIdMarca).toList();
    }

    private Map<String, Long> totales(List<MedallasPaisProjection> filas) {
        Map<String, Long> totales = new HashMap<>();
        filas.forEach(fila -> totales.put(fila.getIdPais(), fila.getTotalMedallas()));
        return totales;
    }
}
