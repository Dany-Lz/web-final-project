package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Marca;
import com.danilocs.web_final_project.service.BusquedaNormalizada;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MarcaRepositoryTest {

    @Autowired
    private MarcaRepository marcaRepository;

    private List<String> ids(Page<Marca> pagina) {
        return pagina.getContent().stream().map(Marca::getIdMarca).toList();
    }

    private Marca marcaHeredada(String id, String idAtleta, String idComp, Integer idTipoPrueba) {
        return new Marca(id, idAtleta, idComp, new BigDecimal("1.00"), 1,
                LocalDate.of(2024, 6, 1), idTipoPrueba);
    }

    @Test
    void ordenaPorFechaDescendenteYNulosAlFinalConCriteriosDeDesempate() {
        Page<Marca> pagina = marcaRepository.buscarPaginado(
                null, null, PageRequest.of(0, 10));

        List<String> idsSemilla = ids(pagina).stream()
                .filter(List.of("M008", "M006", "M002", "M004", "M012", "M010")::contains)
                .toList();
        assertEquals(List.of("M008", "M006", "M002", "M004", "M012", "M010"), idsSemilla);
    }

    @Test
    void losNulosQuedanAlFinalDelOrden() {
        marcaRepository.saveAndFlush(new Marca("M099", "95051200123", "C004",
                new BigDecimal("1.50"), 1, null, 1));

        Page<Marca> pagina = marcaRepository.buscarPaginado(
                null, null, PageRequest.of(0, 100));

        assertEquals("M099", ids(pagina).get(ids(pagina).size() - 1));
    }

    @Test
    void buscaPorNombreApellidosCiYCompetenciaSinDistinguirAcentosNiMayusculas() {
        assertEquals(List.of("M002"), ids(marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("perez"), null, PageRequest.of(0, 100))));
        assertEquals(List.of("M004"), ids(marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("LOPEZ"), null, PageRequest.of(0, 100))));
        assertEquals(List.of("M002"), ids(marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("950512"), null, PageRequest.of(0, 100))));
        assertEquals(List.of("M012"), ids(marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("gomez"), null, PageRequest.of(0, 100))));
        assertEquals(List.of("M012", "M010"), ids(marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("MUNDIAL"), null, PageRequest.of(0, 100))));
    }

    @Test
    void buscaPorNombreCompletoConYSinAcentos() {
        assertEquals(List.of("M002"), ids(marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("juan perez"), null,
                PageRequest.of(0, 100))));
        assertEquals(List.of("M004"), ids(marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("MARÍA LÓPEZ"), null,
                PageRequest.of(0, 100))));
        assertEquals(List.of("M002"), ids(marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("Pérez Rodríguez"), null,
                PageRequest.of(0, 100))));
    }

    @Test
    void filtraPorTipoDePrueba() {
        assertEquals(6, marcaRepository.buscarPaginado(
                null, 1, PageRequest.of(0, 100)).getTotalElements());
        assertTrue(marcaRepository.buscarPaginado(
                null, 2, PageRequest.of(0, 100)).getContent().isEmpty());
    }

    @Test
    void paginaFueraDeRangoDevuelveVacioConLosTotalesReales() {
        long total = marcaRepository.count();
        Page<Marca> pagina = marcaRepository.buscarPaginado(
                null, null, PageRequest.of(99, 2));

        assertTrue(pagina.getContent().isEmpty());
        assertEquals(total, pagina.getTotalElements());
        assertEquals((int) Math.ceil(total / 2.0), pagina.getTotalPages());
    }

    @Test
    void detectaDuplicadosPorInscripcionYTipoDePrueba() {
        assertTrue(marcaRepository.existeDuplicado("95051200123", "C004", 1));
        assertFalse(marcaRepository.existeDuplicado("95051200123", "C004", 2));
        assertFalse(marcaRepository.existeDuplicado("99999999999", "C004", 1));
    }

    @Test
    void calculaElMaximoIdSoloConElFormatoMnnnEIgnoraLosHeredados() {
        long maximoInicial = marcaRepository.obtenerMaximoNumero();

        marcaRepository.saveAndFlush(marcaHeredada("M1234", "95051200123", "C004", 1));
        marcaRepository.saveAndFlush(marcaHeredada("X999", "98032000234", "C004", 1));

        assertEquals(maximoInicial, marcaRepository.obtenerMaximoNumero());
    }
}
