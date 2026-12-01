package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.AtletaRequestDTO;
import com.danilocs.web_final_project.dto.AtletaRequestDTO.PaisRef;
import com.danilocs.web_final_project.exceptions.ValidacionAtletaException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.PaisRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({AtletaService.class, ValidadorAtleta.class})
class AtletaServiceIntegrationTest {

    @Autowired
    private AtletaService atletaService;

    @Autowired
    private AtletaRepository atletaRepository;

    @Autowired
    private PaisRepository paisRepository;

    @Test
    void unaSegundaAltaConElMismoIdNoSobrescribeElRegistroOriginal() {
        String sufijo = String.format("%05d", (int) (System.nanoTime() % 100000));
        String paisId = "ZZ" + sufijo;
        paisRepository.save(new Pais(paisId, "PaisIntegracion"));
        String idAtleta = "900101" + sufijo;

        AtletaRequestDTO original = new AtletaRequestDTO(
                idAtleta, "Ana", "Pérez", LocalDate.of(1990, 1, 1),
                "M", "5551234567", "Amateur", new PaisRef(paisId));
        atletaService.crear(original);

        AtletaRequestDTO duplicado = new AtletaRequestDTO(
                idAtleta, "Beto", "Sosa", LocalDate.of(1991, 2, 2),
                "F", "5559999999", "Profesional", new PaisRef(paisId));

        assertThrows(ValidacionAtletaException.class, () -> atletaService.crear(duplicado));

        Atleta guardado = atletaRepository.findById(idAtleta).orElseThrow();
        assertEquals("Ana", guardado.getNombre());
        assertEquals("Pérez", guardado.getApellidos());
        assertEquals("M", guardado.getSexo());
        assertEquals("Amateur", guardado.getCategoria());
    }
}
