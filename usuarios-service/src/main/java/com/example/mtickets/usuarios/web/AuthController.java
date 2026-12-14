package com.example.mtickets.usuarios.web;

import com.example.mtickets.usuarios.dto.Dtos.LoginRequest;
import com.example.mtickets.usuarios.dto.Dtos.LoginResponse;
import com.example.mtickets.usuarios.dto.Dtos.RestablecerPasswordRequest;
import com.example.mtickets.usuarios.dto.Dtos.SolicitarRecuperacionRequest;
import com.example.mtickets.usuarios.dto.Dtos.SolicitarRecuperacionResponse;
import com.example.mtickets.usuarios.dto.Dtos.RegistroRequest;
import com.example.mtickets.usuarios.servicio.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    @PostMapping("/recuperar-password/solicitar")
    public SolicitarRecuperacionResponse solicitarRecuperacion(@Valid @RequestBody SolicitarRecuperacionRequest r) {
        return servicio.solicitarRecuperacion(r);
    }

    @PostMapping("/recuperar-password/confirmar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecerPassword(@Valid @RequestBody RestablecerPasswordRequest r) {
        servicio.restablecerPassword(r);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse registro(@Valid @RequestBody Dtos.RegistroRequest r) {
        return servicio.registrar(r);
    }
}