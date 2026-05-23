package com.sabore.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class NotificacionService {

    @Autowired
    private JavaMailSender mailSender;

    public void notifyCreacionSolicitud(String email) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Tu solicitud de habilitación está en revisión - Sabore");
        message.setText("Hola,\n\nGracias por registrarte en Sabore. Hemos recibido tu solicitud de habilitación de local correctamente.\n\nNuestro equipo está revisando tu información y te notificaremos a la brevedad una vez que tu local sea aprobado.\n\nMientras tanto, si tenés alguna consulta podés responder a este correo.\n\n¡Bienvenido a Sabore!\n\nEl equipo de Sabore");

        mailSender.send(message);
    }
}