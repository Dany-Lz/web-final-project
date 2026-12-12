package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.TipoPrueba;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TipoPruebaRepositoryTest {

    @Autowired
    private TipoPruebaRepository tipoPruebaRepository;

    @Test
    void listaOrdenadoPorNombreYId() {
        List<String> nombres = tipoPruebaRepository.findAllByOrderByNombreAscIdTipoPruebaAsc()
                .stream()
                .map(TipoPrueba::getNombre)
                .toList();

        assertEquals(List.of(
                "100m planos",
                "200m planos",
                "Lanzamiento de bala",
                "Salto alto",
                "Salto largo"), nombres);
    }
}
