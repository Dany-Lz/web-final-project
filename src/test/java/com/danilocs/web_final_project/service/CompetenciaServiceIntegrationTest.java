package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CompetenciaRequestDTO;
import com.danilocs.web_final_project.dto.CompetenciaResponseDTO;
import com.danilocs.web_final_project.dto.EstadoCompetenciaRequestDTO;
import com.danilocs.web_final_project.exceptions.ValidacionCompetenciaException;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Sede;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.SedeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({CompetenciaService.class, ValidadorCompetencia.class})
class CompetenciaServiceIntegrationTest {

    private static final LocalDate FECHA_INICIO = LocalDate.of(2031, 3, 1);
    private static final LocalDate FECHA_FIN = LocalDate.of(2031, 3, 2);

    @Autowired
    private CompetenciaService competenciaService;

    @Autowired
    private CompetenciaRepository competenciaRepository;

    @Autowired
    private SedeRepository sedeRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Sede unaSedeExistente() {
        return sedeRepository.findAll().stream().findFirst().orElseThrow();
    }

    private CompetenciaResponseDTO crearTemporal(String nombre) {
        Sede sede = unaSedeExistente();
        return competenciaService.crear(new CompetenciaRequestDTO(
                nombre, FECHA_INICIO, FECHA_FIN, sede.getId()));
    }

    @Test
    void creaUnaCompetenciaRealConIdGeneradoYEstadoProgramada() {
        Sede sede = unaSedeExistente();
        long siguiente = competenciaRepository.obtenerMaximoNumero() + 1;
        String idEsperado = String.format("C%03d", siguiente);
        String nombre = "Competencia Integracion Alta " + idEsperado;

        CompetenciaResponseDTO creada = competenciaService.crear(new CompetenciaRequestDTO(
                "  " + nombre + "  ", FECHA_INICIO, FECHA_FIN, " " + sede.getId() + " "));

        assertEquals(idEsperado, creada.id());
        assertEquals(nombre, creada.nombre());
        assertEquals(ValidadorCompetencia.ESTADO_PROGRAMADA, creada.estado());
        assertEquals(FECHA_INICIO, creada.fechaInicio());
        assertEquals(FECHA_FIN, creada.fechaFin());
        assertEquals(sede.getId(), creada.idSede());
        assertEquals(sede.getNombre(), creada.nombreSede());
        assertEquals(sede.getCiudad().getId(), creada.idCiudad());
        assertEquals(sede.getCiudad().getNombre(), creada.nombreCiudad());
        assertEquals(0L, creada.inscripcionesAsociadas());

        Competencia guardada = competenciaRepository.findById(idEsperado).orElseThrow();
        assertEquals(nombre, guardada.getNombre());
        assertEquals(ValidadorCompetencia.ESTADO_PROGRAMADA, guardada.getEstado());
    }

    @Test
    void avanzaElEstadoPersistiendoElCambioSinRecalcularFechas() {
        CompetenciaResponseDTO creada = crearTemporal("Competencia Integracion Transicion");
        assertEquals(ValidadorCompetencia.ESTADO_PROGRAMADA, creada.estado());

        CompetenciaResponseDTO enCurso = competenciaService.cambiarEstado(
                creada.id(), new EstadoCompetenciaRequestDTO("En curso"));

        assertEquals(ValidadorCompetencia.ESTADO_EN_CURSO, enCurso.estado());
        assertEquals(FECHA_INICIO, enCurso.fechaInicio());
        assertEquals(FECHA_FIN, enCurso.fechaFin());
        assertEquals(ValidadorCompetencia.ESTADO_EN_CURSO,
                competenciaRepository.findById(creada.id()).orElseThrow().getEstado());

        CompetenciaResponseDTO finalizada = competenciaService.cambiarEstado(
                creada.id(), new EstadoCompetenciaRequestDTO("Finalizada"));

        assertEquals(ValidadorCompetencia.ESTADO_FINALIZADA, finalizada.estado());
        assertEquals(ValidadorCompetencia.ESTADO_FINALIZADA,
                competenciaRepository.findById(creada.id()).orElseThrow().getEstado());
    }

    @Test
    void eliminaUnaCompetenciaTemporalSinInscripciones() {
        CompetenciaResponseDTO creada = crearTemporal("Competencia Integracion Borrado");
        assertTrue(competenciaRepository.existsById(creada.id()));

        competenciaService.eliminar(" " + creada.id() + " ");

        assertFalse(competenciaRepository.existsById(creada.id()));
    }

    @Test
    void bloqueaElBorradoDeUnaCompetenciaConInscripcionesYNoModificaNada() {
        Competencia original = competenciaRepository.findById("C001").orElseThrow();
        long inscripciones = competenciaRepository.contarInscripciones("C001");
        assertTrue(inscripciones > 0);

        ValidacionCompetenciaException excepcion = assertThrows(ValidacionCompetenciaException.class,
                () -> competenciaService.eliminar("C001"));

        assertEquals(CompetenciaService.MENSAJE_DEPENDENCIA_INSCRIPCIONES,
                excepcion.getMessage());
        assertTrue(competenciaRepository.existsById("C001"));
        assertEquals(inscripciones, competenciaRepository.contarInscripciones("C001"));

        Competencia conservada = competenciaRepository.findById("C001").orElseThrow();
        assertEquals(original.getNombre(), conservada.getNombre());
        assertEquals(original.getEstado(), conservada.getEstado());
        assertEquals(original.getFechaInicio(), conservada.getFechaInicio());
        assertEquals(original.getFechaFin(), conservada.getFechaFin());
    }

    @Test
    void unaAltaRevertidaNoDejaCambiosPersistentes() {
        TransactionTemplate transaccionNueva = new TransactionTemplate(transactionManager);
        transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        AtomicReference<String> idCreado = new AtomicReference<>();

        assertThrows(IllegalStateException.class,
                () -> transaccionNueva.execute(estado -> {
                    CompetenciaResponseDTO creada =
                            crearTemporal("Competencia Integracion Rollback");
                    idCreado.set(creada.id());
                    throw new IllegalStateException("Forzar rollback de la integración");
                }));

        assertFalse(competenciaRepository.existsById(idCreado.get()));
    }
}
