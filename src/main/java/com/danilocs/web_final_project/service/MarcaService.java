package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.MarcaRequestDTO;
import com.danilocs.web_final_project.dto.MarcaResponseDTO;
import com.danilocs.web_final_project.dto.PaginaMarcasDTO;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionMarcaException;
import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Competencia;
import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import com.danilocs.web_final_project.model.Marca;
import com.danilocs.web_final_project.model.TipoPrueba;
import com.danilocs.web_final_project.repository.InscripcionRepository;
import com.danilocs.web_final_project.repository.MarcaRepository;
import com.danilocs.web_final_project.repository.TipoPruebaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class MarcaService {

    private static final int LONGITUD_ID = 5;
    private static final long NUMERO_MAXIMO = 999L;

    private final MarcaRepository marcaRepository;
    private final InscripcionRepository inscripcionRepository;
    private final TipoPruebaRepository tipoPruebaRepository;
    private final ValidadorMarca validadorMarca;

    public MarcaService(MarcaRepository marcaRepository,
                        InscripcionRepository inscripcionRepository,
                        TipoPruebaRepository tipoPruebaRepository,
                        ValidadorMarca validadorMarca) {
        this.marcaRepository = marcaRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.tipoPruebaRepository = tipoPruebaRepository;
        this.validadorMarca = validadorMarca;
    }

    @Transactional(readOnly = true)
    public PaginaMarcasDTO obtenerPagina(String pageParam, String sizeParam,
                                         String busqueda, String idTipoPruebaParam) {
        int page = validadorMarca.validarPagina(pageParam);
        int size = validadorMarca.validarTamano(sizeParam);
        Integer idTipoPrueba = validadorMarca.validarFiltroTipoPrueba(idTipoPruebaParam);
        if (idTipoPrueba != null && !tipoPruebaRepository.existsById(idTipoPrueba)) {
            throw new ValidacionMarcaException(ValidadorMarca.MENSAJE_FILTRO_TIPO_INVALIDO);
        }

        Page<Marca> pagina = marcaRepository.buscarPaginado(
                BusquedaNormalizada.construirPatron(busqueda),
                idTipoPrueba,
                PageRequest.of(page, size));

        List<MarcaResponseDTO> contenido = pagina.getContent().stream()
                .map(this::aRespuesta)
                .toList();

        return new PaginaMarcasDTO(
                contenido,
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }

    @Transactional(readOnly = true)
    public MarcaResponseDTO obtener(String idMarca) {
        return aRespuesta(buscarMarca(idMarca));
    }

    @Transactional
    public MarcaResponseDTO crear(MarcaRequestDTO solicitud) {
        MarcaRequestDTO dto = validadorMarca.validarCuerpo(solicitud);
        validadorMarca.validarInscripcion(dto.idAtleta(), dto.idComp());

        Inscripcion inscripcion = inscripcionRepository
                .findById(new InscripcionId(dto.idAtleta(), dto.idComp()))
                .orElseThrow(() -> new ValidacionMarcaException(
                        ValidadorMarca.MENSAJE_INSCRIPCION_NO_EXISTE));

        Integer idTipoPrueba = validadorMarca.validarTipoPrueba(dto.idTipoPrueba());
        TipoPrueba tipoPrueba = tipoPruebaRepository.findById(idTipoPrueba)
                .orElseThrow(() -> new ValidacionMarcaException(
                        ValidadorMarca.MENSAJE_TIPO_NO_EXISTE));

        validadorMarca.validarEstadoCompetencia(inscripcion.getCompetencia());

        BigDecimal valor = validadorMarca.validarValor(dto.valorMarca());
        Integer puesto = validadorMarca.validarPuesto(dto.puesto());
        LocalDate fecha = validadorMarca.validarFechaRegistro(
                dto.fechaRegMarca(), inscripcion.getCompetencia());

        if (marcaRepository.existeDuplicado(
                dto.idAtleta(), dto.idComp(), idTipoPrueba)) {
            throw new ValidacionMarcaException(ValidadorMarca.MENSAJE_DUPLICADO);
        }

        long numero = marcaRepository.obtenerMaximoNumero() + 1;
        if (numero > NUMERO_MAXIMO) {
            throw new ValidacionMarcaException(ValidadorMarca.MENSAJE_CODIGO_NO_DISPONIBLE);
        }

        Marca marca = new Marca(
                String.format("M%03d", numero),
                dto.idAtleta(),
                dto.idComp(),
                valor,
                puesto,
                fecha,
                idTipoPrueba);
        marca.setInscripcion(inscripcion);
        marca.setTipoPrueba(tipoPrueba);

        Marca guardada;
        try {
            guardada = marcaRepository.saveAndFlush(marca);
        } catch (DataIntegrityViolationException excepcion) {
            if (contieneMensaje(excepcion, "marca_pkey")) {
                throw new ValidacionMarcaException(
                        ValidadorMarca.MENSAJE_CODIGO_NO_DISPONIBLE);
            }
            throw excepcion;
        }
        return aRespuesta(guardada);
    }

    @Transactional
    public MarcaResponseDTO actualizar(String idMarca, MarcaRequestDTO solicitud) {
        Marca marca = buscarMarca(idMarca);
        MarcaRequestDTO dto = validadorMarca.validarCuerpo(solicitud);

        BigDecimal valor = validadorMarca.validarValor(dto.valorMarca());
        Integer puesto = validadorMarca.validarPuesto(dto.puesto());
        LocalDate fecha = validadorMarca.validarFechaRegistroEdicion(
                dto.fechaRegMarca(), marca.getFechaRegMarca(),
                competenciaDe(marca));

        marca.setValorMarca(valor);
        marca.setPuesto(puesto);
        marca.setFechaRegMarca(fecha);
        marcaRepository.flush();

        return aRespuesta(marca);
    }

    @Transactional
    public void eliminar(String idMarca) {
        Marca marca = buscarMarca(idMarca);
        marcaRepository.delete(marca);
        marcaRepository.flush();
    }

    private Marca buscarMarca(String idMarca) {
        String id = idMarca == null ? "" : idMarca.trim();
        if (!esIdDeRutaValido(id)) {
            throw new RecursoNoEncontradoException(mensajeNoEncontrada(id));
        }
        return marcaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(mensajeNoEncontrada(id)));
    }

    private Competencia competenciaDe(Marca marca) {
        Inscripcion inscripcion = marca.getInscripcion();
        return inscripcion == null ? null : inscripcion.getCompetencia();
    }

    private MarcaResponseDTO aRespuesta(Marca marca) {
        Inscripcion inscripcion = marca.getInscripcion();
        Atleta atleta = inscripcion == null ? null : inscripcion.getAtleta();
        Competencia competencia = inscripcion == null ? null : inscripcion.getCompetencia();
        TipoPrueba tipoPrueba = marca.getTipoPrueba();

        return new MarcaResponseDTO(
                marca.getIdMarca(),
                marca.getIdAtleta(),
                atleta == null ? null : atleta.getNombre(),
                atleta == null ? null : atleta.getApellidos(),
                atleta == null ? null : atleta.getNumId(),
                marca.getIdComp(),
                competencia == null ? null : competencia.getNombre(),
                competencia == null ? null : competencia.getEstado(),
                marca.getIdTipoPrueba(),
                tipoPrueba == null ? null : tipoPrueba.getNombre(),
                tipoPrueba == null ? null : tipoPrueba.getUnidadMedida(),
                marca.getValorMarca(),
                marca.getPuesto(),
                marca.getFechaRegMarca());
    }

    private static boolean esIdDeRutaValido(String id) {
        return !id.isEmpty() && (id.length() == LONGITUD_ID || id.matches("M[0-9]{3}"));
    }

    private static String mensajeNoEncontrada(String idMarca) {
        return "No existe una marca con el ID " + idMarca + ".";
    }

    private static boolean contieneMensaje(Throwable error, String fragmento) {
        Throwable actual = error;
        while (actual != null) {
            String mensaje = actual.getMessage();
            if (mensaje != null && mensaje.contains(fragmento)) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
