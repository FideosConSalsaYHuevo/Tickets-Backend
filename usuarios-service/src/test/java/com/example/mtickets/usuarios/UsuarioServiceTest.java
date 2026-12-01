package com.example.mtickets.usuarios;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dominio.Usuario;
import com.example.mtickets.usuarios.dto.Dtos.ActualizarUsuarioRequest;
import com.example.mtickets.usuarios.dto.Dtos.LoginRequest;
import com.example.mtickets.usuarios.error.ApiException;
import com.example.mtickets.usuarios.repositorio.UsuarioRepository;
import com.example.mtickets.usuarios.seguridad.AuthUser;
import com.example.mtickets.usuarios.seguridad.JwtService;
import com.example.mtickets.usuarios.servicio.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioServiceTest {

    @Mock UsuarioRepository repo;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private UsuarioService servicio;
    private Usuario admin;

    @BeforeEach
    void init() {
        servicio = new UsuarioService(repo, encoder,
                new JwtService("una-clave-de-prueba-con-mas-de-32-caracteres", 1));
        admin = new Usuario();
        admin.setId(1L);
        admin.setNombre("Carlos");
        admin.setCargo("TI");
        admin.setCorreo("ti@mpaz.test");
        admin.setPasswordHash(encoder.encode("123456"));
        admin.setRol(Rol.ADMINISTRADOR);
        admin.setActivo(true);
        when(repo.findByCorreoIgnoreCase("ti@mpaz.test")).thenReturn(Optional.of(admin));
        when(repo.findById(1L)).thenReturn(Optional.of(admin));
    }

    @Test
    void login_correcto_devuelve_token() {
        var r = servicio.login(new LoginRequest("ti@mpaz.test", "123456"));
        assertNotNull(r.token());
        assertEquals("ti@mpaz.test", r.usuario().correo());
    }

    @Test
    void login_con_clave_incorrecta_da_401() {
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.login(new LoginRequest("ti@mpaz.test", "equivocada")));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
    }

    @Test
    void login_de_usuario_inactivo_da_401() {
        admin.setActivo(false);
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.login(new LoginRequest("ti@mpaz.test", "123456")));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
    }

    @Test
    void administrador_no_puede_desactivarse_a_si_mismo() {
        AuthUser actor = new AuthUser(1L, Rol.ADMINISTRADOR, "Carlos", "TI", "t");
        var req = new ActualizarUsuarioRequest("Carlos", "TI", Rol.ADMINISTRADOR, false, null);
        ApiException e = assertThrows(ApiException.class, () -> servicio.actualizar(actor, 1L, req));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }
}
