package com.sabore.socket;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.sabore.usuario.cliente.ClienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class FcmService {

    private final ClienteRepository clienteRepository;

    public FcmService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Transactional
    public void registrarToken(Long id, Map<String, String> payload){
        String tokenFcm = payload.get("token");

        if (tokenFcm == null || tokenFcm.trim().isEmpty()) {
         //   return ResponseEntity.badRequest().body("El token no puede estar vacío");
        }
        clienteRepository.findById(id).ifPresent(cliente -> {
            cliente.setFcmToken(tokenFcm); // 1. Guardamos el string
            clienteRepository.save(cliente); // 2. Guardamos en la BD
        });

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
            Message message = Message.builder()
                    .setToken(mensaje.tokenCliente())
                    .setNotification(notification)
                    // .putData("pedidoId", "1234")
                    .build();

            // 3. Enviamos el mensaje a través del SDK que inicializamos antes
            String response = FirebaseMessaging.getInstance().send(message);
            System.out.println("🟢 [FCM] Notificación enviada con éxito. ID de respuesta: " + response);

        } catch (Exception e) {
            System.err.println("🔴 [FCM] Error al enviar la notificación push: " + e.getMessage());
        }
    }
}