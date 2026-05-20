package com.sabore.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.model.Cliente;
import com.sabore.model.Direccion;

import com.sabore.repository.ClienteRepository;
import com.sabore.repository.UsuarioRepository;

import com.sabore.exception.EmailYaExisteException;

import org.springframework.security.crypto.password.PasswordEncoder;

// Reemplazamos LoginResponse por el nuevo RegistroResponse
import com.sabore.dto.registro.RegistroResponse;
import com.sabore.dto.cliente.NewClienteDTO;
import com.sabore.util.ImagenArchivoSupport;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;

@Service
public class RegistrarUsuarioService {

    private final PasswordEncoder passwordEncoder;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthService authService;
    private final ImagenArchivoSupport imagenArchivoSupport;


    public RegistrarUsuarioService(
            PasswordEncoder passwordEncoder,
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository,
            AuthService authService,
            ImagenArchivoSupport imagenArchivoSupport
    ) {
        this.passwordEncoder = passwordEncoder;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.authService = authService;
        this.imagenArchivoSupport = imagenArchivoSupport;
    }

    @Transactional
    public RegistroResponse createCliente(NewClienteDTO request) {

        String normalizedEmail = request.email().trim().toLowerCase();
        String hashedPassword = passwordEncoder.encode(request.password());

        // Validar si el correo electrónico ya está registrado
        if (usuarioRepository.existsByEmail(normalizedEmail)) {
            throw new EmailYaExisteException(
                "El correo electrónico ya está registrado"
            );
        }

        Direccion direccionMapped = new Direccion(
            request.direccion().departamento(),
            request.direccion().localidad(),
            request.direccion().calle(),
            request.direccion().numero(),
            request.direccion().apto()
        );

        Cliente cliente = new Cliente(
            normalizedEmail,
            hashedPassword,
            request.nombre(),
            request.apellido(),
            request.ci(),
            direccionMapped,
            request.fechaNacimiento(),
            // harcodeado hasta que se implemente el codigo
            String.valueOf(1)
        );

        usuarioRepository.save(cliente);

        // Invocamos authService.login para obtener la autenticación necesaria
        var result = authService.login(
            normalizedEmail,
            request.password()
        );

        // Retornamos el DTO de registro ignorando el result.usuario() que venía del servicio
        return new RegistroResponse(
            result.accessToken(),
            "Bearer",
            result.expiresInMs()
        );
    }

    @Transactional
    public void uploadImagen(
        String email,
        MultipartFile imagen
    ) {

        Cliente cliente = clienteRepository.findByEmail(email)
            .orElseThrow(() ->
                new RuntimeException("Cliente no encontrado")
            );

        String ext = ImagenArchivoSupport.resolveExtension(imagen);

        String relativePath =
            "clientes/" + email + "/profile." + ext;

        imagenArchivoSupport.saveImage(
            imagen,
            relativePath
        );

        cliente.setFotoPath(relativePath);

        clienteRepository.save(cliente);
    }
}