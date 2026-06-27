package com.sabore.usuario.cliente;

import com.sabore.enums.EstadoPedido;
import com.sabore.enums.EstadoUsuario;
import com.sabore.exception.ClienteTienePedidosActivosException;
import com.sabore.exception.UsuarioBloqueadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.PedidoRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final PedidoRepository pedidoRepository;

    ClienteService(ClienteRepository clienteRepository, PedidoRepository pedidoRepository){
        this.clienteRepository = clienteRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional
    public void eliminarCuenta(String emailCliente){
        Cliente cliente = clienteRepository.findByEmail(emailCliente).orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado."));

        if(cliente.getEstado() == EstadoUsuario.BLOQUEADO){
            throw new UsuarioBloqueadoException("El cliente ya está bloqueado.");
        }

        // Si tiene pedidos activos no habilita el bloqueo (tira excepción)
        if(pedidoRepository.existsByCliente_EmailAndEstadoPedidoIn(emailCliente, List.of(EstadoPedido.EN_ESPERA, EstadoPedido.ENVIADO))){
            throw new ClienteTienePedidosActivosException("No podes elimianr tu cuenta mientras tengas pedidos activos.");
        }

        cliente.setEstado(EstadoUsuario.BLOQUEADO);
    }


}