package com.example.mtickets.usuarios.servicio;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dominio.Usuario;
import com.example.mtickets.usuarios.dto.Dtos.*;
import com.example.mtickets.usuarios.error.ApiException;
import com.example.mtickets.usuarios.repositorio.UsuarioRepository;
import com.example.mtickets.usuarios.seguridad.AuthUser;
import com.example.mtickets.usuarios.seguridad.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder encoder, JwtService jwt) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public LoginResponse login(LoginRequest r) {
        Usuario u = repo.findByCorreoIgnoreCase(r.correo().trim()).orElse(null);
        if (u == null || !u.isActivo() || !encoder.matches(r.password(), u.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        return new LoginResponse(jwt.crearToken(u), "Bearer", UsuarioDTO.de(u));
    }

    @Transactional(readOnly = true)
    public UsuarioDTO yo(AuthUser actor) {
        return UsuarioDTO.de(buscar(actor.id()));
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar(Rol rol) {
        List<Usuario> usuarios = rol == null ? repo.findAllByOrderByNombre() : repo.findByRolOrderByNombre(rol);
        return usuarios.stream().map(UsuarioDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResumen> responsables() {
        return repo.findByActivoTrueAndRolInOrderByNombre(List.of(Rol.ADMINISTRADOR, Rol.RESPONSABLE))
                .stream().map(UsuarioResumen::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResumen resumen(Long id) {
        return UsuarioResumen.de(buscar(id));
    }

    @Transactional
    public UsuarioDTO crear(CrearUsuarioRequest r) {
        String correo = r.correo().trim().toLowerCase();
        if (repo.existsByCorreoIgnoreCase(correo)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un usuario con ese correo");
        }
        Usuario u = new Usuario();
        u.setNombre(r.nombre().trim());
        u.setCargo(r.cargo().trim());
        u.setCorreo(correo);
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRol(r.rol());
        u.setActivo(true);
        return UsuarioDTO.de(repo.save(u));
    }

    @Transactional
    public UsuarioDTO actualizar(AuthUser actor, Long id, ActualizarUsuarioRequest r) {
        Usuario u = buscar(id);
        if (u.getId().equals(actor.id()) && (!r.activo() || r.rol() != Rol.ADMINISTRADOR)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No puede desactivarse ni quitarse el rol de administrador a sí mismo");
        }
        u.setNombre(r.nombre().trim());
        u.setCargo(r.cargo().trim());
        u.setRol(r.rol());
        u.setActivo(r.activo());
        if (r.nuevaPassword() != null && !r.nuevaPassword().isBlank()) {
            u.setPasswordHash(encoder.encode(r.nuevaPassword()));
        }
        return UsuarioDTO.de(repo.save(u));
    }

    @Transactional
    public void cambiarPassword(AuthUser actor, CambiarPasswordRequest r) {
        Usuario u = buscar(actor.id());
        if (!encoder.matches(r.actual(), u.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta");
        }
        u.setPasswordHash(encoder.encode(r.nueva()));
        repo.save(u);
    }

    private Usuario buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El usuario no existe"));
    }
}
