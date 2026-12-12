package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import com.danilocs.web_final_project.service.BusquedaNormalizada;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class InscripcionRepositoryTest {

    @Autowired
    private InscripcionRepository inscripcionRepository;

    private List<String> ids(Page<Inscripcion> pagina) {
        return pagina.getContent().stream()
                .map(inscripcion -> inscripcion.getId().getIdAtleta())
                .toList();
    }

    @Test
    void ordenaPorFechaDescendenteYDejaLosNulosAlFinal() {
        inscripcionRepository.saveAndFlush(new Inscripcion(
                new InscripcionId("95051200123", "C003"),
                null, null, "Participante", 0, null));

        Page<Inscripcion> pagina = inscripcionRepository.buscarPaginado(
                null, "C003", null, null, null, PageRequest.of(0, 10));

        assertEquals(List.of("99120100678", "92021000567", "95051200123"), ids(pagina));
    }

    @Test
    void buscaPorNombreApellidosYCiSinDistinguirAcentosNiMayusculas() {
        assertTrue(ids(inscripcionRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("perez"), null, null, null, null,
                PageRequest.of(0, 100))).stream().allMatch("95051200123"::equals));
        assertTrue(ids(inscripcionRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("LOPEZ"), null, null, null, null,
                PageRequest.of(0, 100))).stream().allMatch("98032000234"::equals));
        assertTrue(ids(inscripcionRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("950512"), null, null, null, null,
                PageRequest.of(0, 100))).stream().allMatch("95051200123"::equals));
    }

    @Test
    void combinaLosFiltrosDeCompetenciaEstadoResultadoYCompletada() {
        Page<Inscripcion> porCompetencia = inscripcionRepository.buscarPaginado(
                null, "C004", null, null, null, PageRequest.of(0, 100));
        assertTrue(porCompetencia.getContent().stream()
                .allMatch(inscripcion -> "C004".equals(inscripcion.getId().getIdComp())));

        Page<Inscripcion> porEstado = inscripcionRepository.buscarPaginado(
                null, null, "En curso", null, null, PageRequest.of(0, 100));
        assertTrue(porEstado.getContent().stream()
                .allMatch(inscripcion -> "En curso".equals(inscripcion.getCompetencia().getEstado())));

        Page<Inscripcion> porResultado = inscripcionRepository.buscarPaginado(
                null, null, null, "Ganador", null, PageRequest.of(0, 100));
        assertEquals(1, porResultado.getTotalElements());
        assertEquals(List.of("92021000567"), ids(porResultado));

        Page<Inscripcion> completadas = inscripcionRepository.buscarPaginado(
                null, null, null, null, true, PageRequest.of(0, 100));
        assertTrue(completadas.getContent().stream()
                .allMatch(inscripcion -> inscripcion.getFechaFinReal() != null));

        Page<Inscripcion> incompletas = inscripcionRepository.buscarPaginado(
                null, null, null, null, false, PageRequest.of(0, 100));
        assertTrue(incompletas.getContent().stream()
                .allMatch(inscripcion -> inscripcion.getFechaFinReal() == null));
    }

    @Test
    void paginaFueraDeRangoDevuelveVacioConLosTotalesReales() {
        Page<Inscripcion> pagina = inscripcionRepository.buscarPaginado(
                null, null, null, null, null, PageRequest.of(99, 10));

        assertTrue(pagina.getContent().isEmpty());
        assertTrue(pagina.getTotalElements() >= 16);
        assertTrue(pagina.getTotalPages() >= 2);
    }

    @Test
    void cuentaLasMarcasDeUnaInscripcion() {
        assertEquals(1L, inscripcionRepository.contarMarcas("95051200123", "C004"));
        assertEquals(0L, inscripcionRepository.contarMarcas("99999999999", "C004"));
    }
}
