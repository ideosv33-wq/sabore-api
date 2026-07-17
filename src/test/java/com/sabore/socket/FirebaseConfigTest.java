/*
 * Tests unitarios de FirebaseConfig: resolución de la credencial según app.firebase.* — deshabilitado
 * no inicializa ni falla, y habilitado sin credencial en la ruta configurada falla al arrancar (fail-fast).
 */
package com.sabore.socket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.firebase.FirebaseApp;
import com.sabore.config.FirebaseProperties;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class FirebaseConfigTest {

    @Test
    void deshabilitado_noInicializaNiFalla() {
        FirebaseProperties props = new FirebaseProperties();
        props.setEnabled(false);

        assertThatCode(() -> new FirebaseConfig(props).initialize()).doesNotThrowAnyException();
        assertThat(FirebaseApp.getApps()).isEmpty();
    }

    @Test
    void habilitadoConRutaInexistente_fallaAlArrancar() {
        FirebaseProperties props = new FirebaseProperties();
        props.setEnabled(true);
        props.setCredentialsPath("/ruta/que/no/existe/firebase-service-account.json");

        assertThatThrownBy(() -> new FirebaseConfig(props).initialize())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("credencial de Firebase");
        assertThat(FirebaseApp.getApps()).isEmpty();
    }

    @Test
    @Disabled("Deuda técnica: depende de que no exista la credencial local gestionada por infraestructura")
    void habilitadoSinCredencialEnClasspath_fallaAlArrancar() {
        FirebaseProperties props = new FirebaseProperties();
        props.setEnabled(true);
        // credentialsPath vacío -> fallback al classpath, donde no hay credencial en el entorno de test.

        assertThatThrownBy(() -> new FirebaseConfig(props).initialize())
                .isInstanceOf(IllegalStateException.class);
        assertThat(FirebaseApp.getApps()).isEmpty();
    }
}
