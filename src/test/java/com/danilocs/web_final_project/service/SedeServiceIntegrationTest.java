package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.SedeRequestDTO;
import com.danilocs.web_final_project.dto.SedeResponseDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionSedeException;
import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.repository.CiudadRepository;
import com.danilocs.web_final_project.repository.PaisRepository;
import com.danilocs.web_final_project.repository.SedeRepository;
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
@Import({SedeService.class, ValidadorSede.class})
class SedeServiceIntegrationTest {

    @Autowired
    private SedeService sedeService;

    @Autowired
    private SedeRepository sedeRepository;

    @Autowired
    private CiudadRepository ciudadRepository;

    @Autowired
    private PaisRepository paisRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String generarId(int longitud) {
        long valor = System.nanoTime();
        StringBuilder id = new StringBuilder("Q");
        while (id.length() < longitud) {
            id.append((char) ('A' + valor % 26));
            valor /= 26;
        }
        return id.toString();
    }

    private Ciudad crearCiudad(String sufijo) {
        String idPais = generarId(3);
        Pais pais = paisRepository.saveAndFlush(
                new Pais(idPais, "Pais Integracion " + sufijo));
        String idCiudad = generarId(5);
        return ciudadRepository.saveAndFlush(
                new Ciudad(idCiudad, "Ciudad Integracion " + sufijo, pais));
    }

    @Test
    void creaUnaSedeRealYLaConsultaNormalizandoElId() {
        Ciudad ciudad = crearCiudad("A");
        String id = generarId(5);
        String nombre = "Estadio Integracion " + id;

        SedeResponseDTO creada = sedeService.crear(new SedeRequestDTO(
                id.toLowerCase(), "  " + nombre + "  ", " " + ciudad.getId().toLowerCase() + " "));

        assertEquals(id, creada.id());
        assertEquals(nombre, creada.nombre());
        assertEquals(ciudad.getId(), creada.idCiudad());
        assertEquals(ciudad.getNombre(), creada.nombreCiudad());
        assertEquals(ciudad.getPais().getNombre(), creada.nombrePais());

        SedeResponseDTO consultada = sedeService.obtener(id.toLowerCase());
        assertEquals(id, consultada.id());
        assertEquals(nombre, consultada.nombre());
        assertEquals(ciudad.getId(), consultada.idCiudad());
    }

    @Test
    void actualizaElNombreYLaCiudadIgnorandoElIdDelCuerpo() {
        Ciudad ciudadOriginal = crearCiudad("B");
        Ciudad ciudadNueva = crearCiudad("C");
        String id = generarId(5);
        sedeService.crear(new SedeRequestDTO(
                id, "Estadio Integracion A " + id, ciudadOriginal.getId()));
        String nuevoNombre = "Estadio Integracion B " + id;

        SedeResponseDTO actualizada = sedeService.actualizar(
                id.toLowerCase(),
                new SedeRequestDTO("ZZZ", "  " + nuevoNombre + "  ",
                        ciudadNueva.getId().toLowerCase()));

        assertEquals(id, actualizada.id());
        assertEquals(nuevoNombre, actualizada.nombre());
        assertEquals(ciudadNueva.getId(), actualizada.idCiudad());
        assertEquals(ciudadNueva.getNombre(), actualizada.nombreCiudad());

        SedeResponseDTO consultada = sedeService.obtener(id);
        assertEquals(id, consultada.id());
        assertEquals(nuevoNombre, consultada.nombre());
        assertEquals(ciudadNueva.getId(), consultada.idCiudad());
    }

    @Test
    void calculaLaUnicidadDelNombrePorCiudadConLaBaseReal() {
        Ciudad ciudad = crearCiudad("D");
        Ciudad otraCiudad = crearCiudad("E");
        String id = generarId(5);
        String nombre = "Estadio Ñandú Güira " + id;
        sedeService.crear(new SedeRequestDTO(id, nombre, ciudad.getId()));

        assertTrue(sedeService.verificarUnicidad(
                "estadio nandu guira " + id.toLowerCase(), ciudad.getId(), null).existe());
        assertFalse(sedeService.verificarUnicidad(
                "estadio nandu guira " + id.toLowerCase(), ciudad.getId(), id).existe());
        assertFalse(sedeService.verificarUnicidad(
                "estadio nandu guira " + id.toLowerCase(), otraCiudad.getId(), null).existe());
    }

    @Test
    void rechazaUnNombreDuplicadoEnLaMismaCiudad() {
        Ciudad ciudad = crearCiudad("F");
        String primerId = generarId(5);
        String nombre = "Estadio Duplicado " + primerId;
        sedeService.crear(new SedeRequestDTO(primerId, nombre, ciudad.getId()));

        String segundoId = generarId(5);
        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> sedeService.crear(new SedeRequestDTO(segundoId, nombre, ciudad.getId())));

        assertEquals("Ya existe una sede con ese nombre en la ciudad seleccionada.",
                excepcion.getMessage());
        assertFalse(sedeRepository.existsById(segundoId));
    }

    @Test
    void eliminaUnaSedeTemporalSinCompetencias() {
        Ciudad ciudad = crearCiudad("G");
        String id = generarId(5);
        sedeService.crear(new SedeRequestDTO(id, "Estadio Temporal " + id, ciudad.getId()));

        sedeService.eliminar(id);

        assertFalse(sedeRepository.existsById(id));
    }

    @Test
    void noEliminaEsthbPorqueTieneCompetenciasAsociadas() {
        TransactionTemplate transaccionNueva = new TransactionTemplate(transactionManager);
        transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        ValidacionSedeException excepcion = assertThrows(ValidacionSedeException.class,
                () -> transaccionNueva.execute(estado -> {
                    sedeService.eliminar("ESTHB");
                    return null;
                }));

        assertEquals(SedeService.MENSAJE_DEPENDENCIA_COMPETENCIAS, excepcion.getMessage());
        assertTrue(sedeRepository.existsById("ESTHB"));
    }

    @Test
    void consultarUnaSedeInexistenteLanzaNoEncontrado() {
        String idInexistente = generarId(5);

        assertThrows(RecursoNoEncontradoException.class,
                () -> sedeService.obtener(idInexistente));
    }

    @Test
    void verificarUnicidadConIdExcluidoInexistenteLanzaNoEncontrado() {
        Ciudad ciudad = crearCiudad("H");

        assertThrows(RecursoNoEncontradoException.class,
                () -> sedeService.verificarUnicidad(
                        "Estadio Integracion", ciudad.getId(), generarId(5)));
    }
}
