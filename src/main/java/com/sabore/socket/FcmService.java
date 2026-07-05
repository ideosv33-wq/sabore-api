package com.sabore.socket;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FcmService {

    private final ClienteRepository clienteRepository;

    public FcmService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Transactional
    public void registrarToken(String email, String token){
        Cliente cliente = clienteRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Cliente no autenticado."));

        cliente.setFcmToken(token);
        clienteRepository.save(cliente);
    }

    @Transactional
    public void eliminarToken(String email){
        Cliente cliente = clienteRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Cliente no autenticado."));

        cliente.setFcmToken(null);
        clienteRepository.save(cliente);
    }

    public void enviarNotificacionPedido(FcmMensajeDTO mensaje) {
        if (mensaje.tokenCliente() == null || mensaje.tokenCliente().isEmpty()) {
            System.err.println("⚠️ [FCM] No se puede enviar la push: el token del cliente está vacío.");
            return;
        }

        try {
            // 1. Construimos la notificación visual que el usuario ve en su pantalla
            Notification notification = Notification.builder()
                    .setTitle(mensaje.titulo())
                    .setBody(mensaje.cuerpo())
                    .build();

            // 2. Armamos el mensaje uniendo el token del destino con la notificación
            Message.Builder messageBuilder = Message.builder()
                    .setToken(mensaje.tokenCliente())
                    .setNotification(notification);

            // 3. Adjuntamos el data payload (pedidoId, estadoPedido) para deep-link en la app
            if (mensaje.data() != null && !mensaje.data().isEmpty()) {
                messageBuilder.putAllData(mensaje.data());
            }

            // 4. Enviamos el mensaje a través del SDK que inicializamos antes
            String response = FirebaseMessaging.getInstance().send(messageBuilder.build());
            System.out.println("🟢 [FCM] Notificación enviada con éxito. ID de respuesta: " + response);

        } catch (Exception e) {
            System.err.println("🔴 [FCM] Error al enviar la notificación push: " + e.getMessage());
        }
    }
}
