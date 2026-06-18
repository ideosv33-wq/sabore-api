package com.sabore.calificacion;

import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.EstadoUsuario;
import com.sabore.exception.*;
import com.sabore.pedido.PedidoRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CalificacionService {

    private final CalificacionRepository calificacionRepository;
    private final LocalRepository localRepository;
    private final ClienteRepository clienteRepository;
    private final PedidoRepository pedidoRepository;
    @Value("${app.base-url}")
    private String baseUrl;

    public CalificacionService(CalificacionRepository calificacionRepository,
                               LocalRepository localRepository,
                               ClienteRepository clienteRepository,
                               PedidoRepository pedidoRepository){
        this.calificacionRepository = calificacionRepository;
        this.localRepository = localRepository;
        this.clienteRepository = clienteRepository;
        this.pedidoRepository = pedidoRepository;
    }

    public CalificacionResponse calificarLocal(NewCalificacionDTO newCalificacionDTO, String emailCliente, Long idLocal){

        if(calificacionRepository.existeCalificacionALocal(emailCliente, idLocal)) {
            throw new ClienteYaCalificoEseLocal("el cliente ya tiene una calificacion en ese local");
        }

        Local local = localRepository.findById(idLocal).orElseThrow(() -> new LocalNotFoundException("Local no encontrado"));
        Cliente cliente = clienteRepository.findByEmail(emailCliente).orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado"));

        if(cliente.getEstado() == EstadoUsuario.BLOQUEADO)
            throw new UsuarioBloqueadoException("El usuario está bloqueado");

        if(local.getEstaHabilitado() == EstadoLocal.BLOQUEADO)
            throw new LocalNoHabilitadoException("El local no está habilitado");

        if(!pedidoRepository.clienteTienePedidoEntregadoLocal(cliente.getId(), local.getId(), EstadoPedido.ENTREGADO))
            throw new PedidoEntregadoNotFoundException("cliente no tiene pedidos en el local, no puede calificarlo");



        Calificacion nuevaCalificacion = new Calificacion(
                newCalificacionDTO.puntaje(),
                newCalificacionDTO.comentario(),
                local,
                cliente
        );

        calificacionRepository.save(nuevaCalificacion);

        return new CalificacionResponse("Calificacion creada con exito");
    }

    public CalificacionResponse modificarCalificacionLocal(UpdateCalificacionDTO calificacionDTO, String emailCliente, Integer idCalificacion){

        Calificacion calificacion = calificacionRepository.findById(idCalificacion).orElseThrow(() -> new CalificacionNotFoundException("Calificacion no es valida o no existe."));

        validarCalificacion(calificacion, emailCliente);
        validarClienteYLocal(emailCliente, calificacion);

        calificacion.setValor(calificacionDTO.puntaje());
        calificacion.setDescripcion(calificacionDTO.comentario());

        calificacionRepository.save(calificacion);

        return new CalificacionResponse("Calificacion modificada con exito");
    }

    public void eliminarCalificacionLocal(String emailCliente, Integer idCalificacion){

        Calificacion calificacion = calificacionRepository.findById(idCalificacion).orElseThrow(() -> new CalificacionNotFoundException("Calificacion no encontrada o no existe."));

        validarCalificacion(calificacion, emailCliente);
        validarClienteYLocal(emailCliente, calificacion);

        calificacionRepository.delete(calificacion);
    }

    public List<CalificacionLocalDTO> listarCalificacionesDeLocal(Long idLocal) {
        if (!localRepository.existsById(idLocal))
            throw new LocalNotFoundException("Local no encontrado");

        return calificacionRepository.findByLocalId(idLocal)
                .stream()
                .map(c -> new CalificacionLocalDTO(
                        c.getId(),
                        c.getValor(),
                        c.getDescripcion(),
                        c.getCliente().getId(),
                        c.getCliente().getNombre(),
                        c.getCliente().getEmail(),
                        c.getLocal().getId(),
                        c.getLocal().getNombre(),
                        baseUrl + "/clientes/" + c.getCliente().getId() + "/foto"
                ))
                .collect(Collectors.toList());
    }

    public CalificacionLocalDTO obtenerCalificacion(Integer idCalificacion){
        return calificacionRepository.findById(idCalificacion)
                .map(c -> new CalificacionLocalDTO(
                        c.getId(),
                        c.getValor(),
                        c.getDescripcion(),
                        c.getCliente().getId(),
                        c.getCliente().getNombre(),
                        c.getCliente().getEmail(),
                        c.getLocal().getId(),
                        c.getLocal().getNombre(),
                        baseUrl + "/clientes/" + c.getCliente().getId() + "/foto"
                ))
                .orElseThrow(() -> new CalificacionNotFoundException("Calificacion no encontrada"));
    }

    //--------------------- Funciones Auxiliares --------------------------- //

    // valida que la calificacion pertenezca al cliente
    private void validarCalificacion(Calificacion calificacion, String emailCliente){
        if (!calificacion.getCliente().getEmail().equals(emailCliente))
            throw new CalificacionNoPerteneceACliente("calificacion pertenece a otro cliente");
    }

    // valida que local y usuario esten habilitados
    private void validarClienteYLocal(String emailCliente, Calificacion calificacion) {

        if (calificacion.getLocal().getEstaHabilitado() == EstadoLocal.BLOQUEADO)
            throw new LocalNoHabilitadoException("El local no está habilitado");

        if (clienteRepository.findByEmail(emailCliente)
                .orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado"))
                .getEstado() == EstadoUsuario.BLOQUEADO)
            throw new UsuarioBloqueadoException("El usuario está bloqueado");
    }
}
