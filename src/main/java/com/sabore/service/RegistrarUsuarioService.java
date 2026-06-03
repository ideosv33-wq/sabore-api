package com.sabore.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.exception.EmailYaExisteException;
import com.sabore.config.JwtProperties;
import com.sabore.service.JwtService;
import com.sabore.model.Cliente;
import com.sabore.model.Local;
import com.sabore.model.Direccion;
import com.sabore.model.Usuario;
import com.sabore.model.enums.MetodoPago;
import com.sabore.repository.ClienteRepository;
import com.sabore.repository.UsuarioRepository;
import com.sabore.dto.registro.RegistroResponse;
import com.sabore.dto.cliente.NewClienteDTO;
import com.sabore.dto.local.NewLocalDTO;
import com.sabore.util.ImagenArchivoSupport;
import com.sabore.service.RoutingAPIsService;

import java.util.HashSet;
import java.util.Set;

@Service
public class RegistrarUsuarioService {

    private final PasswordEncoder passwordEncoder;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final ImagenArchivoSupport imagenArchivoSupport;
    private final RoutingAPIsService routingAPIsService;
    private final NotificacionService notificacionService;

    public RegistrarUsuarioService(
            PasswordEncoder passwordEncoder,
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository,
            JwtService jwtService,
            JwtProperties jwtProperties,
            ImagenArchivoSupport imagenArchivoSupport,
            NotificacionService notificacionService,
            RoutingAPIsService routingAPIsService
    ) {
        this.passwordEncoder = passwordEncoder;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.imagenArchivoSupport = imagenArchivoSupport;
        this.notificacionService = notificacionService;
        this.routingAPIsService = routingAPIsService;
    }

    @Transactional
    public RegistroResponse createCliente(NewClienteDTO request, MultipartFile imagen) {
        //Genera usuario en verificado == false

        String normalizedEmail = request.email().trim().toLowerCase();
        String hashedPassword = passwordEncoder.encode(request.password());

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

        routingAPIsService.validarDireccion(direccionMapped);

        RoutingAPIsService.Coordenada coordenada = routingAPIsService.geocodificar(direccionMapped);

        direccionMapped.setLon(coordenada.lon());
        direccionMapped.setLat(coordenada.lat());

        Cliente cliente = new Cliente(
            normalizedEmail,
            hashedPassword,
            request.nombre(),
            request.apellido(),
            request.ci(),
            direccionMapped,
            request.fechaNacimiento(),
            false
        );

        usuarioRepository.save(cliente);

        if (imagen != null && !imagen.isEmpty()) {
            uploadImagen(normalizedEmail, imagen);
        }

        return new RegistroResponse(
            "Cuenta creada con exito"
        );
    }

    @Transactional
    public RegistroResponse createLocal(NewLocalDTO request, MultipartFile imagen) {

        String normalizedEmail = request.email().trim().toLowerCase();
        String hashedPassword = passwordEncoder.encode(request.password());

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

        routingAPIsService.validarDireccion(direccionMapped);

        RoutingAPIsService.Coordenada coordenada = routingAPIsService.geocodificar(direccionMapped);

        direccionMapped.setLon(coordenada.lon());
        direccionMapped.setLat(coordenada.lat());

        Set<MetodoPago> metodosPagoSet = request.metodosDePago() != null
            ? new HashSet<>(request.metodosDePago()) 
            : new HashSet<>();

        Local local = new Local(
            normalizedEmail,
            hashedPassword,
            request.nombre(),
            direccionMapped,
            request.razonSocial(),
            request.rut(),
            request.nombreBanco(),
            request.cuentaBancaria(),
            metodosPagoSet,
            request.rangoKM(),
            request.precioKM()
        );

        usuarioRepository.save(local);

        if (imagen != null && !imagen.isEmpty()) {
            uploadImagen(normalizedEmail, imagen);
        }

        // Generate JWT directly
        /*String token = jwtService.generateToken(normalizedEmail);
        long expirationMs = jwtProperties.getExpirationMs();*/

        return new RegistroResponse(
            "Solicitud de registro creada con exito."
        );
    }

    @Transactional
    public void uploadImagen(
        String email,
        MultipartFile imagen
    ) {
        Usuario usuario = usuarioRepository.findByEmail(email)
            .orElseThrow(() ->
                new UsuarioNotFoundException("Usuario no encontrado")
            );

        String ext = ImagenArchivoSupport.resolveExtension(imagen);

        String relativePath =
            "usuarios/" + usuario.getRol().name().toLowerCase() + "/" + email + "/profile." + ext;

        imagenArchivoSupport.saveImage(
            imagen,
            relativePath
        );

        usuario.setFotoPath(relativePath);
        usuarioRepository.save(usuario);
    }
}