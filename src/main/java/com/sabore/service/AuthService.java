/*
 * Servicio de aplicación del módulo autenticación.
 * Valida credenciales contra UsuarioRepository y emite un JWT con el email como subject.
 */
package com.sabore.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.exception.InvalidCredentialsException;
import com.sabore.exception.UsuarioBloqueadoException;
import com.sabore.config.JwtProperties;
import com.sabore.service.JwtService;
import com.sabore.model.enums.EstadoUsuario;
import com.sabore.repository.UsuarioRepository;
import com.sabore.repository.ClienteRepository;
import com.sabore.repository.LocalRepository;
import com.sabore.dto.cliente.ClienteResponse;
import com.sabore.dto.local.LocalResponse;
import com.sabore.dto.auth.LoginResponseCliente;
import com.sabore.dto.auth.LoginResponseLocal;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final LocalRepository localRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    public AuthService(
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository,
            LocalRepository localRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            JwtProperties jwtProperties) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.localRepository = localRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional(readOnly = true)
    public LoginResponseCliente login(String email, String rawPassword) {
        var usuario = clienteRepository
                .findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new InvalidCredentialsException("Email o contraseña incorrectos"));

        if (!passwordEncoder.matches(rawPassword, usuario.getPasswordHash())) {
            throw new InvalidCredentialsException("Email o contraseña incorrectos");
        }

        if (usuario.getEstado() == EstadoUsuario.BLOQUEADO) {
            throw new UsuarioBloqueadoException("La cuenta está bloqueada");
        }

        String token = jwtService.generateToken(usuario.getEmail());

        ClienteResponse clienteResponse = ClienteResponse.from(usuario);

        return new LoginResponseCliente(
                token,
                "Bearer",
                jwtProperties.getExpirationMs(),
                clienteResponse
        );
    }

    @Transactional(readOnly = true)
    public LoginResponseLocal loginLocal(String email, String rawPassword) {
        var usuario = localRepository
                .findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new InvalidCredentialsException("Email o contraseña incorrectos"));

        if (!passwordEncoder.matches(rawPassword, usuario.getPasswordHash())) {
            throw new InvalidCredentialsException("Email o contraseña incorrectos");
        }

        if (usuario.getEstado() == EstadoUsuario.BLOQUEADO) {
            throw new UsuarioBloqueadoException("La cuenta está bloqueada");
        }

        String token = jwtService.generateToken(usuario.getEmail());

        LocalResponse localResponse = LocalResponse.from(usuario);

        return new LoginResponseLocal(
                token,
                "Bearer",
                jwtProperties.getExpirationMs(),
                localResponse
        );
    }
}
