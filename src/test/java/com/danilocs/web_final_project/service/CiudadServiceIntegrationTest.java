package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CiudadRequestDTO;
import com.danilocs.web_final_project.dto.CiudadResponseDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionCiudadException;
import com.danilocs.web_final_project.repository.CiudadRepository;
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
@Import({CiudadService.class, ValidadorCiudad.class})
class CiudadServiceIntegrationTest {

    @Autowired
    private CiudadService ciudadService;

    @Autowired
    private CiudadRepository ciudadRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String generarId() {
        long valor = System.nanoTime();
        StringBuilder id = new StringBuilder("Q");
        id.append((char) ('A' + valor % 26));
        id.append((char) ('A' + (valor / 26) % 26));
        id.append((char) ('A' + (valor / 676) % 26));
        id.append((char) ('A' + (valor / 17576) % 26));
        return id.toString();
    }

    private CiudadResponseDTO crear(String id, String nombre, String idPais) {
        return ciudadService.crear(new CiudadRequestDTO(id, nombre, idPais));
    }

    @Test
    void creaUnaCiudadRealYLaConsultaNormalizandoElId() {
        String id = generarId();
        String nombre = "Ciudad Integracion " + id;

        CiudadResponseDTO creada = crear(id, "  " + nombre + "  ", " cub ");

        assertEquals(id, creada.id());
        assertEquals(nombre, creada.nombre());
        assertEquals("CUB", creada.idPais());
        assertEquals("Cuba", creada.nombrePais());

        CiudadResponseDTO consultada = ciudadService.obtener(id.toLowerCase());
        assertEquals(id, consultada.id());
        assertEquals(nombre, consultada.nombre());
        assertEquals("CUB", consultada.idPais());
    }

    @Test
    void actualizaNombreYPaisIgnorandoElIdDelCuerpo() {
        String id = generarId();
        crear(id, "Ciudad Integracion A " + id, "CUB");
        String nuevoNombre = "Ciudad Integracion B " + id;

        CiudadResponseDTO actualizada = ciudadService.actualizar(
                id.toLowerCase(),
                new CiudadRequestDTO("ZZZ", "  " + nuevoNombre + "  ", "mex"));

        assertEquals(id, actualizada.id());
        assertEquals(nuevoNombre, actualizada.nombre());
        assertEquals("MEX", actualizada.idPais());
        assertEquals("México", actualizada.nombrePais());
    }

    @Test
    void calculaLaUnicidadDelNombrePorPaisExcluyendoLaPropiaCiudad() {
        String id = generarId();
        String nombre = "Ciudad Única " + id;
        crear(id, nombre, "CUB");

        assertTrue(ciudadService.verificarUnicidad(
                "ciudad unica " + id.toLowerCase(), "CUB", null).existe());
        assertFalse(ciudadService.verificarUnicidad(
                "ciudad unica " + id.toLowerCase(), "CUB", id).existe());
        assertFalse(ciudadService.verificarUnicidad(
                "ciudad unica " + id.toLowerCase(), "MEX", null).existe());

        String idInexistente = generarId();
        assertThrows(RecursoNoEncontradoException.class,
                () -> ciudadService.verificarUnicidad(nombre, "CUB", idInexistente));
    }

    @Test
    void eliminaUnaCiudadTemporalSinSedes() {
        String id = generarId();
        crear(id, "Ciudad Temporal " + id, "CUB");

        ciudadService.eliminar(id);

        assertFalse(ciudadRepository.existsById(id));
    }

    @Test
    void noEliminaLaHabanaPorqueTieneSedesAsociadas() {
        TransactionTemplate transaccionNueva = new TransactionTemplate(transactionManager);
        transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        ValidacionCiudadException exepcion = assertThrows(ValidacionCiudadException.class,
                () -> transaccionNueva.execute(estado -> {
                    ciudadService.eliminar("HAB");
                    return null;
                }));

        assertEquals(CiudadService.MENSAJE_DEPENDENCIA_SEDES, exepcion.getMessage());
        assertTrue(ciudadRepository.existsById("HAB"));
    }

    @Test
    void consultarUnaCiudadInexistenteLanzaNoEncontrado() {
        String idInexistente = generarId();

        assertThrows(RecursoNoEncontradoException.class,
                () -> ciudadService.obtener(idInexistente));
    }
}
