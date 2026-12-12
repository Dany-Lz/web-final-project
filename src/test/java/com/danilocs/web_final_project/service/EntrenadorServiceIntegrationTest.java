package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.EntrenadorRequestDTO;
import com.danilocs.web_final_project.dto.EntrenadorResponseDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionEntrenadorException;
import com.danilocs.web_final_project.repository.EntrenadorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({EntrenadorService.class, ValidadorEntrenador.class})
class EntrenadorServiceIntegrationTest {

    private static final String CI_CON_INSCRIPCIONES = "75031000001";
    private static final AtomicInteger SECUENCIA = new AtomicInteger();

    @Autowired
    private EntrenadorService entrenadorService;

    @Autowired
    private EntrenadorRepository entrenadorRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String generarCi() {
        long valor = (System.nanoTime() / 1000 + SECUENCIA.incrementAndGet()) % 100000;
        return String.format("750101%05d", valor);
    }

    @Test
    void creaUnEntrenadorRealLoConsultaYNormalizaSusDatos() {
        String ci = generarCi();

        EntrenadorResponseDTO creado = entrenadorService.crear(new EntrenadorRequestDTO(
                "  " + ci + "  ",
                "  Ana   María  ",
                "  Pérez   Gómez  ",
                "  Calle 1  "));

        assertEquals(ci, creado.ci());
        assertEquals("Ana María", creado.nombre());
        assertEquals("Pérez Gómez", creado.apellidos());
        assertEquals("Calle 1", creado.direccion());
        assertEquals(0, creado.inscripcionesAsociadas());

        EntrenadorResponseDTO consultado = entrenadorService.obtener(ci);
        assertEquals(ci, consultado.ci());
        assertEquals("Ana María", consultado.nombre());
        assertEquals("Pérez Gómez", consultado.apellidos());
        assertEquals("Calle 1", consultado.direccion());
    }

    @Test
    void actualizaEnLaBaseRealIgnorandoElCiDelCuerpo() {
        String ci = generarCi();
        entrenadorService.crear(new EntrenadorRequestDTO(
                ci, "Ana", "Pérez", "Calle 1"));

        EntrenadorResponseDTO actualizado = entrenadorService.actualizar(
                ci,
                new EntrenadorRequestDTO(
                        "00000000000",
                        "  Ana   Nueva  ",
                        "  Pérez   Gómez  ",
                        "   "));

        assertEquals(ci, actualizado.ci());
        assertEquals("Ana Nueva", actualizado.nombre());
        assertEquals("Pérez Gómez", actualizado.apellidos());
        assertNull(actualizado.direccion());
        assertEquals(0, actualizado.inscripcionesAsociadas());

        EntrenadorResponseDTO consultado = entrenadorService.obtener(ci);
        assertEquals(ci, consultado.ci());
        assertEquals("Ana Nueva", consultado.nombre());
        assertEquals("Pérez Gómez", consultado.apellidos());
        assertNull(consultado.direccion());
    }

    @Test
    void rechazaUnCiDuplicadoContraLaBaseReal() {
        ValidacionEntrenadorException excepcion = assertThrows(
                ValidacionEntrenadorException.class,
                () -> entrenadorService.crear(new EntrenadorRequestDTO(
                        CI_CON_INSCRIPCIONES, "Ana", "Pérez", null)));

        assertEquals("Ya existe un entrenador con el CI " + CI_CON_INSCRIPCIONES + ".",
                excepcion.getMessage());
        assertTrue(entrenadorRepository.existsById(CI_CON_INSCRIPCIONES));
    }

    @Test
    void eliminaUnEntrenadorTemporalSinInscripciones() {
        String ci = generarCi();
        entrenadorService.crear(new EntrenadorRequestDTO(
                ci, "Temporal", "Sin Inscripciones", null));

        entrenadorService.eliminar(ci);

        assertFalse(entrenadorRepository.existsById(ci));
    }

    @Test
    void eliminaUnEntrenadorConInscripcionesDesasignandolasEnUnaTransaccionRevertida() {
        long inscripcionesOriginales = entrenadorRepository.contarInscripciones(CI_CON_INSCRIPCIONES);
        assertTrue(entrenadorRepository.existsById(CI_CON_INSCRIPCIONES));
        assertTrue(inscripcionesOriginales > 0);

        TransactionTemplate transaccionNueva = new TransactionTemplate(transactionManager);
        transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        assertThrows(IllegalStateException.class,
                () -> transaccionNueva.execute(estado -> {
                    entrenadorService.eliminar(CI_CON_INSCRIPCIONES);

                    assertFalse(entrenadorRepository.existsById(CI_CON_INSCRIPCIONES));
                    assertEquals(0, entrenadorRepository.contarInscripciones(CI_CON_INSCRIPCIONES));

                    throw new IllegalStateException("Revertir la prueba de integración");
                }));

        assertTrue(entrenadorRepository.existsById(CI_CON_INSCRIPCIONES));
        assertEquals(inscripcionesOriginales,
                entrenadorRepository.contarInscripciones(CI_CON_INSCRIPCIONES));
    }

    @Test
    void consultarOEliminarUnCiInexistenteLanzaNoEncontrado() {
        String ciInexistente = generarCi();

        assertThrows(RecursoNoEncontradoException.class,
                () -> entrenadorService.obtener(ciInexistente));
        assertThrows(RecursoNoEncontradoException.class,
                () -> entrenadorService.eliminar(ciInexistente));
    }

    @Test
    void consultarUnCiMalformadoLanzaNoEncontrado() {
        assertThrows(RecursoNoEncontradoException.class,
                () -> entrenadorService.obtener("123"));
    }
}
