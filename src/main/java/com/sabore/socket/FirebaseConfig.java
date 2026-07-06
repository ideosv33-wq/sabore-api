package com.sabore.socket;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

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
                log.info("Firebase inicializado correctamente.");
            }

        } catch (IOException e) {
            log.error("No se pudo leer el archivo de credenciales de Firebase (firebase-service-account.json)", e);
        }
    }
}