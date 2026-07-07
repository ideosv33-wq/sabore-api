/*
 * Inicializa el Firebase Admin SDK al arrancar, para las notificaciones push FCM (FcmService).
 * Carga la credencial (cuenta de servicio) desde app.firebase.credentials-path (disco) o, si está
 * vacío, desde el classpath. Si app.firebase.enabled=false no inicializa (dev/test sin credencial).
 */
package com.sabore.socket;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.sabore.config.FirebaseProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;

@Configuration
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);

    private static final String CLASSPATH_FALLBACK = "firebase-service-account.json";

    private final FirebaseProperties firebaseProperties;

    public FirebaseConfig(FirebaseProperties firebaseProperties) {
        this.firebaseProperties = firebaseProperties;
    }

    @PostConstruct
    public void initialize() {
        if (!firebaseProperties.isEnabled()) {
            log.info("Firebase deshabilitado (app.firebase.enabled=false): no se inicializa; "
                    + "las notificaciones push quedan inactivas.");
            return;
        }

        try (InputStream serviceAccount = resolverCredencial()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            // Inicializamos solo si no hay otra instancia activa (evita errores al relanzar en caliente).
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
                log.info("Firebase inicializado correctamente.");
            }
        } catch (IOException e) {
            // Fail-fast: con Firebase habilitado no arrancamos sin credencial (evita que las push
            // queden silenciosamente rotas, como pasaba cuando el error se tragaba). Ver ALTO-11.
            throw new IllegalStateException(
                    "No se pudo cargar la credencial de Firebase. Configurá app.firebase.credentials-path "
                    + "(APP_FIREBASE_CREDENTIALS_PATH) apuntando al JSON de la cuenta de servicio, o dejá "
                    + "app.firebase.enabled=false si no usás notificaciones push.", e);
        }
    }

    private InputStream resolverCredencial() throws IOException {
        String path = firebaseProperties.getCredentialsPath();
        if (path != null && !path.isBlank()) {
            log.info("Cargando credencial de Firebase desde ruta: {}", path);
            return new FileSystemResource(path).getInputStream();
        }
        log.info("Cargando credencial de Firebase desde el classpath: {}", CLASSPATH_FALLBACK);
        return new ClassPathResource(CLASSPATH_FALLBACK).getInputStream();
    }
}
