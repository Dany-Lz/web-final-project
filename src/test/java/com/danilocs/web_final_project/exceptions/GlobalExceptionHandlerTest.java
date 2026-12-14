package com.danilocs.web_final_project.exceptions;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void validacionCiudadResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionCiudad(
                new ValidacionCiudadException("El nombre de la ciudad es obligatorio."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El nombre de la ciudad es obligatorio.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void duplicadoDeCiudadResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("duplicate key value violates unique constraint \"ciudad_pkey\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("Ya existe una ciudad con este ID.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void validacionSedeResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionSede(
                new ValidacionSedeException("El nombre de la sede es obligatorio."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El nombre de la sede es obligatorio.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void duplicadoDeSedeResponde400ConElIdEnElMensaje() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("duplicate key value violates unique constraint \"sede_pkey\"\n"
                        + "  Detail: Key (id_sede)=(ESTX) already exists."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("Ya existe una sede con el ID ESTX.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void borradoDeSedeBloqueadoPorCompetenciasResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo borrar",
                new RuntimeException(
                        "update or delete on table \"sede\" violates foreign key constraint "
                                + "\"competencia_id_sede_fkey\" on table \"competencia\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("No se puede eliminar la sede porque tiene competencias asociadas.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void sedeInexistenteResponde404ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleRecursoNoEncontrado(
                new RecursoNoEncontradoException("No existe una sede con el ID ESTX."));

        assertEquals(HttpStatus.NOT_FOUND, respuesta.getStatusCode());
        assertEquals("No existe una sede con el ID ESTX.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void borradoBloqueadoPorSedesResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo borrar",
                new RuntimeException(
                        "update or delete on table \"ciudad\" violates foreign key constraint "
                                + "\"sede_id_ciudad_fkey\" on table \"sede\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("No se puede eliminar la ciudad porque tiene sedes asociadas.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void validacionEntrenadorResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionEntrenador(
                new ValidacionEntrenadorException("El CI del entrenador es obligatorio."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El CI del entrenador es obligatorio.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void duplicadoDeEntrenadorResponde400ConElCiEnElMensaje() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("duplicate key value violates unique constraint \"entrenador_pkey\"\n"
                        + "  Detail: Key (ci_entren)=(75031000001) already exists."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("Ya existe un entrenador con el CI 75031000001.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void bodyMalformadoResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleJsonInvalido(
                new HttpMessageNotReadableException("json roto", (HttpInputMessage) null));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El cuerpo de la solicitud no es un JSON válido.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void validacionCompetenciaResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionCompetencia(
                new ValidacionCompetenciaException("La sede indicada no existe."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("La sede indicada no existe.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void duplicadoDeCompetenciaResponde400ConMensajeDeCodigoNoDisponible() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("duplicate key value violates unique constraint \"competencia_pkey\"\n"
                        + "  Detail: Key (id_comp)=(C007) already exists."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("No se pudo generar un código disponible para la competencia.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void checkDeNombreDeCompetenciaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("new row for relation \"competencia\" violates check constraint "
                        + "\"check_competencia_nombre\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El nombre de la competencia debe tener entre 1 y 100 caracteres.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void checkDeFechasDeCompetenciaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("new row for relation \"competencia\" violates check constraint "
                        + "\"check_competencia_fechas\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("La fecha de fin previsto no puede ser anterior a la fecha de inicio.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void checkDeEstadoDeCompetenciaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("new row for relation \"competencia\" violates check constraint "
                        + "\"check_competencia_estado\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El estado indicado no es válido.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void borradoDeCompetenciaBloqueadoPorInscripcionesResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo borrar",
                new RuntimeException("No se puede eliminar la competencia porque ya tiene "
                        + "inscripciones registradas."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("No se puede eliminar la competencia porque tiene inscripciones registradas.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void validacionInscripcionResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionInscripcion(
                new ValidacionInscripcionException("El atleta es obligatorio."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El atleta es obligatorio.", respuesta.getBody().get("mensaje"));
    }

    @Test
    void duplicadoDeInscripcionResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("duplicate key value violates unique constraint \"inscripcion_pkey\"\n"
                        + "  Detail: Key (id_atleta, id_comp)=(95051200123, C003) already exists."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("Ya existe una inscripción para este atleta en esta competencia.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void checkDeMedallasDeInscripcionResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("new row for relation \"inscripcion\" violates check constraint "
                        + "\"check_inscripcion_medallas\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("La cantidad de medallas debe ser un entero mayor o igual que 0.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void checkDeResultadoDeInscripcionResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("new row for relation \"inscripcion\" violates check constraint "
                        + "\"check_resultado_valido\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El resultado debe ser \"Participante\", \"Finalista\" o \"Ganador\".",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void triggerDeFechaFinEnCompetenciaProgramadaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("No se puede registrar fecha de fin: la competencia aún está Programada."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("No se puede registrar fecha de fin real mientras la competencia está \"Programada\".",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void triggerDeFechaFinPosteriorAlFinPrevistoResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("La fecha de fin real (2026-11-01) no puede ser posterior "
                        + "a la fecha de fin prevista de la competencia (2026-10-10)."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("La fecha de fin real no puede ser posterior a la fecha de fin previsto de la competencia.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void triggerDeFechaInicioAnteriorAlInicioDeCompetenciaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("La fecha de inscripción (2026-10-01) es anterior "
                        + "al inicio de la competencia (2026-10-05)."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("La fecha de inicio de la inscripción no puede ser anterior "
                        + "a la fecha de inicio de la competencia.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void triggerDeResultadoGanadorSinFechaFinResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("Para asignar resultado \"Ganador\" debe registrar la fecha de fin real."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("Para asignar resultado \"Ganador\" o \"Finalista\" debe registrar la fecha de fin real.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void triggerDeCompetenciaNoProgramadaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("No se puede inscribir un atleta a una competencia en estado "
                        + "\"En curso\". Solo se permiten inscripciones para competencias PROGRAMADAS."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("Solo se pueden inscribir atletas en competencias en estado \"Programada\".",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void entrenadorInexistenteEnInscripcionResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("insert or update on table \"inscripcion\" violates foreign key "
                        + "constraint \"inscripcion_ci_entren_fkey\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El entrenador indicado no existe.", respuesta.getBody().get("mensaje"));
    }

    @Test
    void validacionMarcaResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionMarca(
                new ValidacionMarcaException("El valor de la marca es obligatorio."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El valor de la marca es obligatorio.", respuesta.getBody().get("mensaje"));
    }

    @Test
    void duplicadoDeMarcaResponde400ConMensajeDeCodigoNoDisponible() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("duplicate key value violates unique constraint \"marca_pkey\"\n"
                        + "  Detail: Key (id_marca)=(M002) already exists."));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("No se pudo generar un código disponible para la marca.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void checkDeValorDeMarcaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("new row for relation \"marca\" violates check constraint "
                        + "\"check_marca_valor_not_empty\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El valor de la marca debe ser un número mayor que 0 con hasta 2 decimales.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void checkDePuestoDeMarcaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("new row for relation \"marca\" violates check constraint "
                        + "\"check_marca_puesto\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El puesto debe ser un entero entre 1 y 999.",
                respuesta.getBody().get("mensaje"));
    }

    @Test
    void tipoDePruebaInexistenteEnMarcaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("insert or update on table \"marca\" violates foreign key "
                        + "constraint \"marca_tipo_prueba_fkey\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("El tipo de prueba indicado no existe.", respuesta.getBody().get("mensaje"));
    }

    @Test
    void inscripcionInexistenteEnMarcaResponde400ConMensajeEnEspanol() {
        DataIntegrityViolationException excepcion = new DataIntegrityViolationException(
                "no se pudo insertar",
                new RuntimeException("insert or update on table \"marca\" violates foreign key "
                        + "constraint \"marca_id_atleta_id_comp_fkey\""));

        ResponseEntity<Map<String, String>> respuesta = handler.handleDatabaseErrors(excepcion);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("La inscripción indicada no existe.", respuesta.getBody().get("mensaje"));
    }

    @Test
    void validacionReporteResponde400ConMensajeEnEspanol() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleValidacionReporte(
                new ValidacionReporteException("La competencia es obligatoria."));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertEquals("La competencia es obligatoria.", respuesta.getBody().get("mensaje"));
    }

    @Test
    void errorInesperadoDeReporteResponde500SinDetallesInternos() {
        ResponseEntity<Map<String, String>> respuesta = handler.handleGeneralErrors(
                new RuntimeException("SQL interno no debe exponerse"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, respuesta.getStatusCode());
        assertEquals("Ocurrió un error inesperado en el servidor.",
                respuesta.getBody().get("mensaje"));
    }
}
