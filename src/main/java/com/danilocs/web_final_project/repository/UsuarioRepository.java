package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsuarioIgnoreCase(String usuario);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByUsuarioIgnoreCase(String usuario);

    boolean existsByCorreoIgnoreCase(String correo);

    long countByRolAndActivoTrue(Rol rol);

    boolean existsByRol(Rol rol);

    List<Usuario> findAllByOrderByUsuarioAsc();

    List<Usuario> findAllByRolInAndActivoTrue(Collection<Rol> roles);
}
