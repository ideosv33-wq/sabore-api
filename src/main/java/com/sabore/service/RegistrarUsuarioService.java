/*
 * Servicio de aplicación del módulo registrar usuario.
 * Registra un nuevo usuario.
 */
package com.sabore.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import com.sabore.model.Cliente;
import com.sabore.model.Direccion;
import com.sabore.repository.ClienteRepository;
import com.sabore.repository.UsuarioRepository;
import com.sabore.exception.EmailYaExisteException;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.sabore.dto.cliente.NewClienteDTO;


@Service
public class RegistrarUsuarioService {

    private final PasswordEncoder passwordEncoder;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;

    public RegistrarUsuarioService(PasswordEncoder passwordEncoder, 
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository) {
        this.passwordEncoder = passwordEncoder;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
	public void createCliente(NewClienteDTO request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String hashedPassword = passwordEncoder.encode(request.password());

        // Validar si el correo electrónico ya está registrado
        if(clienteRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new EmailYaExisteException("El correo electrónico ya está registrado");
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
        
        // sin return. es un 200. el usuario no permanece logueado


	}
}