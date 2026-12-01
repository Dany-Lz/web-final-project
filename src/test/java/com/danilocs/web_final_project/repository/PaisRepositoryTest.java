package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Pais;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PaisRepositoryTest {

    @Autowired
    private PaisRepository paisRepository;

    private void pais(String id, String nombre) {
        paisRepository.save(new Pais(id, nombre));
    }

    @Test
    void listaOrdenadoPorNombreAscendente() {
        pais("QQA", "Aaa PaisRepo");
        pais("QQB", "Mmm PaisRepo");
        pais("QQC", "Zzz PaisRepo");

        List<String> nombres = paisRepository.findAllByOrderByNombreAsc().stream()
                .map(Pais::getNombre)
                .toList();

        int posicionA = nombres.indexOf("Aaa PaisRepo");
        int posicionM = nombres.indexOf("Mmm PaisRepo");
        int posicionZ = nombres.indexOf("Zzz PaisRepo");

        assertTrue(posicionA >= 0 && posicionA < posicionM && posicionM < posicionZ);
    }

    @Test
    void detectaNombreUnicoIgnorandoAcentosYMayusculas() {
        pais("QQD", "México RepoTest");

        assertTrue(paisRepository.existePorNombreNormalizado("mexico repotest"));
        assertTrue(paisRepository.existePorNombreNormalizado("MÉXICO REPOTEST"));
        assertFalse(paisRepository.existePorNombreNormalizado("Cuba RepoTest"));
    }

    @Test
    void excluyeElPropioPaisAlComprobarUnicidadDeNombre() {
        pais("QQE", "España RepoTest");

        assertFalse(paisRepository.existePorNombreNormalizadoExcluyendo("espana repotest", "QQE"));
        assertTrue(paisRepository.existePorNombreNormalizadoExcluyendo("espana repotest", "QQF"));
    }

    @Test
    void existePorId() {
        pais("QQG", "Chile RepoTest");

        assertTrue(paisRepository.existsById("QQG"));
        assertFalse(paisRepository.existsById("QQZ"));
    }
}
