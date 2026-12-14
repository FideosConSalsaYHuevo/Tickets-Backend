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

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UsuarioService {

    private record CodigoRecuperacion(String codigo, Instant expiraEn) {
    }

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Map<String, CodigoRecuperacion> codigosRecuperacion = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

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
    public SolicitarRecuperacionResponse solicitarRecuperacion(SolicitarRecuperacionRequest r) {
        String correo = r.correo().trim().toLowerCase();
        Usuario u = repo.findByCorreoIgnoreCase(correo).orElse(null);
        if (u == null || !u.isActivo()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No existe una cuenta activa con ese correo");
        }
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        codigosRecuperacion.put(correo, new CodigoRecuperacion(codigo, Instant.now().plusSeconds(600)));
        return new SolicitarRecuperacionResponse(
                "Se generó un código de verificación válido por 10 minutos",
                codigo
        );
    }

    @Transactional
    public void restablecerPassword(RestablecerPasswordRequest r) {
        String correo = r.correo().trim().toLowerCase();
        CodigoRecuperacion guardado = codigosRecuperacion.get(correo);
        if (guardado == null || Instant.now().isAfter(guardado.expiraEn())) {
            codigosRecuperacion.remove(correo);
            throw new ApiException(HttpStatus.BAD_REQUEST, "El código expiró o no ha sido solicitado");
        }
        if (!guardado.codigo().equals(r.codigo().trim())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El código de verificación es incorrecto");
        }
        Usuario u = repo.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El usuario no existe"));
        u.setPasswordHash(encoder.encode(r.nuevaPassword()));
        repo.save(u);
        codigosRecuperacion.remove(correo);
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

    @Transactional
    public LoginResponse registrar(RegistroRequest r) {
        String correo = r.correo().trim().toLowerCase();
        if (repo.existsByCorreoIgnoreCase(correo)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta registrada con ese correo");
        }
        Usuario u = new Usuario();
        u.setNombre(r.nombre().trim());
        u.setCargo(r.cargo().trim());
        u.setCorreo(correo);
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRol(Rol.SOLICITANTE);
        u.setActivo(true);
        Usuario guardado = repo.save(u);
        return new LoginResponse(jwt.crearToken(guardado), "Bearer", UsuarioDTO.de(guardado));
    }
}