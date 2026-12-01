package com.example.mtickets.usuarios.web;

import com.example.mtickets.usuarios.dto.Dtos.LoginRequest;
import com.example.mtickets.usuarios.dto.Dtos.LoginResponse;
import com.example.mtickets.usuarios.servicio.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService servicio;

    public AuthController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest r) {
        return servicio.login(r);
    }
}
