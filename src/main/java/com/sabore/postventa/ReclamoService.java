package com.sabore.postventa;

import com.sabore.enums.EstadoPedido;
import com.sabore.enums.EstadoReclamo;
import com.sabore.enums.Rol;
import com.sabore.exception.*;
import com.sabore.pedido.ItemPedidoResponse;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoRepository;
import com.sabore.usuario.NotificacionService;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.Set;


@Service
public class ReclamoService {

    // Estados de pedido en los que el cliente puede ingresar un reclamo (no RECHAZADO ni CANCELADO).
    private static final Set<EstadoPedido> ESTADOS_RECLAMABLES =
            Set.of(EstadoPedido.EN_ESPERA, EstadoPedido.ENVIADO, EstadoPedido.ENTREGADO);

    private final ReclamoRepository reclamoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;
    private final LocalRepository localRepository;
    private final NotificacionService notificacionService;

    public ReclamoService(ReclamoRepository reclamoRepository,
                          UsuarioRepository usuarioRepository,
                          PedidoRepository pedidoRepository,
                          LocalRepository localRepository,
                          NotificacionService notificacionService){
        this.reclamoRepository = reclamoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.localRepository = localRepository;
        this.notificacionService = notificacionService;
    }


    // Esto es del cliente
    // respuesta del local se guarda nula cuando el cliente hace reclamo
    @Transactional
    public ReclamoSimpleResponse createReclamo(String clienteEmail,
                                               NewReclamoDTO newReclamoDTO) {
        // extraigo datos
        Long idPedido = newReclamoDTO.idPedido;
        String motivo = newReclamoDTO.motivo;

        // asegura cliente es dueno del pedido que reclama
        Cliente cliente = getClienteByEmailOrDeny(clienteEmail);
        Optional<Pedido> pedidoOptional = pedidoRepository.findByIdAndClienteId(idPedido, cliente.getId());
        if(pedidoOptional.isEmpty()){
            throw new PedidoNotFoundException("El pedido no existe para este cliente");
        }
        Pedido pedido = pedidoOptional.get();

        // me aseguro que no intenta guardar algo que ya existe
        Optional<Reclamo> reclamoOptional = reclamoRepository.findByClienteAndPedido(cliente, pedido);
        if(reclamoOptional.isPresent()){
            throw new ReclamoYaExisteException("Este reclamo ya existe para este usuario y pedido");
        }

        // el cliente puede reclamar mientras el pedido esté en curso o entregado (no rechazado ni cancelado)
        EstadoPedido estadoPedido = pedido.getEstadoPedido();
        if(!ESTADOS_RECLAMABLES.contains(estadoPedido)) {
            throw new ReclamoNoAplicableException("El reclamo no es aplicable en el pedido");
        }

        // esta parte del codigo guarda la entidad, agarra lo que la db devuelve, y arma la respuesta
        String respuestaVacia = "";
        Reclamo reclamo = new Reclamo(cliente, pedido, motivo, respuestaVacia);
        Reclamo reclamoSaved = reclamoRepository.save(reclamo);

        // Notifica al local que recibió un nuevo reclamo del cliente.
        notificacionService.notifyNuevoReclamoLocal(pedido.getLocal().getEmail(), pedido.getId());

        return new ReclamoSimpleResponse(reclamoSaved.getId(),
                pedido.getId(),
                reclamoSaved.getMotivo(),
                reclamoSaved.getEstadoReclamo(),
                reclamoSaved.getCliente().getNombre(),
                reclamoSaved.getRespuestaLocal(),
                reclamoSaved.getPedido().getFecha());
    }

    @Transactional(readOnly = true)
    public Page<ReclamoSimpleResponse> getReclamosLocal(String localEmail, EstadoReclamo estado, Pageable pageable) {

        Local local = localRepository.findByEmail(localEmail)
                .orElseThrow(() -> new LocalNotFoundException("El local no existe"));

        // usando credenciales del header asi que local tiene permiso
        Page<Reclamo> reclamos = reclamoRepository.findByPedidoLocalId(local.getId(), estado, pageable);

        return reclamos.map(reclamo -> new ReclamoSimpleResponse(
                reclamo.getId(),
                reclamo.getPedido().getId(),
                reclamo.getMotivo(),
                reclamo.getEstadoReclamo(),
                reclamo.getCliente().getNombre(),
                reclamo.getRespuestaLocal(),
                reclamo.getPedido().getFecha()
        ));
    }

    @Transactional(readOnly = true)
    public Page<ReclamoSimpleResponse> getReclamosCliente(
            String clienteEmail, EstadoReclamo estado, Pageable pageable) {

        Cliente cliente = getClienteByEmailOrDeny(clienteEmail);

        return reclamoRepository.findByClienteId(cliente.getId(), estado, pageable)
                .map(reclamo -> new ReclamoSimpleResponse(
                        reclamo.getId(),
                        reclamo.getPedido().getId(),
                        reclamo.getMotivo(),
                        reclamo.getEstadoReclamo(),
                        reclamo.getCliente().getNombre(),
                        reclamo.getRespuestaLocal(),
                        reclamo.getPedido().getFecha()));
    }

    @Transactional(readOnly = true)
    public ReclamoResponse getReclamoForCliente(String clienteEmail, Long reclamoId) {

        Cliente cliente = getClienteByEmailOrDeny(clienteEmail);

        Reclamo reclamo = reclamoRepository.findByIdAndClienteIdWithItems(reclamoId, cliente.getId())
                .orElseThrow(() -> new ReclamoNotFoundException("El reclamo no existe"));

        return new ReclamoResponse(
                reclamo.getId(),
                reclamo.getMotivo(),
                reclamo.getEstadoReclamo(),
                reclamo.getPedido().getId(),
                reclamo.getCliente().getNombre(),
                reclamo.getPedido().getTotal(),
                reclamo.getPedido().getFecha(),
                reclamo.getPedido().getItems().stream()
                        .map(ItemPedidoResponse::from)
                        .toList()
        );
    }


    @Transactional
    public void updateEstadoReclamo(String localEmail,
                                    Long reclamoId,
                                    EstadoReclamo nuevoEstado,
                                    String respuestLocal) {

        Local local = localRepository.findByEmail(localEmail)
                .orElseThrow(() -> new LocalNotFoundException("El local no existe"));

        Reclamo reclamo = reclamoRepository.findById(reclamoId)
                .orElseThrow(() -> new ReclamoNotFoundException("El reclamo no existe"));

        // si el reclamo ya fue resuelto no deja que lo cambie
        if(reclamo.getEstadoReclamo() != EstadoReclamo.EN_ESPERA){
            throw new ReclamoNoAplicableException("Este reclamo ya fue resuelto");
        }



        // me aseguro de que el reclamo pertence al local
        if (!reclamo.getPedido().getLocal().getId().equals(local.getId())) {
            throw new ReclamoNoAutorizadoException("Este reclamo no pertenece al local");
        }

        // en esta parte de la logica aumento el cupon del usuario si el reclamo se acepto
        if(nuevoEstado == EstadoReclamo.PROCESADO) {
            reclamo.getCliente().getId();
            Optional<Usuario> clienteOptional = usuarioRepository.findById(
                    reclamo.getCliente().getId()
            );

            clienteOptional.ifPresent(usuario -> {
                Cliente cliente = (Cliente) usuario;
                // Subtotal son los items por la cantidad
                //
                cliente.aumentarCupon(reclamo.getPedido().getSubtotal() +
                        reclamo.getPedido().getCostoEnvio() +
                        reclamo.getPedido().getCuponAplicado());

                notificacionService.notifyReclamoProcesado(cliente.getEmail());
            });
        }


        reclamo.setEstadoReclamo(nuevoEstado);
        reclamo.setRespuestaLocal(respuestLocal);
    }

    @Transactional(readOnly = true)
    public ReclamoResponse getReclamoForLocal(String localEmail, Long reclamoId) {

        Local local = localRepository.findByEmail(localEmail)
                .orElseThrow(() -> new LocalNotFoundException("El local no existe"));

        Reclamo reclamo = reclamoRepository.findByIdAndLocalIdWithItems(reclamoId, local.getId())
                .orElseThrow(() -> new ReclamoNotFoundException("El reclamo no existe"));

        return new ReclamoResponse(
                reclamo.getId(),
                reclamo.getMotivo(),
                reclamo.getEstadoReclamo(),
                reclamo.getPedido().getId(),
                reclamo.getCliente().getNombre(),
                reclamo.getPedido().getTotal(),
                reclamo.getPedido().getFecha(),
                reclamo.getPedido().getItems().stream()
                        .map(ItemPedidoResponse::from)
                        .toList()
        );
    }

    private Cliente getClienteByEmailOrDeny(String principalEmail) {
        String email = principalEmail.trim().toLowerCase();
        Usuario usuario = usuarioRepository
                .findByEmail(email)
                .orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + email));
        if (usuario.getRol() != Rol.CLIENTE || !(usuario instanceof Cliente cliente)) {
            throw new AccessDeniedException("Solo un cliente puede acceder a este recurso");
        }
        return cliente;
    }
}
