package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.CambioClaveRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioRequestDTO;
import com.danilocs.web_final_project.dto.UsuarioResponseDTO;
import com.danilocs.web_final_project.exceptions.ConflictoUsuarioException;
import com.danilocs.web_final_project.exceptions.RecursoNoEncontradoException;
import com.danilocs.web_final_project.exceptions.ValidacionUsuarioException;
import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class UsuarioService {

    static final int LONGITUD_MINIMA_CLAVE = 8;
    static final int LONGITUD_MAXIMA_CLAVE = 72;
    private static final Pattern USUARIO_PATTERN =
            Pattern.compile("^[\\p{L}0-9._-]{3,50}$");
    private static final Pattern CORREO_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listar() {
        return usuarioRepository.findAllByOrderByUsuarioAsc().stream()
                .map(this::aRespuesta)
                .toList();
    }

    @Transactional
    public UsuarioResponseDTO crear(UsuarioRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionUsuarioException("Los datos de la cuenta son obligatorios.");
        }
        String usuario = normalizar(dto.usuario());
        String correo = normalizar(dto.correo());
        String clave = dto.clave();
        Rol rol = dto.rol() == null ? Rol.CONSULTOR : dto.rol();

        validarUsuario(usuario);
        validarCorreo(correo);
        validarClave(clave);

        if (usuarioRepository.existsByUsuarioIgnoreCase(usuario)) {
            throw new ConflictoUsuarioException("Ya existe una cuenta con ese nombre de usuario.");
        }
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoUsuarioException("Ya existe una cuenta con ese correo electrónico.");
        }

        Usuario cuenta = new Usuario(usuario, correo, passwordEncoder.encode(clave), rol);
        cuenta.setActivo(true);
        return aRespuesta(usuarioRepository.save(cuenta));
    }

    @Transactional
    public UsuarioResponseDTO cambiarRol(Long id, Rol nuevoRol) {
        if (nuevoRol == null) {
            throw new ValidacionUsuarioException("El rol es obligatorio.");
        }
        Usuario cuenta = buscarPorId(id);
        boolean eraAdminActivo = cuenta.isActivo() && cuenta.getRol() == Rol.ADMINISTRADOR;
        if (eraAdminActivo && nuevoRol != Rol.ADMINISTRADOR && contarAdministradoresActivos() <= 1) {
            throw new ValidacionUsuarioException(
                    "No se puede dejar el sistema sin un administrador activo.");
        }
        cuenta.setRol(nuevoRol);
        return aRespuesta(usuarioRepository.save(cuenta));
    }

    @Transactional
    public UsuarioResponseDTO cambiarEstado(Long id, boolean activo, String usuarioAutenticado) {
        Usuario cuenta = buscarPorId(id);
        if (!activo && cuenta.getUsuario().equalsIgnoreCase(normalizar(usuarioAutenticado))) {
            throw new ValidacionUsuarioException("No puedes desactivar tu propia cuenta.");
        }
        if (!activo && cuenta.isActivo() && cuenta.getRol() == Rol.ADMINISTRADOR
                && contarAdministradoresActivos() <= 1) {
            throw new ValidacionUsuarioException(
                    "No se puede dejar el sistema sin un administrador activo.");
        }
        cuenta.setActivo(activo);
        return aRespuesta(usuarioRepository.save(cuenta));
    }

    @Transactional
    public UsuarioResponseDTO resetearClave(Long id, String claveNueva) {
        Usuario cuenta = buscarPorId(id);
        validarClave(claveNueva);
        cuenta.setClaveHash(passwordEncoder.encode(claveNueva));
        return aRespuesta(usuarioRepository.save(cuenta));
    }

    @Transactional
    public UsuarioResponseDTO cambiarClavePropia(String usuarioAutenticado, CambioClaveRequestDTO dto) {
        if (dto == null) {
            throw new ValidacionUsuarioException(
                    "Los datos del cambio de contraseña son obligatorios.");
        }
        String usuario = normalizar(usuarioAutenticado);
        if (usuario.isEmpty()) {
            throw new ValidacionUsuarioException(
                    "No se pudo identificar la cuenta autenticada.");
        }
        Usuario cuenta = usuarioRepository.findByUsuarioIgnoreCase(usuario)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una cuenta activa con ese usuario."));
        if (!cuenta.isActivo()) {
            throw new RecursoNoEncontradoException(
                    "No existe una cuenta activa con ese usuario.");
        }
        if (esBlanco(dto.claveActual())) {
            throw new ValidacionUsuarioException("La contraseña actual es obligatoria.");
        }
        if (!passwordEncoder.matches(dto.claveActual(), cuenta.getClaveHash())) {
            throw new ValidacionUsuarioException("La contraseña actual no es correcta.");
        }
        validarClave(dto.claveNueva());
        cuenta.setClaveHash(passwordEncoder.encode(dto.claveNueva()));
        return aRespuesta(usuarioRepository.save(cuenta));
    }

    private Usuario buscarPorId(Long id) {
        if (id == null) {
            throw new RecursoNoEncontradoException(
                    "No existe una cuenta con ese identificador.");
        }
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una cuenta con ese identificador."));
    }

    private long contarAdministradoresActivos() {
        return usuarioRepository.countByRolAndActivoTrue(Rol.ADMINISTRADOR);
    }

    private void validarUsuario(String usuario) {
        if (esBlanco(usuario)) {
            throw new ValidacionUsuarioException("El usuario es obligatorio.");
        }
        if (!USUARIO_PATTERN.matcher(usuario).matches()) {
            throw new ValidacionUsuarioException(
                    "El usuario debe tener entre 3 y 50 caracteres, sin espacios, "
                            + "y solo letras, números, punto, guion o guion bajo.");
        }
    }

    private void validarCorreo(String correo) {
        if (esBlanco(correo)) {
            throw new ValidacionUsuarioException("El correo es obligatorio.");
        }
        if (correo.length() > 254 || !CORREO_PATTERN.matcher(correo).matches()) {
            throw new ValidacionUsuarioException(
                    "El correo electrónico no tiene un formato válido.");
        }
    }

    private void validarClave(String clave) {
        if (clave == null || clave.isEmpty()) {
            throw new ValidacionUsuarioException("La contraseña es obligatoria.");
        }
        if (clave.length() < LONGITUD_MINIMA_CLAVE || clave.length() > LONGITUD_MAXIMA_CLAVE) {
            throw new ValidacionUsuarioException(
                    "La contraseña debe tener entre 8 y 72 caracteres.");
        }
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private boolean esBlanco(String valor) {
        return valor == null || valor.trim().isEmpty();
    }

    private UsuarioResponseDTO aRespuesta(Usuario usuario) {
        return new UsuarioResponseDTO(
                usuario.getId(),
                usuario.getUsuario(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.isActivo());
    }
}
