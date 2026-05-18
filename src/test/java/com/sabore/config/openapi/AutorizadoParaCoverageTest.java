/*
 * Comprueba que todo handler REST en *Controller tenga @AutorizadoPara documentado.
 */
package com.sabore.config.openapi;

import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.auth.AuthController;
import com.sabore.solicitudes.FotoSolicitudLocalController;
import com.sabore.solicitudes.SolicitudLocalController;
import com.sabore.usuarios.administradores.AdministradorController;
import com.sabore.usuarios.clientes.ClienteController;
import com.sabore.usuarios.locales.LocalController;

class AutorizadoParaCoverageTest {

	private static final List<Class<?>> CONTROLLERS = List.of(
			AuthController.class,
			ClienteController.class,
			LocalController.class,
			AdministradorController.class,
			SolicitudLocalController.class,
			FotoSolicitudLocalController.class);

	@Test
	void everyRestControllerHandler_hasAutorizadoPara() {
		List<String> missing = new ArrayList<>();
		for (Class<?> controller : CONTROLLERS) {
			if (!controller.isAnnotationPresent(RestController.class)) {
				fail(controller.getName() + " debe ser @RestController");
			}
			for (Method method : controller.getDeclaredMethods()) {
				if (!isHttpHandler(method)) {
					continue;
				}
				if (!method.isAnnotationPresent(AutorizadoPara.class)) {
					missing.add(controller.getSimpleName() + "#" + method.getName());
				}
			}
		}
		if (!missing.isEmpty()) {
			fail("Falta @AutorizadoPara en: " + String.join(", ", missing));
		}
	}

	private static boolean isHttpHandler(Method method) {
		return method.isAnnotationPresent(GetMapping.class)
				|| method.isAnnotationPresent(PostMapping.class)
				|| method.isAnnotationPresent(PutMapping.class)
				|| method.isAnnotationPresent(PatchMapping.class)
				|| method.isAnnotationPresent(DeleteMapping.class)
				|| method.isAnnotationPresent(RequestMapping.class);
	}
}
