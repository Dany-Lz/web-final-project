package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.InscripcionRequestDTO;
import com.danilocs.web_final_project.dto.InscripcionResponseDTO;
import com.danilocs.web_final_project.exceptions.ValidacionInscripcionException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import com.danilocs.web_final_project.repository.AtletaRepository;
import com.danilocs.web_final_project.repository.CompetenciaRepository;
import com.danilocs.web_final_project.repository.InscripcionRepository;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({InscripcionService.class, ValidadorInscripcion.class})
class InscripcionServiceIntegrationTest {

    private static final String ID_PROGRAMADA = "C003";
    private static final String ID_EN_CURSO = "C004";

    @Autowired
    private InscripcionService inscripcionService;

    @Autowired
    private InscripcionRepository inscripcionRepository;

    @Autowired
    private AtletaRepository atletaRepository;

    @Autowired
    private CompetenciaRepository competenciaRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Competencia competencia(String id) {
        return competenciaRepository.findById(id).orElseThrow();
    }

    private Atleta atletaLibreEn(String idComp) {
        return atletaRepository.findAll().stream()
                .filter(atleta -> !inscripcionRepository.existsById(
                        new InscripcionId(atleta.getNumId(), idComp)))
                .findFirst()
                .orElseThrow();
    }

    private Inscripcion unaInscripcionDe(String idComp) {
        return inscripcionRepository.findAll().stream()
                .filter(inscripcion -> idComp.equals(inscripcion.getId().getIdComp()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void creaUnaInscripcionRealEnUnaCompetenciaProgramada() {
        Competencia programada = competencia(ID_PROGRAMADA);
        assertEquals(ValidadorInscripcion.ESTADO_PROGRAMADA, programada.getEstado());
        Atleta atleta = atletaLibreEn(ID_PROGRAMADA);

        InscripcionResponseDTO creada = inscripcionService.crear(new InscripcionRequestDTO(
                " " + atleta.getNumId() + " ",
                " " + ID_PROGRAMADA + " ",
                programada.getFechaInicio(),
                null,
                ValidadorInscripcion.RESULTADO_PARTICIPANTE,
                0,
                null));

        assertEquals(atleta.getNumId(), creada.idAtleta());
        assertEquals(ID_PROGRAMADA, creada.idComp());
        assertEquals(programada.getFechaInicio(), creada.fechaInicioInsc());
        assertNull(creada.fechaFinReal());
        assertEquals(ValidadorInscripcion.RESULTADO_PARTICIPANTE, creada.resultado());
        assertFalse(creada.estaCompleta());
        assertEquals(0, creada.marcasAsociadas());

        Inscripcion persistida = inscripcionRepository
                .findById(new InscripcionId(atleta.getNumId(), ID_PROGRAMADA))
                .orElseThrow();
        assertEquals(atleta.getNombre(), persistida.getAtleta().getNombre());
        assertEquals(programada.getNombre(), persistida.getCompetencia().getNombre());
    }

    @Test
    void rechazaUnaSegundaInscripcionDelMismoAtletaEnLaMismaCompetencia() {
        Competencia programada = competencia(ID_PROGRAMADA);
        Atleta atleta = atletaLibreEn(ID_PROGRAMADA);
        InscripcionRequestDTO dto = new InscripcionRequestDTO(
                atleta.getNumId(), ID_PROGRAMADA, programada.getFechaInicio(),
                null, ValidadorInscripcion.RESULTADO_PARTICIPANTE, 0, null);

        inscripcionService.crear(dto);

        ValidacionInscripcionException excepcion = assertThrows(
                ValidacionInscripcionException.class,
                () -> inscripcionService.crear(dto));

        assertEquals(ValidadorInscripcion.MENSAJE_DUPLICADO, excepcion.getMessage());
        assertEquals(1, inscripcionRepository.findAll().stream()
                .filter(inscripcion -> ID_PROGRAMADA.equals(
                        inscripcion.getId().getIdComp())
                        && atleta.getNumId().equals(
                        inscripcion.getId().getIdAtleta()))
                .count());
    }

    @Test
    void actualizaLaFechaDeFinYElResultadoDeUnaInscripcionEnCurso() {
        Competencia enCurso = competencia(ID_EN_CURSO);
        assertEquals(ValidadorInscripcion.ESTADO_EN_CURSO, enCurso.getEstado());
        Inscripcion original = unaInscripcionDe(ID_EN_CURSO);

        InscripcionResponseDTO actualizada = inscripcionService.actualizar(
                original.getId().getIdAtleta(),
                ID_EN_CURSO,
                new InscripcionRequestDTO(
                        original.getId().getIdAtleta(),
                        ID_EN_CURSO,
                        original.getFechaInicioInsc(),
                        enCurso.getFechaFin(),
                        ValidadorInscripcion.RESULTADO_GANADOR,
                        4,
                        original.getCiEntren()));

        assertEquals(enCurso.getFechaFin(), actualizada.fechaFinReal());
        assertEquals(ValidadorInscripcion.RESULTADO_GANADOR, actualizada.resultado());
        assertTrue(actualizada.estaCompleta());
        assertEquals(4, actualizada.cantMedallas());

        Inscripcion persistida = inscripcionRepository.findById(original.getId())
                .orElseThrow();
        assertEquals(enCurso.getFechaFin(), persistida.getFechaFinReal());
        assertEquals(ValidadorInscripcion.RESULTADO_GANADOR, persistida.getResultado());
        assertEquals(4, persistida.getCantMedallas());
        assertTrue(persistida.getEstaCompleta());
    }

    @Test
    void rechazaInscribirEnUnaCompetenciaNoProgramada() {
        Atleta atleta = atletaLibreEn(ID_EN_CURSO);
        Competencia enCurso = competencia(ID_EN_CURSO);

        ValidacionInscripcionException excepcion = assertThrows(
                ValidacionInscripcionException.class,
                () -> inscripcionService.crear(new InscripcionRequestDTO(
                        atleta.getNumId(), ID_EN_CURSO, enCurso.getFechaInicio(),
                        null, ValidadorInscripcion.RESULTADO_PARTICIPANTE, 0, null)));

        assertEquals(ValidadorInscripcion.MENSAJE_COMPETENCIA_NO_PROGRAMADA,
                excepcion.getMessage());
        assertFalse(inscripcionRepository.existsById(
                new InscripcionId(atleta.getNumId(), ID_EN_CURSO)));
    }

    @Test
    void rechazaRegistrarFinMientrasLaCompetenciaEstaProgramada() {
        Competencia programada = competencia(ID_PROGRAMADA);
        Atleta atleta = atletaLibreEn(ID_PROGRAMADA);

        ValidacionInscripcionException excepcion = assertThrows(
                ValidacionInscripcionException.class,
                () -> inscripcionService.crear(new InscripcionRequestDTO(
                        atleta.getNumId(), ID_PROGRAMADA,
                        programada.getFechaInicio(), programada.getFechaFin(),
                        ValidadorInscripcion.RESULTADO_FINALISTA, 0, null)));

        assertEquals(ValidadorInscripcion.MENSAJE_FIN_EN_PROGRAMADA,
                excepcion.getMessage());
        assertFalse(inscripcionRepository.existsById(
                new InscripcionId(atleta.getNumId(), ID_PROGRAMADA)));
    }

    @Test
    void alEliminarUnaInscripcionSusMarcasSeEliminanEnCascada() {
        Inscripcion conMarcas = inscripcionRepository.findAll().stream()
                .filter(inscripcion -> inscripcionRepository.contarMarcas(
                        inscripcion.getId().getIdAtleta(),
                        inscripcion.getId().getIdComp()) > 0)
                .findFirst()
                .orElseThrow();

        String idAtleta = conMarcas.getId().getIdAtleta();
        String idComp = conMarcas.getId().getIdComp();
        assertTrue(inscripcionRepository.contarMarcas(idAtleta, idComp) > 0);

        inscripcionService.eliminar(idAtleta, idComp);

        assertFalse(inscripcionRepository.existsById(
                new InscripcionId(idAtleta, idComp)));
        assertEquals(0, inscripcionRepository.contarMarcas(idAtleta, idComp));
    }

    @Test
    void unaInscripcionRevertidaNoDejaCambiosPersistentes() {
        Competencia programada = competencia(ID_PROGRAMADA);
        Atleta atleta = atletaLibreEn(ID_PROGRAMADA);
        TransactionTemplate transaccionNueva = new TransactionTemplate(transactionManager);
        transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        AtomicReference<InscripcionId> idCreado = new AtomicReference<>();

        assertThrows(IllegalStateException.class,
                () -> transaccionNueva.execute(estado -> {
                    InscripcionResponseDTO creada = inscripcionService.crear(
                            new InscripcionRequestDTO(
                                    atleta.getNumId(), ID_PROGRAMADA,
                                    programada.getFechaInicio(), null,
                                    ValidadorInscripcion.RESULTADO_PARTICIPANTE, 0, null));
                    idCreado.set(new InscripcionId(creada.idAtleta(), creada.idComp()));
                    throw new IllegalStateException("Forzar rollback de la integración");
                }));

        assertNotNull(idCreado.get());
        assertFalse(inscripcionRepository.existsById(idCreado.get()));
    }
}
