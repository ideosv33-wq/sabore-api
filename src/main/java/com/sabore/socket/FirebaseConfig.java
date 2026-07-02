package com.sabore.socket;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;

@Configuration
public class FirebaseConfig {

    @PostConstruct
    public void initialize() {
        try {
            // 1. Buscamos el archivo JSON en la carpeta resources
            InputStream serviceAccount = new ClassPathResource("firebase-service-account.json").getInputStream();

            // 2. Cargamos las credenciales oficiales en las opciones de Firebase
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            // 3. Inicializamos Firebase solo si no hay otra instancia activa (evita errores al relanzar en caliente)
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
                System.out.println("🟢 [Firebase] El cartero digital se inicializó correctamente.");
            }

        } catch (IOException e) {
            System.err.println("🔴 [Firebase] Error fatal: No se pudo leer el archivo de credenciales JSON.");
            System.err.println("Detalle del error: " + e.getMessage());
        }
    }
}