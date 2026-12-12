package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Entrenador;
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
class EntrenadorRepositoryTest {

    @Autowired
    private EntrenadorRepository entrenadorRepository;

    private Entrenador entrenador(String ci, String nombre, String apellidos) {
        return entrenadorRepository.saveAndFlush(new Entrenador(ci, nombre, apellidos, null));
    }

    @Test
    void listaOrdenadoPorApellidosLuegoNombreLuegoCi() {
        entrenador("91010100011", "Ccc", "Bbb EntrenadorRepo");
        entrenador("91010100012", "Aaa", "Bbb EntrenadorRepo");
        entrenador("91010100013", "Aaa", "Aaa EntrenadorRepo");
        entrenador("91010100014", "Aaa", "Bbb EntrenadorRepo");

        Page<Entrenador> pagina = entrenadorRepository.buscarPaginado(
                "%entrenadorrepo%", PageRequest.of(0, 10));

        List<String> cis = pagina.getContent().stream().map(Entrenador::getCi).toList();
        assertEquals(List.of(
                "91010100013", "91010100012", "91010100014", "91010100011"), cis);
    }

    @Test
    void buscaPorCiNombreYApellidosSinDistinguirAcentosNiMayusculas() {
        entrenador("90020200021", "Ñandú Guillermo", "EntrenadorRepo Busqueda");

        assertEquals(1, entrenadorRepository.buscarPaginado(
                "%00021%", PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, entrenadorRepository.buscarPaginado(
                "%nandu guillermo%", PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, entrenadorRepository.buscarPaginado(
                "%entrenadorrepo busqueda%", PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, entrenadorRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron("ñandú güillermo"),
                PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void patronNuloNoFiltraYDevuelveTodosLosEntrenadores() {
        entrenador("91010100015", "Zzz", "EntrenadorRepoSinFiltro");

        Page<Entrenador> pagina = entrenadorRepository.buscarPaginado(
                null, PageRequest.of(0, 100));

        assertTrue(pagina.getTotalElements() >= 6);
    }

    @Test
    void cuentaYDesasignaLasInscripcionesDelEntrenadorExistente() {
        long inscripcionesAntes = entrenadorRepository.contarInscripciones("75031000001");
        assertTrue(inscripcionesAntes > 0);
        assertEquals(0, entrenadorRepository.contarInscripciones("11111111111"));

        int afectadas = entrenadorRepository.desasignarInscripciones("75031000001");

        assertEquals(inscripcionesAntes, (long) afectadas);
        assertEquals(0, entrenadorRepository.contarInscripciones("75031000001"));
    }
}
