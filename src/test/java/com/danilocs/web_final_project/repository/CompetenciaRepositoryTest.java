package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.service.BusquedaNormalizada;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CompetenciaRepositoryTest {

    private static final String SEDE_SCU = "ESTSC";

    @Autowired
    private CompetenciaRepository competenciaRepository;

    private Competencia competencia(String id, String nombre, String estado,
                                    LocalDate inicio, LocalDate fin) {
        return competenciaRepository.saveAndFlush(
                new Competencia(id, nombre, estado, inicio, fin, SEDE_SCU));
    }

    @Test
    void listaOrdenadoPorFechaDescendenteLuegoNombreLuegoId() {
        competencia("Q701", "Ccc CompetenciaRepoOrden",
                "Programada", LocalDate.of(2030, 1, 1), LocalDate.of(2030, 1, 2));
        competencia("Q702", "Aaa CompetenciaRepoOrden",
                "Programada", LocalDate.of(2030, 1, 1), LocalDate.of(2030, 1, 3));
        competencia("Q703", "Zzz CompetenciaRepoOrden",
                "Programada", LocalDate.of(2031, 1, 1), LocalDate.of(2031, 1, 2));

        Page<Competencia> pagina = competenciaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("CompetenciaRepoOrden"),
                null, PageRequest.of(0, 10));

        List<String> ids = pagina.getContent().stream().map(Competencia::getId).toList();
        assertEquals(List.of("Q703", "Q702", "Q701"), ids);
    }

    @Test
    void paginaConMetadatosDelConjuntoCompleto() {
        competencia("Q704", "Aaa CompetenciaRepoPagina",
                "Programada", LocalDate.of(2030, 1, 1), LocalDate.of(2030, 1, 2));
        competencia("Q705", "Bbb CompetenciaRepoPagina",
                "Programada", LocalDate.of(2030, 1, 2), LocalDate.of(2030, 1, 3));
        competencia("Q706", "Ccc CompetenciaRepoPagina",
                "Programada", LocalDate.of(2030, 1, 3), LocalDate.of(2030, 1, 4));

        Page<Competencia> pagina = competenciaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("CompetenciaRepoPagina"),
                null, PageRequest.of(1, 2));

        assertEquals(3, pagina.getTotalElements());
        assertEquals(2, pagina.getTotalPages());
        assertEquals(1, pagina.getContent().size());
    }

    @Test
    void buscaPorNombreSedeYCiudadSinDistinguirAcentosNiMayusculas() {
        competencia("Q711", "CompetenciaRepo Ñandú Güira",
                "Programada", LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2));

        assertTrue(ids(competenciaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("nandu guira"), null,
                PageRequest.of(0, 100))).contains("Q711"));
        assertTrue(ids(competenciaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("guillermon"), null,
                PageRequest.of(0, 100))).contains("Q711"));
        assertTrue(ids(competenciaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("santiago de cuba"), null,
                PageRequest.of(0, 100))).contains("Q711"));
    }

    @Test
    void filtraPorEstadoExactoYCombinaConLaBusqueda() {
        competencia("Q721", "CompetenciaRepoEstado Uno",
                "Programada", LocalDate.of(2030, 6, 1), LocalDate.of(2030, 6, 2));
        competencia("Q722", "CompetenciaRepoEstado Dos",
                "En curso", LocalDate.of(2030, 6, 3), LocalDate.of(2030, 6, 4));

        Page<Competencia> pagina = competenciaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("CompetenciaRepoEstado"),
                "En curso", PageRequest.of(0, 10));

        assertEquals(List.of("Q722"), ids(pagina));
        assertTrue(pagina.getContent().stream()
                .allMatch(competencia -> "En curso".equals(competencia.getEstado())));
    }

    @Test
    void patronNuloNoFiltraYDevuelveTodasLasCompetencias() {
        Page<Competencia> pagina = competenciaRepository.buscarPaginado(
                null, null, PageRequest.of(0, 100));

        assertTrue(pagina.getTotalElements() >= 6);
    }

    @Test
    void calculaElSiguienteNumeroConElMayorSufijoExistente() {
        long maximo = competenciaRepository.obtenerMaximoNumero();
        assertTrue(maximo >= 6);

        String nuevoId = String.format("C%03d", maximo + 1);
        competencia(nuevoId, "CompetenciaRepoSiguiente",
                "Programada", LocalDate.of(2030, 7, 1), LocalDate.of(2030, 7, 2));

        assertEquals(maximo + 1, competenciaRepository.obtenerMaximoNumero());
    }

    @Test
    void cuentaLasInscripcionesDeLaCompetencia() {
        assertTrue(competenciaRepository.contarInscripciones("C001") > 0);
        assertEquals(0, competenciaRepository.contarInscripciones("Q999"));
        assertFalse(competenciaRepository.findAll().isEmpty());
    }

    private List<String> ids(Page<Competencia> pagina) {
        return pagina.getContent().stream().map(Competencia::getId).toList();
    }
}
