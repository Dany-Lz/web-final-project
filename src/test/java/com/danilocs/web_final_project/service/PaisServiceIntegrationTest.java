package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.PaisRequestDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionPaisException;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.PaisRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PaisService.class, ValidadorPais.class})
class PaisServiceIntegrationTest {

    @Autowired
    private PaisService paisService;

    @Autowired
    private PaisRepository paisRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void crearYConsultarUnPaisNuevo() {
        Pais creado = paisService.crear(new PaisRequestDTO("  qad  ", "  Pais Integracion  "));

        assertEquals("QAD", creado.getId());
        assertEquals("Pais Integracion", creado.getNombre());
        assertEquals("Pais Integracion", paisService.obtener("QAD").getNombre());
    }

    @Test
    void eliminarUnPaisSinDependenciasLoBorra() {
        paisRepository.save(new Pais("QAE", "Pais Sin Dependencias"));

        paisService.eliminar("QAE");

        assertFalse(paisRepository.existsById("QAE"));
    }

    @Test
    void eliminarUnPaisInexistenteLanzaNoEncontrado() {
        assertThrows(RecursoNoEncontradoException.class, () -> paisService.eliminar("QZZ"));
    }

    @Test
    void eliminarUnPaisConAtletasLoRechazaYNoBorraElRegistro() {
        TransactionTemplate transaccionNueva = new TransactionTemplate(transactionManager);
        transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        ValidacionPaisException ex = assertThrows(ValidacionPaisException.class,
                () -> transaccionNueva.execute(estado -> {
                    paisService.eliminar("CUB");
                    return null;
                }));

        assertEquals(PaisService.MENSAJE_DEPENDENCIA_ATLETAS, ex.getMessage());
        assertTrue(paisRepository.existsById("CUB"));
    }
}
