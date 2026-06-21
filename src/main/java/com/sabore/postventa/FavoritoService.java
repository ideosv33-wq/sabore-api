package com.sabore.postventa;

import com.sabore.exception.*;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.plato.PlatoResponse;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.enums.EstadoLocal;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Pageable;

@Service
public class FavoritoService {

    // este url es el endpoint para darle al cliente imagenes de los platos
    private static final String IMAGEN_URL_CLIENTE_PREFIX = "/cliente/platos/";

    private final FavoritoRepository favoritoRepository;
    private final ClienteRepository clienteRepository;
    private final PlatoRepository platoRepository;

    public FavoritoService(FavoritoRepository favoritoRepository,
                           ClienteRepository clienteRepository,
                           PlatoRepository platoRepository) {
        this.favoritoRepository = favoritoRepository;
        this.clienteRepository = clienteRepository;
        this.platoRepository = platoRepository;
    }

    @Transactional
    public FavoritoResponse addFavorito(String clienteEmail, Long platoId) {

        // 1. Fetch Cliente
        Cliente cliente = clienteRepository.findByEmail(clienteEmail)
                .orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + clienteEmail));

        // 2. Fetch Plato
        Plato plato = platoRepository.findById(platoId)
                .orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + platoId));

        // 3. Esto es para que no se puedan mandar ids de platos no validas
        if (!plato.isEstaDisponible()) {
            throw new PlatoNoDisponibleException("El plato no está disponible");
        }

        // 4. Si el local esta bloqueado por el sistema no deberia poder interactuar
        if (plato.getLocal().getEstaHabilitado() != EstadoLocal.HABILITADO) {
            throw new LocalNoHabilitadoException("El local del plato no está habilitado");
        }

        // 5. Me aseguro que el cliente confirmo su correo
        if (!cliente.isVerificado()) {
            throw new UsuarioNoVerificadoException("El cliente no está verificado");
        }

        // 6. Me aseguro de que el plato no este ya marcado
        if (favoritoRepository.existsByClienteAndPlato(cliente, plato)) {
            throw new FavoritoYaExisteException("El plato ya está en favoritos");
        }

        // 7. Devuelvo un favorito response con la id del plato y el usuario
        // por si el front quiere verificarlo
        Favorito favorito = favoritoRepository.save(new Favorito(cliente, plato));
        return FavoritoResponse.from(favorito);
    }

    @Transactional
    public FavoritoResponse removeFavorito(String clienteEmail, Long platoId) {
        // 1. Fetch Cliente
        Cliente cliente = clienteRepository.findByEmail(clienteEmail)
                .orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + clienteEmail));

        // 2. Fetch Plato
        Plato plato = platoRepository.findById(platoId)
                .orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + platoId));

        // 3. Agarro el favorito favorito antes de eliminarlo asi lo puede volver
        Favorito favorito = favoritoRepository.findByClienteAndPlato(cliente, plato)
                .orElseThrow(() -> new FavoritoNoExisteException("El plato no está en favoritos"));

        // 4. Delete
        favoritoRepository.delete(favorito);

        // 5. Esta es la respuesta con el favorito que elimine
        return FavoritoResponse.from(favorito);
    }

    @Transactional(readOnly = true)
    public Page<PlatoResponse> getFavoritoPlatos(String clienteEmail, Pageable pageable) {
        Cliente cliente = clienteRepository.findByEmail(clienteEmail)
                .orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + clienteEmail));

        return favoritoRepository.findAllByClienteWithPlato(cliente, pageable)
                .map(favorito -> PlatoResponse.from(favorito.getPlato(), imagenUrlForCliente(favorito.getPlato().getId())));
    }

    private static String imagenUrlForCliente(Long platoId) {
        return IMAGEN_URL_CLIENTE_PREFIX + platoId + "/imagen";
    }

    // Un record sencillo para devolver al front
    public record FavoritoResponse(Long id, Long clienteId, Long platoId) {

        public static FavoritoResponse from(Favorito favorito) {
            return new FavoritoResponse(
                    favorito.getId(),
                    favorito.getCliente().getId(),
                    favorito.getPlato().getId()
            );
        }
    }
}